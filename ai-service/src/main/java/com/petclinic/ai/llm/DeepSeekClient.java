package com.petclinic.ai.llm;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.petclinic.ai.config.AiProperties;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

/**
 * DeepSeek 大模型客户端（OpenAI 兼容协议）。
 *
 * <p>直接使用 JDK HttpClient 调用 DeepSeek 的 {@code /chat/completions}，
 * 避免强绑定 langchain4j 具体 API 版本，编译更稳定；pom 中保留 langchain4j
 * 依赖作为后续迁移到 {@code ChatModel} / {@code EmbeddingModel} 的占位。</p>
 *
 * <p>提供两类能力：</p>
 * <ul>
 *   <li>{@link #chatBlocking} —— 阻塞式对话（分诊 / 病历辅助用，要求结构化输出）</li>
 *   <li>{@link #chatStreaming} —— 流式对话（问答用，逐 token 回调，SSE 打字机）</li>
 * </ul>
 */
@Slf4j
@Component
public class DeepSeekClient {

    private final AiProperties props;
    private final ObjectMapper mapper;
    private final HttpClient http;

    public DeepSeekClient(AiProperties props, ObjectMapper mapper) {
        this.props = props;
        this.mapper = mapper;
        this.http = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .build();
    }

    private String chatUrl() {
        return props.getDeepseek().getBaseUrl().replaceAll("/+$", "") + "/chat/completions";
    }

    /**
     * 阻塞式对话。
     *
     * @param systemPrompt 系统提示词（含角色设定与约束）
     * @param userMessage  用户输入
     * @param jsonMode     是否要求模型输出 JSON
     */
    public String chatBlocking(String systemPrompt, String userMessage, boolean jsonMode) {
        Map<String, Object> body = Map.of(
                "model", props.getDeepseek().getChatModel(),
                "messages", List.of(
                        Map.of("role", "system", "content", systemPrompt),
                        Map.of("role", "user", "content", userMessage)
                ),
                "temperature", props.getDeepseek().getTemperature(),
                "stream", false,
                "response_format", jsonMode ? Map.of("type", "json_object") : Map.of("type", "text")
        );
        try {
            HttpRequest req = HttpRequest.newBuilder(URI.create(chatUrl()))
                    .timeout(Duration.ofSeconds(props.getDeepseek().getTimeoutSeconds()))
                    .header("Content-Type", "application/json")
                    .header("Authorization", "Bearer " + props.getDeepseek().getApiKey())
                    .POST(HttpRequest.BodyPublishers.ofString(mapper.writeValueAsString(body)))
                    .build();
            HttpResponse<String> resp = http.send(req, HttpResponse.BodyHandlers.ofString());
            if (resp.statusCode() != 200) {
                log.warn("[DeepSeek] 调用失败 HTTP {}: {}", resp.statusCode(), resp.body());
                throw new IllegalStateException("DeepSeek 调用失败 HTTP " + resp.statusCode());
            }
            JsonNode root = mapper.readTree(resp.body());
            return root.path("choices").path(0).path("message").path("content").asText();
        } catch (Exception e) {
            log.error("[DeepSeek] 对话异常", e);
            throw new IllegalStateException("DeepSeek 对话异常：" + e.getMessage(), e);
        }
    }

    /**
     * 流式对话：异步逐段回调，返回 CompletableFuture 以便控制器异步处理。
     *
     * @param onToken 每收到一个增量 token 时回调
     */
    public CompletableFuture<Void> chatStreaming(String systemPrompt, String userMessage, java.util.function.Consumer<String> onToken) {
        Map<String, Object> body = Map.of(
                "model", props.getDeepseek().getChatModel(),
                "messages", List.of(
                        Map.of("role", "system", "content", systemPrompt),
                        Map.of("role", "user", "content", userMessage)
                ),
                "temperature", props.getDeepseek().getTemperature(),
                "stream", true
        );
        return CompletableFuture.runAsync(() -> {
            try {
                HttpRequest req = HttpRequest.newBuilder(URI.create(chatUrl()))
                        .timeout(Duration.ofSeconds(props.getDeepseek().getTimeoutSeconds()))
                        .header("Content-Type", "application/json")
                        .header("Authorization", "Bearer " + props.getDeepseek().getApiKey())
                        .POST(HttpRequest.BodyPublishers.ofString(mapper.writeValueAsString(body)))
                        .build();
                HttpResponse<java.io.InputStream> resp = http.send(req, HttpResponse.BodyHandlers.ofInputStream());
                if (resp.statusCode() != 200) {
                    throw new IllegalStateException("DeepSeek 流式调用失败 HTTP " + resp.statusCode());
                }
                // SSE 解析：每行形如 data: {...}，[DONE] 结束
                try (var reader = new java.io.BufferedReader(new java.io.InputStreamReader(resp.body()))) {
                    String line;
                    while ((line = reader.readLine()) != null) {
                        if (!line.startsWith("data:")) continue;
                        String payload = line.substring(5).trim();
                        if ("[DONE]".equals(payload)) break;
                        JsonNode node = mapper.readTree(payload);
                        JsonNode delta = node.path("choices").path(0).path("delta").path("content");
                        if (delta.isMissingNode() || delta.isNull()) continue;
                        String text = delta.asText();
                        if (!text.isEmpty()) onToken.accept(text);
                    }
                }
            } catch (Exception e) {
                log.error("[DeepSeek] 流式对话异常", e);
                onToken.accept("\n[流式输出中断：" + e.getMessage() + "]");
            }
        });
    }
}
