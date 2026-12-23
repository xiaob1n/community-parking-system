-- 小区停车位管理系统数据库初始化脚本
-- 数据库: MySQL 8.0+
-- 说明: 严格采用逻辑外键设计（不使用物理 FOREIGN KEY），通过索引与业务事务保证数据一致性

CREATE DATABASE IF NOT EXISTS `community_parking`
    DEFAULT CHARACTER SET utf8mb4
    DEFAULT COLLATE utf8mb4_0900_ai_ci;

USE `community_parking`;

-- 删除顺序按逻辑依赖倒序
DROP TABLE IF EXISTS `parking_allocation_log`;
DROP TABLE IF EXISTS `parking_application`;
DROP TABLE IF EXISTS `parking_space`;
DROP TABLE IF EXISTS `vehicle`;
DROP TABLE IF EXISTS `parking_zone`;
DROP TABLE IF EXISTS `sys_user`;

-- 1. 用户/业主表（统一管理员与业主角色）
CREATE TABLE `sys_user` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键ID',
    `username` VARCHAR(50) NOT NULL COMMENT '登录账号',
    `password` VARCHAR(100) NOT NULL COMMENT 'BCrypt加密密码',
    `real_name` VARCHAR(50) NOT NULL COMMENT '真实姓名',
    `phone` VARCHAR(20) NOT NULL COMMENT '手机号',
    `role` VARCHAR(20) NOT NULL DEFAULT 'OWNER' COMMENT '角色: ADMIN-物业管理员, OWNER-业主',
    `building_no` VARCHAR(20) DEFAULT NULL COMMENT '楼栋号（业主填写）',
    `room_no` VARCHAR(20) DEFAULT NULL COMMENT '房号（业主填写）',
    `status` TINYINT NOT NULL DEFAULT 1 COMMENT '账号状态: 1-正常, 0-禁用',
    `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_sys_user_username` (`username`),
    UNIQUE KEY `uk_sys_user_phone` (`phone`),
    KEY `idx_sys_user_role_status` (`role`, `status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='系统用户与业主表';

-- 2. 停车区域表
CREATE TABLE `parking_zone` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键ID',
    `zone_code` VARCHAR(30) NOT NULL COMMENT '区域编码，如 B1-A',
    `zone_name` VARCHAR(60) NOT NULL COMMENT '区域名称，如 地下A区',
    `location_type` VARCHAR(20) NOT NULL DEFAULT 'UNDERGROUND' COMMENT '位置类型: UNDERGROUND-地下, GROUND-地面',
    `description` VARCHAR(255) DEFAULT NULL COMMENT '区域说明',
    `status` TINYINT NOT NULL DEFAULT 1 COMMENT '状态: 1-启用, 0-停用',
    `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_parking_zone_code` (`zone_code`),
    KEY `idx_parking_zone_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='停车区域表';

-- 3. 车辆表（一名业主可登记多辆车）
CREATE TABLE `vehicle` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键ID',
    `owner_id` BIGINT NOT NULL COMMENT '所属业主ID（逻辑外键 -> sys_user.id）',
    `plate_no` VARCHAR(20) NOT NULL COMMENT '车牌号',
    `brand_model` VARCHAR(80) DEFAULT NULL COMMENT '品牌型号',
    `color` VARCHAR(30) DEFAULT NULL COMMENT '车身颜色',
    `vehicle_type` VARCHAR(20) NOT NULL DEFAULT 'FUEL' COMMENT '车辆类型: FUEL-燃油车, EV-新能源',
    `remark` VARCHAR(255) DEFAULT NULL COMMENT '备注',
    `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_vehicle_plate_no` (`plate_no`),
    KEY `idx_vehicle_owner_id` (`owner_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='业主车辆表';

-- 4. 车位表（一个车位同一时间最多绑定一名业主和一辆主车辆）
CREATE TABLE `parking_space` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键ID',
    `space_no` VARCHAR(30) NOT NULL COMMENT '车位编号，如 A-001',
    `zone_id` BIGINT NOT NULL COMMENT '所属区域ID（逻辑外键 -> parking_zone.id）',
    `space_type` VARCHAR(20) NOT NULL DEFAULT 'NORMAL' COMMENT '车位类型: NORMAL-普通, CHARGING-充电桩, ACCESSIBLE-无障碍, TANDEM-子母',
    `status` VARCHAR(20) NOT NULL DEFAULT 'AVAILABLE' COMMENT '车位状态: AVAILABLE-空闲, OCCUPIED-已分配, MAINTENANCE-维修禁用',
    `owner_id` BIGINT DEFAULT NULL COMMENT '当前绑定业主ID（逻辑外键 -> sys_user.id）',
    `vehicle_id` BIGINT DEFAULT NULL COMMENT '当前绑定主车辆ID（逻辑外键 -> vehicle.id）',
    `remark` VARCHAR(255) DEFAULT NULL COMMENT '备注',
    `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_parking_space_no` (`space_no`),
    KEY `idx_parking_space_zone_status` (`zone_id`, `status`),
    KEY `idx_parking_space_owner_id` (`owner_id`),
    KEY `idx_parking_space_vehicle_id` (`vehicle_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='停车位表';

-- 5. 车位申请与变更审批表
CREATE TABLE `parking_application` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键ID',
    `application_no` VARCHAR(40) NOT NULL COMMENT '申请单号',
    `owner_id` BIGINT NOT NULL COMMENT '申请业主ID（逻辑外键 -> sys_user.id）',
    `apply_type` VARCHAR(30) NOT NULL COMMENT '申请类型: NEW_SPACE-新申请车位, CHANGE_VEHICLE-更换车辆, RELEASE_SPACE-退位申请',
    `target_space_id` BIGINT DEFAULT NULL COMMENT '目标车位ID（逻辑外键 -> parking_space.id）',
    `old_vehicle_id` BIGINT DEFAULT NULL COMMENT '原绑定车辆ID（逻辑外键 -> vehicle.id）',
    `new_vehicle_id` BIGINT DEFAULT NULL COMMENT '新绑定车辆ID（逻辑外键 -> vehicle.id）',
    `apply_reason` VARCHAR(255) DEFAULT NULL COMMENT '申请说明',
    `status` VARCHAR(20) NOT NULL DEFAULT 'PENDING' COMMENT '审批状态: PENDING-待审批, APPROVED-已通过, REJECTED-已驳回, CANCELLED-已撤回',
    `reviewer_id` BIGINT DEFAULT NULL COMMENT '审批管理员ID（逻辑外键 -> sys_user.id）',
    `review_remark` VARCHAR(255) DEFAULT NULL COMMENT '审批意见',
    `reviewed_at` DATETIME DEFAULT NULL COMMENT '审批时间',
    `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_parking_app_no` (`application_no`),
    KEY `idx_parking_app_owner_status` (`owner_id`, `status`),
    KEY `idx_parking_app_status_created` (`status`, `created_at`),
    KEY `idx_parking_app_space_id` (`target_space_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='车位申请审批表';

-- 6. 车位分配与变更日志表
CREATE TABLE `parking_allocation_log` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键ID',
    `space_id` BIGINT NOT NULL COMMENT '车位ID（逻辑外键 -> parking_space.id）',
    `zone_id` BIGINT NOT NULL COMMENT '区域ID（逻辑外键 -> parking_zone.id）',
    `action_type` VARCHAR(30) NOT NULL COMMENT '操作类型: ASSIGN-分配, CHANGE_VEHICLE-换车, RELEASE-释放退位, DIRECT_UPDATE-管理员调整, STATUS_CHANGE-状态变更',
    `before_owner_id` BIGINT DEFAULT NULL COMMENT '变更前业主ID',
    `after_owner_id` BIGINT DEFAULT NULL COMMENT '变更后业主ID',
    `before_vehicle_id` BIGINT DEFAULT NULL COMMENT '变更前车辆ID',
    `after_vehicle_id` BIGINT DEFAULT NULL COMMENT '变更后车辆ID',
    `before_status` VARCHAR(20) DEFAULT NULL COMMENT '变更前状态',
    `after_status` VARCHAR(20) DEFAULT NULL COMMENT '变更后状态',
    `application_id` BIGINT DEFAULT NULL COMMENT '关联申请ID（逻辑外键 -> parking_application.id）',
    `operator_id` BIGINT NOT NULL COMMENT '操作人ID（逻辑外键 -> sys_user.id）',
    `remark` VARCHAR(255) DEFAULT NULL COMMENT '变更说明',
    `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '操作时间',
    PRIMARY KEY (`id`),
    KEY `idx_alloc_log_space_created` (`space_id`, `created_at`),
    KEY `idx_alloc_log_zone_id` (`zone_id`),
    KEY `idx_alloc_log_operator_id` (`operator_id`),
    KEY `idx_alloc_log_app_id` (`application_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='车位分配与变更日志表';

-- ================= 测试数据 =================
-- 注意：演示账号初始明文密码均为 123456，启动前若需重置请使用标准 BCrypt 生成器
-- 以下 BCrypt 哈希对应明文 "123456"（Spring BCryptPasswordEncoder）
INSERT INTO `sys_user` (`id`, `username`, `password`, `real_name`, `phone`, `role`, `building_no`, `room_no`, `status`) VALUES
(1, 'admin', '$2a$10$1NZw9sGmDB59naBczBW7F.Mpj1TcgGRutBUjkS8ui5j4/WezhHR1q', '陈物业', '13800000001', 'ADMIN', NULL, NULL, 1),
(2, 'zhangsan', '$2a$10$1NZw9sGmDB59naBczBW7F.Mpj1TcgGRutBUjkS8ui5j4/WezhHR1q', '张三', '13800000101', 'OWNER', '1栋', '101', 1),
(3, 'lisi', '$2a$10$1NZw9sGmDB59naBczBW7F.Mpj1TcgGRutBUjkS8ui5j4/WezhHR1q', '李四', '13800000102', 'OWNER', '1栋', '302', 1),
(4, 'wangwu', '$2a$10$1NZw9sGmDB59naBczBW7F.Mpj1TcgGRutBUjkS8ui5j4/WezhHR1q', '王五', '13800000103', 'OWNER', '2栋', '501', 1),
(5, 'zhaoliu', '$2a$10$1NZw9sGmDB59naBczBW7F.Mpj1TcgGRutBUjkS8ui5j4/WezhHR1q', '赵六', '13800000104', 'OWNER', '3栋', '802', 1);

INSERT INTO `parking_zone` (`id`, `zone_code`, `zone_name`, `location_type`, `description`, `status`) VALUES
(1, 'B1-A', '地下A区', 'UNDERGROUND', '靠近1号楼电梯厅，含充电桩车位', 1),
(2, 'B1-B', '地下B区', 'UNDERGROUND', '靠近2号楼电梯厅，常规停车区', 1),
(3, 'G-01', '地面1区', 'GROUND', '小区东门沿线地面车位，含无障碍车位', 1);

INSERT INTO `vehicle` (`id`, `owner_id`, `plate_no`, `brand_model`, `color`, `vehicle_type`, `remark`) VALUES
(1, 2, '浙A·12345', '比亚迪 汉EV', '银色', 'EV', '家庭主用车'),
(2, 2, '浙A·67890', '本田 雅阁', '黑色', 'FUEL', '家庭备用车'),
(3, 3, '浙A·B8821', '特斯拉 Model Y', '白色', 'EV', NULL),
(4, 4, '浙A·C5566', '丰田 凯美瑞', '灰色', 'FUEL', NULL),
(5, 5, '浙A·D9012', '大众 迈腾', '黑色', 'FUEL', NULL);

INSERT INTO `parking_space` (`id`, `space_no`, `zone_id`, `space_type`, `status`, `owner_id`, `vehicle_id`, `remark`) VALUES
(1, 'A-001', 1, 'CHARGING', 'OCCUPIED', 2, 1, '已安装7kW家用充电桩'),
(2, 'A-002', 1, 'CHARGING', 'OCCUPIED', 3, 3, '充电桩车位'),
(3, 'A-003', 1, 'NORMAL', 'AVAILABLE', NULL, NULL, '靠柱子，停车方便'),
(4, 'A-004', 1, 'TANDEM', 'AVAILABLE', NULL, NULL, '子母车位'),
(5, 'B-001', 2, 'NORMAL', 'OCCUPIED', 4, 4, NULL),
(6, 'B-002', 2, 'NORMAL', 'AVAILABLE', NULL, NULL, NULL),
(7, 'B-003', 2, 'NORMAL', 'MAINTENANCE', NULL, NULL, '顶部管道检修中'),
(8, 'G-001', 3, 'ACCESSIBLE', 'AVAILABLE', NULL, NULL, '无障碍专用车位'),
(9, 'G-002', 3, 'NORMAL', 'AVAILABLE', NULL, NULL, '靠近东门岗亭'),
(10, 'G-003', 3, 'NORMAL', 'OCCUPIED', 5, 5, NULL);

INSERT INTO `parking_application` (`id`, `application_no`, `owner_id`, `apply_type`, `target_space_id`, `old_vehicle_id`, `new_vehicle_id`, `apply_reason`, `status`, `reviewer_id`, `review_remark`, `reviewed_at`) VALUES
(1, 'APP202612200001', 2, 'NEW_SPACE', 1, NULL, 1, '新购新能源车，申请带充电桩车位', 'APPROVED', 1, '审核通过，已分配 A-001', '2026-12-20 10:30:00'),
(2, 'APP202612210002', 2, 'CHANGE_VEHICLE', 1, 1, 2, '近期出差，临时更换家中燃油车使用', 'PENDING', NULL, NULL, NULL),
(3, 'APP202612220003', 4, 'NEW_SPACE', 6, NULL, 4, '家中新增停车需求，申请地下B区车位', 'PENDING', NULL, NULL, NULL);

INSERT INTO `parking_allocation_log` (`id`, `space_id`, `zone_id`, `action_type`, `before_owner_id`, `after_owner_id`, `before_vehicle_id`, `after_vehicle_id`, `before_status`, `after_status`, `application_id`, `operator_id`, `remark`, `created_at`) VALUES
(1, 1, 1, 'ASSIGN', NULL, 2, NULL, 1, 'AVAILABLE', 'OCCUPIED', 1, 1, '审批通过 APP202612200001，分配给张三', '2026-12-20 10:30:00'),
(2, 2, 1, 'ASSIGN', NULL, 3, NULL, 3, 'AVAILABLE', 'OCCUPIED', NULL, 1, '管理员初始化分配给李四', '2026-12-20 11:00:00'),
(3, 5, 2, 'ASSIGN', NULL, 4, NULL, 4, 'AVAILABLE', 'OCCUPIED', NULL, 1, '管理员初始化分配给王五', '2026-12-20 11:05:00'),
(4, 7, 2, 'STATUS_CHANGE', NULL, NULL, NULL, NULL, 'AVAILABLE', 'MAINTENANCE', NULL, 1, '顶部管道漏水，标记维修禁用', '2026-12-21 09:00:00'),
(5, 10, 3, 'ASSIGN', NULL, 5, NULL, 5, 'AVAILABLE', 'OCCUPIED', NULL, 1, '管理员初始化分配给赵六', '2026-12-21 14:20:00');
