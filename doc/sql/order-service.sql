-- FreshMart 订单服务 DDL
CREATE DATABASE IF NOT EXISTS freshmart_order DEFAULT CHARACTER SET utf8mb4;
USE freshmart_order;

-- 库存表（乐观锁）
CREATE TABLE IF NOT EXISTS inventory (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    product_id  BIGINT  NOT NULL COMMENT '商品ID',
    stock       INT     NOT NULL DEFAULT 0 COMMENT '库存',
    version     INT     NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_product_id (product_id)
) ENGINE=InnoDB COMMENT='库存表';

INSERT INTO inventory (product_id, stock, version) VALUES
(1, 100, 0), (2, 80, 0), (3, 50, 0), (4, 30, 0), (5, 20, 0), (6, 0, 0);

-- 订单表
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

-- 事务消息表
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

-- 死信消息表
CREATE TABLE IF NOT EXISTS dead_letter_message (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    message_id  VARCHAR(128) DEFAULT NULL COMMENT '消息ID',
    topic       VARCHAR(128) DEFAULT NULL COMMENT 'Topic',
    content     TEXT         DEFAULT NULL COMMENT '消息内容',
    error_msg   TEXT         DEFAULT NULL COMMENT '错误信息',
    create_time DATETIME     DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB COMMENT='死信消息表';
