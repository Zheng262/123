-- =====================================================================
-- 校园场地预约系统 种子数据脚本  data.sql
-- 执行前请先执行 schema.sql
-- 执行方式：mysql -h127.0.0.1 -P3306 -uroot -p < data.sql（需先执行 schema.sql）
-- 演示账号（密码均为 123456，BCrypt 哈希存储）：
--   admin    / 123456  超级管理员
--   approver / 123456  场地管理员（陈老师）
--   student  / 123456  普通师生（林晨）
--   student2 / 123456  普通师生（周悦）
-- =====================================================================

USE campus_venue;

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

-- ---------- 角色（3 个） ----------
INSERT INTO sys_role (id, code, name, description) VALUES
(1, 'ADMIN', '超级管理员', '拥有系统全部权限：用户、角色、权限、场地、预约全流程管理'),
(2, 'APPROVER', '场地管理员', '维护场地信息，审批、驳回、核销预约单，查看全部预约记录'),
(3, 'USER', '普通师生', '浏览场地，提交、修改、取消、删除自己的预约申请，查看自己的预约进度');

-- ---------- 权限（25 个，粒度到接口/操作） ----------
INSERT INTO sys_permission (id, code, name, module, description) VALUES
(1,  'sys:user:list',            '用户查询',   '系统管理', '分页查询用户列表'),
(2,  'sys:user:create',          '用户新增',   '系统管理', '后台新增用户'),
(3,  'sys:user:update',          '用户修改',   '系统管理', '修改用户基本信息'),
(4,  'sys:user:delete',          '用户删除',   '系统管理', '删除用户'),
(5,  'sys:user:assign-role',     '分配角色',   '系统管理', '给用户分配多个角色'),
(6,  'sys:user:status',          '启用禁用',   '系统管理', '启用或禁用用户账号'),
(7,  'sys:role:list',            '角色查询',   '系统管理', '查询角色及角色权限'),
(8,  'sys:role:create',          '角色新增',   '系统管理', '新增角色'),
(9,  'sys:role:update',          '角色修改',   '系统管理', '修改角色信息'),
(10, 'sys:role:delete',          '角色删除',   '系统管理', '删除角色'),
(11, 'sys:role:assign-permission','分配权限',  '系统管理', '给角色分配权限，立即生效'),
(12, 'sys:permission:list',      '权限查询',   '系统管理', '查询全部权限项'),
(13, 'venue:list',               '场地查询',   '场地管理', '分页查询场地列表、查看场地详情'),
(14, 'venue:create',             '场地新增',   '场地管理', '新增场地'),
(15, 'venue:update',             '场地修改',   '场地管理', '修改场地信息、启用/停用'),
(16, 'venue:delete',             '场地删除',   '场地管理', '删除场地'),
(17, 'booking:list',             '我的预约',   '预约管理', '分页查询本人预约单'),
(18, 'booking:view-all',         '全部预约',   '预约管理', '查询全部预约单及流转日志'),
(19, 'booking:create',           '提交预约',   '预约管理', '提交新的场地预约申请'),
(20, 'booking:update',           '修改预约',   '预约管理', '修改本人待审批的预约单'),
(21, 'booking:delete',           '删除预约',   '预约管理', '删除本人的预约单'),
(22, 'booking:cancel',           '取消预约',   '预约管理', '取消本人待审批或已通过的预约'),
(23, 'booking:approve',          '审批通过',   '预约管理', '将待审批预约单审批通过'),
(24, 'booking:reject',           '审批驳回',   '预约管理', '驳回待审批预约单'),
(25, 'booking:complete',         '预约核销',   '预约管理', '将已通过预约单标记为已完成');

-- ---------- 角色-权限 ----------
-- 超级管理员：全部 25 项权限
INSERT INTO sys_role_permission (role_id, permission_id)
SELECT 1, id FROM sys_permission;

-- 场地管理员：场地管理与预约管理（权限 13~25）
INSERT INTO sys_role_permission (role_id, permission_id)
SELECT 2, id FROM sys_permission WHERE id BETWEEN 13 AND 25;

-- 普通师生：浏览场地 + 本人的预约增删改查与取消（13、17、19、20、21、22）
INSERT INTO sys_role_permission (role_id, permission_id) VALUES
(3, 13), (3, 17), (3, 19), (3, 20), (3, 21), (3, 22);

-- ---------- 用户（密码均为 123456，BCrypt 哈希） ----------
INSERT INTO sys_user (id, username, password, nickname, email, phone, status, token_version) VALUES
(1, 'admin',    '$2a$10$n0GWfD7q7KRgPbktSbJHHulg2DZBcEec94S7c0b1EBSeo4adLUSW6', '系统管理员', 'admin@wzut.edu.cn',    '13800000001', 1, 0),
(2, 'approver', '$2a$10$NIfiKDF7.fx7bQEH2ZSZtusRlgAkv02.XJYlDLg1b.Xh2ehZbcvRi', '陈老师',     'approver@wzut.edu.cn', '13800000002', 1, 0),
(3, 'student',  '$2a$10$YRpzt6VWHReta/HZtwuV3exLWRdHk3JJgz76xFS8ybPygJBJGh08i', '林晨',       'linchen@wzut.edu.cn',  '13800000003', 1, 0),
(4, 'student2', '$2a$10$zSTUSWXhvdEgOcIxS4R2/OBzTzifO6u3Y7dYuQ1/np0jk6Wl7lI76', '周悦',       'zhouyue@wzut.edu.cn',  '13800000004', 1, 0);

