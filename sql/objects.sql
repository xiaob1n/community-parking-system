-- =====================================================================
-- 文件名称: objects.sql
-- 用    途: 创建视图、扩展索引、存储过程、触发器与最小权限数据库用户
-- 执行顺序: 第 3 步（在 schema.sql 与 data.sql 之后执行）
-- 依赖关系: 依赖 schema.sql 中的 6 张核心表
-- =====================================================================

USE `community_parking`;

-- ================= 1. 视图 =================

-- 视图 1: 车位详情宽表视图（屏蔽 4 表连接复杂度，供前端与报表统一查询口径）
CREATE OR REPLACE VIEW `v_space_detail` AS
SELECT
    s.id AS space_id,
    s.space_no,
    s.zone_id,
    z.zone_code,
    z.zone_name,
    z.location_type,
    s.space_type,
    s.status,
    s.owner_id,
    u.real_name AS owner_name,
    u.phone AS owner_phone,
    CONCAT(IFNULL(u.building_no, ''), IFNULL(u.room_no, '')) AS house_no,
    s.vehicle_id,
    v.plate_no,
    v.brand_model,
    v.vehicle_type,
    s.remark,
    s.updated_at
FROM parking_space s
JOIN parking_zone z ON s.zone_id = z.id
LEFT JOIN sys_user u ON s.owner_id = u.id
LEFT JOIN vehicle v ON s.vehicle_id = v.id;

-- 视图 2: 各区域车位占用统计报表视图
CREATE OR REPLACE VIEW `v_zone_occupancy_stats` AS
SELECT
    z.id AS zone_id,
    z.zone_code,
    z.zone_name,
    z.location_type,
    COUNT(s.id) AS total_spaces,
    SUM(CASE WHEN s.status = 'AVAILABLE' THEN 1 ELSE 0 END) AS available_spaces,
    SUM(CASE WHEN s.status = 'OCCUPIED' THEN 1 ELSE 0 END) AS occupied_spaces,
    SUM(CASE WHEN s.status = 'MAINTENANCE' THEN 1 ELSE 0 END) AS maintenance_spaces,
    CASE
        WHEN COUNT(s.id) = 0 THEN 0.0
        ELSE ROUND(SUM(CASE WHEN s.status = 'OCCUPIED' THEN 1 ELSE 0 END) * 100.0 / COUNT(s.id), 1)
    END AS occupancy_rate
FROM parking_zone z
LEFT JOIN parking_space s ON z.id = s.zone_id
GROUP BY z.id, z.zone_code, z.zone_name, z.location_type
ORDER BY z.id;

-- 视图 3: 空余车位视图（贴合任务书第 64 题特色对象“视图：空余车位”）
CREATE OR REPLACE VIEW `v_available_spaces` AS
SELECT
    s.id AS space_id,
    s.space_no,
    z.zone_code,
    z.zone_name,
    z.location_type,
    s.space_type,
    s.remark,
    s.updated_at
FROM parking_space s
JOIN parking_zone z ON s.zone_id = z.id
WHERE s.status = 'AVAILABLE' AND z.status = 1
ORDER BY z.id, s.space_no;

-- ================= 2. 扩展复合索引 =================
-- 服务于业主按“申请类型 + 审批状态”筛选本人申请记录的高频查询
-- 注：重复执行前请先执行 DROP INDEX idx_parking_app_owner_type_status ON parking_application;
CREATE INDEX `idx_parking_app_owner_type_status`
    ON `parking_application` (`owner_id`, `apply_type`, `status`);

-- ================= 3. 存储过程 =================
DROP PROCEDURE IF EXISTS `p_zone_occupancy_report`;
DROP PROCEDURE IF EXISTS `p_approve_new_space`;

DELIMITER $$

-- 存储过程 1: 输出各区域车位占用统计报表（按占用率降序）
CREATE PROCEDURE `p_zone_occupancy_report`()
BEGIN
    SELECT
        zone_code AS '区域编码',
        zone_name AS '区域名称',
        CASE location_type WHEN 'UNDERGROUND' THEN '地下' ELSE '地面' END AS '位置类型',
        total_spaces AS '车位总数',
        occupied_spaces AS '已分配数',
        available_spaces AS '空闲数',
        maintenance_spaces AS '维修中',
        occupancy_rate AS '占用率(%)'
    FROM v_zone_occupancy_stats
    ORDER BY occupancy_rate DESC, total_spaces DESC;
END$$

