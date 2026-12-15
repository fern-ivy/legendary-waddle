package com.petclinic.vet.dto;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 医生总览视图（医院端使用）。
 *
 * <p>聚合每位医生的：基本信息、负责病例统计、排班/出诊情况、开药/处方统计。</p>
 */
@Data
public class VetOverviewVO {

    // ===== 基本信息 =====
    private Long id;
    private Long userId;
    private String realName;
    private String title;
    private String licenseNo;
    private String department;
    private String avatarUrl;
    private java.util.List<String> specialties;

    // ===== 负责病例统计 =====
    /** 负责的病例总数（record_medical_records 中 vet_id 匹配） */
    private long caseCount;

    // ===== 排班 / 出诊情况 =====
    /** 未来排班条数（start_time >= now） */
    private long upcomingScheduleCount;
    /** 今日是否有排班 */
    private boolean onDutyToday;
    /** 今日排班总号源 */
    private int todayTotalSlots;
    /** 今日剩余号源 */
    private int todayRemainSlots;

    // ===== 开药 / 处方统计 =====
    /** 开具处方涉及的病例数（record_prescriptions 关联的 record 数） */
    private long prescriptionRecordCount;
    /** 处方明细条目总数 */
    private long prescriptionItemCount;

    private LocalDateTime createdAt;
}
