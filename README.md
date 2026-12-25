# Clinic Booking

Clinic Booking is a full-stack web application for managing clinic users, therapist availability, and appointments. The repository contains an Angular single-page application, a Spring Boot REST API, and local infrastructure configuration for identity, persistence, messaging, and service discovery.

## Architecture

```mermaid
flowchart LR
  Browser[Angular web app] -->|REST + bearer token| API[Spring Boot API]
  Browser -->|Sign in / OIDC| KC[Keycloak]
  API -->|Validate JWT / load issuer keys| KC
  API --> Mongo[(MongoDB)]
  API -. configured integration .-> MQ[RabbitMQ]
  API -. configured integration .-> Mail[MailDev SMTP]
  Config[Spring Cloud Config] -. service discovery .-> Eureka[Eureka registry]
  SQL[(MySQL - alternate / legacy setup)]
  API -. traces .-> Zipkin[Zipkin]
```

The API is the application boundary for clinic data. MongoDB stores application documents such as users, therapists, timeslots, and appointments. The currently exposed service-type list is assembled by `ApplicationDataService`. Keycloak handles browser sign-in and issues JWTs; the API acts as an OAuth2 resource server and checks the token issuer, audience, and mapped roles. MySQL appears in alternate/legacy database configurations; the root Compose Keycloak service runs in development mode and does not configure MySQL as its database.

RabbitMQ, MailDev, Eureka, Spring Cloud Config, and Zipkin are supporting infrastructure in the repository. Eureka is used by the Config Server; the clinic API does not currently declare a Spring Cloud Config client dependency. These services are not all required for the basic calendar and availability flow. The root Compose file defines infrastructure containers; the Angular UI and clinic API are run separately during local development.

## Repository map

| Path | Purpose |
| --- | --- |
| `clinic-booking-ui/` | Angular 22 client application, routes, therapist calendar and availability forms, translations, Keycloak integration, and API clients. |
| `clinic-booking-service/` | Spring Boot 4 REST API, OAuth2 security, request validation, service logic, MongoDB repositories, models, DTOs, and mappers. |
| `configs/keycloak/` | Keycloak realm export used to seed the local identity provider. |
| `configs/repo/` | Spring Cloud Config configuration files. |
| `configs/mysql/` | MySQL initialization assets for the local infrastructure. |
| `config-server/` | Spring Cloud Config Server application. |
| `eureka-server/` | Eureka service registry application. |
| `docker-compose.yml` | Local infrastructure definitions, including MongoDB, MySQL, Keycloak, RabbitMQ, MailDev, Zipkin, Eureka, and Config Server. |
| `keycloak-docker-compose.yml`, `docker-db_kc-compose.yml` | Alternate Keycloak and database Compose configurations. |

The root `pom.xml` is a Maven aggregator for `clinic-booking-service` and `clinic-booking-ui`. The infrastructure services have their own Maven projects.

## Main application areas

### Angular UI

The UI uses standalone Angular components and routes. Its main areas are:

- **Home:** public landing page and entry point to sign-in.
- **Client workspace (`/client`):** request a session by choosing services and a start time, optionally look up eligible therapists, review upcoming and past appointments, edit or cancel unapproved requests, cancel approved appointments, and manage a personal profile.
- **Therapist workspace (`/therapist`):** view a calendar of availability and appointments, submit availability for services, and edit pending timeslots. Calendar requests are scoped to the currently visible six-week grid.
- **Admin workspace (`/admin`):** process appointment requests, assign eligible therapists, update appointment outcomes, review or edit therapist-submitted timeslots, search clients and their appointment history, and create walk-in or phone-in appointments.
- **Manager workspace (`/manager`):** includes the admin operations dashboard, plus business reports, employee and client directories, and employee application-access controls.
- **Shared services:** Keycloak integration, language selection, application metadata and service types, and HTTP API clients.

English and French translations live in `clinic-booking-ui/public/i18n/`. Angular loads its API and Keycloak settings from `runtime-config.json` at startup.

