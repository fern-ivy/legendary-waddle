-- ==================================================================
-- V7: 修复「取消预约后无法再次预约同一号源」
--
-- 旧唯一索引 uk_pet_schedule(pet_id, schedule_id) 不区分状态，
-- 取消(CANCELLED)/超时/完成(DONE)的单仍占用防重键，导致重新预约被拒。
--
-- 方案：新增可空列 active_key ——
--   有效单（PENDING_PAY/PAID）active_key = schedule_id
--   无效单（CANCELLED/DONE 等）active_key = NULL
--   MySQL 唯一索引对 NULL 不去重，多个 NULL 可共存
-- 唯一索引重建为 uk_pet_active(pet_id, active_key)，
-- 同一宠物同一号源同时最多一张有效单的保护不变。
-- ==================================================================

ALTER TABLE appt_appointments
    ADD COLUMN active_key BIGINT NULL COMMENT '防重键：有效单=schedule_id，取消/完成后置NULL' AFTER schedule_id;

-- 回填：现有有效单占用防重键
UPDATE appt_appointments SET active_key = schedule_id WHERE status IN ('PENDING_PAY', 'PAID');

ALTER TABLE appt_appointments DROP INDEX uk_pet_schedule;
ALTER TABLE appt_appointments ADD UNIQUE KEY uk_pet_active (pet_id, active_key);
