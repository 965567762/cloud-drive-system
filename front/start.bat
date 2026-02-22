@echo off
cd /d "%~dp0"
echo ========================================
echo Cloud Drive Frontend Setup
echo ========================================
echo.

echo Checking Node.js...
node --version >nul 2>&1
if errorlevel 1 (
    echo ERROR: Node.js is not installed
    exit /b 1
)
node --version

echo.
echo Checking npm...
npm --version >nul 2>&1
if errorlevel 1 (
    echo ERROR: npm is not installed
    exit /b 1
)
npm --version

echo.
echo ========================================
echo Installing dependencies...
echo ========================================
call npm install

if errorlevel 1 (
    echo.
    echo ERROR: npm install failed
    exit /b 1
)

echo.
echo ========================================
echo Starting development server...
echo ========================================
echo.
echo Frontend will be available at: http://localhost:5173
echo Press Ctrl+C to stop the server
echo.

call npm run dev
