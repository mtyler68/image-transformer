# Build the Windows app-image (.exe) plus MSI and EXE installers for the current machine.
# Requires: JDK 21+ with jpackage, and WiX Toolset for MSI/EXE installers.
#   winget install --id WiXToolset.WiXToolset
#   or: choco install wixtoolset
[CmdletBinding()]
param(
    [switch]$SkipInstallers
)

$ErrorActionPreference = "Stop"

$Root = Resolve-Path (Join-Path $PSScriptRoot "..")
Set-Location $Root

$AppName = "image-transformer"
$DistDir = Join-Path $Root "target\dist"
$OutDir = Join-Path $Root "dist\windows"
$Mvn = Join-Path $Root "mvnw.cmd"

if ($env:OS -notlike "*Windows*") {
    Write-Error "build-windows.ps1 must be run on Windows"
}

if (-not (Get-Command jpackage -ErrorAction SilentlyContinue)) {
    Write-Error "jpackage not found on PATH (install a full JDK 21+)"
}

function Invoke-Mvn([string[]]$MavenArgs) {
    & $Mvn @MavenArgs
    if ($LASTEXITCODE -ne 0) {
        throw "Maven failed with exit code $LASTEXITCODE"
    }
}

Write-Host "==> Packaging application JARs and building Windows app image (.exe)"
Invoke-Mvn @("-B", "-Pdist", "package", "-Djpackage.type=APP_IMAGE")

$AppImage = Join-Path $DistDir $AppName
$Exe = Join-Path $AppImage "$AppName.exe"
if (-not (Test-Path $Exe)) {
    Write-Error "Expected launcher at $Exe"
}

New-Item -ItemType Directory -Force -Path $OutDir | Out-Null
if (Test-Path (Join-Path $OutDir $AppName)) {
    Remove-Item -Recurse -Force (Join-Path $OutDir $AppName)
}
Copy-Item -Recurse $AppImage (Join-Path $OutDir $AppName)

if ($SkipInstallers) {
    Write-Host ""
    Write-Host "Windows artifacts (app image only):"
    Write-Host "  $(Join-Path $OutDir $AppName)\$AppName.exe"
    exit 0
}

$wix = Get-Command candle -ErrorAction SilentlyContinue
if (-not $wix) {
    Write-Host ""
    Write-Host "WiX Toolset not found (candle.exe). Installers require WiX." -ForegroundColor Yellow
    Write-Host "  winget install --id WiXToolset.WiXToolset"
    Write-Host "  choco install wixtoolset"
    Write-Host ""
    Write-Host "App image was still created:"
    Write-Host "  $(Join-Path $OutDir $AppName)\$AppName.exe"
    exit 2
}

Write-Host "==> Building Windows MSI installer"
Invoke-Mvn @("-B", "-Pdist", "jpackage:jpackage", "-Djpackage.skip=false", "-Djpackage.type=MSI")
Get-ChildItem $DistDir -File -Filter "*.msi" | ForEach-Object {
    Copy-Item $_.FullName $OutDir -Force
}

Write-Host "==> Building Windows EXE installer"
Invoke-Mvn @("-B", "-Pdist", "jpackage:jpackage", "-Djpackage.skip=false", "-Djpackage.type=EXE")
Get-ChildItem $DistDir -File -Filter "*.exe" | ForEach-Object {
    Copy-Item $_.FullName $OutDir -Force
}

Write-Host ""
Write-Host "Windows artifacts:"
Write-Host "  $(Join-Path $OutDir $AppName)\$AppName.exe"
Get-ChildItem $OutDir -File | ForEach-Object { Write-Host "  $($_.FullName)" }
Write-Host ""
Write-Host "Run the CLI with:"
Write-Host "  $(Join-Path $OutDir $AppName)\$AppName.exe --help"
