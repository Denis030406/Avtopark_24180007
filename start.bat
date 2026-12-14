@echo off
setlocal
cd /d "%~dp0"
where java >nul 2>nul
if errorlevel 1 (
    echo Java 17 or newer is required. Add its bin folder to PATH.
    pause
    exit /b 1
)
java -Dfile.encoding=UTF-8 -cp "bin;lib\*" FleetApp
if errorlevel 1 pause
