# Start Kafka locally on Windows (no Docker)
$ErrorActionPreference = "Stop"
$kafkaDir = "C:\kafka-local"

if (-not (Test-Path $kafkaDir)) {
  Write-Host "Downloading Kafka 3.9.1 to C:\kafka-local (one-time)..."
  $tgz = "$env:TEMP\kafka.tgz"
  Invoke-WebRequest -Uri "https://archive.apache.org/dist/kafka/3.9.1/kafka_2.13-3.9.1.tgz" -OutFile $tgz
  tar -xzf $tgz -C "C:\"
  Rename-Item "C:\kafka_2.13-3.9.1" $kafkaDir -Force
}

$env:JAVA_HOME = if ($env:JAVA_HOME) { $env:JAVA_HOME } else { "C:\Program Files\Microsoft\jdk-17.0.19.10-hotspot" }
$config = "$kafkaDir\config\kraft\server.properties"
$clusterId = "MkU3OEVBNTcwNTJENDM2Qk"

if (-not (Test-Path "$kafkaDir\data\meta.properties")) {
  Write-Host "Formatting Kafka storage..."
  Push-Location $kafkaDir
  cmd /c "bin\windows\kafka-storage.bat format -t $clusterId -c config\kraft\server.properties"
  Pop-Location
}

Write-Host "Starting Kafka on localhost:9092..."
Push-Location $kafkaDir
cmd /c "bin\windows\kafka-server-start.bat config\kraft\server.properties"
