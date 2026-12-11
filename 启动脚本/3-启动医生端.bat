@echo off
chcp 936 >nul
title vet-workbench
set "BASE=C:\Users\mmm\Desktop\³èÎï\legendary-waddle"
cd /d "%BASE%\apps\vet-workbench"
node "%BASE%\apps\vet-workbench\node_modules\vite\bin\vite.js"
pause
