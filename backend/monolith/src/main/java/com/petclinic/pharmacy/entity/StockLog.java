package com.petclinic.pharmacy.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 库存流水实体，对应 {@code pharmacy_stock_logs} 表。
 *
 * <p>每次入库/出库产生一条流水，记录变动前后库存，用于审计追溯。</p>
 */
@Data
@TableName("pharmacy_stock_logs")
public class StockLog {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 租户 ID */
    private String tenantId;

    /** 药品 ID */
    private Long drugId;

    /** 类型：IN 入库 / OUT 出库 */
    private String type;

    /** 变动数量（正数） */
    private Integer quantity;

    /** 变动前库存 */
    private Integer beforeStock;

    /** 变动后库存 */
    private Integer afterStock;

    /** 原因 */
    private String reason;

    /** 操作人用户 ID */
    private Long operatorId;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;
}
