package com.petclinic.ai.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 问答对话请求。
 *
 * <p>{@code sessionId} 为空时后端创建新会话；不为空则接续该会话的多轮上下文。</p>
 */
@Data
public class ChatRequest {

    @NotBlank(message = "question 提问内容不能为空")
    private String question;

    /** 会话 ID，多轮上下文用 */
    private String sessionId;

    /** 可选：限定咨询的宠物物种（犬/猫），用于分诊知识过滤 */
    private String species;
}
