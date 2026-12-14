package com.petclinic.record.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 检验报告实体，对应 {@code record_lab_reports} 表。
 * 报告内容为密文（Base64）存 VARBINARY 列。
 */
@Data
@TableName("record_lab_reports")
public class LabReport {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 租户 ID（行级隔离，拦截器自动填充） */
    private String tenantId;

    /** 宠物 ID */
    private Long petId;

    /** 报告类型：血常规/生化/影像 */
    private String reportType;

    /** 报告内容·密文（Base64） */
    private String content;

    /** 附件 URL（对象存储） */
    private String attachmentUrl;

    /** 创建时间 */
    private LocalDateTime createdAt;
}
