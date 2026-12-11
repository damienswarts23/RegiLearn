[CmdletBinding()]
param(
    [ValidateSet('Build','Promote')]
    [string]$Action = 'Build'
)

$ErrorActionPreference = 'Stop'
$Project = $PSScriptRoot
$Image = Join-Path $Project 'dist\windows-integrated\RegiLearn'
$Script = Join-Path $Project 'installer\RegiLearn-Integrated.iss'
$Icon = Join-Path $Project 'branding\RegiLearn.ico'
$OutputDir = Join-Path $Project 'dist\windows-integrated\installer'
$CandidateDir = Join-Path $Project 'dist\windows-integrated-installer-candidate'
$Candidate = Join-Path $CandidateDir 'RegiLearn-Setup.exe'
$Output = Join-Path $OutputDir 'RegiLearn-Setup.exe'

$Required = @(
    (Join-Path $Image 'RegiLearn.exe'),
    (Join-Path $Image 'app\RegiLearn.cfg'),
    (Join-Path $Image 'app\lib\h2-2.4.240.jar'),
    (Join-Path $Image 'runtime\bin\server\jvm.dll'),
    $Icon,
    $Script
)
foreach ($Path in $Required) {
    if (!(Test-Path $Path)) { throw "Required integrated packaging input missing: $Path" }
}

if ($Action -eq 'Build') {
    $Candidates = @(
        (Get-Command ISCC.exe -ErrorAction SilentlyContinue | Select-Object -ExpandProperty Source -ErrorAction SilentlyContinue),
        "$env:LOCALAPPDATA\Programs\Inno Setup 7\ISCC.exe",
        "$env:ProgramFiles\Inno Setup 7\ISCC.exe",
        "${env:ProgramFiles(x86)}\Inno Setup 7\ISCC.exe"
    )
    $ISCC = $Candidates | Where-Object { $_ -and (Test-Path $_) } | Select-Object -First 1
    if (!$ISCC) { throw 'Inno Setup 7 ISCC.exe was not found.' }
    New-Item -ItemType Directory -Path $CandidateDir -Force | Out-Null
    Write-Host "Compiling with $ISCC"
    & $ISCC ("-o" + $CandidateDir) $Script
    if ($LASTEXITCODE -ne 0) { throw "ISCC compilation failed with exit code $LASTEXITCODE." }
    if (!(Test-Path $Candidate)) { throw "Installer candidate was not created: $Candidate" }
    $File = Get-Item -LiteralPath $Candidate
    if ($File.Length -le 0) { throw 'Installer candidate is empty.' }
    Write-Host "Candidate installer: $Candidate"
    Write-Host "Size: $($File.Length) bytes"
    Write-Host "SHA-256: $((Get-FileHash -LiteralPath $Candidate -Algorithm SHA256).Hash)"
    Write-Host 'Install and verify this candidate before running build-installer.ps1 -Action Promote.'
    exit 0
}

if (!(Test-Path $Candidate)) { throw "Verified installer candidate not found: $Candidate" }
$CandidateFile = Get-Item -LiteralPath $Candidate
if ($CandidateFile.Length -le 0) { throw 'Installer candidate is empty.' }
New-Item -ItemType Directory -Path $OutputDir -Force | Out-Null
if (Test-Path $Output) {
    $Backup = Join-Path $OutputDir ('RegiLearn-Setup-before-icon-' + (Get-Date -Format 'yyyyMMdd-HHmmss') + '.exe')
    Copy-Item -LiteralPath $Output -Destination $Backup
    Write-Host "Previous integrated installer backup: $Backup"
}
Move-Item -LiteralPath $Candidate -Destination $Output -Force
$Final = Get-Item -LiteralPath $Output
Write-Host "Integrated installer promoted: $Output"
Write-Host "Size: $($Final.Length) bytes"
Write-Host "SHA-256: $((Get-FileHash -LiteralPath $Output -Algorithm SHA256).Hash)"
