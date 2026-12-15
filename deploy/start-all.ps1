# ============================================================
# 宠物医疗系统 · 单体版后端一键启动 (Windows Server)
# 用法：在 PowerShell 里执行 .\start-all.ps1
# 前提：已装 JDK17+；MySQL / Redis 已启动（单体版不再需要 Nacos / RabbitMQ）
# 后端只有 1 个进程：petclinic-monolith.jar（端口 8080）
# ============================================================

$ErrorActionPreference = "Stop"

# ---------- 1. 路径配置（按服务器实际路径修改） ----------
$JAVA        = "java"                             # 不在 PATH 时改成完整路径
$BACKEND_DIR = "D:\petclinic\backend"             # jar 所在目录
$JAR         = Join-Path $BACKEND_DIR "petclinic-monolith.jar"
$LOG_DIR     = Join-Path $BACKEND_DIR "logs"
$PORT        = 8080

# ---------- 2. 中间件连接（按服务器实际地址修改） ----------
$env:MYSQL_ADDR     = "localhost:3306"            # 本机裸装 MySQL 默认 3306
$env:MYSQL_USER     = "root"
$env:MYSQL_PASSWORD = "20060608xly"
$env:REDIS_ADDR     = "localhost"
$env:REDIS_PORT     = "6379"
$env:REDIS_PASSWORD = ""
# 生产环境务必换成随机长密钥（≥32 字符）
$env:JWT_SECRET     = "change-me-in-production-please-use-env-var-0123456789abcdef"

# ---------- 3. 前置检查 ----------
if (-not (Test-Path $JAR)) {
    Write-Host "[错误] 找不到 jar：$JAR" -ForegroundColor Red
    Write-Host "       先把 backend/monolith/target/petclinic-monolith.jar 复制到该目录" -ForegroundColor Yellow
    exit 1
}
if (-not (Test-Path $LOG_DIR)) { New-Item -ItemType Directory -Path $LOG_DIR | Out-Null }

$busy = Get-NetTCPConnection -LocalPort $PORT -State Listen -ErrorAction SilentlyContinue
if ($busy) {
    Write-Host "[提示] 端口 $PORT 已被占用，后端可能已在运行" -ForegroundColor Yellow
    exit 0
}

# ---------- 4. 启动 ----------
Write-Host "==== 启动单体后端（端口 $PORT）====" -ForegroundColor Cyan
$logFile = Join-Path $LOG_DIR "monolith.log"
$proc = Start-Process -FilePath $JAVA -ArgumentList "-jar", $JAR, "-Xms256m", "-Xmx512m" `
    -WorkingDirectory $BACKEND_DIR `
    -RedirectStandardOutput $logFile -RedirectStandardError "$logFile.err" `
    -WindowStyle Hidden -PassThru
Write-Host "  -> PID $($proc.Id)，日志：$logFile"

# ---------- 5. 等待健康检查通过 ----------
Write-Host "等待服务就绪（最多 120 秒）..." -ForegroundColor Cyan
$ok = $false
for ($i = 1; $i -le 40; $i++) {
    Start-Sleep -Seconds 3
    try {
        $r = Invoke-WebRequest -Uri "http://localhost:$PORT/actuator/health" -UseBasicParsing -TimeoutSec 3
        if ($r.StatusCode -eq 200) { $ok = $true; break }
    } catch { }
}

if ($ok) {
    Write-Host "==== 后端已就绪 ====" -ForegroundColor Green
    Write-Host "  健康检查：http://localhost:$PORT/actuator/health"
    Write-Host "  接口文档：http://localhost:$PORT/swagger-ui.html"
    Write-Host "  前端代理：把 3 个前端的 /api 指向 http://localhost:$PORT"
} else {
    Write-Host "==== 启动超时，请查看日志 ====" -ForegroundColor Red
    Write-Host "  $logFile"
}
