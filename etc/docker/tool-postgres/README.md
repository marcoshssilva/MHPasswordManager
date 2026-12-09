# PostgreSQL for MHPasswordManager

The Compose service `postgres-db` uses the project's [PostgreSQL 14.5 Alpine image](Dockerfile). It publishes PostgreSQL on port `5432` and stores data in the `data-postgres-db` volume. Applications running on the host connect to `127.0.0.1:5432`. Applications on the Compose network connect to `postgres-db:5432`.

## Development databases

| Database | Owner | Initialization variable | Default development password |
| --- | --- | --- | --- |
| `db_auth` | `sa-authorization-server` | `SA_AUTHORIZATION_SERVER_PASS` | `P@sswordAuthS3rv3r` |
| `db_passwords` | `sa-password-service` | `SA_PASSWORD_SERVICE_PASS` | `P@ssw0rdP@ssw0rds` |
| `db_users` | `sa-user-service` | `SA_USER_SERVICE_PASS` | `P@ssw0rdUs3rS3rvic3` |
| `db_emails` | `sa-email-service` | `SA_EMAIL_SERVICE_PASS` | `P@ssw0rdEm3ilS3rvice` |

The Compose database service reads these variables from [POSTGRES-DB.env](../../env/POSTGRES-DB.env). With the native Config Server backend, the `docker0` configuration supplies the Email Service datasource password. For a local IDE run with the `local` profile, set `SA_EMAIL_SERVICE_PASS` in the run configuration.

## Initialize a new Docker volume

Run this from the repository root:

```sh
docker compose --profile tools up -d --build postgres-db
docker compose ps postgres-db
```

On first initialization, PostgreSQL runs [init-users-db.sh](init-users-db.sh). The script creates the roles and their databases and grants the OAuth2 Server role access to `db_users`. Email Service runs Flyway on startup to create its event, tag, and log tables in `db_emails`.

## Initialize a standalone PostgreSQL instance

Use [init.sql](init.sql) with `psql` against a fresh instance. The script uses the development passwords listed above and expects the three other development roles and all four databases to be absent. Apply the schema and table grants for `sa-authorization-server` while connected to `db_users`.

See the [Email Service README](../../../mhpasswordmanager-email-service/README.md#email-event-storage) for its datasource configuration.
