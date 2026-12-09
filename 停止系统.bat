@echo off
chcp 936 >nul
title 宠物医疗系统（单体版）- 停止
echo ============================================
echo   宠物医疗系统（单体版）一键停止
echo ============================================
echo.

echo [1/2] 停止后端（端口 8080）...
for /f "tokens=5" %%p in ('netstat -ano ^| findstr ":8080" ^| findstr "LISTENING"') do (
  echo       结束进程 PID %%p
  taskkill /f /pid %%p >nul 2>nul
)

echo.
echo [2/2] 关闭三个前端窗口...
taskkill /f /fi "WINDOWTITLE eq owner-h5*" >nul 2>nul
taskkill /f /fi "WINDOWTITLE eq vet-workbench*" >nul 2>nul
taskkill /f /fi "WINDOWTITLE eq admin-dashboard*" >nul 2>nul

echo.
echo ============================================
echo   已停止。MySQL / Redis 保持运行，不随系统关闭。
echo ============================================
echo.
pause
