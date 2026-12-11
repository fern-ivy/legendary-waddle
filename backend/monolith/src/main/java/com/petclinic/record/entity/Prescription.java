package com.petclinic.record.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/**
 * 处方明细实体，对应 {@code prescriptions} 表（与病历一对多）。
 */
@Data
@TableName("record_prescriptions")
public class Prescription {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 租户 ID（行级隔离，拦截器自动填充） */
    private String tenantId;

    /** 病历 ID */
    private Long recordId;

    /** 药品名 */
    private String drugName;

    /** 剂量 */
    private String dosage;

    /** 用法 */
    @TableField("`usage`")
    private String usage;
}
