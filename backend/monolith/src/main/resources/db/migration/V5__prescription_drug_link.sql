-- =====================================================
-- 处方明细关联药品：增加 drug_id 与出库数量 quantity
-- 库：petclinic_db
-- 说明：医生开方时从药品档案选药，处方明细关联 pharmacy_drugs.id，
--       并在病历保存时按 quantity 扣减对应药品库存。
-- =====================================================

-- 1. 处方明细表加 drug_id（关联药品，历史数据为 NULL）
ALTER TABLE `record_prescriptions`
    ADD COLUMN `drug_id` BIGINT DEFAULT NULL COMMENT '关联药品 ID（pharmacy_drugs.id），历史数据为 NULL' AFTER `record_id`;

-- 2. 处方明细表加 quantity（出库数量）
ALTER TABLE `record_prescriptions`
    ADD COLUMN `quantity` INT DEFAULT NULL COMMENT '出库数量（关联药品后扣减库存用）' AFTER `usage`;
