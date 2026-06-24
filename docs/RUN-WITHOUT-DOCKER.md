# Run WITHOUT Docker (when Docker Desktop is stuck)

You need: **Java 17** (already installed), **Python 3**, **Node.js**

## Step 1 – Backend (Terminal 1)

```powershell
$env:JAVA_HOME = "C:\Program Files\Microsoft\jdk-17.0.19.10-hotspot"
$env:Path = "$env:JAVA_HOME\bin;$env:Path"
cd e:\extra\code\backend-assignment\backend
& "e:\extra\code\backend-assignment\.local\apache-maven-3.9.6\bin\mvn.cmd" spring-boot:run
```

Uses in-memory H2 database. Kafka errors in logs are OK until Step 2.

Wait until you see: `Started AppointmentPlatformApplication`

- API: http://localhost:8080
- Swagger: http://localhost:8080/swagger-ui.html

## Step 2 – Kafka (Terminal 2, one-time download ~120MB)

```powershell
cd e:\extra\code\backend-assignment
.\scripts\start-kafka-local.ps1
```

## Step 3 – Python worker (Terminal 3)

```powershell
cd e:\extra\code\backend-assignment\worker
pip install -r requirements.txt
$env:KAFKA_BOOTSTRAP_SERVERS = "localhost:9092"
$env:BACKEND_URL = "http://localhost:8080"
python main.py
```

## Step 4 – Frontend (Terminal 4)

```powershell
cd e:\extra\code\backend-assignment\frontend
npm run dev
```

Open http://localhost:5173

## Fix Docker Desktop stuck on "Starting the Engine"

Your disk has only ~11 GB free — Docker often hangs with less than 15–20 GB.

1. Free **at least 10 more GB** on `C:` (delete large files, empty Recycle Bin, run Disk Cleanup)
2. Quit Docker Desktop fully (Task Manager → end all Docker processes)
3. Admin PowerShell: `wsl --shutdown`
4. Docker Desktop → **Troubleshoot** → **Reset to factory defaults**
5. Restart PC, open Docker Desktop, wait 3–5 minutes

Then: `docker compose up --build`
