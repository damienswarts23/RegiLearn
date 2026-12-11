# Development

## Requirements

- JDK 25 (the code modules target Java 17 bytecode where configured; the integrated launcher uses the configured Java 25 build).
- Maven 3.9.16 as declared by the backend Maven Wrapper metadata.
- Windows plus JDK `jpackage` for Windows images.
- Inno Setup 7 to compile the Windows installer.

The wrapper is retained in `StudentRegistrationSystem-Backend`, and its properties declare Maven 3.9.16. The packaging script uses the cached `mvn.cmd` directly. To run a clean reactor package build manually from PowerShell when that distribution is cached:

```powershell
$mvn = Get-ChildItem "$env:USERPROFILE\.m2\wrapper\dists" -Filter mvn.cmd -File -Recurse |
    Where-Object FullName -Match 'apache-maven-3\.9\.16' |
    Select-Object -First 1 -ExpandProperty FullName
& $mvn -f .\pom.xml -DskipTests clean package
```

`-DskipTests` is used by the release packaging path; it does not establish that the test suite passes. Run tests separately when working on them.

## Run modules during development

Open the root `pom.xml` as a Maven project in IntelliJ IDEA. The backend's standard development configuration uses the existing MySQL properties. The frontend is the existing Swing client and calls the backend API. For the integrated packaged behavior, use the launcher module and its desktop profile; see [Architecture](ARCHITECTURE.md) and [Database](DATABASE.md).

Do not commit machine-specific IntelliJ state, build output, local databases, logs, environment files, or credentials. `.idea/` and Maven `target/` directories are ignored.

## Windows packaging

`StudentRegistrationSystem-Frontend/package-windows.ps1` discovers a JDK 25 `jpackage.exe`, reads the expected Maven version from the wrapper properties, builds the reactor, stages the launcher JAR and runtime dependency libraries, and creates a candidate application image with the repository's brand icon. It keeps the prior image while the candidate is being tested.

`powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\StudentRegistrationSystem-Frontend\build-installer.ps1 -Action Build` compiles `installer/RegiLearn-Integrated.iss` with ISCC and writes a candidate installer separately. Verify image launch and installer install/uninstall before using the promotion actions. Keep release artifacts out of source control.

Set local MySQL connection values using the `REGILEARN_MYSQL_*` environment variables, or copy `StudentRegistrationSystem-Backend/config/application-local.properties.example` to `config/application-local.properties` and activate Spring's `local` profile for the backend process. The local file is ignored by Git and excluded from the backend JAR's resource packaging. For a fresh development database, provide `REGILEARN_ADMIN_PASSWORD`; no source default password is used. Packaged desktop mode generates a one-time random admin password and shows it in a branded first-run dialog.

## Screenshots

Screenshots in `docs/screenshots/` are captures of the existing Swing Welcome and sign-in screens. They are examples of the current UI, not evidence that every role workflow has been tested.
