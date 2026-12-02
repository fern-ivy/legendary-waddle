package com.petclinic.appointment.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 创建排班号源请求（用于生成可预约的号源 + 预热 Redis 库存）。
 */
@Data
public class CreateScheduleRequest {

    @NotNull(message = "医生ID不能为空")
    private Long vetId;

    @NotNull(message = "开始时间不能为空")
    private LocalDateTime startTime;

    @NotNull(message = "结束时间不能为空")
    private LocalDateTime endTime;

    @NotNull(message = "总号源不能为空")
    private Integer totalNum;
}
