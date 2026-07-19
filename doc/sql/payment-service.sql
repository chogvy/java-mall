-- FreshMart 支付服务 DDL
CREATE DATABASE IF NOT EXISTS freshmart_payment DEFAULT CHARACTER SET utf8mb4;
USE freshmart_payment;

-- 账户表（乐观锁版本号）
CREATE TABLE IF NOT EXISTS account (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    account_no  VARCHAR(64)     NOT NULL COMMENT '账号（如 zhangsan, lisi）',
    username    VARCHAR(100)    DEFAULT NULL COMMENT '用户名',
    balance     DECIMAL(18,2)   NOT NULL DEFAULT 0.00 COMMENT '余额',
    version     INT             NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
    create_time DATETIME        DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME        DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_account_no (account_no)
) ENGINE=InnoDB COMMENT='账户表';

-- 转账记录表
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

-- 初始化测试账户（张三 10000，李四 5000）
INSERT INTO account (account_no, username, balance, version) VALUES
('zhangsan', '张三', 10000.00, 0),
('lisi',     '李四',  5000.00, 0),
('wangwu',   '王五',  3000.00, 0);
