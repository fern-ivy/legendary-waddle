package com.petclinic.record.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.List;

/**
 * 创建病历请求。主诉/诊断/处方为敏感字段，服务端负责加密落库。
 */
@Data
public class MedicalRecordCreateRequest {

    @NotNull(message = "预约单 ID 不能为空")
    private Long appointmentId;

    @NotNull(message = "宠物 ID 不能为空")
    private Long petId;

    @NotNull(message = "医生 ID 不能为空")
    private Long vetId;

    @NotBlank(message = "主诉不能为空")
    @Size(max = 512, message = "主诉过长")
    private String chiefComplaint;

    @NotBlank(message = "诊断不能为空")
    @Size(max = 512, message = "诊断过长")
    private String diagnosis;

    @Size(max = 1024, message = "处方过长")
    private String prescription;

    /** 处方明细 */
    private List<PrescriptionItemRequest> prescriptionItems;
}
