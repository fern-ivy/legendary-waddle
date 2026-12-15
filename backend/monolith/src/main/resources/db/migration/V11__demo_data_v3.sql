-- ==================================================================
-- V11: 演示数据 V3 —— 清理早期测试账号，新增主顾与周三/四/五预约
-- 幂等设计：DELETE 天然幂等；INSERT IGNORE 显式 ID，依赖 V6/V8 账号、V10 号源
-- 注意：号源 Redis 键（stock:schedule:{id} / :max）需按 remain_num 预热后才能线上约号
-- ==================================================================

SET NAMES utf8mb4;

-- 1. 彻底删除早期测试账号（testowner/vetuser1 及其全部关联数据）
DELETE FROM `appt_appointments` WHERE `owner_id` IN (SELECT t.owner_id FROM (SELECT `id` AS owner_id FROM `user_users` WHERE `username` IN ('testowner','vetuser1')) t);
DELETE FROM `pet_pets` WHERE `owner_id` IN (SELECT t.owner_id FROM (SELECT `id` AS owner_id FROM `user_users` WHERE `username` IN ('testowner','vetuser1')) t);
DELETE FROM `vet_vets` WHERE `user_id` IN (SELECT t.uid FROM (SELECT `id` AS uid FROM `user_users` WHERE `username` IN ('testowner','vetuser1')) t);
DELETE FROM `user_user_roles` WHERE `user_id` IN (SELECT t.uid FROM (SELECT `id` AS uid FROM `user_users` WHERE `username` IN ('testowner','vetuser1')) t);
DELETE FROM `user_users` WHERE `username` IN ('testowner','vetuser1');

-- 2. 新增 3 个主人账号（密码 111111）
INSERT IGNORE INTO `user_users` (`id`, `tenant_id`, `username`, `password_hash`, `phone`, `real_name`, `role`, `status`, `created_at`, `updated_at`) VALUES
(28,'t001','heyuxin','$2a$10$VwFjFTlXG.0wu9gEWqIgf.qbm.a6lBJr/AsIlg7UBRiiW62bzWRLG','13800001001','何雨欣','OWNER',1,'2026-12-14 23:59:48','2026-12-14 23:59:48'),
(29,'t001','luozhiming','$2a$10$VwFjFTlXG.0wu9gEWqIgf.qbm.a6lBJr/AsIlg7UBRiiW62bzWRLG','13800001002','罗志明','OWNER',1,'2026-12-14 23:59:48','2026-12-14 23:59:48'),
(30,'t001','tangxiaoya','$2a$10$VwFjFTlXG.0wu9gEWqIgf.qbm.a6lBJr/AsIlg7UBRiiW62bzWRLG','13800001003','唐小雅','OWNER',1,'2026-12-14 23:59:48','2026-12-14 23:59:48');

-- 3. 新增 5 只宠物
INSERT IGNORE INTO `pet_pets` (`id`, `tenant_id`, `owner_id`, `name`, `species`, `breed`, `gender`, `birth_date`, `weight_kg`, `created_at`, `updated_at`) VALUES
(17,'t001',28,'豆豆','犬','金毛','M','2025-03-10',18.50,'2026-12-14 23:59:48','2026-12-14 23:59:48'),
(18,'t001',28,'糯米','猫','英短','F','2024-06-20',4.20,'2026-12-14 23:59:48','2026-12-14 23:59:48'),
(19,'t001',29,'大壮','犬','哈士奇','M','2023-11-05',25.00,'2026-12-14 23:59:48','2026-12-14 23:59:48'),
(20,'t001',30,'雪球','猫','布偶','F','2024-02-15',4.80,'2026-12-14 23:59:48','2026-12-14 23:59:48'),
(21,'t001',30,'布丁','犬','柯基','M','2025-08-01',10.50,'2026-12-14 23:59:48','2026-12-14 23:59:48');

-- 4. 号源余量扣减（仅当对应预约不存在时执行，避免重复扣减）
UPDATE `appt_schedule` s
   SET s.`remain_num` = s.`remain_num` - 1
 WHERE s.`id` IN (338,400,522,585,466,648)
   AND NOT EXISTS (SELECT 1 FROM `appt_appointments` a
                    WHERE a.`schedule_id` = s.`id`
                      AND a.`appointment_no` IN ('AP20261214100001A1','AP20261214100002B2','AP20261214100003C3','AP20261214100004D4','AP20261214100005E5','AP20261214100006F6'));

-- 5. 新增 6 条预约（周三 12-16 / 周四 12-17 / 周五 12-18，PAID×3 + PENDING_PAY×3）
INSERT IGNORE INTO `appt_appointments` (`id`, `appointment_no`, `pet_id`, `owner_id`, `vet_id`, `schedule_id`, `tenant_id`, `status`, `created_at`, `paid_at`) VALUES
(81,'AP20261214100001A1',17,28,2,338,'t001','PAID','2026-12-14 23:59:48','2026-12-14 23:59:48'),
(82,'AP20261214100002B2',18,28,3,400,'t001','PENDING_PAY','2026-12-14 23:59:48',NULL),
(83,'AP20261214100003C3',19,29,5,522,'t001','PAID','2026-12-14 23:59:48','2026-12-14 23:59:48'),
(84,'AP20261214100004D4',20,30,6,585,'t001','PENDING_PAY','2026-12-14 23:59:48',NULL),
(85,'AP20261214100005E5',21,30,4,466,'t001','PAID','2026-12-14 23:59:48','2026-12-14 23:59:48'),
(86,'AP20261214100006F6',17,28,7,648,'t001','PENDING_PAY','2026-12-14 23:59:48',NULL);
