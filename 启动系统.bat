@echo off
chcp 936 >nul
title PetClinic Monolith - Start
echo ============================================
echo   PetClinic System (Monolith) - Start All
echo ============================================
echo.

set "BASE=C:\Users\mmm\Desktop\³èÎï\legendary-waddle"
set "BACKEND=%BASE%\backend"
set "JAR=%BACKEND%\monolith\target\petclinic-monolith.jar"
set "JAVA=java"
if exist "Y:\bin\java.exe" set "JAVA=Y:\bin\java.exe"

if not exist "%JAR%" (
  echo [ERROR] jar not found: %JAR%
  echo         build first: cd backend ^&^& mvn -pl monolith package -DskipTests
  pause
  exit /b 1
)

echo [1/3] Starting middleware (MySQL / Redis) ...
where docker >nul 2>nul
if %errorlevel%==0 (
  docker start petclinic-mysql >nul 2>nul
  docker start petclinic-redis >nul 2>nul
  echo       docker containers started ^(if they exist^)
) else (
  echo       docker not found, assume MySQL/Redis run as Windows services
)

echo.
echo [2/3] Starting backend (port 8080) ...
start "petclinic-backend" /d "%BACKEND%" %JAVA% -jar "%JAR%"

echo       waiting for backend to be ready ^(about 30s^) ...
timeout /t 30 /nobreak >nul

echo.
echo [3/3] Starting frontend apps ...
start "owner-h5" /d "%BASE%\apps\owner-h5" node "%BASE%\apps\owner-h5\node_modules\vite\bin\vite.js"
start "vet-workbench" /d "%BASE%\apps\vet-workbench" node "%BASE%\apps\vet-workbench\node_modules\vite\bin\vite.js"
start "admin-dashboard" /d "%BASE%\apps\admin-dashboard" node "%BASE%\apps\admin-dashboard\node_modules\vite\bin\vite.js"

echo.
echo ============================================
echo   Backend : http://localhost:8080
echo   Owner   : http://localhost:5173
echo   Vet     : http://localhost:5174
echo   Admin   : http://localhost:5175
echo   Swagger : http://localhost:8080/swagger-ui.html
echo ============================================
echo.
echo Keep the black windows open. Use the stop script to shut down.
echo.
pause
