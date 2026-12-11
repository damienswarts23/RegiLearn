# RegiLearn — Swing desktop client module

This directory contains the existing Java Swing interface for **RegiLearn**. It is the frontend module in the root Maven reactor and is used by the integrated RegiLearn launcher.

For normal use, install the complete application from the [RegiLearn 1.0.0 Windows release](https://github.com/damienswarts23/RegiLearn/releases/tag/v1.0.0). The installer bundles the Swing client, Spring Boot backend, H2 driver, and Java runtime. Users launch one RegiLearn shortcut; they do not need to start the backend or MySQL separately.

This module can also be run on its own during frontend development. In that case, a compatible Spring Boot backend must already be running and reachable at the configured API address.

## Features

### Applicants

- Complete an application with personal, contact, and address details.
- Select a course, review the application, and submit it.
- Track an application using the permitted application session or an authorized account.
- Set a student login password when an eligible student record is available.

### Students

- Sign in with an account email and password.
- View their dashboard and student details.
- Browse available classes, register, deregister where permitted, and view registered classes.
- Update permitted personal contact and address details in settings.
- Manage their account profile and password.

### Lecturers

- Sign in with a lecturer account and view assigned classes.
- View students registered for their classes.
- View lecturer details and update permitted personal contact and address information.
- Manage their account profile and password.

### Administrators

- Create, view, edit, and delete departments, courses, and classes.
- Create lecturers with an initial login password and manage lecturer records.
- Assign lecturers to classes and remove assignments.
- View, edit, and delete student records.
- Enable student and lecturer login accounts and reset student login passwords.
- Create additional administrator accounts.
- View recent administrator activity in a shared log.

Student records are created through the application process rather than a separate administrator form for adding students.

## Interface and technology

The interface uses the existing hand-written Java Swing and AWT components, shared styling, reusable layouts, RegiLearn branding, a startup splash screen, page transitions, dashboard components, Lucide icons, and bundled photography.

Backend requests use Java's built-in `HttpClient`. The frontend source targets Java 17 bytecode and has no external application dependencies. A graphical desktop environment is required.

## Run the integrated application

Open the repository root `pom.xml` in IntelliJ IDEA and import the Maven reactor. The integrated launcher module starts Spring Boot with the `desktop` profile, waits for the local API, and then opens this Swing client.

For the packaged Windows application, use the installer linked in the [root README](../README.md). Packaging scripts and detailed developer instructions are also documented there and in [docs/DEVELOPMENT.md](../docs/DEVELOPMENT.md).

## Run the frontend separately for development

Use this only when you intentionally want to test the Swing client without the integrated launcher.

1. Start the backend separately with its development database configuration, following [the backend setup guide](../StudentRegistrationSystem-Backend/SECURITY-SETUP.md) and [database documentation](../docs/DATABASE.md).
2. Confirm the API is available at:

```text
http://localhost:8080/api
```

3. From the repository root, compile the frontend module using the retained Maven Wrapper:

```powershell
.\\StudentRegistrationSystem-Backend\\mvnw.cmd -f .\\StudentRegistrationSystem-Frontend\\pom.xml compile
```

4. Launch the frontend with the compiled classes and resources:

```powershell
java -cp .\\StudentRegistrationSystem-Frontend\\target\\classes za.ac.mycput.studentregistrationsystem.frontend.StudentRegistrationSystemFrontend
```

To use a different backend address, set the `srs.api.url` JVM property. Remote backend addresses must use HTTPS; HTTP is intended for loopback addresses such as `localhost` and `127.0.0.1`.

## Authentication and sessions

`BackendApiClient` manages session cookies, CSRF tokens, and the signed-in user's profile. The frontend opens a student, lecturer, or administrator dashboard based on the role returned by the backend. Permission checks remain the backend's responsibility.

Signing out clears the local session. Changing a password requires signing in again.

## Project structure

```text
src/
  main/
    java/za/ac/mycput/studentregistrationsystem/frontend/
      StudentRegistrationSystemFrontend.java   Application entry point
      service/                                  API calls and session handling
      view/                                     Swing screens and shared components
    resources/
      icons/                                    PNG and SVG icons
      photos/                                   Bundled photography
  test/java/
    BackendApiClientSessionTest.java            Standalone session regression test
pom.xml                                         Maven module configuration
branding/                                       Existing RegiLearn Windows icon assets
LUCIDE-LICENSE.txt                               Icon license
PHOTO-CREDITS.md                                 Photography credits
```

## Session regression test

The standalone JDK-based test starts a local mock HTTP server and checks login, cookies and CSRF token rotation, profile updates, form encoding, permission errors, logout, and incorrect passwords. It does not require the real backend or a database.

Compile the test source and run its `main` method explicitly; it is not a JUnit test automatically executed by Maven:

```powershell
.\\StudentRegistrationSystem-Backend\\mvnw.cmd -f .\\StudentRegistrationSystem-Frontend\\pom.xml test-compile
java -cp ".\\StudentRegistrationSystem-Frontend\\target\\classes;.\\StudentRegistrationSystem-Frontend\\target\\test-classes" BackendApiClientSessionTest
```

## Asset credits

Icon licensing is included in [LUCIDE-LICENSE.txt](LUCIDE-LICENSE.txt). Photography sources and usage details are listed in [PHOTO-CREDITS.md](PHOTO-CREDITS.md).
