-- ============================================================
-- 并发演示记录迁移脚本：新增 tb_demo_record 表
-- 执行：mysql -u root -p campus_secondhand < 15-demo-record.sql
-- ============================================================
USE campus_secondhand;

CREATE TABLE IF NOT EXISTS tb_demo_record (
    id           BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    goods_id     BIGINT       DEFAULT NULL             COMMENT '商品id',
    goods_title  VARCHAR(100) DEFAULT NULL             COMMENT '商品标题',
    count        INT          DEFAULT 0                COMMENT '抢购人数',
    success      INT          DEFAULT 0                COMMENT '成功下单数',
    fail         INT          DEFAULT 0                COMMENT '被拦截数',
    stock_before INT          DEFAULT 0                COMMENT '演示前库存',
    stock_after  INT          DEFAULT 0                COMMENT '演示后库存',
    fail_reasons VARCHAR(1000) DEFAULT NULL            COMMENT '失败原因(JSON)',
    create_time  DATETIME     DEFAULT CURRENT_TIMESTAMP COMMENT '演示时间',
    PRIMARY KEY (id),
    KEY idx_create_time (create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='并发演示记录表';
