# xxl-job 分布式任务调度 + 预热分布式锁 设计文档

## 概述

为 FreshMart 引入 xxl-job 分布式定时任务框架，实现优惠券过期自动处理；同时对现有预热 Runner 加分布式锁，支持未来多节点部署。

## Part 1：预热 Runner 加分布式锁

### 背景

order-service 的 `InventoryPreloadRunner` 和 marketing-service 的 `CouponPreloadRunner` 在服务启动时预热数据到 Redis。单实例没问题，但如果未来多实例部署，多个实例同时预热会导致重复写入和资源浪费。

### 方案

在 `run()` 方法开头用 Redisson 分布式锁控制，抢到锁的实例执行预热，抢不到的跳过。

### 涉及文件

| 文件 | 状态 |
|------|------|
| `order-service/.../runner/InventoryPreloadRunner.java` | 修改 |
| `marketing-service/.../runner/CouponPreloadRunner.java` | 修改 |

### 实现要点

- 锁 Key：`preload:inventory` / `preload:coupon`
- 使用 `tryLock()` 非阻塞获取，拿不到直接 return
- **不解锁**，依赖 Redis TTL 自动过期（避免预热未完成锁就被释放）
- TTL 设为 5 分钟（300 秒），覆盖预热时间

### 前置依赖

order-service 当前没有 Redisson，需要加：

`order-service/pom.xml` 新增依赖：
```xml
<dependency>
    <groupId>org.redisson</groupId>
    <artifactId>redisson-spring-boot-starter</artifactId>
</dependency>
```

`order-service/.../config/RedissonConfig.java` 新增（参照 marketing-service 的同名文件）。

### 代码实现

```java
@Override
public void run(String... args) {
    RLock lock = redissonClient.getLock("preload:xxx");
    try {
        // 非阻塞获取，拿不到就跳过；锁持有 5 分钟后自动释放
        if (!lock.tryLock(0, 300, TimeUnit.SECONDS)) {
            log.info("其他实例已执行预热，跳过");
            return;
        }
    } catch (InterruptedException e) {
        Thread.currentThread().interrupt();
        return;
    }
    try {
        // 原有预热逻辑
    } catch (Exception e) {
        log.error("预热失败", e);
    }
}

## Part 2：xxl-job 优惠券过期处理

### 架构

```
xxl-job Admin (调度中心, port 8089)
    │
    │ HTTP 注册 & 心跳
    ▼
marketing-service (Executor, port 8016)
    │
    │ 分片广播: shardIndex / shardTotal
    ▼
MySQL (freshmart_marketing) + Redis
```

- xxl-job Admin 独立部署（Docker 拉取官方镜像）
- Executor 嵌入 marketing-service
- 开发/学习阶段单实例运行，分片逻辑写在代码里，`shardTotal=1` 时等价于处理全部数据

### 依赖

`marketing-service/pom.xml`:
```xml
<dependency>
    <groupId>com.xuxueli</groupId>
    <artifactId>xxl-job-core</artifactId>
    <version>2.4.1</version>
</dependency>
```

### 配置

`marketing-service/src/main/resources/application.yml`:
```yaml
xxl:
  job:
    admin:
      addresses: http://127.0.0.1:8089/xxl-job-admin
    executor:
      appname: freshmart-marketing-executor
      port: 9999
      logpath: ./logs/xxl-job
      logretentiondays: 30
```

### 任务逻辑

**任务名称**：`couponExpireJob`

**Cron**：`0 0 2 * * ?`（每天凌晨 2:00）

**路由策略**：分片广播

**执行流程**：

```
Step 1: 禁用过期优惠券模板
  UPDATE coupon SET status = 0
  WHERE end_time < NOW() AND status = 1
    AND id % shardTotal = shardIndex

Step 2: 标记过期用户优惠券
  UPDATE user_coupon uc
  JOIN coupon c ON uc.coupon_id = c.id
  SET uc.status = 2
  WHERE uc.status = 0
    AND (c.end_time < NOW() OR c.status = 0)
    AND uc.id % shardTotal = shardIndex

