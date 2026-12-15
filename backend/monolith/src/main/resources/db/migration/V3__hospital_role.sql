-- =====================================================
-- 医院端：新增 HOSPITAL 角色（医院账号）
-- 库：petclinic_db
-- 说明：HOSPITAL 账号登录医院端后，可查看本院医生信息、
--       负责病例统计、排班/出诊情况、开药/处方统计等。
-- =====================================================

-- 1. 角色字典补 HOSPITAL
INSERT INTO `user_roles` (`code`, `name`) VALUES
    ('HOSPITAL', '医院')
ON DUPLICATE KEY UPDATE `name` = VALUES(`name`);
