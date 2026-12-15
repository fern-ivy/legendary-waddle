# ai-service · AI 问诊服务（RAG + DeepSeek）

> 依据《AI-RAG-计划书》实现，全部 Java（Spring Boot 3.2 / JDK 17）。

## 定位

给宠物医疗系统接入**基于知识库回答的真实 AI 助手**，用 RAG（检索增强生成）实现，大模型用 DeepSeek。作为独立微服务（端口 9006），与 user/pet/vet/appointment/record 平级。

**关键认知**：不是"训练模型"，而是 RAG——
- 把知识文档切片、向量化、存进向量库（PgVector）；
- 提问时从向量库检索最相关片段；
- 拼进提示词，让 DeepSeek"照着回答"；
- 模型本身一个字不改。

## 三大能力

| 能力 | 接口 | 说明 |
|------|------|------|
| 医疗知识问答 | `POST /api/ai/chat`（SSE 流式） | 基于知识库回答 + 引用来源 |
| 智能分诊 | `POST /api/ai/triage` | 症状 → 科室 → 映射真实医生 |
| 病历辅助 | `POST /api/ai/record/summary` | 病历总结 / 随访建议 / 诊断提示 |
| 知识重导入 | `POST /api/ai/knowledge/import` | 管理用，重新切片入库 |

## 目录结构

```
ai-service/
├── pom.xml
├── knowledge/            # 知识文档库（Markdown，30+ 篇）
└── src/main/
    ├── java/com/petclinic/ai/
    │   ├── AiServiceApplication.java
    │   ├── config/       # AiProperties、AiStartupLoader
    │   ├── controller/   # AiController（SSE + JSON）
    │   ├── dto/          # 请求/响应 DTO
    │   ├── llm/          # DeepSeekClient（OpenAI 协议）
    │   ├── rag/          # DocumentChunker、KnowledgeBase、VectorStore
    │   └── service/      # AiService、RuleTriageEngine、KnowledgeImportService
    └── resources/application.yml
```

## 降级策略

- **未配置 DeepSeek API Key**（`AI_ENABLED=false` 或 Key 为空）→ 降级为内置 `RuleTriageEngine` 规则问诊，服务照常启动、可演示。
- **PgVector 不可用** → 检索降级为内存关键词匹配。
- **Embedding 未接入** → 向量列留空，`VectorStore.search` 回退 LIKE 检索。

## 配置（环境变量）

| 变量 | 默认 | 说明 |
|------|------|------|
| `AI_ENABLED` | false | 是否启用真实大模型 |
| `DEEPSEEK_API_KEY` | 空 | DeepSeek Key（勿提交 git） |
| `DEEPSEEK_BASE_URL` | https://api.deepseek.com | 可换 OpenAI 兼容端点 |
| `DEEPSEEK_CHAT_MODEL` | deepseek-chat | 对话模型 |
| `PGVECTOR_HOST/PORT/DB/USER/PASSWORD` | localhost/5432 | 向量库连接 |
| `AI_KNOWLEDGE_DIR` | ./knowledge | 知识文档目录 |

## 启动

```bash
# 本地（无 Nacos 时降级启动）
java -jar ai-service/target/ai-service-1.0.0-SNAPSHOT.jar \
  --spring.cloud.nacos.discovery.enabled=false \
  --spring.cloud.nacos.config.enabled=false

# 或经 Maven
mvn -pl ai-service -am package
```

## 免责声明

AI 问诊结果仅供科普参考，**不构成诊断、治疗或处方依据**；紧急情况请立即就医。

> 知识内容整理自中国知网（CNKI）及其收录的中国农业大学教学动物医院、华中农业大学动物医院等权威临床资料，需人工核对准确性后用于生产。
