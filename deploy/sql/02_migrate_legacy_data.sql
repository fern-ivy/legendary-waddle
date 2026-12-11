-- =====================================================
-- 旧数据迁移：微服务 5 库  →  单体单库 petclinic_db
--
-- 前提：
--   1) 目标库 petclinic_db 已存在（未存在先执行：
--      CREATE DATABASE IF NOT EXISTS `petclinic_db` DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
--      ）
--   2) 已启动过一次单体应用（或等价执行了 db/migration/V1__init_monolith.sql），表结构已建好
--   3) 旧库仍在本机：petclinic_user_db / petclinic_pet_db / petclinic_vet_db /
--      petclinic_appointment_db / petclinic_record_db
--
-- 说明：
--   * 全部使用 INSERT IGNORE，可重复执行；主键 ID 原样保留，避免预约/病历关联错乱
--   * 执行方式（本机 docker 里的 MySQL）：
--       docker exec -i petclinic-mysql mysql -uroot -proot123 petclinic_db < 02_migrate_legacy_data.sql
-- =====================================================
SET NAMES utf8mb4;

-- ---------- user ----------
INSERT IGNORE INTO user_users
    (id, tenant_id, username, password_hash, phone, real_name, role, status, deleted, created_at, updated_at)
SELECT id, tenant_id, username, password_hash, phone, real_name, role, status, deleted, created_at, updated_at
FROM petclinic_user_db.users;

INSERT IGNORE INTO user_roles (code, name)
SELECT code, name FROM petclinic_user_db.roles;

INSERT IGNORE INTO user_user_roles (id, user_id, role_code)
SELECT id, user_id, role_code FROM petclinic_user_db.user_roles;

-- ---------- pet ----------
INSERT IGNORE INTO pet_pets
    (id, tenant_id, owner_id, name, species, breed, gender, birth_date, weight_kg, avatar_url,
     deleted, created_at, updated_at)
SELECT id, tenant_id, owner_id, name, species, breed, gender, birth_date, weight_kg, avatar_url,
       deleted, created_at, updated_at
FROM petclinic_pet_db.pets;

INSERT IGNORE INTO pet_vaccinations
    (id, tenant_id, pet_id, vaccine_name, inoculated_at, next_due_at, vet_id, remark, created_at)
SELECT id, tenant_id, pet_id, vaccine_name, inoculated_at, next_due_at, vet_id, remark, created_at
FROM petclinic_pet_db.vaccinations;

INSERT IGNORE INTO pet_pet_timeline
    (id, tenant_id, pet_id, event_type, event_title, event_at, ref_id, created_at)
SELECT id, tenant_id, pet_id, event_type, event_title, event_at, ref_id, created_at
FROM petclinic_pet_db.pet_timeline;

-- ---------- vet ----------
INSERT IGNORE INTO vet_vets
    (id, tenant_id, user_id, real_name, title, license_no, avatar_url, deleted, created_at, updated_at)
SELECT id, tenant_id, user_id, real_name, title, license_no, avatar_url, deleted, created_at, updated_at
FROM petclinic_vet_db.vets;

INSERT IGNORE INTO vet_vet_specialties
    (id, tenant_id, vet_id, specialty)
SELECT id, tenant_id, vet_id, specialty FROM petclinic_vet_db.vet_specialties;

-- ---------- appointment（旧 vet 库的 schedule 表无代码引用，已废弃；以 appointment 库为准） ----------
INSERT IGNORE INTO appt_schedule
    (id, vet_id, tenant_id, start_time, end_time, total_num, remain_num, version, status, created_at)
SELECT id, vet_id, tenant_id, start_time, end_time, total_num, remain_num, version, status, created_at
FROM petclinic_appointment_db.schedule;

INSERT IGNORE INTO appt_appointments
    (id, appointment_no, pet_id, owner_id, vet_id, schedule_id, tenant_id, status,
     triage_result, created_at, paid_at)
SELECT id, appointment_no, pet_id, owner_id, vet_id, schedule_id, tenant_id, status,
       triage_result, created_at, paid_at
FROM petclinic_appointment_db.appointments;

INSERT IGNORE INTO appt_triage_records
    (id, tenant_id, appointment_id, symptom, department, confidence, created_at)
SELECT id, tenant_id, appointment_id, symptom, department, confidence, created_at
FROM petclinic_appointment_db.triage_records;

-- ---------- record ----------
INSERT IGNORE INTO record_medical_records
    (id, appointment_id, pet_id, vet_id, tenant_id, chief_complaint, diagnosis, prescription,
     enc_key_version, iv, created_at, updated_at)
SELECT id, appointment_id, pet_id, vet_id, tenant_id, chief_complaint, diagnosis, prescription,
       enc_key_version, iv, created_at, updated_at
FROM petclinic_record_db.medical_records;

INSERT IGNORE INTO record_prescriptions
    (id, tenant_id, record_id, drug_name, dosage, `usage`, created_at)
SELECT id, tenant_id, record_id, drug_name, dosage, `usage`, created_at
FROM petclinic_record_db.prescriptions;

INSERT IGNORE INTO record_lab_reports
    (id, tenant_id, pet_id, report_type, content, attachment_url, created_at)
SELECT id, tenant_id, pet_id, report_type, content, attachment_url, created_at
FROM petclinic_record_db.lab_reports;

INSERT IGNORE INTO record_audit_log
    (id, tenant_id, operator_id, operator_role, action, resource, before_digest, after_digest,
     client_ip, created_at)
SELECT id, tenant_id, operator_id, operator_role, action, resource, before_digest, after_digest,
       client_ip, created_at
FROM petclinic_record_db.audit_log;

INSERT IGNORE INTO record_follow_up_plans
    (id, tenant_id, record_id, pet_id, vet_id, type, title, content, planned_date, status,
     created_at, updated_at)
SELECT id, tenant_id, record_id, pet_id, vet_id, type, title, content, planned_date, status,
       created_at, updated_at
FROM petclinic_record_db.follow_up_plans;

-- ---------- 迁移结果核对 ----------
SELECT 'user_users'            AS table_name, COUNT(*) AS rows_now FROM user_users
UNION ALL SELECT 'pet_pets',            COUNT(*) FROM pet_pets
UNION ALL SELECT 'vet_vets',            COUNT(*) FROM vet_vets
UNION ALL SELECT 'appt_schedule',       COUNT(*) FROM appt_schedule
UNION ALL SELECT 'appt_appointments',   COUNT(*) FROM appt_appointments
UNION ALL SELECT 'record_medical_records', COUNT(*) FROM record_medical_records
UNION ALL SELECT 'record_prescriptions',   COUNT(*) FROM record_prescriptions;
