-- =====================================================================
-- 文件名称: data.sql
-- 用    途: 小区车位管理系统基础演示数据 + 批量测试数据生成脚本
-- 执行顺序: 第 2 步（在 schema.sql 之后执行）
-- 依赖关系: 依赖 schema.sql 中创建的 6 张核心表
-- 数据规模: sys_user=1005, vehicle=1205, parking_space=1010,
--           parking_application=2003, parking_allocation_log=2505
--           满足任务书“主表≥1000行、关联表≥2000行”要求
-- 演示账号: 管理员 admin / 123456；业主 zhangsan、lisi、wangwu、zhaoliu / 123456
-- =====================================================================

USE `community_parking`;

-- ================= 1. 基础演示数据 =================
INSERT INTO `sys_user` (`id`, `username`, `password`, `real_name`, `phone`, `role`, `building_no`, `room_no`, `status`) VALUES
(1, 'admin',    '$2a$10$1NZw9sGmDB59naBczBW7F.Mpj1TcgGRutBUjkS8ui5j4/WezhHR1q', '陈物业', '13800000001', 'ADMIN', NULL,  NULL,  1),
(2, 'zhangsan', '$2a$10$1NZw9sGmDB59naBczBW7F.Mpj1TcgGRutBUjkS8ui5j4/WezhHR1q', '张三',   '13800000101', 'OWNER', '1栋', '101', 1),
(3, 'lisi',     '$2a$10$1NZw9sGmDB59naBczBW7F.Mpj1TcgGRutBUjkS8ui5j4/WezhHR1q', '李四',   '13800000102', 'OWNER', '1栋', '302', 1),
(4, 'wangwu',   '$2a$10$1NZw9sGmDB59naBczBW7F.Mpj1TcgGRutBUjkS8ui5j4/WezhHR1q', '王五',   '13800000103', 'OWNER', '2栋', '501', 1),
(5, 'zhaoliu',  '$2a$10$1NZw9sGmDB59naBczBW7F.Mpj1TcgGRutBUjkS8ui5j4/WezhHR1q', '赵六',   '13800000104', 'OWNER', '3栋', '802', 1);

INSERT INTO `parking_zone` (`id`, `zone_code`, `zone_name`, `location_type`, `description`, `status`) VALUES
(1, 'B1-A', '地下A区', 'UNDERGROUND', '靠近1号楼电梯厅，含充电桩车位', 1),
(2, 'B1-B', '地下B区', 'UNDERGROUND', '靠近2号楼电梯厅，常规停车区', 1),
(3, 'G-01', '地面1区', 'GROUND',      '小区东门沿线地面车位，含无障碍车位', 1),
(4, 'B1-C', '地下C区', 'UNDERGROUND', '靠近3号楼电梯厅，新能源集中区', 1),
(5, 'B2-A', '地下二层A区', 'UNDERGROUND', '地下二层西侧常规停车区', 1),
(6, 'G-02', '地面2区', 'GROUND',      '小区西门沿线地面停车区', 1);

INSERT INTO `vehicle` (`id`, `owner_id`, `plate_no`, `brand_model`, `color`, `vehicle_type`, `remark`) VALUES
(1, 2, '浙A·12345', '比亚迪 汉EV',   '银色', 'EV',   '家庭主用车'),
(2, 2, '浙A·67890', '本田 雅阁',     '黑色', 'FUEL', '家庭备用车'),
(3, 3, '浙A·B8821', '特斯拉 Model Y','白色', 'EV',   NULL),
(4, 4, '浙A·C5566', '丰田 凯美瑞',   '灰色', 'FUEL', NULL),
(5, 5, '浙A·D9012', '大众 迈腾',     '黑色', 'FUEL', NULL);

INSERT INTO `parking_space` (`id`, `space_no`, `zone_id`, `space_type`, `status`, `owner_id`, `vehicle_id`, `remark`) VALUES
(1,  'A-001', 1, 'CHARGING',   'OCCUPIED',    2,    1,    '已安装7kW家用充电桩'),
(2,  'A-002', 1, 'CHARGING',   'OCCUPIED',    3,    3,    '充电桩车位'),
(3,  'A-003', 1, 'NORMAL',     'AVAILABLE',   NULL, NULL, '靠柱子，停车方便'),
(4,  'A-004', 1, 'TANDEM',     'AVAILABLE',   NULL, NULL, '子母车位'),
(5,  'B-001', 2, 'NORMAL',     'OCCUPIED',    4,    4,    NULL),
(6,  'B-002', 2, 'NORMAL',     'AVAILABLE',   NULL, NULL, NULL),
(7,  'B-003', 2, 'NORMAL',     'MAINTENANCE', NULL, NULL, '顶部管道检修中'),
(8,  'G-001', 3, 'ACCESSIBLE', 'AVAILABLE',   NULL, NULL, '无障碍专用车位'),
(9,  'G-002', 3, 'NORMAL',     'AVAILABLE',   NULL, NULL, '靠近东门岗亭'),
(10, 'G-003', 3, 'NORMAL',     'OCCUPIED',    5,    5,    NULL);

