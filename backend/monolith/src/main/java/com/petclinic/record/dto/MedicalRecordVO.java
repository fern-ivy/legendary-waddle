package com.petclinic.record.dto;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 病历视图对象。敏感字段为解密后的明文，仅返回给有权限的调用方。
 */
@Data
public class MedicalRecordVO {

    private Long id;
    private Long appointmentId;
    private Long petId;
    private Long vetId;
    /** 主诉（解密后明文） */
    private String chiefComplaint;
    /** 诊断（解密后明文） */
    private String diagnosis;
    /** 处方（解密后明文） */
    private String prescription;
    /** 处方明细列表 */
    private List<PrescriptionVO> prescriptionItems;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
