$ErrorActionPreference = 'Stop'
Push-Location $PSScriptRoot
try {
    $sources = @(Get-ChildItem -LiteralPath 'src/main/java' -Recurse -Filter '*.java' | ForEach-Object { '"' + $_.FullName.Replace('\', '/') + '"' })
    New-Item -ItemType Directory -Force -Path 'target/classes' | Out-Null
    [System.IO.File]::WriteAllLines((Join-Path $PSScriptRoot 'target/java-sources.txt'), $sources, (New-Object System.Text.UTF8Encoding($false)))
    & javac --release 17 -encoding UTF-8 -d target/classes '@target/java-sources.txt'
    if ($LASTEXITCODE -ne 0) { throw 'Frontend compilation failed.' }
    Copy-Item -Path 'src/main/resources/*' -Destination 'target/classes' -Recurse -Force
    & java -cp target/classes za.ac.mycput.studentregistrationsystem.frontend.StudentRegistrationSystemFrontend
    if ($LASTEXITCODE -ne 0) { throw 'Frontend exited with an error.' }
} finally {
    Pop-Location
}