For Docker and GCP deployment instructions, see [DEPLOYMENT.md](DEPLOYMENT.md).

### User roles and capabilities

The UI route guards and API method-security rules use Keycloak realm roles. Protected dashboard routes also require membership in the `clinic-one` organization.

| Role | Application capabilities |
| --- | --- |
| `clinic_client_role` | Use the client dashboard to request appointments, optionally select an available therapist based on services and time, edit or cancel requested appointments, cancel accepted appointments, view appointment history, and update profile details. |
| `clinic_therapist_role` | Use the therapist workspace to view their own appointments and availability, submit new timeslots, and edit pending timeslots. |
| `clinic_admin_role` | Use the admin dashboard to manage appointment requests and timeslot reviews, search clients and appointment history, create walk-in or phone-in appointments, and mark accepted appointments completed or unattended. Admins can also access the client dashboard and therapist workspace. |
| `clinic_manager_role` | Use all admin dashboard operations, plus view business reports for a selected date range (including CSV export), view employee and client personal/contact details, update employee profile/contact details, services, and experience, and enable or disable employee and client application access with a required comment. Managers can also access the therapist workspace. |

Employee access controls apply to therapist employee records stored by the application. Managers can also control client account access. Each access change stores the manager's subject, timestamp, and required comment; when an account is disabled, the API rejects authenticated requests for that account. Managers and admins retain access to manage accounts.

### Spring Boot API

The API is organized into familiar layers:

- `controller/` exposes HTTP endpoints and applies route-level role rules.
- `service/` implements therapist, appointment, client, manager, and application-data operations.
- `repository/` provides MongoDB access.
- `model/` contains persisted domain objects.
- `dto/` defines request and response shapes; `mapper/` converts between DTOs and models.
- `security/` validates Keycloak JWTs and maps Keycloak roles to Spring authorities.
- `config/` contains application properties, Mongo auditing, and other Spring configuration.

The public application-data endpoint supplies the UI with the clinic title, organization code, and available service types. Authenticated endpoints use the logged-in user's JWT subject and roles to scope or authorize operations.

### API route overview

The main API runs under `clinic-booking-service` (port depends on the active Spring profile).

| Route | Purpose |
| --- | --- |
| `GET /api/public/application-data` | Public clinic metadata and available service types. |
| `GET /api/v1/therapists/timeslots?sd=YYYYMMDD&ed=YYYYMMDD` | Get the authenticated therapist's timeslots for an inclusive date range. |
| `GET /api/v1/therapists/appointments?sd=YYYYMMDD&ed=YYYYMMDD` | Get appointments for the authenticated therapist and date range. |
| `POST /api/v1/therapists/timeslots` | Submit timeslots. Each `servicesToProvide` value is a service-code string, for example `"servicesToProvide": ["MASSAGE", "PHYSIO"]`. |
| `PUT /api/v1/therapists/timeslots/{id}` | Update a pending timeslot using service-code strings in `servicesToProvide`; after a successful save the UI refreshes the displayed slot data. |
| `GET /api/v1/admin/appointments?status=REQUESTED&page=0&size=25` | Page through appointments by status (maximum page size is 100). Admin and manager roles. |
| `GET /api/v1/admin/appointments/eligible-therapists` | Find therapists with approved service-matching availability at the requested time. |
| `PUT /api/v1/admin/appointments/{id}/assignment` | Assign an eligible therapist to a requested appointment and accept it. |
| `POST /api/v1/admin/appointments` | Create and assign a walk-in or phone-in appointment. |
| `PUT /api/v1/admin/appointments/{id}/status` | Mark an accepted appointment completed or unattended. |
| `GET /api/v1/admin/timeslots?status=PROPOSED&page=0&size=25` | Page through submitted timeslots by review status. |
| `PUT /api/v1/admin/timeslots/{id}/decision` | Approve or reject a proposed timeslot. |
| `PUT /api/v1/admin/timeslots/{id}` | Update a proposed timeslot's services or time. |
| `GET /api/v1/admin/clients` | Search clients and page through matching records. |
| `GET /api/v1/admin/clients/appointments` | View a client's past or future appointment history. |
| `GET /api/v1/manager/employees?firstName=...&lastName=...&page=0&size=25`, `GET /api/v1/manager/clients?firstName=...&lastName=...&phone=...&email=...&page=0&size=25` | Manager-only searchable, paginated employee and client directories, including personal/contact details. Name, phone, and email filters support partial matches. |
| `PUT /api/v1/manager/employees/{id}/access`, `PUT /api/v1/manager/clients/{id}/access` | Manager-only enable or disable control for employee and client application access. Each request requires an `enabled` value and a comment; actions are stored in access history and disabled accounts are blocked from authenticated API use. |
| `GET /api/v1/manager/reports/business?startDate=YYYY-MM-DD&endDate=YYYY-MM-DD` | Manager-only appointment totals and breakdowns by status, service, and therapist. |
| `POST /api/v1/client/appointments/request` | Create a client appointment request with `REQUESTED` status. |
| `PUT /api/v1/client/appointments/{id}` | Update a client's own `REQUESTED` appointment. Service codes, start/end times, and comments may be changed; the clinic must reassign a therapist after an update. |
| `PUT /api/v1/client/appointments/{id}/cancel` | Cancel a client's own `REQUESTED` or `ACCEPTED` appointment. Accepted appointments cannot be edited by the client. |
| `GET /api/v1/client/appointments/eligible-therapists` | Find therapists with eligible availability for selected services and a requested time. |
| `GET /api/v1/client/profile`, `PUT /api/v1/client/profile` | Read or update the authenticated client's profile. |

