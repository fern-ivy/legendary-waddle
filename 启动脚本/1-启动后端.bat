@echo off
chcp 936 >nul
title petclinic-backend
set "BASE=C:\Users\mmm\Desktop\³èÎï\legendary-waddle"
set "BACKEND=%BASE%\backend"
set "JAVA=java"
if exist "Y:\bin\java.exe" set "JAVA=Y:\bin\java.exe"
echo Starting monolith backend on port 8080 ...
cd /d "%BACKEND%"
%JAVA% -jar "%BACKEND%\monolith\target\petclinic-monolith.jar"
pause
