-- =====================================================
-- medical-record-service 库初始化：病历、处方、检验报告、审计日志
-- 库：petclinic_record_db
-- 敏感字段（主诉/诊断/处方）以 VARBINARY 密文落盘
-- =====================================================

CREATE TABLE IF NOT EXISTS `medical_records` (
    `id`              BIGINT        NOT NULL AUTO_INCREMENT,
    `appointment_id`  BIGINT        NOT NULL,
    `pet_id`          BIGINT        NOT NULL,
    `vet_id`          BIGINT        NOT NULL,
    `tenant_id`       VARCHAR(16)   NOT NULL,
    -- 以下三列为 AES-256-GCM 密文（Base64 编码）
    `chief_complaint` VARBINARY(2048) NOT NULL COMMENT '主诉·密文',
    `diagnosis`       VARBINARY(2048) NOT NULL COMMENT '诊断·密文',
    `prescription`    VARBINARY(4096) NOT NULL COMMENT '处方·密文',
    `enc_key_version` SMALLINT      NOT NULL DEFAULT 1 COMMENT '密钥版本，支持轮换',
    `iv`              VARBINARY(16) NOT NULL COMMENT 'GCM 随机 IV',
    `created_at`      DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `updated_at`      DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_appointment` (`appointment_id`),
    KEY `idx_pet_time` (`pet_id`, `created_at`),
    KEY `idx_tenant` (`tenant_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='电子病历（敏感字段密文）';

CREATE TABLE IF NOT EXISTS `prescriptions` (
    `id`            BIGINT        NOT NULL AUTO_INCREMENT,
    `tenant_id`     VARCHAR(16)   NOT NULL,
    `record_id`     BIGINT        NOT NULL,
    `drug_name`     VARCHAR(128)  NOT NULL,
    `dosage`        VARCHAR(64)   DEFAULT NULL COMMENT '剂量',
    `usage`         VARCHAR(255)  DEFAULT NULL COMMENT '用法',
    `created_at`    DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    KEY `idx_record` (`record_id`),
    KEY `idx_tenant` (`tenant_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='处方明细';

CREATE TABLE IF NOT EXISTS `lab_reports` (
    `id`            BIGINT        NOT NULL AUTO_INCREMENT,
    `tenant_id`     VARCHAR(16)   NOT NULL,
    `pet_id`        BIGINT        NOT NULL,
    `report_type`   VARCHAR(32)   NOT NULL COMMENT '血常规/生化/影像',
    `content`       VARBINARY(4096) DEFAULT NULL COMMENT '报告内容·密文',
    `attachment_url` VARCHAR(255) DEFAULT NULL COMMENT '附件（对象存储）',
    `created_at`    DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    KEY `idx_pet` (`pet_id`),
    KEY `idx_tenant` (`tenant_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='检验报告';

-- 审计日志：只追加不修改，存摘要而非明文
CREATE TABLE IF NOT EXISTS `audit_log` (
    `id`            BIGINT        NOT NULL AUTO_INCREMENT,
    `tenant_id`     VARCHAR(16)   NOT NULL,
    `operator_id`   BIGINT        NOT NULL,
    `operator_role` VARCHAR(16)   NOT NULL,
    `action`        VARCHAR(64)   NOT NULL COMMENT 'VIEW_RECORD/UPDATE_PRESCRIPTION/EXPORT',
    `resource`      VARCHAR(128)  NOT NULL,
    `before_digest` VARCHAR(64)   DEFAULT NULL COMMENT '变更前 SHA-256 摘要',
    `after_digest`  VARCHAR(64)   DEFAULT NULL,
    `client_ip`     VARCHAR(45)   DEFAULT NULL,
    `created_at`    DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    KEY `idx_tenant_time` (`tenant_id`, `created_at`),
    KEY `idx_operator` (`operator_id`, `created_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='审计日志';