Admin lists are paginated to support large queues. Therapist assignment and walk-in/phone-in creation are checked against approved availability, requested service codes, and overlapping accepted appointments. The therapist routes are protected by role checks. See the active controller annotations and `security/SecurityConfig.java` for the authoritative access rules.

## Local development

### Requirements

- Java 26 and Maven
- Node.js 26.11.1 and npm 11.20.0 (the UI declares these versions)
- Docker with the Docker Compose plugin

### Build Docker images

From the repository root, build each app image:

```powershell
docker compose -f compose.local.yml build api
docker compose -f compose.local.yml build ui
docker compose -f compose.local.yml build config-server
```

MongoDB, MySQL, Keycloak, RabbitMQ, MailDev, and Zipkin use published images.
Pull those images with:

```powershell
docker compose -f compose.local.yml pull mongodb mysql keycloak rabbitmq mail-dev zipkin
```

To rebuild all three app images without cached layers:

```powershell
docker compose -f compose.local.yml build --no-cache api ui config-server
```

### 1. Start the local Docker stack

From the repository root, set the Keycloak realm export directory and start
the app and its local services. This restore configuration preserves the
existing realm users, roles, and clients:

```powershell
$env:KEYCLOAK_IMPORT_DIR = (Resolve-Path "backups/keycloak-20261223-185401/realm").Path
docker compose -f compose.local.yml -f compose.keycloak.yml up --build -d
```

