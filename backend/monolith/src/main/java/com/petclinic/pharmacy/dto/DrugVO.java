package com.petclinic.pharmacy.dto;

import com.petclinic.pharmacy.entity.Drug;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 药品视图对象。
 */
@Data
public class DrugVO {

    private Long id;
    private String drugName;
    private String spec;
    private String manufacturer;
    private String approvalNo;
    private String category;
    private String department;
    private String unit;
    private BigDecimal price;
    private Integer stock;
    private Integer warningStock;
    private String remark;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    /** 是否低库存 */
    private Boolean lowStock;

    public static DrugVO from(Drug drug) {
        DrugVO vo = new DrugVO();
        vo.setId(drug.getId());
        vo.setDrugName(drug.getDrugName());
        vo.setSpec(drug.getSpec());
        vo.setManufacturer(drug.getManufacturer());
        vo.setApprovalNo(drug.getApprovalNo());
        vo.setCategory(drug.getCategory());
        vo.setDepartment(drug.getDepartment());
        vo.setUnit(drug.getUnit());
        vo.setPrice(drug.getPrice());
        vo.setStock(drug.getStock());
        vo.setWarningStock(drug.getWarningStock());
        vo.setRemark(drug.getRemark());
        vo.setCreatedAt(drug.getCreatedAt());
        vo.setUpdatedAt(drug.getUpdatedAt());
        vo.setLowStock(drug.getStock() != null && drug.getWarningStock() != null
                && drug.getStock() <= drug.getWarningStock());
        return vo;
    }
}
