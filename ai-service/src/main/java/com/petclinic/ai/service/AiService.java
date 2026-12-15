package com.petclinic.ai.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.petclinic.ai.config.AiProperties;
import com.petclinic.ai.dto.DiseaseHint;
import com.petclinic.ai.dto.RecordSummaryResult;
import com.petclinic.ai.dto.TriageResult;
import com.petclinic.ai.llm.DeepSeekClient;
import com.petclinic.ai.rag.KnowledgeBase;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.function.Consumer;
import java.util.stream.Collectors;

/**
 * AI 服务编排层：三大能力的统一入口。
 *
 * <p>核心逻辑：</p>
 * <ul>
 *   <li>DeepSeek 可用 → RAG 检索知识片段 → 拼 Prompt → 调大模型；</li>
 *   <li>不可用 → 降级为 {@link RuleTriageEngine} 内置规则。</li>
 * </ul>
 */
@Slf4j
@Service
public class AiService {

    private final AiProperties props;
    private final DeepSeekClient deepSeek;
    private final KnowledgeBase knowledgeBase;
    private final RuleTriageEngine ruleEngine;
    private final ObjectMapper mapper;

    public AiService(AiProperties props, DeepSeekClient deepSeek, KnowledgeBase knowledgeBase,
                     RuleTriageEngine ruleEngine, ObjectMapper mapper) {
        this.props = props;
        this.deepSeek = deepSeek;
        this.knowledgeBase = knowledgeBase;
        this.ruleEngine = ruleEngine;
        this.mapper = mapper;
    }

    /* ------------------------------ 医疗问答 ------------------------------ */

    private static final String QA_SYSTEM = """
            你是一个宠物医疗知识助手。请仅依据下面提供的【知识片段】回答用户问题。
            规则：
            - 如果知识片段不足以回答，明确说“根据现有知识库，我暂时无法回答”。
            - 不要编造任何信息，不要给出具体处方剂量。
            - 回答末尾列出引用的知识来源标题。
            - 涉及急症（如犬细小、猫瘟、猫尿闭等）时，优先提示立即就医。
            """;

    /** 问答：流式回调 onToken 逐段输出；降级时一次性输出规则结果 */
    public java.util.concurrent.CompletableFuture<Void> chat(String question, String species, Consumer<String> onToken) {
        if (props.deepseekReady()) {
            List<String> hits = knowledgeBase.retrieve(question, props.getRetrieval().getTopK());
            String context = hits.isEmpty() ? "（知识库暂无相关内容）" : String.join("\n\n", hits);
            String user = "【知识片段】\n" + context + "\n\n【用户问题】\n" + question;
            return deepSeek.chatStreaming(QA_SYSTEM, user, onToken);
        } else {
            onToken.accept(ruleEngine.answer(question));
            return java.util.concurrent.CompletableFuture.completedFuture(null);
        }
    }

    /* ------------------------------ 智能分诊 ------------------------------ */

    private static final String TRIAGE_SYSTEM = """
            你是宠物医疗分诊助手。根据用户症状判断应就诊的科室。
            科室只能从「内科 / 外科 / 皮肤科 / 影像科」中选择。
            严格输出 JSON，格式：{"dept":"内科","confidence":0.85,"emergency":2,"emergencyLabel":"当天就医","advice":"...","diseases":[{"name":"急性胃肠炎","dept":"内科","score":0.7}]}
            其中 emergency 取值：1 立即急诊 / 2 当天就医 / 3 24-48 小时 / 4 常规预约。
            diseases 为疑似疾病列表（最多 3 个，按可能性从高到低，score 为 0-1 的可能性估计，仅供参考不得作为确诊依据）。
            """;

    public TriageResult triage(String symptom, String species) {
        if (!props.deepseekReady()) {
            return ruleEngine.triage(symptom, species);
        }
        try {
            List<String> hits = knowledgeBase.retrieve(symptom, props.getRetrieval().getTopK());
            String context = hits.isEmpty() ? "（知识库暂无相关内容）" : String.join("\n\n", hits);
            String user = "【知识片段】\n" + context + "\n\n【症状】\n" + symptom;
            String raw = deepSeek.chatBlocking(TRIAGE_SYSTEM, user, true);
            JsonNode node = mapper.readTree(raw);
            TriageResult r = new TriageResult();
            r.setDept(node.path("dept").asText("内科"));
            r.setConfidence(node.path("confidence").asDouble(0.5));
            r.setEmergency(node.path("emergency").asInt(4));
            r.setEmergencyLabel(node.path("emergencyLabel").asText("常规预约"));
            r.setAdvice(node.path("advice").asText(""));
            List<DiseaseHint> hints = new java.util.ArrayList<>();
            JsonNode arr = node.path("diseases");
            if (arr.isArray()) {
                arr.forEach(n -> {
                    String name = n.path("name").asText("");
                    if (!name.isBlank()) {
                        hints.add(new DiseaseHint(name,
                                n.path("dept").asText(""),
                                n.path("score").asDouble(0)));
                    }
                });
            }
            r.setDiseases(hints);
            r.setDegraded(false);
            return r;
        } catch (Exception e) {
            log.warn("[AI] 分诊调用失败，降级规则引擎：{}", e.getMessage());
            return ruleEngine.triage(symptom, species);
        }
    }

    /* ------------------------------ 病历辅助 ------------------------------ */

    private static final String RECORD_SYSTEM = """
            你是宠物医疗病历辅助助手。请对医生提供的（已脱敏）病历内容进行整理。
            严格输出 JSON，格式：
            {"summary":"病历要点总结","followUpAdvice":"随访/护理建议","diagnosticHint":"诊断提示（供参考，非最终诊断）"}
            不要编造信息，提示仅供医生参考。
            """;

    public RecordSummaryResult summarizeRecord(String content) {
        RecordSummaryResult r = new RecordSummaryResult();
        if (!props.deepseekReady()) {
            r.setDegraded(true);
            r.setSummary("【降级模式】当前未接入大模型，无法自动总结病历。请配置 DeepSeek API Key 后使用该能力。");
            r.setFollowUpAdvice("建议人工结合检查结果与病史制定随访计划。");
            r.setDiagnosticHint("提示：请依据临床表现、实验室与影像检查综合判断。");
            return r;
        }
        try {
            String raw = deepSeek.chatBlocking(RECORD_SYSTEM, content, true);
            JsonNode node = mapper.readTree(raw);
            r.setSummary(node.path("summary").asText(""));
            r.setFollowUpAdvice(node.path("followUpAdvice").asText(""));
            r.setDiagnosticHint(node.path("diagnosticHint").asText(""));
            r.setDegraded(false);
            return r;
        } catch (Exception e) {
            log.warn("[AI] 病历辅助调用失败：{}", e.getMessage());
            r.setDegraded(true);
            r.setSummary("病历辅助调用失败，请稍后重试或检查大模型配置。");
            return r;
        }
    }
}
