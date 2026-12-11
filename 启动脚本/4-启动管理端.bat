@echo off
chcp 936 >nul
title admin-dashboard
set "BASE=C:\Users\mmm\Desktop\³èÎï\legendary-waddle"
cd /d "%BASE%\apps\admin-dashboard"
node "%BASE%\apps\admin-dashboard\node_modules\vite\bin\vite.js"
pause
