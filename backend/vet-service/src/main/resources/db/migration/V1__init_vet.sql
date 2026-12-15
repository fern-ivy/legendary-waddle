-- =====================================================
-- vet-service 库初始化：医生、专长、排班号源
-- 库：petclinic_vet_db
-- =====================================================

CREATE TABLE IF NOT EXISTS `vets` (
    `id`          BIGINT       NOT NULL AUTO_INCREMENT,
    `tenant_id`   VARCHAR(16)  NOT NULL,
    `user_id`     BIGINT       NOT NULL COMMENT '关联 user-service 账号',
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

CREATE TABLE IF NOT EXISTS `vet_specialties` (
    `id`          BIGINT       NOT NULL AUTO_INCREMENT,
    `tenant_id`   VARCHAR(16)  NOT NULL,
    `vet_id`      BIGINT       NOT NULL,
    `specialty`   VARCHAR(64)  NOT NULL COMMENT '内科/外科/皮肤科/影像科',
    PRIMARY KEY (`id`),
    KEY `idx_vet` (`vet_id`),
    KEY `idx_tenant` (`tenant_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='医生专长';

-- 排班号源表（防超卖核心，字段对齐落地方案 6.2）
CREATE TABLE IF NOT EXISTS `schedule` (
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
