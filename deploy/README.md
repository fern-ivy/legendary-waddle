# 宠物医疗系统 · 单体版部署手册（腾讯云 Windows Server 2025）

> 目标：一台 `4G 内存 / 可用约 1.2G` 的 Windows Server 上，用**一个后端进程 + 一个 Nginx** 跑起整套系统，
> 所有人可通过 `http://<公网IP>` 访问主人端和医生端。
>
> 架构已从 **Spring Cloud 微服务（6 个进程 + Nacos + RabbitMQ）** 改为 **单体（1 个进程）**，功能完全不变。

---

## 一、架构

```
浏览器
  │  http://<公网IP>:80
  ▼
Nginx（唯一入口）
  ├─ /          → 主人端 dist（owner-h5）
  ├─ /vet/      → 医生端 dist（vet-workbench）
  └─ /api/*     → 反向代理 127.0.0.1:8080
                        │
                        ▼
              petclinic-monolith.jar（单体，8080）
                ├─ 模块：user / pet / vet / appointment / record
                ├─ 鉴权：内置 JwtAuthFilter（原 Gateway 的职责）
                ├─ 定时任务：超时未支付自动取消（原 RabbitMQ 延迟队列的职责）
                └─ 中间件：MySQL(3306) / Redis(6379)
```

**进程数从 7 个降到 2 个**（后端 1 + Nginx 1），Nacos、RabbitMQ、Gateway 全部去掉。

---

## 二、内存预算（4G 机器，系统占 2G+，可用约 1.2G）

| 组件 | 常驻内存 | 说明 |
|------|----------|------|
| 单体后端（`-Xmx512m`） | 约 550–750 MB | 堆 512m + 元空间/线程栈 |
| MySQL 8.0 | 约 300–400 MB | 必须调小 `innodb_buffer_pool_size` |
| Redis（Windows 版） | 约 20 MB | 仅用于号源防超卖 |
| Nginx | 约 10 MB | 静态托管 + 反代 |
| **合计** | **约 0.9–1.2 GB** | 刚好卡线，建议按下文参数压一压 |

### 必须做的两件事

1. **后端固定堆大小**（不要用默认，默认会按物理内存算）
   ```powershell
   java -Xms256m -Xmx512m -jar petclinic-monolith.jar
   ```
2. **MySQL 调小缓冲池** —— `my.ini`：
   ```ini
   [mysqld]
   innodb_buffer_pool_size=128M
   performance_schema=OFF
   max_connections=50
   ```
   改完重启 MySQL 服务。

> 如果还是吃紧：把 Redis 换成 Windows 版 Memurai/Redis 5.x（占用极小），或临时把 `spring.data.redis` 指向本机；
> 实在跑不动就升级到 2G 内存（云服务器可弹性升配），这是最省事的办法。

---

## 三、软件清单

| 软件 | 版本 | 备注 |
|------|------|------|
| JDK | **17**（推荐）或 21 | 不要用 26 等预览版，Spring Boot 3.2 官方支持到 21 |
| MySQL | 8.0 | 装成 Windows 服务，开机自启 |
| Redis | 5.x / Memurai | Windows 版，装成服务 |
| Nginx | 1.24+ | 只用静态托管 + 反代 |

> 不再需要：Nacos、RabbitMQ、Docker。

---

## 四、后端部署

### 1. 上传文件

在服务器上建目录 `D:\petclinic\backend`，放入：

```
petclinic-monolith.jar      # backend/monolith/target/petclinic-monolith.jar
start-all.ps1               # deploy/start-all.ps1
stop-all.ps1                # deploy/stop-all.ps1
```

### 2. 建库

```sql
CREATE DATABASE IF NOT EXISTS petclinic_db
  DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
```

表结构**不用手工建**：应用启动时 Flyway 会自动执行
`classpath:db/migration/V1__init_monolith.sql`（14 张表 + 角色字典数据）。

### 3. 启动

```powershell
cd D:\petclinic\backend
.\start-all.ps1
```

脚本会设置环境变量、后台启动 jar、并轮询 `/actuator/health` 直到返回 200。

**环境变量（start-all.ps1 里改）**

| 变量 | 默认 | 说明 |
|------|------|------|
| `MYSQL_ADDR` | `localhost:3306` | MySQL 地址 |
| `MYSQL_USER` / `MYSQL_PASSWORD` | `root` / `root123` | 数据库账号 |
| `REDIS_ADDR` / `REDIS_PORT` | `localhost` / `6379` | Redis |
| `JWT_SECRET` | 内置占位串 | **上线必须换成随机 32+ 字符**，换完所有人需重新登录 |
| `RECORD_ENC_KEY` | 全 0 的 32 字节 Base64 | 病历加密密钥，更换后旧病历无法解密 |
| `PAY_TIMEOUT_MINUTES` | `15` | 待支付预约多少分钟自动取消 |

