-- FreshMart 退款服务 DDL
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
