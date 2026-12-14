package com.petclinic.pharmacy.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Data;

/**
 * 库存变动请求（入库/出库）。
 */
@Data
public class StockChangeRequest {

    /** 药品 ID */
    @NotNull(message = "药品ID不能为空")
    private Long drugId;

    /** 类型：IN 入库 / OUT 出库 */
    @NotNull(message = "变动类型不能为空")
    private String type;

    /** 变动数量（正数） */
    @NotNull(message = "数量不能为空")
    @Positive(message = "数量必须为正数")
    private Integer quantity;

    /** 原因，如 采购入库 / 销售出库 / 盘盈盘亏 */
    private String reason;
}
