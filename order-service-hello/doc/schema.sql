-- 创建数据库
CREATE DATABASE IF NOT EXISTS test_order
CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

USE test_order;

-- 订单表（用于演示事务消息）
CREATE TABLE `order_info` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '订单ID',
    `order_no` VARCHAR(32) NOT NULL COMMENT '订单号',
    `user_id` BIGINT NOT NULL COMMENT '用户ID',
    `product_id` BIGINT NOT NULL COMMENT '商品ID',
    `product_name` VARCHAR(128) DEFAULT NULL COMMENT '商品名称',
    `quantity` INT NOT NULL DEFAULT 1 COMMENT '购买数量',
    `amount` DECIMAL(10,2) NOT NULL COMMENT '订单金额',
    `status` TINYINT NOT NULL DEFAULT 0 COMMENT '订单状态：0-待支付，1-已支付，2-已取消',
    `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_order_no` (`order_no`),
    KEY `idx_user_id` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='订单表';

-- 库存表（用于演示乐观锁扣减库存）
CREATE TABLE `inventory` (
    `id` BIGINT NOT NULL AUTO_INCREMENT,
    `product_id` BIGINT NOT NULL COMMENT '商品ID',
    `product_name` VARCHAR(128) NOT NULL COMMENT '商品名称',
    `stock` INT NOT NULL DEFAULT 0 COMMENT '可用库存',
    `version` INT NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
    `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_product_id` (`product_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='库存表';

-- 初始化一条秒杀商品库存
INSERT INTO inventory (product_id, product_name, stock, version) VALUES
(1001, 'iPhone 16 Pro 256GB 沙漠金', 100, 0),
(1002, '华为 Mate 70 Pro 512GB 黑色', 50, 0);

-- 事务消息记录表（用于RocketMQ事务消息回查）
CREATE TABLE `transaction_message` (
    `id` BIGINT NOT NULL AUTO_INCREMENT,
    `transaction_id` VARCHAR(64) NOT NULL COMMENT '事务ID',
    `order_no` VARCHAR(32) NOT NULL COMMENT '订单号',
    `status` TINYINT NOT NULL DEFAULT 0 COMMENT '事务状态：0-未知，1-提交，2-回滚，3-需人工介入',
    `retry_count` INT NOT NULL DEFAULT 0 COMMENT '回查重试次数',
    `remark` VARCHAR(255) DEFAULT NULL COMMENT '备注',
    `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_transaction_id` (`transaction_id`),
    KEY `idx_order_no` (`order_no`),
    KEY `idx_status_retry` (`status`, `retry_count`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='事务消息记录表';

-- 死信消息记录表
CREATE TABLE `dead_letter_message` (
    `id` BIGINT NOT NULL AUTO_INCREMENT,
    `message_id` VARCHAR(64) NOT NULL COMMENT '消息ID',
    `topic` VARCHAR(64) NOT NULL COMMENT 'Topic',
    `tag` VARCHAR(64) COMMENT 'Tag',
    `message_body` TEXT COMMENT '消息内容',
    `fail_reason` VARCHAR(255) COMMENT '失败原因',
    `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    KEY `idx_message_id` (`message_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='死信消息记录表';