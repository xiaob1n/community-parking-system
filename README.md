# 小区停车位管理系统（数据库技术课程设计）

## 项目简介
本项目为《数据库技术课程设计》（第 64 题扩展实现）的完整工程与文档包，面向单个住宅小区实现“停车区域—停车位—业主—车辆—车位申请审批—分配变更日志”全链条信息化管理（不含计费与缴费模块）。

- **数据库**：MySQL 8.0.45（`utf8mb4` / InnoDB，严格采用**逻辑外键**，无物理 `FOREIGN KEY`，由唯一约束、CHECK 约束、索引、触发器与显式事务共同保障数据一致性）
- **后端**：Spring Boot 3.3.5 + MyBatis-Plus 3.5.9 + Java 21 + JWT + BCrypt
- **前端**：Vue 3 + Vite + Element Plus + Axios

## 目录结构
```
├── sql/
│   ├── schema.sql                  # 第1步：建库建表、索引与 CHECK 约束（无业务数据）
│   ├── data.sql                    # 第2步：基础演示数据 + 递归 CTE 批量测试数据（主表≥1000行、关联表≥2000行）
│   ├── objects.sql                 # 第3步：视图(3)、扩展索引、存储过程(2)、触发器(2)、最小权限用户(2)
│   └── backup.sql                  # 备份、恢复与校验命令说明
├── backend/                        # Spring Boot 后端源码
├── frontend/                       # Vue 3 前端源码
└── docs/
    ├── 小区车位管理系统_课程设计报告.docx
    ├── 小区车位管理系统_测试记录表.docx
    ├── 小区车位管理系统_演示.pptx
    └── 小区车位管理系统_ER图.drawio
```

## 快速启动

### 1. 初始化数据库（按顺序执行）
```bash
mysql -h <host> -P 3306 -u root -p --default-character-set=utf8mb4 < sql/schema.sql
mysql -h <host> -P 3306 -u root -p --default-character-set=utf8mb4 < sql/data.sql
mysql -h <host> -P 3306 -u root -p --default-character-set=utf8mb4 < sql/objects.sql
```

### 2. 启动后端
数据库连接参数位于 `backend/src/main/resources/application.yml`（支持环境变量 `DB_PASSWORD`、`JWT_SECRET` 覆盖）：
```bash
mvn -f backend/pom.xml spring-boot:run
```
或直接在 IntelliJ IDEA 中运行 `com.parking.CommunityParkingApplication`。

### 3. 启动前端
```bash
npm --prefix frontend install
npm --prefix frontend run dev
```
浏览器访问 `http://localhost:5173`。

## 演示账号
- 物业管理员：`admin` / `123456`
- 业主账号：`zhangsan` / `123456`（另有 `lisi`、`wangwu`、`zhaoliu` 及 1000 名批量测试业主 `owner_0001`~`owner_1000`，密码均为 `123456`）
