package com.petclinic.record.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 处方明细条目请求。
 */
@Data
public class PrescriptionItemRequest {

    /** 关联药品 ID（可选，选了药品时回填，用于库存扣减） */
    private Long drugId;

    @NotBlank(message = "药品名不能为空")
    @Size(max = 128, message = "药品名过长")
    private String drugName;

    @Size(max = 64, message = "剂量过长")
    private String dosage;

    @Size(max = 255, message = "用法过长")
    private String usage;

    /** 出库数量（关联了药品 ID 时用于扣减库存，正数） */
    private Integer quantity;
}
