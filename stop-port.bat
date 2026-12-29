@echo off
setlocal enabledelayedexpansion
for %%P in (8080 5173) do (
  for /f "tokens=5" %%a in ('netstat -ano ^| findstr ":%%P " ^| findstr "LISTENING"') do (
    taskkill /PID %%a /T /F >nul 2>nul
  )
)
endlocal
exit /b 0
