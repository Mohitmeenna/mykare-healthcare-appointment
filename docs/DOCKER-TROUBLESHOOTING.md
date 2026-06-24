# Docker Troubleshooting (Windows)

## Your error

```
unable to get image 'apache/kafka:3.9.1': request returned 500 Internal Server Error
```

This is **not** a bad image or a bug in `docker-compose.yml`. Docker Desktop's Linux engine is failing internally — any pull/start command can return 500.

## Fix (try in order)

### 1. Full restart (fixes most cases)

**Important:** `wsl --shutdown` only stops WSL — it does **not** start Docker again. You must open Docker Desktop manually after.

1. Right-click Docker whale icon → **Quit Docker Desktop**
2. Open **PowerShell as Administrator**:
   ```powershell
   wsl --shutdown
   ```
3. **Launch Docker Desktop** from the Start menu (not just the CLI)
4. Wait until the UI shows **Engine running** (1–3 minutes)
5. Verify:
   ```powershell
   docker info
   docker pull hello-world
   ```
6. Then:
   ```powershell
   cd e:\extra\code\backend-assignment
   docker compose up --build
   ```

### 2. Restart from Docker UI

Docker Desktop → **Troubleshoot** (bug icon) → **Restart Docker Desktop**

### 3. Check disk space

Docker needs free space on `C:` for images and WSL. Free at least **10 GB**.

### 4. Reset Docker (last resort — removes all images/containers)

Docker Desktop → **Troubleshoot** → **Reset to factory defaults**

Then rerun `docker compose up --build` (first run will re-download images).

### 5. Reboot Windows

If WSL/Docker is stuck after `wsl --shutdown`, reboot the PC and start Docker Desktop again.

## Still stuck?

Paste output of:

```powershell
docker version
wsl --status
wsl -l -v
```
