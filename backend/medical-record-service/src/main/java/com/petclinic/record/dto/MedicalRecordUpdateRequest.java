package com.petclinic.record.dto;

import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.List;

/**
 * 更新病历请求。敏感字段更新后重新加密；处方明细 null 不修改、空列表清空。
 */
@Data
public class MedicalRecordUpdateRequest {

    @Size(max = 512, message = "主诉过长")
    private String chiefComplaint;

    @Size(max = 512, message = "诊断过长")
    private String diagnosis;

    @Size(max = 1024, message = "处方过长")
    private String prescription;

    /** 处方明细，null 不修改，空列表清空 */
    private List<PrescriptionItemRequest> prescriptionItems;
}
