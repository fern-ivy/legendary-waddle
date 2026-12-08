-- =====================================================
-- 随访计划：复诊提醒 / 疫苗接种 / 复查计划
-- 关联病历（record_id 可空），医生开、主人查
-- =====================================================

CREATE TABLE IF NOT EXISTS `follow_up_plans` (
    `id`            BIGINT        NOT NULL AUTO_INCREMENT,
    `tenant_id`     VARCHAR(16)   NOT NULL,
    `record_id`     BIGINT        DEFAULT NULL COMMENT '关联病历 ID（可空）',
    `pet_id`        BIGINT        NOT NULL,
    `vet_id`        BIGINT        NOT NULL,
    `type`          VARCHAR(16)   NOT NULL COMMENT 'REVISIT 复诊 / VACCINE 接种 / REVIEW 复查',
    `title`         VARCHAR(128)  NOT NULL COMMENT '计划标题',
    `content`       VARCHAR(1024) DEFAULT NULL COMMENT '计划说明',
    `planned_date`  DATE          NOT NULL COMMENT '计划日期',
    `status`        VARCHAR(16)   NOT NULL DEFAULT 'PENDING' COMMENT 'PENDING 待执行 / DONE 已完成 / CANCELLED 已取消',
    `created_at`    DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `updated_at`    DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    KEY `idx_pet_status` (`pet_id`, `status`),
    KEY `idx_vet` (`vet_id`),
    KEY `idx_tenant` (`tenant_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='随访计划';
