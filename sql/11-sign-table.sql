-- ============================================================
-- 签到持久化迁移脚本：新增 tb_sign 表
-- 执行：mysql -u root -p campus_secondhand < 11-sign-table.sql
-- ============================================================
USE campus_secondhand;

CREATE TABLE IF NOT EXISTS tb_sign (
    id          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    user_id     BIGINT       NOT NULL                 COMMENT '签到用户id',
    sign_date   DATE         NOT NULL                 COMMENT '签到日期',
    create_time DATETIME     DEFAULT CURRENT_TIMESTAMP COMMENT '签到时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_user_date (user_id, sign_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='签到表';
