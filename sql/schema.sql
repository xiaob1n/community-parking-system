-- =====================================================================
-- 文件名称: schema.sql
-- 用    途: 小区车位管理系统建库建表脚本（仅含 DDL，不含业务数据）
-- 执行顺序: 第 1 步（优先执行）
-- 依赖关系: 无
-- 说    明: 严格采用逻辑外键设计（不使用物理 FOREIGN KEY），通过唯一约束、
--           CHECK 约束、索引以及业务事务/触发器共同保障数据一致性与完整性。
-- 适用版本: MySQL 8.0+
-- =====================================================================

CREATE DATABASE IF NOT EXISTS `community_parking`
    DEFAULT CHARACTER SET utf8mb4
    DEFAULT COLLATE utf8mb4_0900_ai_ci;

USE `community_parking`;

-- 按逻辑依赖倒序删除旧表，保证脚本可重复执行
DROP TABLE IF EXISTS `parking_allocation_log`;
DROP TABLE IF EXISTS `parking_application`;
DROP TABLE IF EXISTS `parking_space`;
DROP TABLE IF EXISTS `vehicle`;
DROP TABLE IF EXISTS `parking_zone`;
DROP TABLE IF EXISTS `sys_user`;

-- 1. 系统用户与业主表（统一物业管理员与业主角色）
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
    KEY `idx_sys_user_role_status` (`role`, `status`),
    CONSTRAINT `chk_sys_user_role` CHECK (`role` IN ('ADMIN', 'OWNER')),
    CONSTRAINT `chk_sys_user_status` CHECK (`status` IN (0, 1))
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
    KEY `idx_parking_zone_status` (`status`),
    CONSTRAINT `chk_parking_zone_location` CHECK (`location_type` IN ('UNDERGROUND', 'GROUND')),
    CONSTRAINT `chk_parking_zone_status` CHECK (`status` IN (0, 1))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='停车区域表';

-- 3. 业主车辆表（一名业主可登记多辆车）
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
    KEY `idx_vehicle_owner_id` (`owner_id`),
    CONSTRAINT `chk_vehicle_type` CHECK (`vehicle_type` IN ('FUEL', 'EV'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='业主车辆表';

-- 4. 停车位表（一个车位同一时间最多绑定一名业主和一辆主车辆）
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
    KEY `idx_parking_space_vehicle_id` (`vehicle_id`),
    CONSTRAINT `chk_parking_space_type` CHECK (`space_type` IN ('NORMAL', 'CHARGING', 'ACCESSIBLE', 'TANDEM')),
    CONSTRAINT `chk_parking_space_status` CHECK (`status` IN ('AVAILABLE', 'OCCUPIED', 'MAINTENANCE'))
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
    KEY `idx_parking_app_space_id` (`target_space_id`),
    CONSTRAINT `chk_parking_app_type` CHECK (`apply_type` IN ('NEW_SPACE', 'CHANGE_VEHICLE', 'RELEASE_SPACE')),
    CONSTRAINT `chk_parking_app_status` CHECK (`status` IN ('PENDING', 'APPROVED', 'REJECTED', 'CANCELLED'))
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
    KEY `idx_alloc_log_app_id` (`application_id`),
    CONSTRAINT `chk_alloc_log_action` CHECK (`action_type` IN ('ASSIGN', 'CHANGE_VEHICLE', 'RELEASE', 'DIRECT_UPDATE', 'STATUS_CHANGE'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='车位分配与变更日志表';
