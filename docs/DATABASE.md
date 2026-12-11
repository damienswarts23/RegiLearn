# Database configuration

RegiLearn has two database configurations with different purposes.

## Packaged desktop: H2

The integrated launcher activates the backend `desktop` profile. It uses H2 in persistent file mode, configured with H2's MySQL compatibility mode and Hibernate schema update. The launcher creates a per-user data directory and passes it to the backend. Database files are stored under:

```text
%LOCALAPPDATA%\RegiLearn\data
```

This directory is outside the application installation. Installing an update or ordinarily uninstalling the application does not intentionally remove it. Back it up before manually deleting it. Do not run multiple RegiLearn instances against the same database files concurrently.

When this database is first created, the backend creates an administrator only if no ADMIN account already exists. In packaged desktop mode it generates a random initial password and hands it to the launcher for one-time display in the branded first-run dialog. The password is not logged and only its encoded form is stored in H2. Later launches do not recreate or reset the account. If `REGILEARN_ADMIN_PASSWORD` is set before first launch, that externally managed value is used instead and is not displayed by the app.

H2's MySQL compatibility mode is partial; SQL, type, and schema behavior can differ. Do not infer complete compatibility from successful startup. This desktop database is distinct from the development database.

## Development: MySQL

The backend's tracked `application.properties` retains the MySQL development URL and username defaults, but obtains the password and optional overrides from environment variables. Set `REGILEARN_MYSQL_URL`, `REGILEARN_MYSQL_USERNAME`, and `REGILEARN_MYSQL_PASSWORD` for the backend process, or copy `StudentRegistrationSystem-Backend/config/application-local.properties.example` to `config/application-local.properties`, fill only environment-variable references, and activate the `local` profile. The real local file is ignored by Git and lives outside Maven's resource directory, so it is not copied into the backend JAR.

On a new development database, administrator creation requires `REGILEARN_ADMIN_PASSWORD`; optional username and name overrides are `REGILEARN_ADMIN_USERNAME` and `REGILEARN_ADMIN_NAME`. Existing administrator accounts are left unchanged. The packaged desktop launcher selects `application-desktop.properties` and does not use the MySQL connection for its desktop database.

## Migration

The application does not automatically copy, synchronize, or import existing MySQL records into the H2 database. Treat them as separate databases. Any future migration requires an explicit, separately tested process and a verified backup.
