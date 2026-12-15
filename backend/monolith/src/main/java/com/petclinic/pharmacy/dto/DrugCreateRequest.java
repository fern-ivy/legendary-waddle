package com.petclinic.pharmacy.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;

/**
 * 药品登记请求。
 */
@Data
public class DrugCreateRequest {

    /** 药品通用名 */
    @NotBlank(message = "药品名不能为空")
    private String drugName;

    /** 规格 */
    private String spec;

    /** 生产厂家 */
    private String manufacturer;

    /** 批准文号 */
    private String approvalNo;

    /** 分类 */
    private String category;

    /** 所属科室 */
    private String department;

    /** 计量单位 */
    private String unit;

    /** 零售单价 */
    private BigDecimal price;

    /** 初始库存量 */
    @NotNull(message = "初始库存不能为空")
    private Integer stock;

    /** 库存预警阈值 */
    private Integer warningStock;

    /** 备注 */
    private String remark;
}
