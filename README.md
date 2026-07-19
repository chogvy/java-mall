# FreshMart 电商平台

基于 Spring Cloud Alibaba 微服务架构的生鲜电商平台，涵盖商品管理、订单处理、支付风控、退款审批、物流追踪和消息通知等核心业务场景。

## 项目结构

```
javaMall
├── portal-service        # 前端门户 — Thymeleaf 页面 + OpenFeign 调用后端
├── product-service       # 商品服务 — CRUD + Canal 实时缓存同步
├── order-service         # 订单服务 — RocketMQ 事务消息 + 库存乐观锁
├── payment-service       # 支付服务 — Sentinel 流控/熔断/降级演示
├── refund-service        # 退款服务 — Flowable 工作流退款审批
├── logistics-server      # 物流网关 — Netty TCP Server 接收骑手位置上报
├── logistics-simulator   # 骑手模拟器 — Netty TCP Client 模拟位置上报
├── notification-service  # 通知服务 — Freemarker 订单邮件 + Velocity 电子发票
├── marketing-service     # 营销服务 — Redisson 分布式锁 + 高并发抢优惠券
├── doc/sql/              # 数据库初始化 SQL 脚本
└── data/                 # 内嵌数据库文件
```

## 技术栈

| 类别 | 技术 | 版本 |
|------|------|------|
| 基础框架 | Spring Boot | 2.7.14 |
| 微服务 | Spring Cloud 2021.0.8 + Spring Cloud Alibaba 2021.0.5.0 |
| 服务注册/配置 | Nacos | — |
| 数据库 | MySQL 8.0 | — |
| ORM | MyBatis Plus | 3.5.3.1 |
| 缓存 | Redis | — |
| 消息队列 | RocketMQ + Kafka | RocketMQ 2.2.3 |
| 流量治理 | Sentinel | 1.8.6 |
| 工作流引擎 | Flowable | 6.8.0 |
| 模板引擎 | Freemarker + Velocity | Velocity 2.3 |
| 网络通信 | Netty | 4.1.100.Final |
| 缓存同步 | Canal (MySQL Binlog → Kafka → 消费者) | — |
| JDK | Java 8 | — |

## 微服务概览

### 1. 前端门户 (portal-service)

- **端口**: `8014`
- **中间件**: Nacos、OpenFeign、Thymeleaf
- **数据库**: 无
- **核心功能**:
  - 商品列表首页 (`/`)
  - 商品详情页 (`/product/{id}`)
  - 确认订单页 → 调用 order-service 创建订单
  - 支付页面 → 调用 payment-service 处理支付
  - 下单成功 / 支付结果展示
  - 购物车页面
  - 通过 OpenFeign + Nacos 调用后端微服务（product-service / order-service / payment-service）

### 2. 商品服务 (product-service)

- **端口**: `8010`
- **中间件**: MySQL、Redis、Kafka（Canal 同步）
- **数据库**: `freshmart_product`
- **核心功能**:
  - 商品 CRUD（新增/更新/删除/查询）
  - **Read-Through 缓存模式**：查询先走 Redis，miss 再查 MySQL 并回填
  - **Canal 实时同步**：监听 MySQL binlog → 发送 Kafka 消息 → 消费者刷新/删除 Redis 缓存
  - 缓存 TTL 30 分钟自动过期

### 2. 订单服务 (order-service)

- **端口**: `8011`
- **中间件**: MySQL、RocketMQ
- **数据库**: `freshmart_order`
- **核心功能**:
  - 下单流程：接收订单 → RocketMQ 事务半消息 → 本地事务扣库存 → 提交/回滚
  - **乐观锁库存扣减**：`UPDATE ... WHERE stock >= #{quantity} AND version = #{version}`
  - 事务消息回查机制（Producer 回调 `executeLocalTransaction`）
  - 延迟消息模拟超时取消订单
  - 死信消息测试（死信队列消费 → 落库 `dead_letter_message`）
  - CPU 密集计算 / 内存溢出故障演示接口

### 3. 支付服务 (payment-service)

- **端口**: `8012`
- **中间件**: MySQL、Sentinel（控制台 + Nacos 数据源）、Nacos
- **数据库**: `freshmart_payment`
- **核心功能**:
  - 支付接口（模拟 30% 失败 / 55% 慢调用 / 15% 成功）
  - **Sentinel 流控**：QPS 限流
  - **Sentinel 熔断降级**：慢调用比例 / 异常比例熔断
  - **高并发转账**：乐观锁 CAS 更新 + 自动重试，保证余额一致性
  - 转账记录持久化，流水可追溯
  - BlockHandler 流控兜底 + Fallback 业务异常降级
  - 规则持久化至 Nacos（`payment-service-flow-rules`）

