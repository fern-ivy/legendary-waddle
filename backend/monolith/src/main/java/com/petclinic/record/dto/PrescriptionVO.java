package com.petclinic.record.dto;

import lombok.Data;

/**
 * 处方明细视图对象。
 */
@Data
public class PrescriptionVO {

    private Long id;
    private Long drugId;
    private String drugName;
    private String dosage;
    private String usage;
    private Integer quantity;
}
