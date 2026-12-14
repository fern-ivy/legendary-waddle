@echo off
chcp 936 >nul
title 宠物医疗系统（单体版）- 启动
echo ============================================
echo   宠物医疗系统（单体版）一键启动
echo ============================================
echo.

set "BASE=X:\桌面\宠物\legendary-waddle"
set "BACKEND=%BASE%\backend"
set "JAR=%BACKEND%\monolith\target\petclinic-monolith.jar"
set "JAVA=java"
set "MYSQL_ADDR=localhost:3306"
set "MYSQL_USER=root"
set "MYSQL_PASSWORD=20060608xly"
if exist "Y:\bin\java.exe" set "JAVA=Y:\bin\java.exe"

if not exist "%JAR%" (
  echo [错误] 没找到后端 jar：%JAR%
  echo        请先打包：cd backend ^&^& mvn -pl monolith -am package -DskipTests
  pause
  exit /b 1
)

echo [1/3] 启动中间件（MySQL / Redis）...
where docker >nul 2>nul
if %errorlevel%==0 (
  docker start petclinic-mysql >nul 2>nul
  docker start petclinic-redis >nul 2>nul
  echo       已尝试启动 Docker 容器（不存在则自动跳过）
) else (
  echo       未检测到 Docker，视为 MySQL/Redis 已作为 Windows 服务常驻
)

echo.
echo [2/3] 启动后端（端口 8080）...
netstat -ano | findstr ":8080" | findstr "LISTENING" >nul 2>nul
if %errorlevel%==0 (
  echo       8080 已被占用，判定后端已在运行，跳过
) else (
  start "petclinic-backend" /d "%BACKEND%" %JAVA% -Xms256m -Xmx512m -jar "%JAR%"
  echo       等待后端就绪（约 30 秒）...
  timeout /t 30 /nobreak >nul
)

echo.
echo [3/3] 启动三个前端...
netstat -ano | findstr ":5173" | findstr "LISTENING" >nul 2>nul
if %errorlevel%==0 (echo       主人端 5173 已在运行，跳过) else (start "owner-h5" /d "%BASE%\apps\owner-h5" node "%BASE%\apps\owner-h5\node_modules\vite\bin\vite.js")
netstat -ano | findstr ":5174" | findstr "LISTENING" >nul 2>nul
if %errorlevel%==0 (echo       医生端 5174 已在运行，跳过) else (start "vet-workbench" /d "%BASE%\apps\vet-workbench" node "%BASE%\apps\vet-workbench\node_modules\vite\bin\vite.js")
netstat -ano | findstr ":5175" | findstr "LISTENING" >nul 2>nul
if %errorlevel%==0 (echo       管理端 5175 已在运行，跳过) else (start "admin-dashboard" /d "%BASE%\apps\admin-dashboard" node "%BASE%\apps\admin-dashboard\node_modules\vite\bin\vite.js")

echo.
echo ============================================
echo   后端接口 : http://localhost:8080
echo   主人端   : http://localhost:5173
echo   医生端   : http://localhost:5174
echo   管理端   : http://localhost:5175
echo   接口文档 : http://localhost:8080/swagger-ui.html
echo ============================================
echo.
echo 请保持弹出的黑色窗口不要关闭；要停止系统请运行「停止系统.bat」。
echo.
pause
