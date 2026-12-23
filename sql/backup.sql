-- =====================================================================
-- 文件名称: backup.sql
-- 用    途: 数据库备份、恢复与校验命令说明（在终端命令行执行，非 SQL 语句）
-- 执行顺序: 按需执行
-- =====================================================================

-- 1. 逻辑全量备份（含表结构、数据、存储过程、触发器、视图）
-- 在终端执行：
-- mysqldump -h 47.96.110.22 -P 3306 -u root -p \
--   --single-transaction --routines --triggers --events \
--   --default-character-set=utf8mb4 \
--   --databases community_parking > community_parking_backup_20261223.sql

-- 2. 仅备份表结构（用于迁移或归档 DDL）
-- mysqldump -h 47.96.110.22 -P 3306 -u root -p \
--   --no-data --routines --triggers \
--   community_parking > community_parking_schema_only.sql

-- 3. 恢复演练（先创建空库或在测试库中执行导入）
-- mysql -h 47.96.110.22 -P 3306 -u root -p \
--   --default-character-set=utf8mb4 < community_parking_backup_20261223.sql

-- 4. 恢复后一致性校验 SQL
USE `community_parking`;
SELECT 'sys_user' AS table_name, COUNT(*) AS row_count FROM sys_user
UNION ALL SELECT 'parking_zone', COUNT(*) FROM parking_zone
UNION ALL SELECT 'vehicle', COUNT(*) FROM vehicle
UNION ALL SELECT 'parking_space', COUNT(*) FROM parking_space
UNION ALL SELECT 'parking_application', COUNT(*) FROM parking_application
UNION ALL SELECT 'parking_allocation_log', COUNT(*) FROM parking_allocation_log;

SHOW FULL TABLES WHERE Table_type = 'VIEW';
SHOW PROCEDURE STATUS WHERE Db = 'community_parking';
SHOW TRIGGERS FROM `community_parking`;
