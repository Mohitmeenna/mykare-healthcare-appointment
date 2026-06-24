# Run the healthcare appointment platform WITHOUT Docker
# Requires: Java 17+, Python 3, Node.js

$ErrorActionPreference = "Stop"
$Root = Split-Path -Parent $PSScriptRoot

function Find-Java {
  $java = Get-Command java -ErrorAction SilentlyContinue
  if ($java) { return $java.Source }
  $candidates = @(
    "$env:ProgramFiles\Microsoft\jdk-17*\bin\java.exe",
    "$env:ProgramFiles\Eclipse Adoptium\jdk-17*\bin\java.exe",
    "$env:LocalAppData\Programs\Eclipse Adoptium\jdk-17*\bin\java.exe"
  )
  foreach ($pattern in $candidates) {
    $found = Get-ChildItem $pattern -ErrorAction SilentlyContinue | Select-Object -First 1
    if ($found) { return $found.FullName }
  }
  throw "Java 17 not found. Install with: winget install Microsoft.OpenJDK.17"
}

function Start-Kafka {
  $kafkaDir = Join-Path $Root ".local\kafka"
  if (-not (Test-Path $kafkaDir)) {
    Write-Host "Downloading Apache Kafka (one-time, ~120MB)..."
    New-Item -ItemType Directory -Force -Path (Join-Path $Root ".local") | Out-Null
    $zip = Join-Path $env:TEMP "kafka_2.13-3.9.1.tgz"
    Invoke-WebRequest -Uri "https://downloads.apache.org/kafka/3.9.1/kafka_2.13-3.9.1.tgz" -OutFile $zip
    tar -xzf $zip -C (Join-Path $Root ".local")
    Rename-Item (Join-Path $Root ".local\kafka_2.13-3.9.1") $kafkaDir -ErrorAction SilentlyContinue
  }

  $kraftConfig = Join-Path $kafkaDir "config\kraft\server.properties"
  $logsDir = Join-Path $kafkaDir "data"
  New-Item -ItemType Directory -Force -Path $logsDir | Out-Null

  $env:KAFKA_CLUSTER_ID = "MkU3OEVBNTcwNTJENDM2Qk"
  $storageConfig = Join-Path $kafkaDir "config\kraft\server.properties"

  if (-not (Test-Path (Join-Path $logsDir "meta.properties"))) {
    Write-Host "Formatting Kafka storage..."
    & (Join-Path $kafkaDir "bin\windows\kafka-storage.bat") format -t $env:KAFKA_CLUSTER_ID -c $storageConfig
  }

  Write-Host "Starting Kafka on localhost:9092..."
  Start-Process -FilePath (Join-Path $kafkaDir "bin\windows\kafka-server-start.bat") `
    -ArgumentList $storageConfig -WorkingDirectory $kafkaDir -WindowStyle Minimized
  Start-Sleep -Seconds 8
}

Write-Host "=== Healthcare Appointment Platform (Local Mode) ===" -ForegroundColor Cyan
Write-Host ""

$javaPath = Find-Java
Write-Host "Java: $javaPath"

# 1. Kafka
Start-Kafka

# 2. Backend (H2 in-memory, Kafka on localhost)
Write-Host "Starting Spring Boot backend on http://localhost:8080 ..."
$backendDir = Join-Path $Root "backend"
if (-not (Test-Path (Join-Path $backendDir "mvnw.cmd"))) {
  Write-Host "Maven wrapper not found. Install Maven or use Docker."
  Write-Host "  winget install Apache.Maven"
  exit 1
}

Start-Process powershell -ArgumentList "-NoExit", "-Command", @"
  cd '$backendDir'
  `$env:KAFKA_BOOTSTRAP_SERVERS='localhost:9092'
  .\mvnw.cmd spring-boot:run
"@

Start-Sleep -Seconds 25

# 3. Python worker
Write-Host "Starting Python notification worker..."
Start-Process powershell -ArgumentList "-NoExit", "-Command", @"
  cd '$(Join-Path $Root 'worker')'
  pip install -r requirements.txt -q
  `$env:KAFKA_BOOTSTRAP_SERVERS='localhost:9092'
  `$env:BACKEND_URL='http://localhost:8080'
  python main.py
"@

# 4. Frontend
Write-Host "Starting frontend on http://localhost:5173 ..."
Start-Process powershell -ArgumentList "-NoExit", "-Command", @"
  cd '$(Join-Path $Root 'frontend')'
  npm run dev
"@

Write-Host ""
Write-Host "Services starting in separate windows." -ForegroundColor Green
Write-Host "  UI:      http://localhost:5173"
Write-Host "  API:     http://localhost:8080"
Write-Host "  Swagger: http://localhost:8080/swagger-ui.html"
Write-Host ""
Write-Host "Wait ~30s for backend to finish starting, then open the UI."
