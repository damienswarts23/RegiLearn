[CmdletBinding()]
param(
    [switch]$PromoteVerifiedCandidate
)

$ErrorActionPreference = 'Stop'
$Project = $PSScriptRoot
$Root = Split-Path $Project -Parent
$Dist = Join-Path $Project 'dist'
$CandidateRoot = Join-Path $Dist 'windows-integrated-candidate'
$CandidateImage = Join-Path $CandidateRoot 'output\RegiLearn'
$FinalImage = Join-Path $Dist 'windows-integrated\RegiLearn'
$Icon = Join-Path $Project 'branding\RegiLearn.ico'
$WrapperProperties = Join-Path $Root 'StudentRegistrationSystem-Backend\.mvn\wrapper\maven-wrapper.properties'
$WrapperText = if (Test-Path $WrapperProperties) { Get-Content $WrapperProperties -Raw } else { '' }
$MavenVersion = if ($WrapperText -match 'apache-maven-(\d+\.\d+\.\d+)') { $Matches[1] } else { throw "Cannot determine cached Maven version from $WrapperProperties" }
$JdkCandidates = @()
if ($env:JAVA_HOME) { $JdkCandidates += $env:JAVA_HOME }
if ($env:ProgramFiles) { $JdkCandidates += (Get-ChildItem (Join-Path $env:ProgramFiles 'Java') -Directory -Filter 'jdk-25*' -ErrorAction SilentlyContinue | Sort-Object Name -Descending | Select-Object -ExpandProperty FullName) }
$Jdk = $JdkCandidates | Select-Object -Unique | Where-Object {
    $JpackageExe = Join-Path $_ 'bin\jpackage.exe'
    if (!(Test-Path $JpackageExe)) { return $false }
    $VersionText = (& $JpackageExe --version | Out-String).Trim()
    return $VersionText -match '^25(?:\.|$)'
} | Select-Object -First 1
if (!$Jdk) { throw 'JDK 25 with bin\jpackage.exe was not found. Set JAVA_HOME for this process or install the configured JDK.' }
$MavenRoots = Join-Path $env:USERPROFILE '.m2\wrapper\dists'
$Maven = Get-ChildItem $MavenRoots -Filter mvn.cmd -File -Recurse -ErrorAction SilentlyContinue |
    Where-Object { $_.FullName -match "apache-maven-$([regex]::Escape($MavenVersion))" } |
    Select-Object -First 1 -ExpandProperty FullName
if (!$Maven) { throw "Cached Maven $MavenVersion was not found under $MavenRoots. Run the project wrapper once to populate its cache." }
$Jpackage = Join-Path $Jdk 'bin\jpackage.exe'
$LauncherJar = Join-Path $Root 'RegiLearn-Launcher\target\RegiLearn-Launcher-1.0.0.jar'
$LauncherLib = Join-Path $Root 'RegiLearn-Launcher\target\lib'
$MainClass = 'org.springframework.boot.loader.launch.PropertiesLauncher'

function Assert-ApplicationImage([string]$ImagePath) {
    foreach ($Required in @(
        'RegiLearn.exe', 'app\RegiLearn.cfg', 'app\RegiLearn-Launcher-1.0.0.jar',
        'app\lib\StudentRegistrationSystem-Backend-0.0.1-SNAPSHOT.jar',
        'app\lib\StudentRegistrationSystem-Swing-Preview-1.0-SNAPSHOT.jar',
        'app\lib\h2-2.4.240.jar', 'runtime\bin\server\jvm.dll'
    )) {
        if (!(Test-Path (Join-Path $ImagePath $Required))) { throw "Image is missing $Required" }
    }
    $Config = Get-Content (Join-Path $ImagePath 'app\RegiLearn.cfg') -Raw
    if ($Config -match 'backend-only|win-console') { throw 'Candidate has diagnostic-only launcher configuration.' }
    $Backend = Join-Path $ImagePath 'app\lib\StudentRegistrationSystem-Backend-0.0.1-SNAPSHOT.jar'
    $Frontend = Join-Path $ImagePath 'app\lib\StudentRegistrationSystem-Swing-Preview-1.0-SNAPSHOT.jar'
    $JdkJar = Join-Path $Jdk 'bin\jar.exe'
    if (!((& $JdkJar tf $Backend) -match 'application-desktop.properties')) { throw 'Desktop database profile is missing.' }
    if (!((& $JdkJar tf $Frontend) -match 'StudentRegistrationSystemFrontend.class')) { throw 'Swing main class is missing.' }
}

