-- =====================================================
-- 药房模块：药品档案 + 库存管理
-- 库：petclinic_db
-- 表名前缀：pharmacy_
-- =====================================================

-- 药品档案表
CREATE TABLE IF NOT EXISTS `pharmacy_drugs` (
    `id`            BIGINT        NOT NULL AUTO_INCREMENT,
    `tenant_id`     VARCHAR(16)   NOT NULL COMMENT '租户ID（行级隔离）',
    `drug_name`     VARCHAR(128)  NOT NULL COMMENT '药品通用名',
    `spec`          VARCHAR(64)   DEFAULT NULL COMMENT '规格，如 250mg*30片',
    `manufacturer`  VARCHAR(128)  DEFAULT NULL COMMENT '生产厂家',
    `approval_no`   VARCHAR(64)   DEFAULT NULL COMMENT '批准文号',
    `category`      VARCHAR(32)   DEFAULT NULL COMMENT '分类：抗生素/驱虫/疫苗/其他',
    `unit`          VARCHAR(16)   NOT NULL DEFAULT '盒' COMMENT '计量单位',
    `price`         DECIMAL(10,2) DEFAULT NULL COMMENT '零售单价',
    `stock`         INT           NOT NULL DEFAULT 0 COMMENT '当前库存量',
    `warning_stock` INT           NOT NULL DEFAULT 10 COMMENT '库存预警阈值',
    `remark`        VARCHAR(255)  DEFAULT NULL,
    `deleted`       TINYINT       NOT NULL DEFAULT 0 COMMENT '逻辑删除',
    `created_at`    DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `updated_at`    DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    KEY `idx_name` (`drug_name`),
    KEY `idx_tenant` (`tenant_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='药品档案';

-- 库存流水表（入库/出库审计）
CREATE TABLE IF NOT EXISTS `pharmacy_stock_logs` (
    `id`            BIGINT        NOT NULL AUTO_INCREMENT,
    `tenant_id`     VARCHAR(16)   NOT NULL,
    `drug_id`       BIGINT        NOT NULL COMMENT '药品ID',
    `type`          VARCHAR(16)   NOT NULL COMMENT 'IN 入库 / OUT 出库',
    `quantity`      INT           NOT NULL COMMENT '变动数量（正数）',
    `before_stock`  INT           NOT NULL COMMENT '变动前库存',
    `after_stock`   INT           NOT NULL COMMENT '变动后库存',
    `reason`        VARCHAR(64)   DEFAULT NULL COMMENT '原因：采购入库/销售出库/盘盈盘亏等',
    `operator_id`   BIGINT        DEFAULT NULL COMMENT '操作人用户ID',
    `created_at`    DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    KEY `idx_drug` (`drug_id`),
    KEY `idx_tenant_time` (`tenant_id`, `created_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='库存流水';
