package com.petclinic.record.dto;

import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 随访计划视图对象。
 */
@Data
public class FollowUpVO {

    private Long id;
    private Long recordId;
    private Long petId;
    /** 宠物名（展示用，服务端填充） */
    private String petName;
    private Long vetId;
    /** 医生名（展示用，服务端填充） */
    private String vetName;
    private String type;
    private String title;
    private String content;
    private LocalDate plannedDate;
    private String status;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
