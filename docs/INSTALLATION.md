# Installation

## Windows desktop package

Run `RegiLearn-Setup.exe` and choose the installation directory. The installer is configured for a per-user installation, offers an optional Desktop shortcut, creates a Start Menu shortcut, and registers a normal Windows uninstaller. The installed `RegiLearn.exe` launches the integrated backend and Swing client, with the Java runtime bundled in the application image.

On the first launch against a new H2 database, RegiLearn creates an administrator with a cryptographically random password and displays it once in a branded setup dialog. Save it before continuing. Existing administrator accounts are not recreated or reset on application restart. The H2 database is persistent, so later launches use the existing account.

Application data is kept outside the install directory at:

```text
%LOCALAPPDATA%\RegiLearn\data
```

Ordinary uninstall does not remove this data directory. Back up the database files before manually removing the application data.

## Runtime requirements and limitations

The packaged desktop profile uses its local H2 database, so MySQL is not needed for this mode. The existing MySQL configuration remains intended for development. H2 compatibility mode is not identical to MySQL, and the package does not import MySQL records. The local API uses port 8080; if another process occupies it, close that program and try again.

## Build an application image or installer

With JDK 25 and the project Maven cache available, run from PowerShell:

```powershell
powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\StudentRegistrationSystem-Frontend\package-windows.ps1
```

Test the candidate image before promotion. With Inno Setup 7 installed, compile an installer candidate:

```powershell
powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\StudentRegistrationSystem-Frontend\build-installer.ps1 -Action Build
```

The scripts keep candidate outputs separate from the current release until explicitly promoted. Detailed steps are in [Development](DEVELOPMENT.md).
