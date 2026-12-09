# ============================================================
# 宠物医疗系统 · 单体版后端一键停止 (Windows Server)
# 用法：在 PowerShell 里执行 .\stop-all.ps1
# 作用：杀掉占用 8080 端口的单体后端进程（前端由 Nginx 托管无需关）
# ============================================================

$ErrorActionPreference = "SilentlyContinue"

$PORT = 8080

Write-Host "==== 停止单体后端（端口 $PORT）====" -ForegroundColor Cyan

$conns = Get-NetTCPConnection -LocalPort $PORT -State Listen -ErrorAction SilentlyContinue
if ($conns) {
    $pids = $conns | Select-Object -ExpandProperty OwningProcess -Unique
    foreach ($pid in $pids) {
        Write-Host "[停止] 端口 $PORT -> 进程 $pid" -ForegroundColor Yellow
        Stop-Process -Id $pid -Force -ErrorAction SilentlyContinue
    }
} else {
    Write-Host "[无进程] 端口 $PORT 无监听" -ForegroundColor DarkGray
}

Write-Host "==== 停止完成 ====" -ForegroundColor Cyan
