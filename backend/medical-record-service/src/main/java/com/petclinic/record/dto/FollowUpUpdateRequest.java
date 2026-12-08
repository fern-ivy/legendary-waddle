package com.petclinic.record.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.time.LocalDate;

/**
 * 更新随访计划请求。通常用于更新状态（完成 / 取消）或调整计划内容。
 */
@Data
public class FollowUpUpdateRequest {

    /** 状态：PENDING / DONE / CANCELLED */
    @NotBlank(message = "状态不能为空")
    private String status;

    /** 计划标题（可选） */
    private String title;

    /** 计划说明（可选） */
    private String content;

    /** 计划日期（可选） */
    private LocalDate plannedDate;
}
