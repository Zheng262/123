-- =====================================================================
-- 校园场地预约系统 建库脚本  schema.sql
-- 数据库：MySQL 8.0 及以上（本机实测 MySQL 26.10）
-- 执行方式（在项目根目录）：
--   mysql -h127.0.0.1 -P3306 -uroot -p < schema.sql
--   或在 mysql --commands 提示符内执行 source init.sql（依次加载 schema.sql 与 data.sql）
-- 说明：
--   1. 本脚本会重建 campus_venue 库中的 8 张表，请勿在生产库执行；
--   2. 第 0 步会创建应用专用账号 venue/venue123（需要 root 或有 CREATE USER 权限的账号）；
--      若没有该权限，可跳过第 0 步，把 backend/src/main/resources/application.yml
--      中的 spring.datasource.username / password 改成本机可用的账号。
-- =====================================================================

-- ---------- 0. 创建应用专用账号 ----------
CREATE DATABASE IF NOT EXISTS campus_venue DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
CREATE USER IF NOT EXISTS 'venue'@'localhost' IDENTIFIED BY 'venue123';
CREATE USER IF NOT EXISTS 'venue'@'%' IDENTIFIED BY 'venue123';
GRANT ALL PRIVILEGES ON campus_venue.* TO 'venue'@'localhost';
GRANT ALL PRIVILEGES ON campus_venue.* TO 'venue'@'%';
FLUSH PRIVILEGES;

USE campus_venue;

-- ---------- 1. 删除旧表（按外键依赖倒序） ----------
DROP TABLE IF EXISTS booking_log;
DROP TABLE IF EXISTS booking;
DROP TABLE IF EXISTS venue;
DROP TABLE IF EXISTS sys_role_permission;
DROP TABLE IF EXISTS sys_user_role;
DROP TABLE IF EXISTS sys_permission;
DROP TABLE IF EXISTS sys_role;
DROP TABLE IF EXISTS sys_user;

