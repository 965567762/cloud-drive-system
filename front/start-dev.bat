@echo off
cd /d c:\hlt\java_project\codebuddy-test\front
echo Installing dependencies...
call npm install
echo.
echo Installation complete!
echo.
echo Running dev server...
call npm run dev
pause
