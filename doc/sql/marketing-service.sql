-- FreshMart 营销服务 DDL
CREATE DATABASE IF NOT EXISTS freshmart_marketing DEFAULT CHARACTER SET utf8mb4;
USE freshmart_marketing;

-- 优惠券模板表
CREATE TABLE IF NOT EXISTS coupon (
    id              BIGINT AUTO_INCREMENT PRIMARY KEY,
    name            VARCHAR(200)     NOT NULL COMMENT '优惠券名称',
    type            VARCHAR(32)      NOT NULL COMMENT '类型: FULL_REDUCE=满减, DISCOUNT=折扣',
    value           DECIMAL(10,2)    NOT NULL COMMENT '满减金额/折扣值',
    min_amount      DECIMAL(10,2)    DEFAULT 0 COMMENT '最低消费金额',
    total_count     INT              NOT NULL COMMENT '发行总量',
    remaining_count INT              NOT NULL DEFAULT 0 COMMENT '剩余数量',
    per_user_limit  INT              DEFAULT 1 COMMENT '每人限领数量',
    start_time      DATETIME         DEFAULT NULL COMMENT '生效时间',
    end_time        DATETIME         DEFAULT NULL COMMENT '失效时间',
    status          INT              DEFAULT 1 COMMENT '状态: 1=启用 0=禁用',
    create_time     DATETIME         DEFAULT CURRENT_TIMESTAMP,
    update_time     DATETIME         DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    KEY idx_status (status)
) ENGINE=InnoDB COMMENT='优惠券模板表';

-- 用户优惠券表
CREATE TABLE IF NOT EXISTS user_coupon (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id     BIGINT           NOT NULL COMMENT '用户ID',
    coupon_id   BIGINT           NOT NULL COMMENT '优惠券ID',
    coupon_name VARCHAR(200)     DEFAULT NULL COMMENT '优惠券名称',
    status      INT              DEFAULT 0 COMMENT '0=未使用 1=已使用 2=已过期',
    obtain_time DATETIME         DEFAULT CURRENT_TIMESTAMP COMMENT '领取时间',
    use_time    DATETIME         DEFAULT NULL COMMENT '使用时间',
    KEY idx_user_id (user_id),
    KEY idx_coupon_id (coupon_id),
    UNIQUE KEY uk_user_coupon (user_id, coupon_id)
) ENGINE=InnoDB COMMENT='用户优惠券表';

-- 初始化测试数据
INSERT INTO coupon (name, type, value, min_amount, total_count, remaining_count, per_user_limit, start_time, end_time, status) VALUES
('满100减20',  'FULL_REDUCE', 20.00, 100.00, 10000, 10000, 2, '2026-01-01 00:00:00', '2026-12-31 23:59:59', 1),
('8折优惠券',  'DISCOUNT',     0.80,   0.00,  5000,  5000, 1, '2026-01-01 00:00:00', '2026-12-31 23:59:59', 1),
('满200减50',  'FULL_REDUCE', 50.00, 200.00,  3000,  3000, 1, '2026-01-01 00:00:00', '2026-12-31 23:59:59', 1),
('新用户专享', 'DISCOUNT',     0.50,   0.00, 50000, 50000, 1, '2026-01-01 00:00:00', '2026-12-31 23:59:59', 1),
('满50减10',   'FULL_REDUCE', 10.00,  50.00, 20000, 20000, 3, '2026-01-01 00:00:00', '2026-12-31 23:59:59', 1);
