package com.petclinic.ai.config;

import com.petclinic.ai.service.KnowledgeImportService;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/**
 * 应用启动完成后异步加载知识库（不阻塞启动，也不影响降级规则问诊）。
 */
@Component
@RequiredArgsConstructor
public class AiStartupLoader {

    private final KnowledgeImportService knowledgeImportService;

    @EventListener(ApplicationReadyEvent.class)
    public void onReady() {
        knowledgeImportService.init();
    }
}
