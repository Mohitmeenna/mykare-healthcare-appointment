# API smoke test (run after docker compose up)
# Usage: .\scripts\test-api.ps1

$base = "http://localhost:8080/api"
$email = "demo$([DateTimeOffset]::UtcNow.ToUnixTimeSeconds())@example.com"

Write-Host "Registering $email"
$register = Invoke-RestMethod -Method Post -Uri "$base/auth/register" -ContentType "application/json" -Body (@{
  email = $email
  password = "password123"
  fullName = "Demo Patient"
} | ConvertTo-Json)
$token = $register.token
Write-Host "Token received"

$headers = @{ Authorization = "Bearer $token" }

Write-Host "Fetching slots"
$slots = Invoke-RestMethod -Method Get -Uri "$base/appointments/slots?doctorId=doc-1" -Headers $headers
if ($slots.Count -eq 0) { throw "No slots available" }
$slot = $slots[0].slotStart
Write-Host "Booking slot $slot"

$appointment = Invoke-RestMethod -Method Post -Uri "$base/appointments" -Headers $headers -ContentType "application/json" -Body (@{
  doctorId = "doc-1"
  slotStart = $slot
} | ConvertTo-Json)

Write-Host "Booked appointment $($appointment.id) with notification status $($appointment.notificationStatus)"

for ($i = 0; $i -lt 10; $i++) {
  Start-Sleep -Seconds 2
  $current = Invoke-RestMethod -Method Get -Uri "$base/appointments/$($appointment.id)" -Headers $headers
  Write-Host "Poll $($i+1): notification=$($current.notificationStatus)"
  if ($current.notificationStatus -eq "SENT") { break }
}

Write-Host "Done"
