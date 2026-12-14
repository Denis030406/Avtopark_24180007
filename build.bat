@echo off
setlocal
cd /d "%~dp0"
where javac >nul 2>nul
if errorlevel 1 (
    echo JDK 17 or newer is required. Add its bin folder to PATH.
    pause
    exit /b 1
)
if not exist bin mkdir bin
javac --release 17 -encoding UTF-8 -d bin src\FleetApp.java
if errorlevel 1 (
    echo Compilation failed.
    pause
    exit /b 1
)
echo Build successful. Run start.bat.
pause