if ($PromoteVerifiedCandidate) {
    if (!(Test-Path $CandidateImage)) { throw "No candidate image to promote: $CandidateImage. Build it first, test it, then rerun with -PromoteVerifiedCandidate." }
    Assert-ApplicationImage $CandidateImage
    $BackupRoot = Join-Path $Dist ('windows-integrated-before-icon-' + (Get-Date -Format 'yyyyMMdd-HHmmss'))
    New-Item -ItemType Directory -Path (Split-Path $BackupRoot -Parent) -Force | Out-Null
    if (Test-Path $FinalImage) { Move-Item -LiteralPath $FinalImage -Destination $BackupRoot }
    try {
        New-Item -ItemType Directory -Path (Split-Path $FinalImage -Parent) -Force | Out-Null
        Move-Item -LiteralPath $CandidateImage -Destination $FinalImage
    } catch {
        if ((Test-Path $BackupRoot) -and !(Test-Path $FinalImage)) {
            Move-Item -LiteralPath $BackupRoot -Destination $FinalImage
        }
        throw
    }
    Write-Host "Promoted tested image to: $FinalImage"
    if (Test-Path $BackupRoot) { Write-Host "Previous image backup: $BackupRoot" }
    exit 0
}

foreach ($Required in @($Maven, $Jpackage, $Icon)) {
    if (!(Test-Path $Required)) { throw "Required packaging input missing: $Required" }
}

$env:JAVA_HOME = $Jdk
Push-Location $Root
try {
    & $Maven -nsu -f (Join-Path $Root 'pom.xml') -pl RegiLearn-Launcher -am -DskipTests package
} finally {
    Pop-Location
}
if ($LASTEXITCODE -ne 0) { throw "Integrated Maven build failed (exit $LASTEXITCODE)." }
foreach ($Required in @($LauncherJar, $LauncherLib)) {
    if (!(Test-Path $Required)) { throw "Maven build succeeded but required launcher output is missing: $Required" }
}

if (Test-Path $CandidateRoot) {
    $ResolvedCandidate = (Resolve-Path -LiteralPath $CandidateRoot).Path
    if (!$ResolvedCandidate.StartsWith($Dist, [StringComparison]::OrdinalIgnoreCase)) {
        throw "Refusing to clean candidate outside dist: $ResolvedCandidate"
    }
    Remove-Item -LiteralPath $ResolvedCandidate -Recurse -Force
}
$Stage = Join-Path $CandidateRoot 'staging'
$Output = Join-Path $CandidateRoot 'output'
New-Item -ItemType Directory -Path $Stage,$Output -Force | Out-Null
Copy-Item -LiteralPath $LauncherJar -Destination $Stage
Copy-Item -LiteralPath $LauncherLib -Destination (Join-Path $Stage 'lib') -Recurse

& $Jpackage --type app-image --name RegiLearn --app-version 1.0.0 `
    --input $Stage --main-jar (Split-Path $LauncherJar -Leaf) --main-class $MainClass `
    --java-options '-Dloader.main=za.ac.mycput.regilearn.launcher.RegiLearnLauncher' `
    --icon $Icon --dest $Output
if ($LASTEXITCODE -ne 0) { throw "jpackage failed with exit code $LASTEXITCODE." }
Assert-ApplicationImage $CandidateImage
$IconHash = (Get-FileHash -LiteralPath $Icon -Algorithm SHA256).Hash
Set-Content -LiteralPath (Join-Path $CandidateRoot 'icon.sha256') -Value $IconHash
Write-Host "Candidate integrated image: $CandidateImage"
Write-Host "Icon SHA-256: $IconHash"
Write-Host 'Launch and verify this candidate before promotion. Then run package-windows.ps1 -PromoteVerifiedCandidate.'