-- 存储过程 2: 显式事务审批“新申请车位”（校验、更新车位、更新申请单、写入变更日志）
CREATE PROCEDURE `p_approve_new_space`(
    IN p_app_id BIGINT,
    IN p_space_id BIGINT,
    IN p_reviewer_id BIGINT,
    IN p_remark VARCHAR(255)
)
BEGIN
    DECLARE v_owner_id BIGINT;
    DECLARE v_new_vehicle_id BIGINT;
    DECLARE v_app_type VARCHAR(30);
    DECLARE v_app_status VARCHAR(20);
    DECLARE v_app_no VARCHAR(40);
    DECLARE v_zone_id BIGINT;
    DECLARE v_space_status VARCHAR(20);

    DECLARE EXIT HANDLER FOR SQLEXCEPTION
    BEGIN
        ROLLBACK;
        RESIGNAL;
    END;

    START TRANSACTION;

    SELECT owner_id, new_vehicle_id, apply_type, status, application_no
      INTO v_owner_id, v_new_vehicle_id, v_app_type, v_app_status, v_app_no
    FROM parking_application
    WHERE id = p_app_id
    FOR UPDATE;

    IF v_app_status IS NULL THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = '申请记录不存在';
    END IF;
    IF v_app_status <> 'PENDING' THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = '仅待审批状态的申请可执行审批';
    END IF;
    IF v_app_type <> 'NEW_SPACE' THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = '该存储过程仅用于 NEW_SPACE 新申请车位审批';
    END IF;

    SELECT zone_id, status
      INTO v_zone_id, v_space_status
    FROM parking_space
    WHERE id = p_space_id
    FOR UPDATE;

    IF v_space_status IS NULL THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = '指派的车位不存在';
    END IF;
    IF v_space_status <> 'AVAILABLE' THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = '指派的车位不是空闲状态，无法分配';
    END IF;

    UPDATE parking_space
       SET owner_id = v_owner_id,
           vehicle_id = v_new_vehicle_id,
           status = 'OCCUPIED'
     WHERE id = p_space_id;

    UPDATE parking_application
       SET target_space_id = p_space_id,
           status = 'APPROVED',
           reviewer_id = p_reviewer_id,
           review_remark = IFNULL(p_remark, '存储过程审批通过'),
           reviewed_at = NOW()
     WHERE id = p_app_id;

    INSERT INTO parking_allocation_log (
        space_id, zone_id, action_type,
        before_owner_id, after_owner_id,
        before_vehicle_id, after_vehicle_id,
        before_status, after_status,
        application_id, operator_id, remark
    ) VALUES (
        p_space_id, v_zone_id, 'ASSIGN',
        NULL, v_owner_id,
        NULL, v_new_vehicle_id,
        'AVAILABLE', 'OCCUPIED',
        p_app_id, p_reviewer_id,
        CONCAT('审批通过 ', v_app_no, '：', IFNULL(p_remark, '分配车位'))
    );

    COMMIT;
END$$

-- ================= 4. 触发器 =================
DROP TRIGGER IF EXISTS `tr_space_before_update_check`;
DROP TRIGGER IF EXISTS `tr_vehicle_before_delete_check`;

-- 触发器 1: 车位更新前完整性校验（维修状态禁止绑定业主/车辆；空闲状态禁止残留绑定）
CREATE TRIGGER `tr_space_before_update_check`
BEFORE UPDATE ON `parking_space`
FOR EACH ROW
BEGIN
    IF NEW.status = 'MAINTENANCE' AND (NEW.owner_id IS NOT NULL OR NEW.vehicle_id IS NOT NULL) THEN
        SIGNAL SQLSTATE '45000'
            SET MESSAGE_TEXT = '维修禁用状态的车位不允许绑定业主或车辆';
    END IF;
    IF NEW.status = 'AVAILABLE' AND (NEW.owner_id IS NOT NULL OR NEW.vehicle_id IS NOT NULL) THEN
        SIGNAL SQLSTATE '45000'
            SET MESSAGE_TEXT = '空闲状态的车位不得残留业主或车辆绑定信息';
    END IF;
    IF NEW.status = 'OCCUPIED' AND (NEW.owner_id IS NULL OR NEW.vehicle_id IS NULL) THEN
        SIGNAL SQLSTATE '45000'
            SET MESSAGE_TEXT = '已分配状态的车位必须同时指定业主和主车辆';
    END IF;
END$$

-- 触发器 2: 逻辑参照完整性保护——删除车辆前拦截仍绑定在车位上的车辆
CREATE TRIGGER `tr_vehicle_before_delete_check`
BEFORE DELETE ON `vehicle`
FOR EACH ROW
BEGIN
    DECLARE v_cnt INT DEFAULT 0;
    SELECT COUNT(*) INTO v_cnt FROM parking_space WHERE vehicle_id = OLD.id;
    IF v_cnt > 0 THEN
        SIGNAL SQLSTATE '45000'
            SET MESSAGE_TEXT = '该车辆当前已绑定车位，请先换车或退位后再删除';
    END IF;
END$$

DELIMITER ;

-- ================= 5. 数据库用户与最小权限授权 =================
-- 录入维护用户（应用后端服务账号，仅允许对业务库进行数据增删改查，禁止 DDL）
CREATE USER IF NOT EXISTS 'parking_app_user'@'%' IDENTIFIED BY 'AppUser@2026';
GRANT SELECT, INSERT, UPDATE, DELETE ON `community_parking`.* TO 'parking_app_user'@'%';

-- 只读报表用户（仅授予视图查询权限，体现最小权限原则）
CREATE USER IF NOT EXISTS 'parking_report_user'@'%' IDENTIFIED BY 'Report@2026';
GRANT SELECT ON `community_parking`.`v_space_detail` TO 'parking_report_user'@'%';
GRANT SELECT ON `community_parking`.`v_zone_occupancy_stats` TO 'parking_report_user'@'%';
GRANT SELECT ON `community_parking`.`v_available_spaces` TO 'parking_report_user'@'%';

FLUSH PRIVILEGES;
