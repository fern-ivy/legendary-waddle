package com.petclinic.pharmacy.dto;

import lombok.Data;

import java.math.BigDecimal;

/**
 * 药品更新请求（字段为 null 表示不修改）。
 */
@Data
public class DrugUpdateRequest {

    private String drugName;
    private String spec;
    private String manufacturer;
    private String approvalNo;
    private String category;
    private String department;
    private String unit;
    private BigDecimal price;
    private Integer warningStock;
    private String remark;
}
