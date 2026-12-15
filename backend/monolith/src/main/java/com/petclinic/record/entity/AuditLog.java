package com.petclinic.record.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 审计日志实体，对应 {@code audit_log} 表。
 *
 * <p>只追加不修改，存变更前后摘要（SHA-256）而非明文。</p>
 */
@Data
@TableName("record_audit_log")
public class AuditLog {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 租户 ID */
    private String tenantId;

    /** 操作者 ID */
    private Long operatorId;

    /** 操作者角色 */
    private String operatorRole;

    /** 动作：VIEW_RECORD / UPDATE_PRESCRIPTION / EXPORT 等 */
    private String action;

    /** 资源标识 */
    private String resource;

    /** 变更前摘要 */
    private String beforeDigest;

    /** 变更后摘要 */
    private String afterDigest;

    /** 客户端 IP */
    private String clientIp;

    private LocalDateTime createdAt;
}
