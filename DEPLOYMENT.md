# Local Docker and Google Cloud

The API and UI use the same container images in both environments. The API reads
environment variables through Spring Boot. The UI generates a public
`runtime-config.json` at container startup. Changing URLs does not require
rebuilding the UI.

## Local Docker

From the repository root, with Docker running

```powershell
docker compose -f compose.local.yml up --build -d
docker compose -f compose.local.yml logs -f api keycloak
```

Open http://localhost:4200 after Keycloak and the API have started. The API is
at http://localhost:8188 and Keycloak at http://localhost:8080. RabbitMQ is
available at `localhost:5672`, with its management page at
http://localhost:15672. MailDev's inbox is at http://localhost:1080 and its
SMTP service is at `localhost:1025`. Zipkin is at http://localhost:9411.
The Config Server is at http://localhost:8888 and reads from `configs/repo`.
The local
realm is imported on first startup from `configs/keycloak`. The local Keycloak
admin credentials are `admin` and `password`. All credentials in this Compose
file are development-only. The file is independent of the older
`docker-compose.yml`; stop other stacks using these ports first.

```powershell
docker compose -f compose.local.yml down
```

Named volumes persist across restarts. Adding `-v` to `down` deletes the local
MongoDB and Keycloak database volumes.

For local source development, the Angular dev server can still use
`public/runtime-config.json`. Run the API with the `dev` Spring profile
when connecting to local Docker MongoDB. The default API port for that
profile is 8088.

## GCP Cloud Run

Provision MongoDB Atlas and a reachable HTTPS Keycloak deployment first.
Keycloak needs its own persistent SQL database, such as Cloud SQL. Configure
its production hostname and TLS/proxy settings for its actual public URL.
For Cloud Run, use `KC_HTTP_ENABLED=true` and `KC_PROXY_HEADERS=xforwarded`
behind the trusted Google HTTPS frontend, and set `KC_HOSTNAME` to the
public HTTPS URL. Configure its database connectivity and secrets separately.
The application images below do not provision Keycloak, MongoDB or their
networking.

In Keycloak, import the realm and configure the public `clinic-one-client`
with the deployed UI URL as its web origin and `UI_URL/*` as its valid
redirect URI. Configure allowed post-logout redirects as well. Ensure access
tokens include the audience expected by the API (`account` by default).

Use a project with billing enabled and permissions to build, deploy and
access the relevant secrets. Example PowerShell commands

```powershell
$PROJECT = "YOUR_PROJECT_ID"
$REGION = "northamerica-northeast2"
$REGISTRY = "$REGION-docker.pkg.dev/$PROJECT/clinic-images"
$AUTH = "https://YOUR_KEYCLOAK_HOST"

gcloud config set project $PROJECT
gcloud services enable run.googleapis.com cloudbuild.googleapis.com artifactregistry.googleapis.com secretmanager.googleapis.com
gcloud artifacts repositories create clinic-images --repository-format=docker --location=$REGION
gcloud builds submit ./clinic-booking-service --tag "$REGISTRY/api:v1"
gcloud builds submit ./clinic-booking-ui --tag "$REGISTRY/ui:v1"
```

Create a Secret Manager secret named `clinic-mongodb-uri` containing the
MongoDB connection URI. Create a dedicated runtime service account and grant
it access to the secret

```powershell
$SA = "clinic-api-sa@$PROJECT.iam.gserviceaccount.com"
gcloud iam service-accounts create clinic-api-sa
gcloud secrets add-iam-policy-binding clinic-mongodb-uri --member "serviceAccount:$SA" --role roles/secretmanager.secretAccessor
```

Configure Atlas connectivity using a private endpoint where supported or
static NAT egress with an Atlas IP allowlist. Configure Cloud Run VPC egress
when using those routes.

Deploy the API with a temporary CORS origin, then deploy the UI and update
the origin to its actual URL

```powershell
gcloud run deploy clinic-api --image "$REGISTRY/api:v1" --region $REGION --port 8080 --service-account $SA --allow-unauthenticated --set-secrets "MONGODB_URI=clinic-mongodb-uri:1" --set-env-vars "SPRING_PROFILES_ACTIVE=gcp,KEYCLOAK_ISSUER_URI=$AUTH/realms/clinic-booking,CORS_ALLOWED_ORIGINS=https://example.invalid"
$API = gcloud run services describe clinic-api --region $REGION --format="value(status.url)"

gcloud run deploy clinic-ui --image "$REGISTRY/ui:v1" --region $REGION --port 8080 --allow-unauthenticated --set-env-vars "API_URL=$API,KEYCLOAK_URL=$AUTH"
$UI = gcloud run services describe clinic-ui --region $REGION --format="value(status.url)"

gcloud run services update clinic-api --region $REGION --update-env-vars "CORS_ALLOWED_ORIGINS=$UI"
Write-Output $UI
```

Use the printed UI URL in Keycloak's client settings. Cloud Run's default
HTTPS URLs work without a custom domain. Public Cloud Run invocation allows
browser traffic through to Spring Security, which validates Keycloak tokens
on protected endpoints. Separate origins can affect silent SSO in browsers
that block third-party cookies.

## Configuration reference

| Variable | Purpose |
| --- | --- |
| `MONGODB_URI` | API MongoDB connection string, supplied as a secret on GCP |
| `KEYCLOAK_ISSUER_URI` | Exact issuer in access tokens, including `/realms/clinic-booking` |
| `KEYCLOAK_JWKS_URL` | Optional alternate signing-key endpoint, used locally for container networking |
| `CORS_ALLOWED_ORIGINS` | Comma-separated browser origins without paths or trailing slashes |
| `JWT_AUDIENCE` | Required API token audience, defaults to `account` |
| `SPRING_PROFILES_ACTIVE` | Set to `gcp` on Cloud Run |
| `API_URL` | Public API base URL for the UI container |
| `KEYCLOAK_URL` | Public Keycloak base URL for the UI container |
| `KEYCLOAK_REALM` / `KEYCLOAK_CLIENT_ID` | Optional UI overrides |

Never put credentials in UI variables. Test login, logout, protected API
requests and appointment persistence before using real patient data.