The UI is at [http://localhost:4200](http://localhost:4200), the API at `http://localhost:8188`, and Keycloak at `http://localhost:8080`. Supporting services are Config Server on `8888`, RabbitMQ on `5672` (management UI `15672`), MailDev SMTP on `1025` (web UI `1080`), Zipkin on `9411`, and MySQL on `3306`.

Stop the same Compose project with:

```powershell
docker compose -f compose.local.yml -f compose.keycloak.yml down
```

Set `KEYCLOAK_IMPORT_DIR` again when opening a new PowerShell session. For a fresh local setup without the exported realm backup, use `compose.local.yml` without the restore override. Compose volumes persist database data across `down` and `up`.

### Run the API from an IDE and the UI from Node.js

From the repository root, stop the Docker API and UI, then start the supporting
containers without those two application containers:

```powershell
$env:KEYCLOAK_IMPORT_DIR = (Resolve-Path "backups/keycloak-20261223-185401/realm").Path
docker compose -f compose.local.yml -f compose.keycloak.yml stop api ui
docker compose -f compose.local.yml -f compose.keycloak.yml -f compose.ide.yml up -d
```

Run the API from `clinic-booking-service/`:

```powershell
mvn spring-boot:run "-Dspring-boot.run.profiles=dev"
```

Run the UI from `clinic-booking-ui/` in another terminal:

```powershell
npm start
```

The IDE API listens on `http://localhost:8088`. Angular's local runtime config
uses that port and Keycloak at `http://localhost:8080`.

### Run API and UI in Docker instead

```powershell
docker compose -f compose.local.yml -f compose.keycloak.yml up --build -d api ui
```

The Docker API publishes on `http://localhost:8188` to avoid a port already
in use on the host.

## Entity state diagrams

These diagrams show transitions supported by the current workflow. A terminal
state has no further transition exposed by that workflow.

### Appointment

```mermaid
stateDiagram-v2
  [*] --> REQUESTED: Online request
  [*] --> ACCEPTED: Admin creates walk-in or phone-in
  REQUESTED --> REQUESTED: Client edits request
  REQUESTED --> ACCEPTED: Admin or manager assigns eligible therapist
  REQUESTED --> CANCELLED: Client cancels
  ACCEPTED --> CANCELLED: Client cancels
  ACCEPTED --> COMPLETED: Admin or manager marks completed
  ACCEPTED --> UNATTENDED: Admin or manager marks unattended
  CANCELLED --> [*]
  COMPLETED --> [*]
  UNATTENDED --> [*]
  state "Rejected" as REJECTED
  note right of REJECTED
    Defined in the enum, with no
    current workflow transition.
  end note
```

### Timeslot

```mermaid
stateDiagram-v2
  [*] --> PROPOSED: Therapist submits availability
  PROPOSED --> PROPOSED: Therapist or reviewer edits
  PROPOSED --> ACCEPTED: Admin or manager approves
  PROPOSED --> REJECTED: Admin or manager rejects
  ACCEPTED --> [*]
  REJECTED --> [*]
```

Reviewers can change the service list during approval. Only proposed
timeslots can be edited or reviewed.

## Build and tests

Build the Spring Boot API from `clinic-booking-service/`:

```powershell
mvn package
```

Build the Angular UI from `clinic-booking-ui/`:

```powershell
npm run build
```

Run the available tests with `mvn test` in `clinic-booking-service/` or `npm test` in `clinic-booking-ui/`.

## Configuration reference

| Setting | Location | Notes |
| --- | --- | --- |
| API port and CORS origins | `clinic-booking-service/src/main/resources/application.properties` and `application-dev.properties` | Base port is `8081`; the dev profile uses `8088`. CORS defaults to `http://localhost:4200`. |
| API database and issuer settings | Spring properties and environment variables | See [DEPLOYMENT.md](DEPLOYMENT.md) for Docker and GCP settings. |
| UI API base URL | `clinic-booking-ui/public/runtime-config.json` | Docker containers generate this file from environment variables. |
| Keycloak connection | `clinic-booking-ui/public/runtime-config.json` | Local defaults use realm `clinic-booking`, client `clinic-one-client`, and `http://localhost:8080`. |
| Clinic metadata | `clinic-booking-service/src/main/resources/application.properties` and `ApplicationDataService` | Title, version, organization code, and configured service types. |

## Notes for contributors

- Keep API date-range behavior consistent with the calendar's `YYYYMMDD` query parameters.
- Add new public endpoints under `/api/public/` only when they should be accessible without a bearer token.
- Keep English and French translation keys aligned when changing user-visible text.
- The repository includes legacy configuration alongside the current Keycloak/MongoDB path. Check the active controller, profile, and UI service before relying on older examples or comments.
- Do not commit passwords, client secrets, exported production data, or real patient information.
