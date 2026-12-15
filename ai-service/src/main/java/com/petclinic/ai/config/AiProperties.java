package com.petclinic.ai.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * AI / RAG 配置属性（对应 application.yml 的 {@code petclinic.ai.*}）。
 *
 * <p>所有敏感项（API Key、数据库口令）一律走环境变量，不落库、不进 git。</p>
 */
@Data
@Component
@ConfigurationProperties(prefix = "petclinic.ai")
public class AiProperties {

    /** 是否启用真实大模型；false 时降级为内置规则问诊 */
    private boolean enabled = false;

    /** DeepSeek 配置 */
    private DeepSeek deepseek = new DeepSeek();

    /** 切片参数 */
    private Chunk chunk = new Chunk();

    /** 检索参数 */
    private Retrieval retrieval = new Retrieval();

    /** PgVector 配置 */
    private PgVector pgvector = new PgVector();

    /** 知识文档目录（Markdown） */
    private String knowledgeDir = "./knowledge";

    @Data
    public static class DeepSeek {
        private String baseUrl = "https://api.deepseek.com";
        private String apiKey = "";
        private String chatModel = "deepseek-chat";
        private String embeddingModel = "text-embedding-3-small";
        private double temperature = 0.3;
        private int timeoutSeconds = 60;
    }

    @Data
    public static class Chunk {
        private int size = 400;
        private int overlap = 50;
    }

    @Data
    public static class Retrieval {
        private int topK = 4;
        private double minScore = 0.35;
    }

    @Data
    public static class PgVector {
        private String host = "localhost";
        private int port = 5432;
        private String database = "petclinic_ai";
        private String user = "postgres";
        private String password = "postgres";
        private String table = "ai_knowledge_chunks";
        private int dimension = 1536;
    }

    /** DeepSeek 是否可用（开关打开且 Key 非空） */
    public boolean deepseekReady() {
        return enabled && deepseek.apiKey != null && !deepseek.apiKey.isBlank();
    }
}
