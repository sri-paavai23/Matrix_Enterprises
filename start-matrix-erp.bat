@echo off
title SHREE VELAMMAL PHARMACY - MATRIX AI ERP
echo ===============================================================================
echo Starting SHREE VELAMMAL PHARMACY Desktop ERP (Java 17 LTS + JavaFX 21 + Spring Boot 3)
echo ===============================================================================

set "DIR=%~dp0"
cd /d "%DIR%"

java -jar target\matrix-pharmacy-erp-1.0.0.jar
if %ERRORLEVEL% NEQ 0 (
    echo.
    echo Application exited with error code %ERRORLEVEL%.
    pause
)