验收：

```powershell
curl http://localhost:8080/actuator/health     # {"status":"UP"}
curl http://localhost:8080/swagger-ui.html     # 接口文档
```

### 4. 旧数据迁移（可选，仅当要保留微服务时期的数据）

前提：旧的 5 个库（`petclinic_user_db` / `petclinic_pet_db` / `petclinic_vet_db` /
`petclinic_appointment_db` / `petclinic_record_db`）还在同一个 MySQL 实例里。

```powershell
# 先启动一次应用，让 Flyway 建好表，再执行迁移
mysql -uroot -p petclinic_db < deploy\sql\02_migrate_legacy_data.sql
```

脚本用 `INSERT IGNORE` + 保留主键 ID，可重复执行；末尾会打印各表行数核对。

> 注意：迁移过来的历史「待支付」预约，如果创建时间已超过 `PAY_TIMEOUT_MINUTES`，
> 会被定时任务自动取消并释放号源——这是设计行为（真实系统里也应当如此）。

---

## 五、前端部署

### 1. 构建（在开发机上执行，产物传到服务器）

```powershell
cd apps\owner-h5        ; pnpm build     # → dist/，部署到 /
cd apps\vet-workbench   ; pnpm build     # → dist/，部署到 /vet/
cd apps\admin-dashboard ; pnpm build     # → dist/，部署到 /admin/（默认不对外）
```

医生端与管理端的 `base` 已在 `vite.config.ts` 里按 `build` 自动设为 `/vet/`、`/admin/`，
路由也使用 `import.meta.env.BASE_URL`，所以子路径部署不用再改代码。

### 2. 上传 & Nginx

```
D:\petclinic\web\owner\    ← owner-h5/dist 的内容
D:\petclinic\web\vet\      ← vet-workbench/dist 的内容
D:\petclinic\web\admin\    ← admin-dashboard/dist 的内容（可选）
```

把 `deploy/nginx.conf` 覆盖到 Nginx 的 `conf/nginx.conf`，确认三处 `root/alias` 路径与实际一致，
然后 `nginx -s reload`。对外只开 80 端口。

### 3. 主人端跳转医生端的地址

主人端登录页里「我是医生」用 `VITE_VET_URL` 拼跳转地址，构建前设置：

```powershell
$env:VITE_VET_URL = "/vet"     # 生产：同域子路径（不设置则默认 http://localhost:5174，仅开发可用）
pnpm build
```

---

## 六、端口与安全组

| 端口 | 用途 | 是否对公网开放 |
|------|------|----------------|
| 80 | Nginx（前端 + /api 反代） | ✅ 是 |
| 8080 | 单体后端 | ❌ 否，只给本机 Nginx |
| 3306 / 6379 | MySQL / Redis | ❌ 否 |

腾讯云控制台 → 安全组：只放行 80（以及你远程桌面用的 3389）。

---

## 七、常见问题

**1. 启动一会儿就退出，日志里 `OutOfMemoryError`**
堆太大。确认启动参数有 `-Xmx512m`，并调小 MySQL 的 `innodb_buffer_pool_size`。

**2. `Access is denied` / jar 无法覆盖**
后端还在跑，jar 被占用。先 `.\stop-all.ps1` 再替换 jar。

**3. 所有接口 401**
`Authorization: Bearer <token>` 没带上，或 `JWT_SECRET` 换过导致旧 token 失效——重新登录即可。

**4. 所有接口 403（`租户标识与凭证不一致`）**
请求头 `X-Tenant-ID` 与 token 里的租户不一致。前端本地缓存了旧租户时，清一下 `localStorage`。

**5. 日志里一堆 `预约超时释放`**
首次启动会清理历史待支付预约，属于正常行为，跑完就安静了。

**6. 中文乱码**
MySQL 库/表统一 `utf8mb4`；`启动系统.bat` 已用 GBK + CRLF 保存，不要用 UTF-8 另存。

---

## 八、本地（开发机）怎么跑

```powershell
# 1. 中间件（docker）
docker start petclinic-mysql petclinic-redis

# 2. 后端
cd backend
mvn -pl monolith -am package -DskipTests
java -jar monolith\target\petclinic-monolith.jar      # 8080

# 3. 前端（三个终端）
cd apps\owner-h5        ; pnpm dev    # 5173  →  /api 代理到 8080
cd apps\vet-workbench   ; pnpm dev    # 5174
cd apps\admin-dashboard ; pnpm dev    # 5175
```

或者直接双击项目根目录的 `启动系统.bat`（会依次拉起中间件 → 后端 → 3 个前端）。
