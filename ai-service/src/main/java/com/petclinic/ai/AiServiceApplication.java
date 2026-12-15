package com.petclinic.ai;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.jdbc.DataSourceAutoConfiguration;
import org.springframework.boot.autoconfigure.jdbc.DataSourceTransactionManagerAutoConfiguration;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;

/**
 * AI 问诊服务启动类。
 *
 * <p>提供三大 AI 能力（均基于 RAG + DeepSeek，见《AI-RAG-计划书》）：</p>
 * <ul>
 *   <li>医疗知识问答 {@code /api/ai/chat}（SSE 流式）</li>
 *   <li>智能分诊 {@code /api/ai/triage}</li>
 *   <li>病历辅助 {@code /api/ai/record/summary}</li>
 * </ul>
 *
 * <p>未配置 DeepSeek API Key 或 PgVector 时，自动降级为内置规则问诊，保证服务可启动、可演示。</p>
 *
 * <p>本服务不走 Spring 数据源（向量库用 JDBC 直连 PgVector），故排除 DataSource 相关自动配置；
 * 同时引入 mybatis-plus 仅为满足 common 的 CommonWebConfig 编译与运行。</p>
 */
@SpringBootApplication(scanBasePackages = "com.petclinic",
        exclude = {DataSourceAutoConfiguration.class, DataSourceTransactionManagerAutoConfiguration.class})
@EnableDiscoveryClient
public class AiServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(AiServiceApplication.class, args);
    }
}