INSERT INTO `parking_application` (`id`, `application_no`, `owner_id`, `apply_type`, `target_space_id`, `old_vehicle_id`, `new_vehicle_id`, `apply_reason`, `status`, `reviewer_id`, `review_remark`, `reviewed_at`) VALUES
(1, 'APP202612200001', 2, 'NEW_SPACE',      1, NULL, 1, '新购新能源车，申请带充电桩车位', 'APPROVED', 1, '审核通过，已分配 A-001', '2026-12-20 10:30:00'),
(2, 'APP202612210002', 2, 'CHANGE_VEHICLE', 1, 1,    2, '近期出差，临时更换家中燃油车使用', 'PENDING', NULL, NULL, NULL),
(3, 'APP202612220003', 4, 'NEW_SPACE',      6, NULL, 4, '家中新增停车需求，申请地下B区车位', 'PENDING', NULL, NULL, NULL);

INSERT INTO `parking_allocation_log` (`id`, `space_id`, `zone_id`, `action_type`, `before_owner_id`, `after_owner_id`, `before_vehicle_id`, `after_vehicle_id`, `before_status`, `after_status`, `application_id`, `operator_id`, `remark`, `created_at`) VALUES
(1, 1, 1, 'ASSIGN',        NULL, 2,    NULL, 1,    'AVAILABLE', 'OCCUPIED',    1,    1, '审批通过 APP202612200001，分配给张三', '2026-12-20 10:30:00'),
(2, 2, 1, 'ASSIGN',        NULL, 3,    NULL, 3,    'AVAILABLE', 'OCCUPIED',    NULL, 1, '管理员初始化分配给李四',               '2026-12-20 11:00:00'),
(3, 5, 2, 'ASSIGN',        NULL, 4,    NULL, 4,    'AVAILABLE', 'OCCUPIED',    NULL, 1, '管理员初始化分配给王五',               '2026-12-20 11:05:00'),
(4, 7, 2, 'STATUS_CHANGE', NULL, NULL, NULL, NULL, 'AVAILABLE', 'MAINTENANCE', NULL, 1, '顶部管道漏水，标记维修禁用',           '2026-12-21 09:00:00'),
(5, 10,3, 'ASSIGN',        NULL, 5,    NULL, 5,    'AVAILABLE', 'OCCUPIED',    NULL, 1, '管理员初始化分配给赵六',               '2026-12-21 14:20:00');

