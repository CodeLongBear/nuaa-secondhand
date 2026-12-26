-- ============================================================
-- 校园二手交易平台 数据库初始化脚本
-- 执行方式：mysql -u root -p < sql/init.sql
-- ============================================================

CREATE DATABASE IF NOT EXISTS campus_secondhand DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;
USE campus_secondhand;

-- 用户表
CREATE TABLE IF NOT EXISTS tb_user (
    id          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    student_no  VARCHAR(20)  NOT NULL                COMMENT '学号（登录账号）',
    nickname    VARCHAR(50)  DEFAULT NULL            COMMENT '昵称',
    password    VARCHAR(100) DEFAULT NULL            COMMENT '密码',
    phone       VARCHAR(20)  DEFAULT NULL            COMMENT '手机号',
    avatar      VARCHAR(255) DEFAULT NULL            COMMENT '头像',
    school      VARCHAR(100) DEFAULT NULL            COMMENT '学院',
    credit      INT          DEFAULT 0               COMMENT '积分',
    reward      INT          DEFAULT 0               COMMENT '奖励金（签到获取，购买可抵扣，单位：元）',
    role        INT          DEFAULT 0               COMMENT '角色：0 普通用户 1 管理员',
    create_time DATETIME     DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    deleted     TINYINT      DEFAULT 0               COMMENT '逻辑删除 0否1是',
    PRIMARY KEY (id),
    UNIQUE KEY uk_student_no (student_no)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户表';

-- 商品表
CREATE TABLE IF NOT EXISTS tb_goods (
    id            BIGINT        NOT NULL AUTO_INCREMENT COMMENT '主键',
    title         VARCHAR(100)  NOT NULL                 COMMENT '标题',
    description   TEXT                                   COMMENT '描述',
    category      VARCHAR(50)   DEFAULT NULL             COMMENT '分类',
    price         DECIMAL(10,2) NOT NULL                 COMMENT '价格',
    images        VARCHAR(1000) DEFAULT NULL             COMMENT '图片URL逗号分隔',
    status        TINYINT       DEFAULT 1                COMMENT '状态 1在售 2已售 3下架',
    seller_id     BIGINT        NOT NULL                 COMMENT '卖家id',
    longitude     DOUBLE        DEFAULT NULL             COMMENT '经度',
    latitude      DOUBLE        DEFAULT NULL             COMMENT '纬度',
    location      VARCHAR(100)  DEFAULT NULL             COMMENT '位置描述',
    condition_desc VARCHAR(200) DEFAULT NULL             COMMENT '成色描述',
    view_count    INT           DEFAULT 0                COMMENT '浏览量',
    stock         INT           DEFAULT 1                COMMENT '库存',
    is_hot        TINYINT       DEFAULT 0                COMMENT '是否热门抢购 0否1是',
    create_time   DATETIME      DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time   DATETIME      DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    deleted       TINYINT       DEFAULT 0                COMMENT '逻辑删除',
    PRIMARY KEY (id),
    KEY idx_seller (seller_id),
    KEY idx_category (category),
    KEY idx_status_time (status, create_time),
    KEY idx_seller_status_time (seller_id, status, create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='商品表';

-- 订单表
CREATE TABLE IF NOT EXISTS tb_order (
    id          BIGINT        NOT NULL AUTO_INCREMENT COMMENT '主键',
    order_no    VARCHAR(40)   NOT NULL                 COMMENT '订单号',
    goods_id    BIGINT        NOT NULL                 COMMENT '商品id',
    buyer_id    BIGINT        NOT NULL                 COMMENT '买家id',
    seller_id   BIGINT        NOT NULL                 COMMENT '卖家id',
    price       DECIMAL(10,2) NOT NULL                 COMMENT '成交价',
    reward_discount INT       DEFAULT 0                COMMENT '本单抵扣的奖励金（取消订单时原数退回）',
    status      TINYINT       DEFAULT 1                COMMENT '状态 1已拍 2面交中 3已完成 4已取消',
    create_time DATETIME      DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME      DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    KEY idx_buyer (buyer_id),
    KEY idx_seller (seller_id),
    KEY idx_buyer_time (buyer_id, create_time),
    KEY idx_seller_time (seller_id, create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='订单表';

-- 关注表
CREATE TABLE IF NOT EXISTS tb_follow (
    id             BIGINT   NOT NULL AUTO_INCREMENT COMMENT '主键',
    user_id        BIGINT   NOT NULL                 COMMENT '关注者id',
    follow_user_id BIGINT   NOT NULL                 COMMENT '被关注者id',
    create_time    DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_user_follow (user_id, follow_user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='关注表';

-- 评价表（交易完成后互评）
CREATE TABLE IF NOT EXISTS tb_review (
    id             BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    order_id       BIGINT       NOT NULL                COMMENT '订单id',
    reviewer_id    BIGINT       NOT NULL                COMMENT '评价人id',
    target_user_id BIGINT       NOT NULL                COMMENT '被评价人id',
    score          TINYINT      NOT NULL                COMMENT '评分 1-5',
    content        VARCHAR(500) DEFAULT NULL            COMMENT '评价内容',
    create_time    DATETIME     DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_order_reviewer (order_id, reviewer_id),
    KEY idx_target_time (target_user_id, create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='评价表';

-- 评论表（商品留言，支持回复）
CREATE TABLE IF NOT EXISTS tb_comment (
    id          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    goods_id    BIGINT       NOT NULL                COMMENT '商品id',
    user_id     BIGINT       NOT NULL                COMMENT '评论人id',
    parent_id   BIGINT       DEFAULT 0               COMMENT '父评论id，0=顶层',
    content     VARCHAR(500) NOT NULL                COMMENT '评论内容',
    create_time DATETIME     DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (id),
    KEY idx_goods (goods_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='评论表';

-- 收藏表
CREATE TABLE IF NOT EXISTS tb_favorite (
    id          BIGINT   NOT NULL AUTO_INCREMENT COMMENT '主键',
    user_id     BIGINT   NOT NULL                 COMMENT '用户id',
    goods_id    BIGINT   NOT NULL                 COMMENT '商品id',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_user_goods (user_id, goods_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='收藏表';

-- 站内消息表
CREATE TABLE IF NOT EXISTS tb_message (
    id           BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    from_user_id BIGINT       NOT NULL                COMMENT '发送者id，0=系统',
    to_user_id   BIGINT       NOT NULL                COMMENT '接收者id',
    type         TINYINT      NOT NULL                COMMENT '类型 1下单 2评论 3关注 4评价',
    content      VARCHAR(500) DEFAULT NULL            COMMENT '消息内容',
    goods_id     BIGINT       DEFAULT NULL            COMMENT '关联商品id',
    is_read      TINYINT      DEFAULT 0               COMMENT '是否已读 0否1是',
    create_time  DATETIME     DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (id),
    KEY idx_to_user (to_user_id, is_read),
    KEY idx_to_user_time (to_user_id, create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='站内消息表';

-- 签到表
CREATE TABLE IF NOT EXISTS tb_sign (
    id          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    user_id     BIGINT       NOT NULL                 COMMENT '签到用户id',
    sign_date   DATE         NOT NULL                 COMMENT '签到日期',
    create_time DATETIME     DEFAULT CURRENT_TIMESTAMP COMMENT '签到时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_user_date (user_id, sign_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='签到表';

-- ============================================================
-- 初始化测试数据（可选，便于开发调试）
-- ============================================================
-- 以下种子数据仅用于空库，已有数据请跳过此段。
INSERT INTO tb_user (id, student_no, nickname, school, credit)
VALUES (1, '20210001', '测试同学', '计算机学院', 0);

INSERT INTO tb_goods (id, title, description, category, price, images, status, seller_id, longitude, latitude, location, condition_desc, view_count, stock, is_hot, create_time, update_time, deleted)
VALUES
(1,'高等数学教材','同济版高数第七版，九成新，无笔记','书籍',15.00,'/uploads/photo01.jpg',1,1,118.79,31.9388,'将军路校区','九成新',0,1,0,'2026-11-10 23:01:36','2026-12-22 12:44:49',0),
(2,'iPad 2021','iPad 9代 64G WiFi，功能正常，送保护壳','数码',1800.00,'/uploads/photo02.jpg',1,1,118.79,31.9388,'将军路校区','九成新',0,1,0,'2026-11-10 23:01:36','2026-11-11 22:18:53',0),
(3,'通勤自行车','通勤自行车，车况良好，可试骑','生活用品',200.00,'/uploads/photo03.jpg',1,1,118.79,31.9388,'将军路校区','八成新',0,1,0,'2026-11-10 23:01:36','2026-11-11 22:18:53',0),
(4,'机械键盘','Cherry 红轴机械键盘，按键灵敏','数码',150.00,'/uploads/photo04.jpg',1,1,118.79,31.9388,'将军路校区','九成新',0,5,1,'2026-11-10 23:01:36','2026-11-12 21:27:29',0),
(5,'山地自行车','捷安特山地车，变速顺畅，骑行轻松','运动',380.00,'/uploads/photo05.jpg',1,1,118.793,31.939,'将军路校区','八成新',0,1,0,'2026-11-11 17:12:22','2026-11-11 22:18:53',0),
(6,'考研英语真题集','近十年真题汇编，含详解，少量标注','书籍',20.00,'/uploads/photo06.jpg',1,1,118.793,31.939,'将军路校区','七成新及以下',0,1,0,'2026-11-11 17:12:22','2026-11-12 20:45:42',0),
(7,'头戴式电竞耳机','7.1 声道电竞耳机，带麦克风，音质好','数码',120.00,'/uploads/photo07.jpg',1,1,118.793,31.939,'将军路校区','九成新',0,3,1,'2026-11-11 17:12:22','2026-12-22 11:12:56',0),
(8,'护眼台灯','三档调光护眼台灯，宿舍学习必备','生活用品',30.00,'/uploads/photo08.jpg',1,1,118.793,31.939,'将军路校区','九成新',0,4,0,'2026-11-11 17:12:22','2026-11-11 22:18:53',0),
(10,'数位板','手绘数位板，绘画设计专用，附压感笔','数码',260.00,'/uploads/photo10.jpg',1,1,118.807,32.038,'明故宫校区','九成新',0,1,0,'2026-11-11 17:12:22','2026-11-11 22:18:53',0),
(11,'考研政治资料','肖秀荣全套+徐涛网课笔记，重点已划','书籍',25.00,'/uploads/photo11.jpg',1,1,118.807,32.038,'明故宫校区','七成新及以下',0,1,0,'2026-11-11 17:12:22','2026-11-11 22:18:53',0),
(12,'加湿器','静音加湿器，秋冬宿舍防干燥','生活用品',40.00,'/uploads/photo12.jpg',1,1,118.807,32.038,'明故宫校区','九成新',0,3,0,'2026-11-11 17:12:22','2026-11-11 22:18:53',0),
(13,'冬季棉服','加厚棉服，保暖效果好，尺码 L','服饰',90.00,'/uploads/photo13.jpg',1,1,118.807,32.038,'明故宫校区','八成新',0,1,0,'2026-11-11 17:12:22','2026-11-11 22:18:53',0),
(14,'民谣吉他','41寸民谣吉他，音色不错，送琴包','其他',300.00,'/uploads/photo14.jpg',1,1,118.807,32.038,'明故宫校区','八成新',0,1,0,'2026-11-11 17:12:22','2026-11-11 22:18:53',0),
(15,'平板电脑支架','铝合金折叠支架，追剧上网课两用','数码',25.00,'/uploads/photo15.jpg',1,1,119.47,31.42,'天目湖校区','全新',0,5,0,'2026-11-11 17:12:22','2026-11-11 22:18:53',0),
(16,'高等数学习题集','同济配套习题集，含答案解析','书籍',15.00,'/uploads/photo16.jpg',1,1,119.47,31.42,'天目湖校区','八成新',0,2,0,'2026-11-11 17:12:22','2026-11-11 22:18:53',0),
(17,'羽毛球拍一对','碳素球拍一对，轻便耐用，送球','运动',60.00,'/uploads/photo17.jpg',1,1,119.47,31.42,'天目湖校区','九成新',0,2,0,'2026-11-11 17:12:22','2026-11-11 22:18:53',0),
(18,'全新帆布鞋','全新帆布鞋 42 码，未拆吊牌','服饰',70.00,'/uploads/photo18.jpg',1,1,119.47,31.42,'天目湖校区','全新',0,3,0,'2026-11-11 17:12:22','2026-11-11 22:18:53',0),
(19,'宿舍床上桌','折叠床上小桌，稳固，学习追剧方便','生活用品',35.00,'/uploads/photo19.jpg',1,1,119.47,31.42,'天目湖校区','九成新',0,4,0,'2026-11-11 17:12:22','2026-11-11 22:18:53',0),
(20,'蓝牙小音箱','便携蓝牙音箱，续航长，低音足','数码',150.00,'/uploads/photo20.jpg',1,1,119.47,31.42,'天目湖校区','九成新',0,3,1,'2026-11-11 17:12:22','2026-11-12 21:27:29',0),
(21,'斯伯丁篮球','正品斯伯丁，室内外通用，手感好','运动',45.00,'/uploads/photo09.jpg',1,1,118.793,31.939,'将军路校区','八成新',0,2,1,'2026-11-12 21:24:04','2026-11-12 21:27:29',0);
