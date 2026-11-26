@echo off
setlocal
echo ===============================================================================
echo Packaging Standalone Windows Native Application with jpackage (OpenJDK 17 LTS)
echo ===============================================================================

set "DIR=%~dp0"
cd /d "%DIR%"

if not exist "dist" mkdir dist
if exist "dist\MatrixAIPharmacyERP" rmdir /s /q "dist\MatrixAIPharmacyERP"

jpackage ^
  --type app-image ^
  --name "MatrixAIPharmacyERP" ^
  --input target ^
  --main-jar matrix-pharmacy-erp-1.0.0.jar ^
  --main-class org.springframework.boot.loader.launch.JarLauncher ^
  --dest dist ^
  --vendor "Shree Velammal Pharmacy" ^
  --app-version 1.0.0

if %ERRORLEVEL% EQU 0 (
    echo.
    echo Standalone Windows App packaged successfully at: dist\MatrixAIPharmacyERP\
) else (
    echo Packaging failed with error code %ERRORLEVEL%.
)