-- ---------- 2. RBAC：用户表 ----------
CREATE TABLE sys_user (
    id            BIGINT       NOT NULL AUTO_INCREMENT COMMENT '用户ID',
    username      VARCHAR(50)  NOT NULL COMMENT '登录名，唯一',
    password      VARCHAR(100) NOT NULL COMMENT 'BCrypt 加盐哈希后的密码',
    nickname      VARCHAR(50)  NOT NULL DEFAULT '' COMMENT '姓名/昵称',
    email         VARCHAR(100) DEFAULT NULL COMMENT '邮箱',
    phone         VARCHAR(20)  DEFAULT NULL COMMENT '手机号',
    status        TINYINT      NOT NULL DEFAULT 1 COMMENT '1 正常 0 禁用',
    token_version INT          NOT NULL DEFAULT 0 COMMENT '令牌版本号，退出登录时 +1，使旧 JWT 失效',
    created_at    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_user_username (username)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '用户表';

-- ---------- 3. RBAC：角色表 ----------
CREATE TABLE sys_role (
    id          BIGINT      NOT NULL AUTO_INCREMENT COMMENT '角色ID',
    code        VARCHAR(50) NOT NULL COMMENT '角色编码，如 ADMIN / APPROVER / USER',
    name        VARCHAR(50) NOT NULL COMMENT '角色名称',
    description VARCHAR(200) DEFAULT NULL COMMENT '角色说明',
    created_at  DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at  DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_role_code (code)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '角色表';

-- ---------- 4. RBAC：权限表（粒度到接口/操作） ----------
CREATE TABLE sys_permission (
    id          BIGINT      NOT NULL AUTO_INCREMENT COMMENT '权限ID',
    code        VARCHAR(80) NOT NULL COMMENT '权限标识，如 booking:approve',
    name        VARCHAR(50) NOT NULL COMMENT '权限名称',
    module      VARCHAR(50) NOT NULL COMMENT '所属模块：系统管理/场地管理/预约管理',
    description VARCHAR(200) DEFAULT NULL COMMENT '权限说明',
    created_at  DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_permission_code (code)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '权限表';

-- ---------- 5. RBAC：用户-角色关联（多对多，一个用户可多个角色） ----------
CREATE TABLE sys_user_role (
    id         BIGINT   NOT NULL AUTO_INCREMENT,
    user_id    BIGINT   NOT NULL COMMENT '用户ID',
    role_id    BIGINT   NOT NULL COMMENT '角色ID',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_user_role (user_id, role_id),
    KEY idx_user_role_role (role_id),
    CONSTRAINT fk_user_role_user FOREIGN KEY (user_id) REFERENCES sys_user (id) ON DELETE CASCADE,
    CONSTRAINT fk_user_role_role FOREIGN KEY (role_id) REFERENCES sys_role (id) ON DELETE CASCADE
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '用户-角色关联表';

-- ---------- 6. RBAC：角色-权限关联 ----------
CREATE TABLE sys_role_permission (
    id            BIGINT   NOT NULL AUTO_INCREMENT,
    role_id       BIGINT   NOT NULL COMMENT '角色ID',
    permission_id BIGINT   NOT NULL COMMENT '权限ID',
    created_at    DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_role_permission (role_id, permission_id),
    KEY idx_role_permission_perm (permission_id),
    CONSTRAINT fk_role_permission_role FOREIGN KEY (role_id) REFERENCES sys_role (id) ON DELETE CASCADE,
    CONSTRAINT fk_role_permission_perm FOREIGN KEY (permission_id) REFERENCES sys_permission (id) ON DELETE CASCADE
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '角色-权限关联表';

-- ---------- 7. 场地表 ----------
CREATE TABLE venue (
    id          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '场地ID',
    code        VARCHAR(30)  NOT NULL COMMENT '场地编号，唯一',
    name        VARCHAR(80)  NOT NULL COMMENT '场地名称',
    category    VARCHAR(30)  NOT NULL COMMENT '类别：教室/会议室/报告厅/体育场馆',
    building    VARCHAR(50)  NOT NULL COMMENT '所在楼栋',
    capacity    INT          NOT NULL DEFAULT 1 COMMENT '容纳人数',
    open_time   TIME         NOT NULL COMMENT '每日开放开始时间',
    close_time  TIME         NOT NULL COMMENT '每日开放结束时间',
    status      TINYINT      NOT NULL DEFAULT 1 COMMENT '1 可用 0 停用',
    description VARCHAR(255) DEFAULT NULL COMMENT '场地说明',
    created_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_venue_code (code),
    KEY idx_venue_category (category),
    CONSTRAINT chk_venue_capacity CHECK (capacity > 0),
    CONSTRAINT chk_venue_time CHECK (close_time > open_time)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '场地表';

-- ---------- 8. 预约单表（核心业务，一对多：场地—预约单、用户—预约单） ----------
CREATE TABLE booking (
    id            BIGINT       NOT NULL AUTO_INCREMENT COMMENT '预约单ID',
    booking_no    VARCHAR(32)  NOT NULL COMMENT '预约单号，唯一',
    venue_id      BIGINT       NOT NULL COMMENT '场地ID',
    applicant_id  BIGINT       NOT NULL COMMENT '申请人ID',
    title         VARCHAR(100) NOT NULL COMMENT '用途标题',
    purpose       VARCHAR(255) DEFAULT NULL COMMENT '用途说明',
    start_time    DATETIME     NOT NULL COMMENT '开始时间',
    end_time      DATETIME     NOT NULL COMMENT '结束时间',
    attendee_count INT         NOT NULL DEFAULT 1 COMMENT '使用人数',
    status        VARCHAR(20)  NOT NULL DEFAULT 'PENDING' COMMENT '状态：PENDING/APPROVED/REJECTED/CANCELLED/COMPLETED',
    approver_id   BIGINT       DEFAULT NULL COMMENT '审批人ID',
    approve_remark VARCHAR(255) DEFAULT NULL COMMENT '审批意见',
    approved_at   DATETIME     DEFAULT NULL COMMENT '审批时间',
    created_at    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_booking_no (booking_no),
    KEY idx_booking_venue_time (venue_id, start_time, end_time),
    KEY idx_booking_applicant (applicant_id),
    KEY idx_booking_status (status),
    CONSTRAINT fk_booking_venue FOREIGN KEY (venue_id) REFERENCES venue (id),
    CONSTRAINT fk_booking_applicant FOREIGN KEY (applicant_id) REFERENCES sys_user (id),
    CONSTRAINT fk_booking_approver FOREIGN KEY (approver_id) REFERENCES sys_user (id),
    CONSTRAINT chk_booking_time CHECK (end_time > start_time),
    CONSTRAINT chk_booking_status CHECK (status IN ('PENDING', 'APPROVED', 'REJECTED', 'CANCELLED', 'COMPLETED'))
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '场地预约单表';

-- ---------- 9. 预约流转日志表（记录每一次状态变化） ----------
CREATE TABLE booking_log (
    id            BIGINT       NOT NULL AUTO_INCREMENT,
    booking_id    BIGINT       NOT NULL COMMENT '预约单ID',
    operator_id   BIGINT       NOT NULL COMMENT '操作人ID',
    operator_name VARCHAR(50)  NOT NULL DEFAULT '' COMMENT '操作人姓名（快照）',
    action        VARCHAR(20)  NOT NULL COMMENT '动作：SUBMIT/UPDATE/APPROVE/REJECT/CANCEL/COMPLETE',
    from_status   VARCHAR(20)  DEFAULT NULL COMMENT '变更前状态',
    to_status     VARCHAR(20)  NOT NULL COMMENT '变更后状态',
    remark        VARCHAR(255) DEFAULT NULL COMMENT '备注/审批意见',
    created_at    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    KEY idx_log_booking (booking_id),
    CONSTRAINT fk_log_booking FOREIGN KEY (booking_id) REFERENCES booking (id) ON DELETE CASCADE
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '预约流转日志表';
