@echo off
chcp 936 >nul
title petclinic-backend
set "BASE=X:\×ÀÃæ\³èÎï\legendary-waddle"
set "BACKEND=%BASE%\backend"
set "JAVA=java"
set "MYSQL_ADDR=localhost:3306"
set "MYSQL_USER=root"
set "MYSQL_PASSWORD=20060608xly"
if exist "Y:\bin\java.exe" set "JAVA=Y:\bin\java.exe"
echo Starting monolith backend on port 8080 ...
cd /d "%BACKEND%"
%JAVA% -Xms256m -Xmx512m -jar "%BACKEND%\monolith\target\petclinic-monolith.jar"
pause