### 4. 退款服务 (refund-service)

- **端口**: `8013`
- **中间件**: MySQL、Flowable 工作流引擎
- **数据库**: `freshmart_refund`（业务表 + Flowable 自动建表）
- **核心功能**:
  - 发起退款审批：POST `/api/refunds/apply`
  - 查询待办任务：GET `/api/refunds/tasks/{assignee}`
  - 完成任务审批：POST `/api/refunds/complete`
  - 查询流程历史：GET `/api/refunds/history`
  - Flowable 工作流定义 (`refund-approval.bpmn20.xml`)

### 5. 物流网关 (logistics-server)

- **端口**: `8888`（Netty TCP）
- **中间件**: MySQL、Netty、Kafka
- **数据库**: `freshmart_logistics`
- **核心功能**:
  - Netty TCP Server 接收骑手客户端连接
  - 自定义协议解码（`ProtocolDecoder`）
  - 骑手位置数据入库（`logistics_track` 表）
  - 心跳检测（60s 无心跳自动断开）
  - 位置数据发送 Kafka（供下游消费）

### 6. 骑手模拟器 (logistics-simulator)

- **端口**: 无（作为 TCP Client 连接物流网关 `8888`）
- **中间件**: Netty
- **数据库**: 无
- **核心功能**:
  - 模拟骑手上线 → 定时上报 GPS 位置 + 冷链温度数据
  - 自定义协议编码（`ProtocolEncoder`）
  - 断线自动重连（5 秒间隔）

### 7. 通知服务 (notification-service)

- **端口**: `8015`
- **中间件**: RocketMQ、Freemarker、Velocity
- **数据库**: 无
- **核心功能**:
  - 消费 `order-transaction-topic` → Freemarker 渲染订单确认邮件
  - 消费 `payment-topic` → Velocity 渲染电子发票
  - 模板文件：`order-confirmation.ftl`、`invoice.vm`

### 8. 营销服务 (marketing-service)

- **端口**: `8016`
- **中间件**: MySQL、Redis、Redisson
- **数据库**: `freshmart_marketing`
- **核心功能**:
  - **高并发抢优惠券**：Redisson 分布式锁 + Redis 原子 DECR
  - **启动预热**：`CommandLineRunner` 自动加载优惠券模板到 Redis
  - **防超卖**：分布式锁 + Redis 库存扣减，保证不超发
  - **防重复领取**：Redis Set 记录用户已领取关系
  - **每人限领**：支持 perUserLimit 配置
  - 优惠券 CRUD，修改自动同步 Redis
  - 支持 4000 万用户规模

## 中间件端口汇总

| 中间件 | 端口 | 用途 |
|--------|------|------|
| MySQL | 3306 | 所有业务数据库 |
| Redis | 6379 | 商品缓存、优惠券库存 |
| Kafka | 9092 | Canal binlog 消息 |
| RocketMQ Name Server | 9876 | 事务消息 / 延迟消息 |
| Sentinel Dashboard | 8080 | 流量监控面板 |
| Sentinel Transport | 8719 | Sentinel 客户端通信 |
| Nacos | 8848 | 服务注册 & Sentinel 规则持久化 |

## 微服务端口汇总

| 服务 | HTTP 端口 | TCP 端口 | 说明 |
|------|-----------|----------|------|
| portal-service | 8014 | — | Thymeleaf 前端页面 |
| product-service | 8010 | — | 商品 CRUD |
| order-service | 8011 | — | 订单 + 事务消息 |
| payment-service | 8012 | — | 支付 + Sentinel |
| refund-service | 8013 | — | 退款工作流 |
| logistics-server | — | 8888 | Netty TCP 网关 |
| logistics-simulator | — | — | TCP 客户端 |
| notification-service | 8015 | — | 模板通知 |
| marketing-service | 8016 | — | 营销抢券 |

## 数据库

| 数据库 | 所属服务 | 说明 |
|--------|----------|------|
| `freshmart_product` | product-service | 商品表 |
| `freshmart_order` | order-service | 订单表 + 库存表 + 事务消息表 + 死信消息表 |
| `freshmart_payment` | payment-service | 账户表 + 转账记录表 |
| `freshmart_refund` | refund-service | 退款申请表 + Flowable 引擎表 |
| `freshmart_logistics` | logistics-server | 物流轨迹表 |
| `freshmart_marketing` | marketing-service | 优惠券模板表 + 用户优惠券表 |

## 快速开始

### 1. 环境准备

确保以下中间件已启动：

```bash
# MySQL (3306)、Redis (6379)、Kafka (9092)
# RocketMQ Name Server (9876)、Nacos (8848)
# Sentinel Dashboard (8080) — 可选
```

