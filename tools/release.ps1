# Build APK rilis Panon dan siapkan file untuk GitHub Release.
# Pakai: powershell -File tools\release.ps1
$ErrorActionPreference = "Stop"
$root = Split-Path $PSScriptRoot -Parent
Set-Location $root

if (-not (Test-Path "keystore.properties")) {
    Write-Error "keystore.properties belum ada. Buat kunci rilis dulu (README, bagian Rilis)."
}

$version = (Select-String -Path "app\build.gradle.kts" -Pattern 'versionName = "([^"]+)"').Matches[0].Groups[1].Value
if (-not $env:JAVA_HOME) {
    $env:JAVA_HOME = (Get-ChildItem "C:\Program Files\Microsoft" -Directory -Filter "jdk-17*" | Select-Object -First 1).FullName
}

& .\gradlew.bat clean assembleRelease --console=plain
if ($LASTEXITCODE -ne 0) { Write-Error "Build gagal." }

New-Item -ItemType Directory -Force dist | Out-Null
$apk = "dist\Panon-$version.apk"
Copy-Item "app\build\outputs\apk\release\app-release.apk" $apk -Force
$hash = (Get-FileHash $apk -Algorithm SHA256).Hash.ToLower()
"$hash  Panon-$version.apk" | Set-Content "dist\Panon-$version.apk.sha256" -Encoding ascii

Write-Host ""
Write-Host "Siap dirilis:"
Write-Host "  $apk"
Write-Host "  sha256: $hash"
