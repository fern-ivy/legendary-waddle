package com.petclinic.ai.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 病历辅助请求。
 *
 * <p>入参为已脱敏的病历文本（前端/上游去除主人姓名、手机号等敏感信息），
 * 后端仅做 AI 总结与建议，不落库、不存储。</p>
 */
@Data
public class RecordSummaryRequest {

    @NotBlank(message = "病历内容不能为空")
    private String content;
}
