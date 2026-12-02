# 宠物医疗 SaaS 平台 · 后端骨架

> 基于《宠物医疗平台落地方案.md》与《后端开发计划.md》搭建的微服务后端框架。
> 技术基线：Spring Boot 3.2 + Spring Cloud Alibaba 2023.0 + MyBatis-Plus + Redis + RabbitMQ。

## 模块结构

```
petclinic/
├── pom.xml                         # 父 POM：BOM 统一版本（Java 17 编译目标）
├── docker-compose.middleware.yml   # 中间件编排（MySQL/Redis/RabbitMQ/Nacos）
├── docker/
│   ├── mysql/init/                 # 5 库初始化脚本
│   └── rabbitmq/                   # 延迟插件挂载 + 启用配置
├── common/                         # 统一响应 Result、全局异常、租户上下文、MyBatis 插件
├── gateway/                        # 网关（9000）：JWT 验签 + 租户校验 + 路由
├── user-service/                   # 用户服务（9001）：账号 + RBAC
├── pet-service/                    # 宠物服务（9002）：档案/疫苗/时间线
├── vet-service/                    # 兽医服务（9003）：医生/专长/排班号源
├── appointment-service/            # 预约服务（9004）：防超卖核心
└── medical-record-service/         # 病历服务（9005）：AES-256-GCM 加密 + 审计
```

## 快速开始

### 1. 拉起中间件

```bash
# 先下载 RabbitMQ 延迟插件到 docker/rabbitmq/plugins/（见该目录 README）
docker compose -f docker-compose.middleware.yml up -d
```

验证点：
- `SHOW DATABASES;` 能看到 5 个 `petclinic_*_db` 库
- RabbitMQ 管理页 `http://localhost:15672` 能看到 `x-delayed-message` 插件
- Nacos 控制台 `http://localhost:8848`（nacos/nacos）

### 2. 启动服务

```bash
mvn clean install -DskipTests

# 按任意顺序启动各服务（会自动注册到 Nacos，Flyway 自动建表）
mvn -pl gateway spring-boot:run
mvn -pl user-service spring-boot:run
mvn -pl pet-service spring-boot:run
mvn -pl vet-service spring-boot:run
mvn -pl appointment-service spring-boot:run
mvn -pl medical-record-service spring-boot:run
```

Swagger UI：`http://localhost:9001/swagger-ui.html`（各服务同路径）

## 防超卖三层防护（appointment-service）

| 层 | 手段 | 位置 |
| :--- | :--- | :--- |
| 第 1 层 | Redis Lua 原子扣减 | `StockService` + `lua/lock_stock.lua` |
| 第 2 层 | MySQL 乐观锁 CAS | `ScheduleMapper.deductWithOptimisticLock` |
| 第 3 层 | 唯一索引防重 | `uk_pet_schedule` + `chk_remain` CHECK 约束 |

超时未支付释放：RabbitMQ 延迟队列（15 分钟），消费者幂等。

## 配置约定

- 所有密码走环境变量：`MYSQL_PASSWORD`、`REDIS_ADDR`、`JWT_SECRET`、`RECORD_ENC_KEY` 等
- `application.yml` 内无明文密钥，`.gitignore` 已覆盖 `*.local.yml`、`.env`
- 病历敏感字段用 `VARBINARY` 密文落盘（`AesGcmCipher`）

## 环境要求

- JDK 17+（本机用 JDK 26 编译，`release=17` 保证产物为 Java 17 字节码）
- Maven 3.9+、Docker Desktop
