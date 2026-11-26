# SHREE VELAMMAL PHARMACY - MATRIX AI Enterprise Java Desktop Launcher
$appDir = Split-Path -Parent $MyInvocation.MyCommand.Path
Set-Location $appDir

Write-Host "===============================================================================" -ForegroundColor Cyan
Write-Host "  SHREE VELAMMAL PHARMACY – MATRIX AI Desktop ERP (Java 17 LTS / JavaFX 21)" -ForegroundColor Green
Write-Host "===============================================================================" -ForegroundColor Cyan

java -jar target\matrix-pharmacy-erp-1.0.0.jar

