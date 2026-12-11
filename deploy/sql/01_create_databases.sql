-- =====================================================
-- MySQL 初始化：一次性创建 5 个业务库
-- 挂载到 /docker-entrypoint-initdb.d，容器首次启动自动执行
-- =====================================================
CREATE DATABASE IF NOT EXISTS `petclinic_user_db`        DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE DATABASE IF NOT EXISTS `petclinic_pet_db`         DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE DATABASE IF NOT EXISTS `petclinic_vet_db`         DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE DATABASE IF NOT EXISTS `petclinic_appointment_db` DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE DATABASE IF NOT EXISTS `petclinic_record_db`      DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
