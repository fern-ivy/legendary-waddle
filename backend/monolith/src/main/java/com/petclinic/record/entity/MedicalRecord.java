package com.petclinic.record.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 电子病历实体，对应 {@code medical_records} 表。
 *
 * <p><b>安全说明</b>：</p>
 * <ul>
 *   <li>主诉/诊断/处方三列以 AES-256-GCM 密文（Base64 字符串）存入 VARBINARY 列，
 *       实体层存的是 Base64 字符串，由 service 层负责加解密；</li>
 *   <li>病历不做逻辑删除（医疗数据只追加、不可删），实体不标 {@code @TableLogic}；</li>
 *   <li>{@code tenant_id} 由租户拦截器自动注入。</li>
 * </ul>
 */
@Data
@TableName("record_medical_records")
public class MedicalRecord {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 关联预约单 ID（跨服务），唯一 */
    private Long appointmentId;

    /** 宠物 ID */
    private Long petId;

    /** 医生 ID */
    private Long vetId;

    /** 租户 ID（行级隔离，拦截器自动填充） */
    private String tenantId;

    /** 主诉·密文（Base64） */
    private String chiefComplaint;

    /** 诊断·密文（Base64） */
    private String diagnosis;

    /** 处方·密文（Base64） */
    private String prescription;

    /** 密钥版本，支持轮换 */
    private Integer encKeyVersion;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;
}
