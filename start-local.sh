#!/bin/bash
# 宠物医疗系统 - 全栈启动脚本（本地开发环境）
# 用途：一次性启动 6 个后端 + 3 个前端，进程尽量持久化
# 说明：用 setsid 让每个服务脱离当前 shell，避免被回收

BASE="/c/Users/mmm/Desktop/宠物/legendary-waddle"
JAVA="Y:/bin/java.exe"
BACKEND="$BASE/backend"

echo "[启动] 后端服务..."
# 后端 5 个业务服务 + gateway
for svc in user-service pet-service vet-service appointment-service medical-record-service; do
  jar=$(ls "$BACKEND/$svc/target/"*.jar 2>/dev/null | grep -v original | head -1)
  if [ -n "$jar" ]; then
    setsid "$JAVA" -jar "$jar" > "$BACKEND/$svc/$svc.log" 2>&1 < /dev/null &
    echo "  -> $svc 已启动 (pid $!)"
  fi
done

# gateway 最后启动
gwjar="$BACKEND/gateway/target/gateway-1.0.0-SNAPSHOT.jar"
if [ -f "$gwjar" ]; then
  setsid "$JAVA" -jar "$gwjar" > "$BACKEND/gateway/gateway.log" 2>&1 < /dev/null &
  echo "  -> gateway 已启动 (pid $!)"
fi

echo "[启动] 前端服务..."
for app in owner-h5 vet-workbench admin-dashboard; do
  dir="$BASE/apps/$app"
  if [ -f "$dir/node_modules/vite/bin/vite.js" ]; then
    setsid node "$dir/node_modules/vite/bin/vite.js" > "/tmp/$app.log" 2>&1 < /dev/null &
    echo "  -> $app 已启动 (pid $!)"
  fi
done

echo "[完成] 所有服务已启动，等待初始化..."
