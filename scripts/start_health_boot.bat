@echo off
setlocal
powershell -ExecutionPolicy Bypass -File "%~dp0start_health_boot.ps1" -WatchVerifyCode %*
set ERR=%ERRORLEVEL%
if %ERR%==0 (
  echo.
  echo [health_boot] start completed.
) else (
  echo.
  echo [health_boot] start failed with code %ERR%.
)
pause
exit /b %ERR%
