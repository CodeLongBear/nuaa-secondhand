-- ============================================================
-- 08 按实际查询补复合索引（迁移脚本）
-- 执行：mysql -u root -p campus_secondhand < 08-add-indexes.sql
-- 回退：mysql -u root -p campus_secondhand < 08-drop-indexes.sql
-- ============================================================
USE campus_secondhand;

-- 商品列表：status=1 ORDER BY create_time DESC
ALTER TABLE tb_goods ADD INDEX idx_status_time (status, create_time);

-- 用户商品：seller_id + status=1 ORDER BY create_time DESC
ALTER TABLE tb_goods ADD INDEX idx_seller_status_time (seller_id, status, create_time);

-- 订单：买家/卖家 + 创建时间
ALTER TABLE tb_order ADD INDEX idx_buyer_time (buyer_id, create_time);
ALTER TABLE tb_order ADD INDEX idx_seller_time (seller_id, create_time);

-- 消息：接收人 + 创建时间
ALTER TABLE tb_message ADD INDEX idx_to_user_time (to_user_id, create_time);

-- 评价：目标用户 + 创建时间
ALTER TABLE tb_review ADD INDEX idx_target_time (target_user_id, create_time);
