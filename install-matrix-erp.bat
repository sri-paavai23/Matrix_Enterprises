@echo off
setlocal enabledelayedexpansion
title MATRIX AI PHARMACY ERP - WINDOWS LOCAL INSTALLER
color 0B

echo ===============================================================================
echo   SHREE VELAMMAL PHARMACY - MATRIX AI ERP WINDOWS INSTALLER
echo   Local Standalone Deployment Setup
echo ===============================================================================
echo.

set "INSTALL_DIR=%~dp0"
cd /d "%INSTALL_DIR%"

echo [1/5] Checking local directory structure...
if not exist "logs" mkdir "logs"
if not exist "backups" mkdir "backups"
echo   [OK] Logs and Backups directories ready.

echo.
echo [2/5] Checking standalone Windows executable bundle...
if exist "dist\MatrixAIPharmacyERP\MatrixAIPharmacyERP.exe" (
    echo   [OK] Found standalone application at: dist\MatrixAIPharmacyERP\MatrixAIPharmacyERP.exe
) else (
    echo   [INFO] Standalone executable not found in dist. Building now with jpackage...
    call package-windows-exe.bat
)

echo.
echo [3/5] Verifying Local MariaDB Service status...
sc query MariaDB >nul 2>&1
if %ERRORLEVEL% EQU 0 (
    echo   [OK] MariaDB Windows Service detected.
    sc query MariaDB | findstr /i "RUNNING" >nul
    if %ERRORLEVEL% EQU 0 (
        echo   [OK] MariaDB service is currently RUNNING.
    ) else (
        echo   [NOTICE] Starting MariaDB service...
        net start MariaDB
    )
) else (
    echo   [WARNING] MariaDB Windows Service was not found by name 'MariaDB'.
    echo   Ensure local MySQL/MariaDB server is running on localhost:3306.
)

echo.
echo [4/5] Creating Windows Desktop and Start Menu Shortcuts...
set "EXE_PATH=%INSTALL_DIR%dist\MatrixAIPharmacyERP\MatrixAIPharmacyERP.exe"
set "ICON_PATH=%INSTALL_DIR%dist\MatrixAIPharmacyERP\MatrixAIPharmacyERP.ico"
set "DESKTOP_PATH=%USERPROFILE%\Desktop"
set "START_MENU_PATH=%APPDATA%\Microsoft\Windows\Start Menu\Programs\Matrix AI"

if not exist "%START_MENU_PATH%" mkdir "%START_MENU_PATH%"

powershell -NoProfile -Command ^
  "$ws = New-Object -ComObject WScript.Shell; " ^
  "$sDesktop = $ws.CreateShortcut('%DESKTOP_PATH%\Matrix AI Pharmacy ERP.lnk'); " ^
  "$sDesktop.TargetPath = '%EXE_PATH%'; " ^
  "$sDesktop.WorkingDirectory = '%INSTALL_DIR%dist\MatrixAIPharmacyERP'; " ^
  "$sDesktop.IconLocation = '%ICON_PATH%,0'; " ^
  "$sDesktop.Description = 'Matrix AI Pharmacy ERP Desktop System'; " ^
  "$sDesktop.Save(); " ^
  "$sMenu = $ws.CreateShortcut('%START_MENU_PATH%\Matrix AI Pharmacy ERP.lnk'); " ^
  "$sMenu.TargetPath = '%EXE_PATH%'; " ^
  "$sMenu.WorkingDirectory = '%INSTALL_DIR%dist\MatrixAIPharmacyERP'; " ^
  "$sMenu.IconLocation = '%ICON_PATH%,0'; " ^
  "$sMenu.Description = 'Matrix AI Pharmacy ERP Desktop System'; " ^
  "$sMenu.Save();"

echo   [OK] Desktop shortcut created: '%DESKTOP_PATH%\Matrix AI Pharmacy ERP.lnk'
echo   [OK] Start menu shortcut created: '%START_MENU_PATH%\Matrix AI Pharmacy ERP.lnk'

echo.
echo [5/5] Installation and setup complete!
echo ===============================================================================
echo   Matrix AI Pharmacy ERP is ready for immediate offline operations!
echo   Double-click the 'Matrix AI Pharmacy ERP' icon on your desktop to launch.
echo ===============================================================================
echo.
pause

