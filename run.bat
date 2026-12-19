
@echo off
title Inventory Management System

cd /d "%~dp0"

set "MVN=C:\Program Files\JetBrains\IntelliJ IDEA 2026.2.3\plugins\maven-plugin\lib\maven3\bin\mvn.cmd"

echo =====================================
echo   INVENTORY MANAGEMENT SYSTEM
echo =====================================

echo.
echo Building project...
call "%MVN%" clean install -DskipTests

if errorlevel 1 (
    echo.
    echo BUILD FAILED! Check the Maven errors.
    pause
    exit /b 1
)

echo.
echo Starting Backend...

start "Inventory Backend" /D "%~dp0inventory-backend" cmd /k ""%MVN%" spring-boot:run"

timeout /t 5 /nobreak >nul

echo Starting JavaFX Frontend...

start "Inventory Frontend" /D "%~dp0inventory-client" cmd /k ""%MVN%" javafx:run"

echo.
echo Applications launched.
pause
