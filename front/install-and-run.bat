@echo off
cd /d "%~dp0"
echo Installing dependencies...
call npm install
if errorlevel 1 (
    echo Install failed. Please check the error message above.
    pause
    exit /b 1
)
echo.
echo Starting development server...
call npm run dev
