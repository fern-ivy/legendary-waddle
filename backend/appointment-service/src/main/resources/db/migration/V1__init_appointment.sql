-- =====================================================
-- appointment-service 库初始化：排班、预约、分诊记录
-- 库：petclinic_appointment_db
-- =====================================================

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

CREATE TABLE IF NOT EXISTS `appointments` (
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

CREATE TABLE IF NOT EXISTS `triage_records` (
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
