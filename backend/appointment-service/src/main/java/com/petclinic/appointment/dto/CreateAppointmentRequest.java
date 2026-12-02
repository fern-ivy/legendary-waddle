package com.petclinic.appointment.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 创建预约请求（对齐落地方案 P0 接口 POST /appointments）。
 */
@Data
public class CreateAppointmentRequest {

    @NotNull(message = "号源ID不能为空")
    private Long scheduleId;

    @NotNull(message = "宠物ID不能为空")
    private Long petId;

    @NotNull(message = "医生ID不能为空")
    private Long vetId;
}
