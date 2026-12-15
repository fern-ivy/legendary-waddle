-- V15：补录 12-15 晚间界面上产生的数据（未进任何迁移，同伴拉取后缺失）：
--   1) 预约 127/128/129（111111 当晚约号，PAID）
--   2) 病历 49/50 及处方明细 85/86（诊断字段按 V9 同款 AES-256-GCM 零密钥加密，Base64(IV||密文)）
--   3) 随访计划 10（关联病历 50，复诊皮肤情况）
--   4) 库存流水 117/118 与药品库存校正（与本地实际库存对齐）
-- 幂等设计：全部 INSERT IGNORE + 显式 ID；库存扣减带余量守卫，重复执行不会多扣。

-- 1. 预约 127-129
INSERT IGNORE INTO `appt_appointments`
    (`id`, `appointment_no`, `pet_id`, `owner_id`, `vet_id`, `schedule_id`, `active_key`, `tenant_id`, `status`, `triage_result`, `created_at`, `paid_at`) VALUES
(127, 'AP1797347138578027035C9', 4, 4, 2, 339, 339, 't001', 'PAID', NULL, '2026-12-15 23:05:39', '2026-12-15 23:05:55'),
(128, 'AP179734714577900036DCA', 2, 4, 6, 580, 580, 't001', 'PAID', NULL, '2026-12-15 23:05:46', '2026-12-15 23:05:51'),
(129, 'AP1797347293555AE1A178C', 3, 4, 2, 339, 339, 't001', 'PAID', NULL, '2026-12-15 23:08:14', '2026-12-15 23:08:18');

-- 号源扣减（迁移基线：339=4、580=5；各被占用一次，339 被占用两次），仅当余量仍为基线值时扣减
UPDATE `appt_schedule` SET `remain_num` = `remain_num` - 2, `version` = `version` + 1
WHERE `id` = 339 AND `remain_num` = 4;
UPDATE `appt_schedule` SET `remain_num` = `remain_num` - 1, `version` = `version` + 1
WHERE `id` = 580 AND `remain_num` = 5;

-- 2. 病历 49/50（chief_complaint / diagnosis / prescription 均为 Base64(IV||AES-256-GCM 密文)，密钥为开发默认零密钥）
INSERT IGNORE INTO `record_medical_records`
    (`id`, `appointment_id`, `pet_id`, `vet_id`, `tenant_id`, `chief_complaint`, `diagnosis`, `prescription`, `enc_key_version`, `iv`, `created_at`, `updated_at`) VALUES
(49, 36, 4, 2, 't001', _binary 'V8inAeHqXYDLwIzDaoHQiq3QDiRfAGQVQd2ZAG087Jc5EoX3f1us/uq+MwRxZC5TfFWeRA==', _binary 'egMBGHxgUAYYqyX+H0jeuFdVgC60UPIghIZbk8C06kj67Xd3sg==', _binary 'Gwv+MMyhuumEv/g/TNtalad4FvhgIlHxuN9a+A==', 1, NULL, '2026-12-15 22:03:47', '2026-12-15 22:03:47'),
(50, 42, 2, 6, 't001', _binary 'lznPhLW4YKgZjWEw7G/pG8N09KSbluZOAnySOmNJxF8RurrMovOqfnA02Hqf9uMNjFCXyA==', _binary '/TaLZ6N+aO5fjBcn6ii5aMfL2G9MKbYPhBW3oVcsjOTsuL9czld37kVfT2ojzg==', _binary 'HCOtto/lJwQtsfJWjZfr0o5hg1PH8Oq+8mkuVg==', 1, NULL, '2026-12-15 23:10:34', '2026-12-15 23:10:34');

-- 处方明细（伴随病历创建时已扣库存）
INSERT IGNORE INTO `record_prescriptions`
    (`id`, `tenant_id`, `record_id`, `drug_id`, `drug_name`, `dosage`, `usage`, `quantity`, `created_at`) VALUES
(85, 't001', 49, 40, '益生菌调理粉', '100g', '', 1, '2026-12-15 22:03:47'),
(86, 't001', 50, 36, '皮特芬皮肤喷剂', '250mg', '每日两次', 5, '2026-12-15 23:10:34');

-- 3. 随访计划 10（病历 50 的复诊计划）
INSERT IGNORE INTO `record_follow_up_plans`
    (`id`, `tenant_id`, `record_id`, `pet_id`, `vet_id`, `type`, `title`, `content`, `planned_date`, `status`, `created_at`, `updated_at`) VALUES
(10, 't001', 50, 2, 6, 'REVISIT', '复诊皮肤情况', '', '2026-12-16', 'PENDING', '2026-12-15 23:10:34', '2026-12-15 23:10:34');

-- 4. 库存流水 117/118（与本地一致）
INSERT IGNORE INTO `pharmacy_stock_logs`
    (`id`, `tenant_id`, `drug_id`, `type`, `quantity`, `before_stock`, `after_stock`, `reason`, `operator_id`, `created_at`) VALUES
(117, 't001', 40, 'OUT', 1, 32, 31, '医生开方出库（病历 #49）', 3, '2026-12-15 22:03:47'),
(118, 't001', 36, 'OUT', 5, 6, 1, '医生开方出库（病历 #50）', 3, '2026-12-15 23:10:34');

-- 药品库存校正（迁移基线：36=8、40=36；对齐本地实际值 1 / 31），仅当仍为基线值时更新
UPDATE `pharmacy_drugs` SET `stock` = 1, `updated_at` = '2026-12-15 23:10:34'
WHERE `id` = 36 AND `stock` = 8;
UPDATE `pharmacy_drugs` SET `stock` = 31, `updated_at` = '2026-12-15 22:03:47'
WHERE `id` = 40 AND `stock` = 36;
