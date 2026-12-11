# Security and account setup

This document describes the current authentication and account-provisioning behavior of the RegiLearn backend.

## Password storage

RegiLearn uses Spring Security's `BCryptPasswordEncoder`. The database stores the encoded password hash, not the user's submitted password. Passwords are not returned by account/profile endpoints or written to application logs.

## First administrator

The backend initializer creates an administrator only when the database has no existing ADMIN account.

### Packaged Windows application

The integrated desktop edition uses the `desktop` Spring profile and its persistent H2 database under:

```text
%LOCALAPPDATA%\RegiLearn\data
```

On a new database, the initializer generates a cryptographically random initial password, stores its BCrypt hash, and passes the one-time credential to the launcher. The launcher displays it in the branded first-run setup dialog before opening the regular Swing interface. Save the password when it is shown; it is not displayed again.

If an administrator already exists, the initializer does not recreate the account or reset its password.

### MySQL development mode

For a fresh development database, set `REGILEARN_ADMIN_PASSWORD` before starting the backend. Optional identity variables are:

- `REGILEARN_ADMIN_USERNAME`
- `REGILEARN_ADMIN_NAME`

The default development username is `admin@cput.ac.za`. If the configured password is missing outside the packaged `desktop` profile, administrator provisioning is skipped and a warning is logged. No fixed bootstrap password is included in source.

## Database credentials

The MySQL development connection can be supplied with:

- `REGILEARN_MYSQL_URL`
- `REGILEARN_MYSQL_USERNAME`
- `REGILEARN_MYSQL_PASSWORD`

A placeholder-only example is available at [config/application-local.properties.example](config/application-local.properties.example). Copy it to `config/application-local.properties` for local use, add only local configuration, and do not commit that local file. It is outside Maven's packaged resources.

The packaged desktop edition uses H2 and does not need a separately installed MySQL server. H2 and MySQL are separate databases; RegiLearn does not automatically copy or migrate records between them.

## Authentication and sessions

- Login uses Spring Security form login at `POST /api/auth/login` with `username` and `password` form fields.
- The Swing client obtains a CSRF token from `GET /api/auth/csrf` and sends it in the `X-CSRF-TOKEN` header for state-changing requests.
- Successful login returns HTTP 204; the client retains the session cookie and loads the signed-in profile from `GET /api/auth/me`.
- Logout uses `POST /api/auth/logout`, invalidates the server session, and clears the `JSESSIONID` cookie.
- CSRF protection remains enabled. Do not disable it to work around a client or test failure.

## Roles and authorization

The application defines three authenticated roles:

- **ADMIN** — administrative management and account administration.
- **STUDENT** — access to the linked student's permitted academic and profile information.
- **LECTURER** — access to the linked lecturer's permitted classes, student rosters, and profile information.

The backend uses URL-level rules in `SecurityConfig` and method-level authorization for role and record-ownership checks. A record being visible in the Swing client does not grant permission to access or modify it; the backend remains the authority.

Some catalogue and application-submission routes are intentionally available before login. Application-result and account-activation operations still enforce their relevant session or ownership checks.

## Profile photos and account data

Profile photos are associated with the authenticated account and stored in the database. The backend validates uploaded image data before accepting it. A user must not be able to replace another user's photo or profile through a client-supplied account identifier.

Student and lecturer login accounts are linked to their existing academic records. Enabling or setting credentials must not create duplicate student/lecturer records or overwrite an unrelated account.

## Verification

The repository's GitHub Actions workflow runs:

- `DesktopProfileSmokeTest` — fresh H2 startup, generated administrator login, applicant/photo API checks, and persistence across restart.
- `AccountSecurityTest` — BCrypt, login/logout, CSRF, role restrictions, account ownership, profile/photo access, and administrative security checks.

The complete legacy backend test suite has known failures and is not represented as passing by these targeted tests. Check the [RegiLearn build workflow](https://github.com/damienswarts23/RegiLearn/actions/workflows/maven-build.yml) for the latest CI result.
