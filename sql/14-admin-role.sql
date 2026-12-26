-- ============================================================
-- 管理员角色迁移脚本：tb_user 新增 role 字段 + 创建 admin 账号
-- 执行：mysql -u root -p campus_secondhand < 14-admin-role.sql
-- ============================================================
USE campus_secondhand;
SET NAMES utf8mb4;

ALTER TABLE tb_user ADD COLUMN role INT DEFAULT 0 COMMENT '角色：0 普通用户 1 管理员';

-- 创建/更新管理员账号（学号 admin，角色 1）
INSERT INTO tb_user (student_no, nickname, school, credit, reward, role)
VALUES ('admin', '管理员', '计算机学院', 0, 0, 1)
ON DUPLICATE KEY UPDATE role = 1, nickname = '管理员';
