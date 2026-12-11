# Architecture

## Maven modules

The root Maven aggregator builds three modules:

1. `StudentRegistrationSystem-Backend` — Spring Boot REST API, persistence, security, and application services.
2. `StudentRegistrationSystem-Frontend` — existing Java Swing desktop UI and API client.
3. `RegiLearn-Launcher` — desktop entry point and packaging integration.

The launcher artifact includes the backend and frontend module artifacts plus their runtime dependencies. `package-windows.ps1` stages that launcher and its dependency libraries for `jpackage`, which creates an application image with a bundled Java runtime. `build-installer.ps1` compiles the separate integrated Inno Setup definition.

## Packaged startup

The single `RegiLearn.exe` starts `RegiLearnLauncher` in a JVM with GUI mode enabled. The launcher creates per-user data/log folders, activates Spring's `desktop` profile, binds the backend to loopback at port 8080, and waits for backend readiness before starting the existing Swing frontend. The frontend uses `http://127.0.0.1:8080/api`. The launcher owns the Spring context for the lifetime of the Swing UI and closes it at exit.

Only one application instance should use the local database at a time. A port conflict on 8080 prevents the embedded backend from starting and is reported by the launcher.

## Persistence

Packaged mode uses a persistent file-backed H2 database under `%LOCALAPPDATA%\RegiLearn\data`. The installation folder contains application files and the bundled runtime, not user data. Existing development mode uses the MySQL settings in the backend's normal `application.properties`; the desktop profile is separate. H2 MySQL mode does not guarantee full MySQL behavior. Existing MySQL data is not migrated or imported automatically.

## Boundaries

The desktop launcher is a local single-user deployment, not a network server. It does not make the H2 database a shared multi-user service. Role-specific UI actions remain backed by the existing API and security configuration.
