-- V12：补录预约 87（用户 111111 于 12-15 17:24 通过界面预约，V11 快照导出之后产生，
-- 未进任何迁移导致同伴拉取后医院端"待接诊"看不到该记录）。
-- 幂等设计：INSERT IGNORE + 号源扣减带余量守卫，重复执行不会重复扣。

INSERT IGNORE INTO `appt_appointments`
    (`id`, `appointment_no`, `pet_id`, `owner_id`, `vet_id`, `schedule_id`, `active_key`, `tenant_id`, `status`, `triage_result`, `created_at`, `paid_at`)
VALUES
    (87, 'AP1797326696529001E534E', 4, 4, 2, 343, 343, 't001', 'PAID', NULL, '2026-12-15 17:24:57', '2026-12-15 17:25:00');

-- schedule 343（12-17 11:00 张伟）：迁移基线余量为 5，预约 87 已占用 1 个；
-- 仅当余量仍为 5（即从未计入该预约）时扣减，避免本地重复执行多扣
UPDATE `appt_schedule`
SET `remain_num` = `remain_num` - 1, `version` = `version` + 1
WHERE `id` = 343 AND `remain_num` = 5;

-- 注意：若在新生环境在线约号，需先预热 Redis：
--   SET stock:schedule:343 4 EX 7200
--   SET stock:schedule:343:max 5 EX 7200
