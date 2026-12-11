# RegiLearn

<img src="StudentRegistrationSystem-Frontend/branding/RegiLearn.png" alt="RegiLearn logo" width="160">

[![RegiLearn build](https://github.com/damienswarts23/RegiLearn/actions/workflows/maven-build.yml/badge.svg)](https://github.com/damienswarts23/RegiLearn/actions/workflows/maven-build.yml)

RegiLearn is a Java desktop student registration system with a Swing client and a Spring Boot backend. The integrated desktop distribution starts both in one packaged application and uses a local persistent H2 database for packaged use.

![RegiLearn welcome screen](docs/screenshots/welcome.png)

![RegiLearn sign-in screen](docs/screenshots/sign-in.png)

## Features

Features below are described from the application screens and service/API code:

- **Administrators:** manage departments, courses, classes, lecturer records and class assignments, student records, and account information.
- **Applicants:** submit course applications and view application status.
- **Students:** view profile information, browse classes, register for classes, view registrations, deregister where allowed, and update permitted profile details.
- **Lecturers:** view assigned classes and registered students, and update permitted profile details.
- The desktop client includes profile-photo workflows and role-aware sign-in/session behavior.

## Architecture

The repository is a Maven reactor containing the backend, Swing desktop client, and integrated launcher. The launcher starts Spring Boot with the `desktop` profile in the same JVM, waits for the local API on `127.0.0.1:8080`, then opens the existing Swing frontend. Closing the Swing application closes the Spring context. The packaged H2 database is persistent and stored outside the installation directory at `%LOCALAPPDATA%\RegiLearn\data`. See [Architecture](docs/ARCHITECTURE.md) and [Database](docs/DATABASE.md).

The desktop H2 profile is for packaged use. MySQL is the development configuration, with its password supplied via environment or ignored external local properties. H2's MySQL compatibility mode is not full MySQL compatibility, and MySQL records are not automatically imported into H2.

## Install

**[Download RegiLearn 1.0.0 for Windows](https://github.com/damienswarts23/RegiLearn-Student-Registration-System-/releases/download/v1.0.0/RegiLearn-Setup.exe)** · [View release notes](https://github.com/damienswarts23/RegiLearn-Student-Registration-System-/releases/tag/v1.0.0)

The v1.0.0 installer is temporarily hosted in the original repository while the release asset is being migrated here.

Download and run `RegiLearn-Setup.exe`, choose an install directory, and optionally select a Desktop shortcut. The integrated distribution bundles its Java runtime and does not require IntelliJ, Maven, or a separately installed MySQL server for packaged H2 use. User data remains under `%LOCALAPPDATA%\RegiLearn\data`, independent of installation and ordinary uninstall.

On a fresh database, the first launch shows a one-time administrator password in a branded setup dialog. Save it before continuing. Existing administrator accounts are not reset.

See [Installation](docs/INSTALLATION.md) for current package behavior and limitations.

## Development

Requirements: JDK 25 and Windows for the packaging scripts. The backend Maven Wrapper is in `StudentRegistrationSystem-Backend` and the root Maven POM aggregates all three modules.

```powershell
powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\StudentRegistrationSystem-Frontend\package-windows.ps1
```

The packaging script reads the wrapper's Maven version and calls the cached Maven executable directly. It builds the reactor and creates a candidate jpackage image using the existing brand icon. With Inno Setup 7 installed, `build-installer.ps1 -Action Build` compiles the integrated installer definition. Candidate paths let you test the release before promotion. See [Development](docs/DEVELOPMENT.md).

## Technology

- Java / JDK 25; Maven
- Spring Boot, Spring Security, Spring Data JPA / Hibernate
- Java Swing / AWT
- H2 for packaged desktop data; MySQL for the existing development configuration
- jpackage for the Windows application image; Inno Setup 7 for the Windows installer

## Acknowledgements

Photographic assets and their attributions are recorded in [PHOTO-CREDITS.md](StudentRegistrationSystem-Frontend/PHOTO-CREDITS.md). Lucide icon attribution and license details are preserved in [LUCIDE-LICENSE.txt](StudentRegistrationSystem-Frontend/LUCIDE-LICENSE.txt). Additional third-party notices are summarized in [Third-party notices](docs/THIRD-PARTY-NOTICES.md).

No project-wide open-source license has been selected. All rights and reuse permissions should be clarified by the project owners before public redistribution; see the repository's existing third-party notices for asset-specific terms.

Administrator credentials are never fixed in source. A fresh packaged database receives a cryptographically random initial password displayed once in a branded setup dialog; save it before continuing. See [Database](docs/DATABASE.md) for secure MySQL development configuration.
