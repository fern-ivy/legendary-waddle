-- =====================================================
-- pet-service 库初始化：宠物档案、疫苗记录、健康时间线
-- 库：petclinic_pet_db
-- =====================================================

CREATE TABLE IF NOT EXISTS `pets` (
    `id`          BIGINT       NOT NULL AUTO_INCREMENT,
    `tenant_id`   VARCHAR(16)  NOT NULL,
    `owner_id`    BIGINT       NOT NULL COMMENT '主人ID',
    `name`        VARCHAR(64)  NOT NULL COMMENT '宠物名',
    `species`     VARCHAR(32)  NOT NULL COMMENT '犬/猫/其他',
    `breed`       VARCHAR(64)  DEFAULT NULL COMMENT '品种',
    `gender`      VARCHAR(8)   DEFAULT NULL COMMENT 'M/F',
    `birth_date`  DATE         DEFAULT NULL,
    `weight_kg`   DECIMAL(5,2) DEFAULT NULL,
    `avatar_url`  VARCHAR(255) DEFAULT NULL,
    `deleted`     TINYINT      NOT NULL DEFAULT 0,
    `created_at`  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `updated_at`  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    KEY `idx_owner` (`owner_id`),
    KEY `idx_tenant` (`tenant_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='宠物档案';

CREATE TABLE IF NOT EXISTS `vaccinations` (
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

CREATE TABLE IF NOT EXISTS `pet_timeline` (
    `id`          BIGINT       NOT NULL AUTO_INCREMENT,
    `tenant_id`   VARCHAR(16)  NOT NULL,
    `pet_id`      BIGINT       NOT NULL,
    `event_type`  VARCHAR(32)  NOT NULL COMMENT 'APPOINTMENT/RECORD/VACCINATION/...',
    `event_title` VARCHAR(128) NOT NULL,
    `event_at`    DATETIME     NOT NULL,
    `ref_id`      BIGINT       DEFAULT NULL COMMENT '关联业务ID（跨服务冗余读模型）',
    `created_at`  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    KEY `idx_pet_time` (`pet_id`, `event_at`),
    KEY `idx_tenant` (`tenant_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='健康时间线（CQRS 读模型冗余表）';
