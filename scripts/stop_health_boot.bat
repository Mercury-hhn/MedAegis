@echo off
setlocal
powershell -ExecutionPolicy Bypass -File "%~dp0stop_health_boot.ps1"
set ERR=%ERRORLEVEL%
if %ERR%==0 (
  echo.
  echo [health_boot] stop completed.
) else (
  echo.
  echo [health_boot] stop failed with code %ERR%.
)
pause
exit /b %ERR%
