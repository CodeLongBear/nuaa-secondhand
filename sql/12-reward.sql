-- ============================================================
-- 签到奖励金迁移脚本：tb_user 新增 reward 字段
-- 执行：mysql -u root -p campus_secondhand < 12-reward.sql
-- ============================================================
USE campus_secondhand;

ALTER TABLE tb_user ADD COLUMN reward INT DEFAULT 0 COMMENT '奖励金（签到获取，购买可抵扣，单位：元）';
