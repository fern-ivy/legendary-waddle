package com.petclinic.pharmacy.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 药品档案实体，对应 {@code pharmacy_drugs} 表。
 *
 * <p>{@code tenant_id} 由租户拦截器自动填充；{@code deleted} 走逻辑删除；
 * {@code stock} 为当前库存量，增减通过 {@code pharmacy_stock_logs} 流水维护。</p>
 */
@Data
@TableName("pharmacy_drugs")
public class Drug {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 租户 ID */
    private String tenantId;

    /** 药品通用名 */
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

    /** 当前库存量 */
    private Integer stock;

    /** 库存预警阈值 */
    private Integer warningStock;

    /** 备注 */
    private String remark;

    /** 逻辑删除标记 */
    @TableLogic
    @TableField(fill = FieldFill.INSERT)
    private Integer deleted;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;
}
