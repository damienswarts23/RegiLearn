# RegiLearn — Spring Boot backend module

This directory contains the Spring Boot REST API used by **RegiLearn**, the integrated Java Swing student registration application. It is one module in the repository's root Maven reactor; the packaged Windows application launches this backend automatically alongside the existing Swing client.

For the complete product overview and Windows download, see the [root README](../README.md) and the [RegiLearn 1.0.0 release](https://github.com/damienswarts23/RegiLearn/releases/tag/v1.0.0).

## Responsibilities

The backend provides authentication, authorization, persistence, and application services for the four application roles:

- **Administrators:** manage departments, courses, classes, lecturers, student records, class assignments, and administrator accounts.
- **Applicants:** submit course applications and access their application status through the permitted application session.
- **Students:** access their own profile and application information, browse eligible classes, and manage their registrations.
- **Lecturers:** view their assigned classes and the students registered in those classes.

The backend enforces role and record-ownership rules. The Swing client does not replace server-side authorization.

## Architecture

The code is organized into the following layers:

- **Domain** — JPA entities and role models.
- **Factory** — domain-object construction and validation.
- **Repository** — Spring Data JPA persistence.
- **Service** — application and business logic.
- **Controller** — REST API endpoints.
- **Config / Security** — Spring configuration, authentication, CSRF, sessions, and authorization.
- **Util** — shared utilities.

The UML class diagram used during the capstone design is available here:

![RegiLearn backend UML class diagram](uml-diagram.jpeg)

## Database profiles

RegiLearn uses different database configurations for packaged use and development:

| Mode | Database | Purpose |
|---|---|---|
| Integrated Windows application | Persistent H2 | Local desktop data under `%LOCALAPPDATA%\\RegiLearn\\data` |
| Backend development | MySQL | Existing development database configuration |

The desktop launcher activates the `desktop` Spring profile and supplies the H2 data location. The packaged application does not require a separately installed MySQL server.

For MySQL development, configure the backend process with:

- `REGILEARN_MYSQL_URL`
- `REGILEARN_MYSQL_USERNAME`
- `REGILEARN_MYSQL_PASSWORD`

For a fresh development database, administrator provisioning also requires `REGILEARN_ADMIN_PASSWORD`. A safe example configuration is in [config/application-local.properties.example](config/application-local.properties.example). Never commit local credentials.

H2's MySQL compatibility mode is not full MySQL compatibility. The packaged H2 database is separate from the development MySQL database; RegiLearn does not automatically import or synchronize MySQL records into H2. See [the database guide](../docs/DATABASE.md).

## Build and test

Open the repository root `pom.xml` in IntelliJ IDEA to work with all three Maven modules.

From the repository root, the Windows Maven Wrapper is located in this module:

```powershell
.\\StudentRegistrationSystem-Backend\\mvnw.cmd -f .\\pom.xml -DskipTests clean package
```

The command above builds the complete Maven reactor and skips test execution. It is a packaging command, not proof that tests pass.

The two focused backend tests used by the repository's CI workflow are:

- `DesktopProfileSmokeTest` — exercises fresh H2 startup, generated administrator login, photo and applicant API operations, and persistence after restart.
- `AccountSecurityTest` — exercises authentication, password hashing, CSRF, role restrictions, account ownership, profile/photo handling, and logout.

Run the targeted tests from the repository root:

```powershell
.\\StudentRegistrationSystem-Backend\\mvnw.cmd -f .\\pom.xml -pl StudentRegistrationSystem-Backend -Dtest=DesktopProfileSmokeTest,AccountSecurityTest test
```

The complete legacy backend test suite has known failures and is not represented as passing by these focused tests.

Third-party frontend assets and their attributions are documented in the frontend module's `PHOTO-CREDITS.md` and `LUCIDE-LICENSE.txt`.