-- ================= 2. 批量测试数据生成存储过程（递归 CTE 极速批量插入） =================
DROP PROCEDURE IF EXISTS `p_seed_bulk_data`;
DELIMITER $$
CREATE PROCEDURE `p_seed_bulk_data`()
BEGIN
    SET SESSION cte_max_recursion_depth = 5000;

    START TRANSACTION;

    -- 批量生成 1000 名业主（id: 101 ~ 1100）
    INSERT INTO `sys_user` (`id`, `username`, `password`, `real_name`, `phone`, `role`, `building_no`, `room_no`, `status`)
    WITH RECURSIVE seq(n) AS (
        SELECT 1 UNION ALL SELECT n + 1 FROM seq WHERE n < 1000
    )
    SELECT
        100 + n,
        CONCAT('owner_', LPAD(n, 4, '0')),
        '$2a$10$1NZw9sGmDB59naBczBW7F.Mpj1TcgGRutBUjkS8ui5j4/WezhHR1q',
        CONCAT('业主', LPAD(n, 4, '0')),
        CONCAT('139', LPAD(n, 8, '0')),
        'OWNER',
        CONCAT((n % 12) + 1, '栋'),
        CONCAT(((n % 18) + 1), '0', ((n % 4) + 1)),
        CASE WHEN n % 50 = 0 THEN 0 ELSE 1 END
    FROM seq;

    -- 批量生成 1200 辆车（id: 101 ~ 1300，体现一人多车）
    INSERT INTO `vehicle` (`id`, `owner_id`, `plate_no`, `brand_model`, `color`, `vehicle_type`, `remark`)
    WITH RECURSIVE seq(n) AS (
        SELECT 1 UNION ALL SELECT n + 1 FROM seq WHERE n < 1200
    )
    SELECT
        100 + n,
        100 + ((n - 1) % 1000) + 1,
        CONCAT('浙K·', CHAR(65 + (n % 26)), LPAD(n, 4, '0')),
        ELT((n % 5) + 1, '比亚迪 秦PLUS', '特斯拉 Model 3', '丰田 卡罗拉', '大众 帕萨特', '理想 L7'),
        ELT((n % 4) + 1, '白色', '黑色', '银色', '灰色'),
        CASE WHEN n % 3 = 0 THEN 'EV' ELSE 'FUEL' END,
        '批量初始化车辆'
    FROM seq;

    -- 批量生成 1000 个车位（id: 101 ~ 1100；前 650 已分配，300 空闲，50 维修）
    INSERT INTO `parking_space` (`id`, `space_no`, `zone_id`, `space_type`, `status`, `owner_id`, `vehicle_id`, `remark`)
    WITH RECURSIVE seq(n) AS (
        SELECT 1 UNION ALL SELECT n + 1 FROM seq WHERE n < 1000
    )
    SELECT
        100 + n,
        CONCAT('P-', LPAD(n, 4, '0')),
        ((n - 1) % 6) + 1,
        ELT((n % 4) + 1, 'NORMAL', 'CHARGING', 'NORMAL', 'ACCESSIBLE'),
        CASE
            WHEN n <= 650 THEN 'OCCUPIED'
            WHEN n <= 950 THEN 'AVAILABLE'
            ELSE 'MAINTENANCE'
        END,
        CASE WHEN n <= 650 THEN 100 + n ELSE NULL END,
        CASE WHEN n <= 650 THEN 100 + n ELSE NULL END,
        CASE WHEN n > 950 THEN '定期设施巡检' ELSE NULL END
    FROM seq;

    -- 批量生成 2000 条车位申请记录（id: 101 ~ 2100）
    INSERT INTO `parking_application` (
        `id`, `application_no`, `owner_id`, `apply_type`, `target_space_id`,
        `old_vehicle_id`, `new_vehicle_id`, `apply_reason`, `status`,
        `reviewer_id`, `review_remark`, `reviewed_at`, `created_at`
    )
    WITH RECURSIVE seq(n) AS (
        SELECT 1 UNION ALL SELECT n + 1 FROM seq WHERE n < 2000
    )
    SELECT
        100 + n,
        CONCAT('APP2026B', LPAD(n, 6, '0')),
        100 + ((n - 1) % 1000) + 1,
        ELT((n % 3) + 1, 'NEW_SPACE', 'CHANGE_VEHICLE', 'RELEASE_SPACE'),
        100 + ((n - 1) % 1000) + 1,
        CASE WHEN (n % 3) + 1 = 1 THEN NULL ELSE 100 + ((n - 1) % 1000) + 1 END,
        CASE WHEN (n % 3) + 1 = 3 THEN NULL ELSE 100 + ((n - 1) % 1200) + 1 END,
        CONCAT('批量测试申请记录 #', n),
        ELT((n % 4) + 1, 'APPROVED', 'REJECTED', 'CANCELLED', 'PENDING'),
        CASE WHEN (n % 4) + 1 IN (1, 2) THEN 1 ELSE NULL END,
        CASE
            WHEN (n % 4) + 1 = 1 THEN '批量测试自动审批通过'
            WHEN (n % 4) + 1 = 2 THEN '车位暂不满足条件'
            ELSE NULL
        END,
        CASE WHEN (n % 4) + 1 IN (1, 2) THEN DATE_SUB('2026-12-22 18:00:00', INTERVAL (n % 90) DAY) ELSE NULL END,
        DATE_SUB('2026-12-22 10:00:00', INTERVAL (n % 120) DAY)
    FROM seq;

    -- 批量生成 2500 条车位分配变更日志（id: 101 ~ 2600）
    INSERT INTO `parking_allocation_log` (
        `id`, `space_id`, `zone_id`, `action_type`,
        `before_owner_id`, `after_owner_id`, `before_vehicle_id`, `after_vehicle_id`,
        `before_status`, `after_status`, `application_id`, `operator_id`, `remark`, `created_at`
    )
    WITH RECURSIVE seq(n) AS (
        SELECT 1 UNION ALL SELECT n + 1 FROM seq WHERE n < 2500
    )
    SELECT
        100 + n,
        100 + ((n - 1) % 1000) + 1,
        (((n - 1) % 1000) % 6) + 1,
        ELT((n % 5) + 1, 'ASSIGN', 'CHANGE_VEHICLE', 'RELEASE', 'DIRECT_UPDATE', 'STATUS_CHANGE'),
        CASE WHEN (n % 5) + 1 = 1 THEN NULL ELSE 100 + ((n - 1) % 1000) + 1 END,
        CASE WHEN (n % 5) + 1 = 3 THEN NULL ELSE 100 + ((n - 1) % 1000) + 1 END,
        CASE WHEN (n % 5) + 1 = 1 THEN NULL ELSE 100 + ((n - 1) % 1000) + 1 END,
        CASE WHEN (n % 5) + 1 = 3 THEN NULL ELSE 100 + ((n - 1) % 1200) + 1 END,
        CASE WHEN (n % 5) + 1 = 1 THEN 'AVAILABLE' ELSE 'OCCUPIED' END,
        CASE WHEN (n % 5) + 1 = 3 THEN 'AVAILABLE' ELSE 'OCCUPIED' END,
        CASE WHEN n <= 2000 THEN 100 + n ELSE NULL END,
        1,
        CONCAT('批量测试变更流水 #', n),
        DATE_SUB('2026-12-22 20:00:00', INTERVAL (n % 180) DAY)
    FROM seq;

    COMMIT;
END$$
DELIMITER ;

CALL `p_seed_bulk_data`();
DROP PROCEDURE `p_seed_bulk_data`;