### 2. 初始化数据库

```bash
mysql -u root -p < doc/sql/init-all.sql
```

### 3. 编译项目

```bash
mvn clean package -DskipTests
```

### 4. 启动服务

按顺序启动各微服务：

```bash
# 1. 基础服务
mvn -pl product-service spring-boot:run
mvn -pl order-service spring-boot:run
mvn -pl payment-service spring-boot:run
mvn -pl refund-service spring-boot:run

# 2. 物流服务 (先启动 server 再启动 simulator)
mvn -pl logistics-server spring-boot:run
mvn -pl logistics-simulator spring-boot:run

# 3. 通知服务
mvn -pl notification-service spring-boot:run

# 4. 前端门户（访问 http://localhost:8014）
mvn -pl portal-service spring-boot:run
```

### 5. 接口测试

```bash
# 商品服务 — 创建商品
curl -X POST http://localhost:8010/api/products \
  -H "Content-Type: application/json" \
  -d '{"name":"新鲜草莓","price":35.90,"stock":50,"category":"水果"}'

# 查询商品
curl http://localhost:8010/api/products/1

# 订单服务 — 创建订单
curl -X POST http://localhost:8011/api/orders/create \
  -H "Content-Type: application/json" \
  -d '{"userId":1001,"productId":1,"productName":"新鲜有机蔬菜","quantity":2,"amount":39.80}'

# 支付服务 — 支付
curl "http://localhost:8012/api/payments/pay?orderId=1&amount=39.80"

# 退款服务 — 发起退款审批
curl -X POST http://localhost:8013/api/refunds/apply \
  -H "Content-Type: application/json" \
  -d '{"userId":1001,"orderNo":"ORD123456","refundAmount":39.80,"refundReason":"商品损坏"}'

# 查询待办
curl http://localhost:8013/api/refunds/tasks/admin
```

### 6. 运行测试

```bash
# 运行全部测试
mvn test

# 运行指定模块测试
mvn -pl product-service test
mvn -pl order-service test
mvn -pl payment-service test
mvn -pl refund-service test
mvn -pl logistics-server test
mvn -pl logistics-simulator test
mvn -pl notification-service test
```

## 业务架构图

```
                         ┌──────────────┐
                         │   Nacos      │  服务注册 / 配置中心
                         └──────┬───────┘
                                │
         ┌──────────────────────┼──────────────────────┐
         │                      │                      │
         ▼                      ▼                      ▼
   ┌──────────┐   ┌──────────┬──────────┬──────────┬──────────┐
   │  Portal  │   │ Product  │  Order   │ Payment  │  Refund  │
   │  Service │   │ Service  │ Service  │ Service  │ Service  │
   │  :8014   │   │  :8010   │  :8011   │  :8012   │  :8013   │
   └────┬─────┘   └────┬─────┘ └────┬─────┘ └────┬─────┘ └────┬─────┘
        │              │            │            │            │
        │ Feign调用 ───┴────────────┴────────────┘            │
        │ (调用商品/订单/支付服务)                               │
        │                                                      │
        │         ┌──────────┐                    ┌──────────┐ │
        │         │Notification│                  │ Flowable │ │
        │         │ Service   │                    │ 工作流   │ │
        │         │  :8015    │                    └──────────┘ │
        │         └─────┬─────┘                                  │
        │               │                                        │
        │          ┌────┴────┐                                   │
        │          │RocketMQ │                                   │
        │          │Consumer │                                   │
        │          └─────────┘                                   │
        │                                                        │
        │    ┌──────────────────────────────────────┐            │
        │    │  Canal → Kafka → Redis Cache Sync   │            │
        │    │  (MySQL Binlog 实时同步 Redis 缓存)   │            │
        │    └──────────────────────────────────────┘            │
        │
   ┌────┴────────────┐       ┌──────────────────┐
   │ Logistics Server│◄──────│Logistics Simulator│
   │  Netty :8888    │ TCP   │  (Rider Client)  │
   │  位置入库→Kafka  │       │  GPS模拟上报      │
   └─────────────────┘       └──────────────────┘
```

## 项目特点

1. **缓存一致性**：Canal 监听 Binlog → Kafka → 消费者，保证 Redis 与 MySQL 最终一致
2. **分布式事务**：RocketMQ 事务消息确保下单与库存扣减的原子性
3. **高并发保护**：Sentinel 流控 + 熔断降级，保障支付服务稳定性
4. **工作流审批**：Flowable 驱动退款审批流程，支持多级审批
5. **冷链追踪**：Netty 长连接接收骑手上报 GPS + 温度数据，实时监控冷链运输
6. **模板引擎分离**：Freemarker 渲染 HTML 邮件，Velocity 渲染电子发票
