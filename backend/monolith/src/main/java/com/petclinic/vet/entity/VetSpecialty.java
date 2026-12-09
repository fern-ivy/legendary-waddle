package com.petclinic.vet.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/**
 * 医生专长实体，对应 {@code vet_specialties} 表（一对多）。
 */
@Data
@TableName("vet_vet_specialties")
public class VetSpecialty {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 租户 ID（行级隔离，拦截器自动填充） */
    private String tenantId;

    /** 医生 ID */
    private Long vetId;

    /** 专长：内科/外科/皮肤科/影像科 */
    private String specialty;
}
