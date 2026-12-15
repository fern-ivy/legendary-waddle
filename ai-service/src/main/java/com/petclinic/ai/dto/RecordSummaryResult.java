package com.petclinic.ai.dto;

import lombok.Data;

/**
 * 病历辅助结果。
 */
@Data
public class RecordSummaryResult {

    /** 病历要点总结 */
    private String summary;

    /** 随访 / 护理建议 */
    private String followUpAdvice;

    /** 诊断提示（供医生参考，非最终诊断） */
    private String diagnosticHint;

    /** 是否命中真实模型 */
    private boolean degraded;
}
