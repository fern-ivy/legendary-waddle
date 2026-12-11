-- =====================================================
-- 单体应用库初始化：合并原 5 个微服务库的所有表
-- 库：petclinic_db
-- 表名前缀隔离：user_ / pet_ / vet_ / appt_ / record_
-- 说明：原 vet-service 的 schedule 表无代码引用（冗余），已丢弃；
--       保留 appointment-service 的 schedule（改为 appt_schedule）。
-- =====================================================

-- ============ user 模块 ============
CREATE TABLE IF NOT EXISTS `user_users` (
    `id`          BIGINT       NOT NULL AUTO_INCREMENT,
    `tenant_id`   VARCHAR(16)  NOT NULL COMMENT '租户ID（行级隔离）',
    `username`    VARCHAR(64)  NOT NULL COMMENT '登录名',
    `password_hash` VARCHAR(255) NOT NULL COMMENT '密码哈希',
    `phone`       VARCHAR(64)  DEFAULT NULL COMMENT '手机号（脱敏存储）',
    `real_name`   VARCHAR(64)  DEFAULT NULL,
    `role`        VARCHAR(16)  NOT NULL COMMENT 'ADMIN/VET/OWNER',
    `status`      TINYINT      NOT NULL DEFAULT 1 COMMENT '1启用 0禁用',
    `deleted`     TINYINT      NOT NULL DEFAULT 0,
    `created_at`  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `updated_at`  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_tenant_username` (`tenant_id`, `username`),
    KEY `idx_phone` (`phone`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户表';

CREATE TABLE IF NOT EXISTS `user_roles` (
    `id`          BIGINT       NOT NULL AUTO_INCREMENT,
    `code`        VARCHAR(16)  NOT NULL COMMENT 'ADMIN/VET/OWNER',
    `name`        VARCHAR(32)  NOT NULL,
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_code` (`code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='角色表';

INSERT INTO `user_roles` (`code`, `name`) VALUES
    ('ADMIN', '平台管理员'),
    ('VET', '执业兽医'),
    ('OWNER', '宠物主人')
ON DUPLICATE KEY UPDATE `name` = VALUES(`name`);

CREATE TABLE IF NOT EXISTS `user_user_roles` (
    `id`          BIGINT       NOT NULL AUTO_INCREMENT,
    `user_id`     BIGINT       NOT NULL,
    `role_code`   VARCHAR(16)  NOT NULL,
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_user_role` (`user_id`, `role_code`),
    KEY `idx_role` (`role_code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户-角色关联';

-- ============ pet 模块 ============
CREATE TABLE IF NOT EXISTS `pet_pets` (
    `id`          BIGINT       NOT NULL AUTO_INCREMENT,
    `tenant_id`   VARCHAR(16)  NOT NULL,
    `owner_id`    BIGINT       NOT NULL COMMENT '主人ID',
    `name`        VARCHAR(64)  NOT NULL COMMENT '宠物名',
    `species`     VARCHAR(32)  NOT NULL COMMENT '犬/猫/其他',
    `breed`       VARCHAR(64)  DEFAULT NULL COMMENT '品种',
    `gender`      VARCHAR(8)   DEFAULT NULL COMMENT 'M/F',
    `birth_date`  DATE         DEFAULT NULL,
    `weight_kg`   DECIMAL(5,2) DEFAULT NULL,
    `avatar_url`  TEXT         DEFAULT NULL COMMENT '头像（URL 或 data-url，旧数据可能为长 base64）',
    `deleted`     TINYINT      NOT NULL DEFAULT 0,
    `created_at`  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `updated_at`  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    KEY `idx_owner` (`owner_id`),
    KEY `idx_tenant` (`tenant_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='宠物档案';

CREATE TABLE IF NOT EXISTS `pet_vaccinations` (
    `id`          BIGINT       NOT NULL AUTO_INCREMENT,
    `tenant_id`   VARCHAR(16)  NOT NULL,
    `pet_id`      BIGINT       NOT NULL,
    `vaccine_name` VARCHAR(128) NOT NULL,
    `inoculated_at` DATETIME   NOT NULL,
    `next_due_at` DATETIME     DEFAULT NULL,
    `vet_id`      BIGINT       DEFAULT NULL,
    `remark`      VARCHAR(255) DEFAULT NULL,
    `created_at`  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    KEY `idx_pet` (`pet_id`),
    KEY `idx_tenant` (`tenant_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='疫苗记录';

CREATE TABLE IF NOT EXISTS `pet_pet_timeline` (
    `id`          BIGINT       NOT NULL AUTO_INCREMENT,
    `tenant_id`   VARCHAR(16)  NOT NULL,
    `pet_id`      BIGINT       NOT NULL,
    `event_type`  VARCHAR(32)  NOT NULL COMMENT 'APPOINTMENT/RECORD/VACCINATION/...',
    `event_title` VARCHAR(128) NOT NULL,
    `event_at`    DATETIME     NOT NULL,
    `ref_id`      BIGINT       DEFAULT NULL COMMENT '关联业务ID',
    `created_at`  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    KEY `idx_pet_time` (`pet_id`, `event_at`),
    KEY `idx_tenant` (`tenant_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='健康时间线';

-- ============ vet 模块 ============
CREATE TABLE IF NOT EXISTS `vet_vets` (
    `id`          BIGINT       NOT NULL AUTO_INCREMENT,
    `tenant_id`   VARCHAR(16)  NOT NULL,
    `user_id`     BIGINT       NOT NULL COMMENT '关联 user 模块账号',
    `real_name`   VARCHAR(64)  NOT NULL,
    `title`       VARCHAR(64)  DEFAULT NULL COMMENT '职称',
    `license_no`  VARCHAR(64)  DEFAULT NULL COMMENT '执业资格证号',
    `avatar_url`  VARCHAR(255) DEFAULT NULL,
    `deleted`     TINYINT      NOT NULL DEFAULT 0,
    `created_at`  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `updated_at`  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    KEY `idx_tenant` (`tenant_id`),
    KEY `idx_user` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='医生表';

CREATE TABLE IF NOT EXISTS `vet_vet_specialties` (
    `id`          BIGINT       NOT NULL AUTO_INCREMENT,
    `tenant_id`   VARCHAR(16)  NOT NULL,
    `vet_id`      BIGINT       NOT NULL,
    `specialty`   VARCHAR(64)  NOT NULL COMMENT '内科/外科/皮肤科/影像科',
    PRIMARY KEY (`id`),
    KEY `idx_vet` (`vet_id`),
    KEY `idx_tenant` (`tenant_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='医生专长';

-- ============ appointment 模块 ============
CREATE TABLE IF NOT EXISTS `appt_schedule` (
    `id`          BIGINT       NOT NULL AUTO_INCREMENT,
    `vet_id`      BIGINT       NOT NULL COMMENT '医生ID',
    `tenant_id`   VARCHAR(16)  NOT NULL COMMENT '租户ID',
    `start_time`  DATETIME     NOT NULL,
    `end_time`    DATETIME     NOT NULL,
    `total_num`   INT          NOT NULL COMMENT '总号源',
    `remain_num`  INT          NOT NULL COMMENT '剩余号源',
    `version`     INT          NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
    `status`      TINYINT      NOT NULL DEFAULT 1 COMMENT '1可用 0停诊',
    `created_at`  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_vet_start` (`vet_id`, `start_time`),
    KEY `idx_vet_time` (`vet_id`, `start_time`),
    KEY `idx_tenant` (`tenant_id`),
    CONSTRAINT `chk_remain` CHECK (`remain_num` >= 0 AND `remain_num` <= `total_num`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='排班号源';

CREATE TABLE IF NOT EXISTS `appt_appointments` (
    `id`            BIGINT      NOT NULL AUTO_INCREMENT,
    `appointment_no` VARCHAR(32) NOT NULL COMMENT '业务单号',
    `pet_id`        BIGINT      NOT NULL,
    `owner_id`      BIGINT      NOT NULL,
    `vet_id`        BIGINT      NOT NULL,
    `schedule_id`   BIGINT      NOT NULL,
    `tenant_id`     VARCHAR(16) NOT NULL,
    `status`        VARCHAR(24) NOT NULL COMMENT 'PENDING_PAY/PAID/CHECKED_IN/IN_PROGRESS/DONE/CANCELLED',
    `triage_result` VARCHAR(64)  DEFAULT NULL COMMENT '智能分诊结果',
    `created_at`    DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `paid_at`       DATETIME    DEFAULT NULL,
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_no` (`appointment_no`),
    UNIQUE KEY `uk_pet_schedule` (`pet_id`, `schedule_id`) COMMENT '同一宠物同一号源只能约一次',
    KEY `idx_owner_status` (`owner_id`, `status`),
    KEY `idx_schedule` (`schedule_id`),
    KEY `idx_tenant` (`tenant_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='预约单';

CREATE TABLE IF NOT EXISTS `appt_triage_records` (
    `id`            BIGINT      NOT NULL AUTO_INCREMENT,
    `tenant_id`     VARCHAR(16) NOT NULL,
    `appointment_id` BIGINT     NOT NULL,
    `symptom`       VARCHAR(512) NOT NULL COMMENT '症状描述',
    `department`    VARCHAR(32) NOT NULL COMMENT '推荐科室',
    `confidence`    DECIMAL(3,2) DEFAULT NULL,
    `created_at`    DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    KEY `idx_appointment` (`appointment_id`),
    KEY `idx_tenant` (`tenant_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='智能分诊记录';

-- ============ record 模块 ============
CREATE TABLE IF NOT EXISTS `record_medical_records` (
    `id`              BIGINT        NOT NULL AUTO_INCREMENT,
    `appointment_id`  BIGINT        NOT NULL,
    `pet_id`          BIGINT        NOT NULL,
    `vet_id`          BIGINT        NOT NULL,
    `tenant_id`       VARCHAR(16)   NOT NULL,
    `chief_complaint` VARBINARY(2048) NOT NULL COMMENT '主诉·密文',
    `diagnosis`       VARBINARY(2048) NOT NULL COMMENT '诊断·密文',
    `prescription`    VARBINARY(4096) NOT NULL COMMENT '处方·密文',
    `enc_key_version` SMALLINT      NOT NULL DEFAULT 1 COMMENT '密钥版本',
    `iv`              VARBINARY(16) DEFAULT NULL COMMENT 'GCM 随机 IV（兼容旧数据，历史行为可能为空）',
    `created_at`      DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `updated_at`      DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_appointment` (`appointment_id`),
    KEY `idx_pet_time` (`pet_id`, `created_at`),
    KEY `idx_tenant` (`tenant_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='电子病历（敏感字段密文）';

CREATE TABLE IF NOT EXISTS `record_prescriptions` (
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

CREATE TABLE IF NOT EXISTS `record_lab_reports` (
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

CREATE TABLE IF NOT EXISTS `record_audit_log` (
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

CREATE TABLE IF NOT EXISTS `record_follow_up_plans` (
    `id`            BIGINT        NOT NULL AUTO_INCREMENT,
    `tenant_id`     VARCHAR(16)   NOT NULL,
    `record_id`     BIGINT        DEFAULT NULL COMMENT '关联病历 ID（可空）',
    `pet_id`        BIGINT        NOT NULL,
    `vet_id`        BIGINT        NOT NULL,
    `type`          VARCHAR(16)   NOT NULL COMMENT 'REVISIT 复诊 / VACCINE 接种 / REVIEW 复查',
    `title`         VARCHAR(128)  NOT NULL COMMENT '计划标题',
    `content`       VARCHAR(1024) DEFAULT NULL COMMENT '计划说明',
    `planned_date`  DATE          NOT NULL COMMENT '计划日期',
    `status`        VARCHAR(16)   NOT NULL DEFAULT 'PENDING' COMMENT 'PENDING/DONE/CANCELLED',
    `created_at`    DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `updated_at`    DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    KEY `idx_pet_status` (`pet_id`, `status`),
    KEY `idx_vet` (`vet_id`),
    KEY `idx_tenant` (`tenant_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='随访计划';
