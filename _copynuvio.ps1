Get-Process | Where-Object {$_.ProcessName -eq 'Nuvio'} | Stop-Process -Force -ErrorAction SilentlyContinue
Start-Sleep -Seconds 2
$dest = "C:\Users\amardeep\AppData\Local\NuvioPortable"
if (-not (Test-Path $dest)) { New-Item -ItemType Directory -Path $dest | Out-Null }
Copy-Item -Path "C:\Program Files\Nuvio\*" -Destination $dest -Recurse -Force
Write-Output "copied to $dest"
