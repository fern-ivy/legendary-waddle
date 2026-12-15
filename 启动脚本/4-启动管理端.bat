@echo off
chcp 936 >nul
title admin-dashboard
set "BASE=X:\×ÀÃæ\³èÎï\legendary-waddle"
cd /d "%BASE%\apps\admin-dashboard"
node "%BASE%\apps\admin-dashboard\node_modules\vite\bin\vite.js"
pause