-- user_id, role_id
INSERT INTO sys_user_role (user_id, role_id) VALUES
(1, 1),
(2, 2),
(3, 3),
(4, 3);

-- ---------- 场地 ----------
INSERT INTO venue (id, code, name, category, building, capacity, open_time, close_time, status, description) VALUES
(1, 'V001', '博学楼A101',      '教室',     '博学楼A座',    60,  '08:00:00', '22:00:00', 1, '多媒体阶梯教室，配投影与扩音设备'),
(2, 'V002', '博学楼A203',      '教室',     '博学楼A座',    72,  '08:00:00', '22:00:00', 1, '普通多媒体教室，适合班会、答疑'),
(3, 'V003', '明理楼一层报告厅', '报告厅',   '明理楼',      320,  '08:00:00', '21:30:00', 1, '大型学术报告厅，配舞台灯光与录音系统'),
(4, 'V004', '行政楼第二会议室', '会议室',   '行政楼',      24,  '08:30:00', '20:00:00', 1, '圆桌会议室，适合小型会议与答辩'),
(5, 'V005', '体育馆羽毛球场',   '体育场馆', '体育馆',      32,  '07:00:00', '21:30:00', 1, '4 片标准羽毛球场，需自备球拍'),
(6, 'V006', '创新创业中心路演厅', '报告厅', '创新创业中心', 100, '09:00:00', '21:00:00', 0, '小型路演厅，设备检修中暂停开放');

-- ---------- 预约单 ----------
INSERT INTO booking (id, booking_no, venue_id, applicant_id, title, purpose, start_time, end_time, attendee_count, status, approver_id, approve_remark, approved_at, created_at) VALUES
(1, 'BK202612280001', 1, 3, '计算机24-3班期末主题班会', '期末总结、诚信考试教育',           '2026-12-30 14:00:00', '2026-12-30 16:00:00', 45,  'PENDING',   NULL, NULL,                          NULL,                  '2026-12-28 10:12:00'),
(2, 'BK202612240001', 4, 3, '学生党支部十二月主题党日', '支部专题学习与讨论',               '2026-12-27 09:00:00', '2026-12-27 11:00:00', 18,  'COMPLETED', 2,    '同意，请按时使用',            '2026-12-25 09:30:00', '2026-12-24 16:20:00'),
(3, 'BK202612260001', 3, 4, '人工智能学院学生讲座',     '面向全院的技术分享会',             '2027-01-05 19:00:00', '2027-01-05 21:00:00', 260, 'APPROVED',  2,    '同意，会后请恢复场地',        '2026-12-26 15:00:00', '2026-12-26 11:05:00'),
(4, 'BK202612270001', 2, 4, '社团联合会学期总结会',     '学生社团学期总结与评优',           '2026-12-28 10:00:00', '2026-12-28 12:00:00', 20,  'REJECTED',  2,    '该时段场地安排检修，请改约其他教室', '2026-12-27 09:40:00', '2026-12-27 08:30:00'),
(5, 'BK202612250002', 5, 3, '羽毛球友谊赛',             '院系间友谊赛',                     '2026-12-26 18:00:00', '2026-12-26 20:00:00', 16,  'CANCELLED', NULL, NULL,                          NULL,                  '2026-12-25 13:00:00'),
(6, 'BK202612270002', 2, 3, '程序设计课程答疑',         '面向大一新生的 C 语言答疑',        '2027-01-02 08:30:00', '2027-01-02 10:00:00', 30,  'APPROVED',  2,    '同意',                        '2026-12-27 16:10:00', '2026-12-27 15:30:00');

UPDATE booking SET updated_at = created_at WHERE 1 = 1;

-- ---------- 预约流转日志 ----------
INSERT INTO booking_log (booking_id, operator_id, operator_name, action, from_status, to_status, remark, created_at) VALUES
(1, 3, '林晨',   'SUBMIT',   NULL,       'PENDING',   NULL,                       '2026-12-28 10:12:00'),
(2, 3, '林晨',   'SUBMIT',   NULL,       'PENDING',   NULL,                       '2026-12-24 16:20:00'),
(2, 2, '陈老师', 'APPROVE',  'PENDING',  'APPROVED',  '同意，请按时使用',         '2026-12-25 09:30:00'),
(2, 2, '陈老师', 'COMPLETE', 'APPROVED', 'COMPLETED', '活动结束，场地已核验',     '2026-12-27 11:10:00'),
(3, 4, '周悦',   'SUBMIT',   NULL,       'PENDING',   NULL,                       '2026-12-26 11:05:00'),
(3, 2, '陈老师', 'APPROVE',  'PENDING',  'APPROVED',  '同意，会后请恢复场地',     '2026-12-26 15:00:00'),
(4, 4, '周悦',   'SUBMIT',   NULL,       'PENDING',   NULL,                       '2026-12-27 08:30:00'),
(4, 2, '陈老师', 'REJECT',   'PENDING',  'REJECTED',  '该时段场地安排检修，请改约其他教室', '2026-12-27 09:40:00'),
(5, 3, '林晨',   'SUBMIT',   NULL,       'PENDING',   NULL,                       '2026-12-25 13:00:00'),
(5, 3, '林晨',   'CANCEL',   'PENDING',  'CANCELLED', '活动取消',                 '2026-12-25 14:05:00'),
(6, 3, '林晨',   'SUBMIT',   NULL,       'PENDING',   NULL,                       '2026-12-27 15:30:00'),
(6, 2, '陈老师', 'APPROVE',  'PENDING',  'APPROVED',  '同意',                     '2026-12-27 16:10:00');

SET FOREIGN_KEY_CHECKS = 1;
