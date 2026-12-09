@echo off
chcp 936 >nul
title PetClinic Monolith - Stop
echo ============================================
echo   PetClinic System (Monolith) - Stop All
echo ============================================
echo.

echo [1/2] Stopping backend (port 8080) ...
for /f "tokens=5" %%p in ('netstat -ano ^| findstr ":8080" ^| findstr "LISTENING"') do (
  echo       kill PID %%p
  taskkill /f /pid %%p >nul 2>nul
)

echo.
echo [2/2] Closing frontend windows ...
taskkill /f /fi "WINDOWTITLE eq owner-h5*" >nul 2>nul
taskkill /f /fi "WINDOWTITLE eq vet-workbench*" >nul 2>nul
taskkill /f /fi "WINDOWTITLE eq admin-dashboard*" >nul 2>nul

echo.
echo ============================================
echo   Stopped. Middleware (MySQL/Redis) kept alive.
echo ============================================
echo.
pause
