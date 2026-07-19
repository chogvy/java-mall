-- FreshMart 物流服务 DDL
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
