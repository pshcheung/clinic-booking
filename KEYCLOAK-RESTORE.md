# Restore the clinic-booking realm locally

The backup is in `backups/keycloak-20261223-185401/`.

- `realm/` contains the Keycloak CLI export of `clinic-booking`, including users and credentials.
- `h2/` contains the stopped server's raw H2 database files as an additional backup.

Both contain sensitive information. The `backups/` directory is ignored by Git.
Keep a secure copy outside the repository and restrict access to it.

## Restore into the new Compose stack

Stop the old stack to free its ports. Stopping preserves the original Keycloak
container and its embedded H2 data.

```powershell
docker compose stop
$env:KEYCLOAK_IMPORT_DIR = (Resolve-Path "backups/keycloak-20261223-185401/realm").Path
docker compose -f compose.local.yml -f compose.keycloak.yml up --build -d
docker compose -f compose.local.yml -f compose.keycloak.yml logs keycloak
```

The new Compose project name is `clinic-booking`. Its volume names default to
the existing `clinic-booking-restore` volumes so your current data stays
attached through the rename. To create a completely fresh local database,
set `LOCAL_VOLUME_PREFIX` to a new unique value before starting. Startup
import skips realms that already exist. The override mounts
the exported directory, including all user files, into Keycloak's import
directory. It requires a recent Docker Compose version supporting `!override`.

Open http://localhost:4200 and verify an existing user's login and roles.
Keycloak is at http://localhost:8080. Keep the original container and backup
until you have verified the restored setup.

For subsequent commands in a new PowerShell session, set
`KEYCLOAK_IMPORT_DIR` again.
Avoid `down -v` unless you intend to delete the project's database volumes.

## Scope

The JSON export covers the realm configuration and users. Keycloak's export
omits user/admin events, persisted sessions, workflow state and revoked tokens.
The raw H2 backup is retained for recovery of the original embedded database.
Clinic appointments and other application data live in MongoDB and are
separate from Keycloak.
