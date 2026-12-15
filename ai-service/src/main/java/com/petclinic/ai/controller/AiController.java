package com.petclinic.ai.controller;

import com.petclinic.ai.dto.ChatRequest;
import com.petclinic.ai.dto.KnowledgeImportResult;
import com.petclinic.ai.dto.RecordSummaryRequest;
import com.petclinic.ai.dto.RecordSummaryResult;
import com.petclinic.ai.dto.TriageRequest;
import com.petclinic.ai.dto.TriageResult;
import com.petclinic.ai.service.AiService;
import com.petclinic.ai.service.KnowledgeImportService;
import com.petclinic.common.api.Result;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.concurrent.CompletableFuture;

/**
 * AI 问诊接口。
 *
 * <p>路径经网关 StripPrefix 后为 /api/ai/**（见 gateway 路由）。</p>
 * <ul>
 *   <li>{@code POST /chat} —— 医疗问答（SSE 流式）</li>
 *   <li>{@code POST /triage} —— 智能分诊</li>
 *   <li>{@code POST /record/summary} —— 病历辅助</li>
 *   <li>{@code POST /knowledge/import} —— 知识重导入（管理用）</li>
 * </ul>
 */
@RestController
@RequestMapping("/")
@RequiredArgsConstructor
public class AiController {

    private final AiService aiService;
    private final KnowledgeImportService knowledgeImportService;

    /** 医疗问答（SSE 流式），前端打字机效果 */
    @PostMapping(value = "/chat", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter chat(@Valid @RequestBody ChatRequest request) {
        SseEmitter emitter = new SseEmitter(120_000L);
        CompletableFuture.runAsync(() -> {
            try {
                aiService.chat(request.getQuestion(), request.getSpecies(), token -> {
                    try {
                        emitter.send(SseEmitter.event().name("delta").data(token));
                    } catch (IOException e) {
                        // 客户端断开，忽略
                    }
                }).join(); // 等待流式输出结束后再关闭 SSE，避免向已完成的 emitter 写入
                emitter.send(SseEmitter.event().name("done").data("[DONE]"));
                emitter.complete();
            } catch (Exception e) {
                try {
                    emitter.send(SseEmitter.event().name("error").data("问诊服务异常"));
                } catch (IOException ignored) {
                }
                emitter.completeWithError(e);
            }
        });
        return emitter;
    }

    /** 智能分诊 */
    @PostMapping("/triage")
    public Result<TriageResult> triage(@RequestBody TriageRequest request) {
        return Result.ok(aiService.triage(request.getSymptom(), request.getSpecies()));
    }

    /** 病历辅助 */
    @PostMapping("/record/summary")
    public Result<RecordSummaryResult> summarize(@Valid @RequestBody RecordSummaryRequest request) {
        return Result.ok(aiService.summarizeRecord(request.getContent()));
    }

    /** 知识重导入（管理用） */
    @PostMapping("/knowledge/import")
    public Result<KnowledgeImportResult> importKnowledge() {
        return Result.ok(knowledgeImportService.importAll());
    }
}
