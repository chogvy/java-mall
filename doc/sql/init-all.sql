-- ============================================================
-- FreshMart 电商平台 — 全量数据库初始化脚本
-- 用法: mysql -u root -p < init-all.sql
-- ============================================================

-- ==================== 1. 商品服务 ====================
CREATE DATABASE IF NOT EXISTS freshmart_product DEFAULT CHARACTER SET utf8mb4;
USE freshmart_product;

CREATE TABLE IF NOT EXISTS product (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    name        VARCHAR(200)   NOT NULL COMMENT '商品名称',
    price       DECIMAL(10,2)  NOT NULL COMMENT '价格',
    stock       INT            NOT NULL DEFAULT 0 COMMENT '库存',
    category    VARCHAR(100)   DEFAULT NULL COMMENT '分类',
    image_url   VARCHAR(500)   DEFAULT NULL COMMENT '图片URL',
    create_time DATETIME       DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME       DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB COMMENT='商品表';

INSERT INTO product (name, price, stock, category) VALUES
('新鲜有机蔬菜', 19.90, 100, '蔬菜'),
('红富士苹果',   29.90, 80,  '水果'),
('进口牛油果',   39.90, 50,  '水果'),
('澳洲肥牛卷',   59.90, 30,  '肉类'),
('鲜活大闸蟹',   89.90, 20,  '海鲜'),
('有机纯牛奶',   49.90, 0,   '乳品');  -- 库存为0，演示已售罄


-- ==================== 2. 订单服务 ====================
CREATE DATABASE IF NOT EXISTS freshmart_order DEFAULT CHARACTER SET utf8mb4;
USE freshmart_order;

CREATE TABLE IF NOT EXISTS inventory (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    product_id  BIGINT  NOT NULL COMMENT '商品ID',
    stock       INT     NOT NULL DEFAULT 0 COMMENT '库存',
    version     INT     NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_product_id (product_id)
) ENGINE=InnoDB COMMENT='库存表';

INSERT INTO inventory (product_id, stock, version) VALUES
(1, 100, 0),
(2, 80,  0),
(3, 50,  0),
(4, 30,  0),
(5, 20,  0),
(6, 0,   0);

CREATE TABLE IF NOT EXISTS order_info (
    id           BIGINT AUTO_INCREMENT PRIMARY KEY,
    order_no     VARCHAR(64)    NOT NULL COMMENT '订单号',
    user_id      BIGINT         DEFAULT NULL COMMENT '用户ID',
    product_id   BIGINT         DEFAULT NULL COMMENT '商品ID',
    product_name VARCHAR(200)   DEFAULT NULL COMMENT '商品名称',
    quantity     INT            DEFAULT 0 COMMENT '数量',
    amount       DECIMAL(10,2)  DEFAULT 0 COMMENT '金额',
    status       INT            DEFAULT 0 COMMENT '0=待支付 1=已支付 2=已取消',
    create_time  DATETIME       DEFAULT CURRENT_TIMESTAMP,
    update_time  DATETIME       DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_order_no (order_no)
) ENGINE=InnoDB COMMENT='订单表';

CREATE TABLE IF NOT EXISTS transaction_message (
    id              BIGINT AUTO_INCREMENT PRIMARY KEY,
    transaction_id  VARCHAR(64)  NOT NULL COMMENT '事务ID',
    order_no        VARCHAR(64)  DEFAULT NULL COMMENT '订单号',
    biz_type        VARCHAR(32)  DEFAULT NULL COMMENT '业务类型',
    status          INT          DEFAULT 0 COMMENT '0=未知 1=已提交 2=已回滚 3=人工处理',
    retry_count     INT          DEFAULT 0 COMMENT '回查次数',
    create_time     DATETIME     DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_transaction_id (transaction_id)
) ENGINE=InnoDB COMMENT='事务消息表';

CREATE TABLE IF NOT EXISTS dead_letter_message (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    message_id  VARCHAR(128) DEFAULT NULL COMMENT '消息ID',
    topic       VARCHAR(128) DEFAULT NULL COMMENT 'Topic',
    content     TEXT         DEFAULT NULL COMMENT '消息内容',
    error_msg   TEXT         DEFAULT NULL COMMENT '错误信息',
    create_time DATETIME     DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB COMMENT='死信消息表';


-- ==================== 3. 退款服务 ====================
CREATE DATABASE IF NOT EXISTS freshmart_refund DEFAULT CHARACTER SET utf8mb4;
USE freshmart_refund;

CREATE TABLE IF NOT EXISTS refund_request (
    id                   BIGINT AUTO_INCREMENT PRIMARY KEY,
    process_instance_id  VARCHAR(64)    DEFAULT NULL COMMENT 'Flowable流程实例ID',
    user_id              BIGINT         DEFAULT NULL COMMENT '用户ID',
    order_no             VARCHAR(64)    DEFAULT NULL COMMENT '订单号',
    refund_amount        DECIMAL(10,2)  DEFAULT 0 COMMENT '退款金额',
    refund_reason        VARCHAR(500)   DEFAULT NULL COMMENT '退款原因',
    status               VARCHAR(32)    DEFAULT 'PENDING' COMMENT '状态',
    create_time          DATETIME       DEFAULT CURRENT_TIMESTAMP,
    update_time          DATETIME       DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB COMMENT='退款申请表';


-- ==================== 4. 支付服务 ====================
CREATE DATABASE IF NOT EXISTS freshmart_payment DEFAULT CHARACTER SET utf8mb4;
USE freshmart_payment;

CREATE TABLE IF NOT EXISTS account (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    account_no  VARCHAR(64)     NOT NULL COMMENT '账号',
    username    VARCHAR(100)    DEFAULT NULL COMMENT '用户名',
    balance     DECIMAL(18,2)   NOT NULL DEFAULT 0.00 COMMENT '余额',
    version     INT             NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
    create_time DATETIME        DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME        DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_account_no (account_no)
) ENGINE=InnoDB COMMENT='账户表';

CREATE TABLE IF NOT EXISTS transfer_record (
    id           BIGINT AUTO_INCREMENT PRIMARY KEY,
    transfer_no  VARCHAR(64)     NOT NULL COMMENT '转账流水号',
    from_account VARCHAR(64)     NOT NULL COMMENT '付款方账号',
    to_account   VARCHAR(64)     NOT NULL COMMENT '收款方账号',
    amount       DECIMAL(18,2)   NOT NULL COMMENT '转账金额',
    status       INT             DEFAULT 0 COMMENT '0=处理中 1=成功 2=失败',
    remark       VARCHAR(255)    DEFAULT NULL COMMENT '备注',
    create_time  DATETIME        DEFAULT CURRENT_TIMESTAMP,
    KEY idx_transfer_no (transfer_no),
    KEY idx_from_account (from_account),
    KEY idx_to_account (to_account)
) ENGINE=InnoDB COMMENT='转账记录表';

INSERT INTO account (account_no, username, balance, version) VALUES
('zhangsan', '张三', 10000.00, 0),
('lisi',     '李四',  5000.00, 0),
('wangwu',   '王五',  3000.00, 0);


-- ==================== 5. 物流服务 ====================
CREATE DATABASE IF NOT EXISTS freshmart_logistics DEFAULT CHARACTER SET utf8mb4;
USE freshmart_logistics;

CREATE TABLE IF NOT EXISTS logistics_track (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    rider_id    INT            DEFAULT NULL COMMENT '骑手ID',
    order_id    VARCHAR(64)    DEFAULT NULL COMMENT '订单号',
    lat         DOUBLE         DEFAULT NULL COMMENT '纬度',
    lng         DOUBLE         DEFAULT NULL COMMENT '经度',
    temperature DOUBLE         DEFAULT NULL COMMENT '冷链温度',
    report_time DATETIME       DEFAULT CURRENT_TIMESTAMP COMMENT '上报时间',
    KEY idx_rider_id (rider_id),
    KEY idx_order_id (order_id)
) ENGINE=InnoDB COMMENT='物流轨迹表';
