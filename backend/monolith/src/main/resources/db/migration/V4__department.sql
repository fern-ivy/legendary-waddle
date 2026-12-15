-- =====================================================
-- 科室维度：医生与药品增加「所属科室」字段
-- 库：petclinic_db
-- 说明：医院端按科室分组管理医生与药品。
-- =====================================================

-- 1. 医生表加 department
ALTER TABLE `vet_vets`
    ADD COLUMN `department` VARCHAR(32) DEFAULT NULL COMMENT '所属科室：内科/外科/皮肤科/影像科/口腔科/眼科/骨科/传染病科' AFTER `license_no`;

-- 2. 药品表加 department
ALTER TABLE `pharmacy_drugs`
    ADD COLUMN `department` VARCHAR(32) DEFAULT NULL COMMENT '所属科室：内科/外科/皮肤科/影像科/口腔科/眼科/骨科/传染病科/药房' AFTER `category`;

-- 3. 回填医生科室（按专长取第一个作为主科室）
UPDATE `vet_vets` v
SET v.`department` = (
    SELECT s.`specialty`
    FROM `vet_vet_specialties` s
    WHERE s.`vet_id` = v.`id` AND s.`tenant_id` = v.`tenant_id`
    ORDER BY s.`id`
    LIMIT 1
)
WHERE v.`deleted` = 0 AND v.`department` IS NULL;

-- 4. 回填药品科室（按分类映射到临床科室；无法归类的归入「药房」）
UPDATE `pharmacy_drugs`
SET `department` = CASE
    WHEN `category` IN ('抗生素', '抗过敏', '抗炎', '消化系统') THEN '内科'
    WHEN `category` = '驱虫药' THEN '内科'
    WHEN `category` = '疫苗' THEN '传染病科'
    WHEN `category` = '皮肤外用药' THEN '皮肤科'
    WHEN `category` IN ('输液', '营养保健') THEN '药房'
    ELSE '药房'
END
WHERE `deleted` = 0 AND `department` IS NULL;
