# ============================================
# Portable Maven Runner for Spring Boot (Reorganized)
# ============================================

$backendDir = Join-Path $PSScriptRoot "backend"
$url = "https://archive.apache.org/dist/maven/maven-3/3.9.6/binaries/apache-maven-3.9.6-bin.zip"
$zipFile = Join-Path $backendDir "maven.zip"
$extractDir = Join-Path $backendDir "maven"
$mvnPath = Join-Path $extractDir "apache-maven-3.9.6\bin\mvn.cmd"

# Set TLS protocol to avoid secure download errors.
[Net.ServicePointManager]::SecurityProtocol = [Net.SecurityProtocolType]::Tls12

if (-not (Test-Path $mvnPath)) {
    Write-Host "Downloading portable Apache Maven (3.9.6)..." -ForegroundColor Yellow
    New-Item -ItemType Directory -Force -Path $backendDir
    Invoke-WebRequest -Uri $url -OutFile $zipFile
    
    Write-Host "Extracting Maven package..." -ForegroundColor Yellow
    Expand-Archive -Path $zipFile -DestinationPath $extractDir
    
    Write-Host "Cleaning up download archive..." -ForegroundColor Yellow
    Remove-Item $zipFile
}

Write-Host "Launching Food Ordering System from backend directory..." -ForegroundColor Green
Set-Location -Path $backendDir
& $mvnPath spring-boot:run
