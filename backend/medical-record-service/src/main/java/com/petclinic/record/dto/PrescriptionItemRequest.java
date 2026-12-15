package com.petclinic.record.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 处方明细条目请求。
 */
@Data
public class PrescriptionItemRequest {

    @NotBlank(message = "药品名不能为空")
    @Size(max = 128, message = "药品名过长")
    private String drugName;

    @Size(max = 64, message = "剂量过长")
    private String dosage;

    @Size(max = 255, message = "用法过长")
    private String usage;
}
