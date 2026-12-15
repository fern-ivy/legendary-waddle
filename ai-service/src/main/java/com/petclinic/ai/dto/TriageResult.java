package com.petclinic.ai.dto;

import lombok.Data;

import java.util.List;

/**
 * 分诊结果（结构化）。
 *
 * <p>科室限定为系统已有的「内科 / 外科 / 皮肤科 / 影像科」，
 * 便于前端映射真实医生并跳转挂号。</p>
 */
@Data
public class TriageResult {

    /** 建议科室 */
    private String dept;

    /** 置信度 0~1 */
    private double confidence;

    /** 就医紧急程度：1 立即急诊 / 2 当天就医 / 3 24-48 小时 / 4 常规预约 */
    private int emergency;

    /** 紧急程度文案 */
    private String emergencyLabel;

    /** 疑似疾病列表（按匹配度排序） */
    private List<DiseaseHint> diseases;

    /** 就医 / 护理建议 */
    private String advice;

    /** 是否命中真实模型（false 表示降级规则） */
    private boolean degraded;
}
