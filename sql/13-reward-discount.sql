-- ============================================================
-- 取消订单退奖励金迁移脚本：tb_order 新增 reward_discount 字段
-- 执行：mysql -u root -p campus_secondhand < 13-reward-discount.sql
-- ============================================================
USE campus_secondhand;

ALTER TABLE tb_order ADD COLUMN reward_discount INT DEFAULT 0 COMMENT '本单抵扣的奖励金（取消订单时原数退回）';
