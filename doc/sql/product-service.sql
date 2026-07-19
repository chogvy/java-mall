-- FreshMart 商品服务 DDL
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
('有机纯牛奶',   49.90, 0,   '乳品');
