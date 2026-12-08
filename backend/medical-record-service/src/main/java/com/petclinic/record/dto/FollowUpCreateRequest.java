package com.petclinic.record.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.time.LocalDate;

/**
 * 创建随访计划请求。医生在接诊时开具。
 */
@Data
public class FollowUpCreateRequest {

    /** 关联病历 ID（可空） */
    private Long recordId;

    @NotNull(message = "宠物 ID 不能为空")
    private Long petId;

    @NotNull(message = "医生 ID 不能为空")
    private Long vetId;

    @NotBlank(message = "计划类型不能为空")
    private String type;

    @NotBlank(message = "计划标题不能为空")
    @Size(max = 128, message = "标题过长")
    private String title;

    @Size(max = 1024, message = "说明过长")
    private String content;

    @NotNull(message = "计划日期不能为空")
    private LocalDate plannedDate;
}
