#define MyAppName "RegiLearn"
#define MyAppVersion "1.0.0"
#define MyAppPublisher "RegiLearn"
#define MyAppExeName "RegiLearn.exe"

[Setup]
AppId={{E7D1345E-402B-4A6F-9D64-B835458E41A2}
AppName={#MyAppName}
AppVersion={#MyAppVersion}
AppPublisher={#MyAppPublisher}
DefaultDirName={localappdata}\Programs\RegiLearn
DefaultGroupName={#MyAppName}
DisableProgramGroupPage=yes
PrivilegesRequired=lowest
OutputDir=..\dist\windows-integrated\installer
OutputBaseFilename=RegiLearn-Setup
UninstallDisplayName={#MyAppName}
WizardStyle=modern
ArchitecturesInstallIn64BitMode=x64
Compression=lzma2
SolidCompression=yes
SetupLogging=yes
Uninstallable=yes

[Tasks]
Name: "desktopicon"; Description: "Create a desktop shortcut"; GroupDescription: "Additional shortcuts:"; Flags: unchecked

[Files]
Source: "..\dist\windows-integrated\RegiLearn\*"; DestDir: "{app}"; Flags: ignoreversion recursesubdirs createallsubdirs

[Icons]
Name: "{autoprograms}\RegiLearn"; Filename: "{app}\{#MyAppExeName}"
Name: "{autodesktop}\RegiLearn"; Filename: "{app}\{#MyAppExeName}"; Tasks: desktopicon

[Run]
Filename: "{app}\{#MyAppExeName}"; Description: "Launch RegiLearn"; Flags: postinstall nowait skipifsilent