Step 3: 清理 Redis 过期券缓存
  DEL coupon:stock:{expiredCouponId}
  DEL coupon:user:{expiredCouponId}:*
```

### 新增文件

| 文件 | 说明 |
|------|------|
| `marketing-service/.../config/XxlJobConfig.java` | xxl-job Executor 配置类 |
| `marketing-service/.../job/CouponExpireJob.java` | 优惠券过期任务 Handler |

### 任务 Handler 代码骨架

```java
@Slf4j
@Component
public class CouponExpireJob {

    @Autowired
    private CouponMapper couponMapper;
    @Autowired
    private UserCouponMapper userCouponMapper;
    @Autowired
    private StringRedisTemplate redisTemplate;

    @XxlJob("couponExpireJob")
    public void execute() {
        int shardIndex = XxlJobHelper.getShardIndex();
        int shardTotal = XxlJobHelper.getShardTotal();

        log.info("开始处理优惠券过期, shardIndex={}, shardTotal={}", shardIndex, shardTotal);

        // Step 1: 禁用过期优惠券模板
        int disabledCount = couponMapper.disableExpired(shardIndex, shardTotal);
        log.info("禁用过期优惠券模板 {} 条", disabledCount);

        // Step 2: 标记过期用户优惠券
        int expiredCount = userCouponMapper.markExpired(shardIndex, shardTotal);
        log.info("标记过期用户优惠券 {} 条", expiredCount);

        // Step 3: 清理 Redis 缓存（可选，依赖 Step 1 的过期券 ID）
        // ...

        XxlJobHelper.handleSuccess("处理完成: 禁用模板" + disabledCount + ", 过期用户券" + expiredCount);
    }
}
```

### Mapper 新增方法

`CouponMapper`:
```java
@Update("UPDATE coupon SET status = 0 WHERE end_time < NOW() AND status = 1 AND id % #{shardTotal} = #{shardIndex}")
int disableExpired(@Param("shardIndex") int shardIndex, @Param("shardTotal") int shardTotal);
```

`UserCouponMapper`:
```java
@Update("UPDATE user_coupon uc INNER JOIN coupon c ON uc.coupon_id = c.id " +
        "SET uc.status = 2 " +
        "WHERE uc.status = 0 AND (c.end_time < NOW() OR c.status = 0) " +
        "AND uc.id % #{shardTotal} = #{shardIndex}")
int markExpired(@Param("shardIndex") int shardIndex, @Param("shardTotal") int shardTotal);
```

## 涉及文件汇总

| 操作 | 文件 |
|------|------|
| 修改 | `order-service/pom.xml`（加 Redisson 依赖） |
| 新增 | `order-service/.../config/RedissonConfig.java` |
| 修改 | `order-service/.../runner/InventoryPreloadRunner.java`（加分布式锁） |
| 修改 | `marketing-service/.../runner/CouponPreloadRunner.java`（加分布式锁） |
| 修改 | `marketing-service/pom.xml`（加 xxl-job-core 依赖） |
| 修改 | `marketing-service/src/main/resources/application.yml`（加 xxl-job 配置） |
| 新增 | `marketing-service/.../config/XxlJobConfig.java` |
| 新增 | `marketing-service/.../job/CouponExpireJob.java` |
| 新增 | Mapper 方法: `CouponMapper.disableExpired` |
| 新增 | Mapper 方法: `UserCouponMapper.markExpired` |

## 验收标准

1. `InventoryPreloadRunner` 和 `CouponPreloadRunner` 加了分布式锁，多实例启动时只有一个执行预热
2. `CouponExpireJob` 注册到 xxl-job Admin，可手动触发
3. Cron 每天凌晨 2:00 自动执行
4. 过期的 `coupon.status` 从 1 变为 0
5. 关联的 `user_coupon.status` 从 0 变为 2
6. 分片逻辑验证：修改测试 coupon 的 id，确认分片条件 `id % shardTotal = shardIndex` 正确筛选
