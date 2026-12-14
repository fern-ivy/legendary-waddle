@echo off
chcp 936 >nul
title owner-h5
set "BASE=X:\×ÀÃæ\³èÎï\legendary-waddle"
cd /d "%BASE%\apps\owner-h5"
node "%BASE%\apps\owner-h5\node_modules\vite\bin\vite.js"
pause
