-- ============================================================
-- 08 回退脚本：删除 08-add-indexes.sql 新增的复合索引
-- 执行：mysql -u root -p campus_secondhand < 08-drop-indexes.sql
-- ============================================================
USE campus_secondhand;

ALTER TABLE tb_goods DROP INDEX idx_status_time;
ALTER TABLE tb_goods DROP INDEX idx_seller_status_time;
ALTER TABLE tb_order DROP INDEX idx_buyer_time;
ALTER TABLE tb_order DROP INDEX idx_seller_time;
ALTER TABLE tb_message DROP INDEX idx_to_user_time;
ALTER TABLE tb_review DROP INDEX idx_target_time;
