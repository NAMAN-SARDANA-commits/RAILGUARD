# PowerShell Runner for RAILGUARD
Write-Host "===================================================" -ForegroundColor Cyan
Write-Host "  RAILGUARD - Railway Reservation & Seat Management" -ForegroundColor Cyan
Write-Host "===================================================" -ForegroundColor Cyan

if (-not (Test-Path bin)) { New-Item -ItemType Directory -Force -Path bin | Out-Null }

Write-Host "Compiling Java source files..." -ForegroundColor Yellow
javac -d bin (Get-ChildItem src\railguard\*.java)

if ($LASTEXITCODE -eq 0) {
    Write-Host "[SUCCESS] Compilation completed!" -ForegroundColor Green
    Write-Host "Starting Web Server & Interactive Console..." -ForegroundColor Green
    Write-Host "Web Dashboard URL: http://localhost:8080" -ForegroundColor Magenta
    java -cp bin railguard.Main
} else {
    Write-Host "[ERROR] Compilation failed. Please ensure JDK is on your PATH." -ForegroundColor Red
}
