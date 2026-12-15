package com.petclinic.appointment.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 预约单实体。
 */
@Data
@TableName("appt_appointments")
public class Appointment {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String appointmentNo;

    private Long petId;

    private Long ownerId;

    private Long vetId;

    private Long scheduleId;

    /** 防重键：有效单（PENDING_PAY/PAID）时等于 schedule_id，取消/完成后置 NULL，配合唯一索引 uk_pet_active 实现「同宠物同号源仅一张有效单」 */
    private Long activeKey;

    private String tenantId;

    /** PENDING_PAY / PAID / CHECKED_IN / IN_PROGRESS / DONE / CANCELLED */
    private String status;

    private String triageResult;

    private LocalDateTime createdAt;

    private LocalDateTime paidAt;

    /** 预约状态常量 */
    public static final String STATUS_PENDING_PAY = "PENDING_PAY";
    public static final String STATUS_PAID = "PAID";
    public static final String STATUS_CANCELLED = "CANCELLED";
    public static final String STATUS_CHECKED_IN = "CHECKED_IN";
    public static final String STATUS_IN_PROGRESS = "IN_PROGRESS";
    public static final String STATUS_DONE = "DONE";
}
