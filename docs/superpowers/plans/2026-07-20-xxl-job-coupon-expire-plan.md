# xxl-job 优惠券过期 + 预热分布式锁 实现计划

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 为 FreshMart 引入 xxl-job 分布式定时任务实现优惠券过期自动处理，同时给预热 Runner 加 Redisson 分布式锁。

**Architecture:** marketing-service 嵌入 xxl-job Executor，通过分片广播模式每天凌晨 2:00 扫描过期优惠券并更新 MySQL + 清理 Redis。order-service 和 marketing-service 的预热 Runner 用 Redisson 分布式锁保护，防止多实例重复预热。

**Tech Stack:** Spring Boot 2.7.14, MyBatis Plus 3.5.3.1, Redisson 3.23.5, xxl-job 2.4.1

## Global Constraints

- Java 8
- xxl-job Admin 独立部署（Docker 或手动），不在工程内
- Redisson 版本使用父 pom 已定义的 `${redisson.version}`
- 分布式锁不解锁，靠 TTL 300s 自动过期

---

### Task 1: order-service 加 Redisson 依赖和配置

**Files:**
- Modify: `order-service/pom.xml`
- Create: `order-service/src/main/java/com/freshmart/order/config/RedissonConfig.java`

**Interfaces:**
- Produces: `RedissonConfig.redissonClient()` bean，供 Task 2 的 Runner 注入

- [ ] **Step 1: 在 order-service/pom.xml 添加 Redisson 依赖**

在 `</dependencies>` 之前插入：

```xml
        <dependency>
            <groupId>org.redisson</groupId>
            <artifactId>redisson-spring-boot-starter</artifactId>
        </dependency>
```

- [ ] **Step 2: 创建 RedissonConfig**

新建 `order-service/src/main/java/com/freshmart/order/config/RedissonConfig.java`：

```java
package com.freshmart.order.config;

import org.redisson.Redisson;
import org.redisson.api.RedissonClient;
import org.redisson.config.Config;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RedissonConfig {

    @Value("${spring.redis.host:localhost}")
    private String redisHost;

    @Value("${spring.redis.port:6379}")
    private int redisPort;

    @Value("${spring.redis.password:}")
    private String redisPassword;

    @Value("${spring.redis.database:0}")
    private int database;

    @Bean(destroyMethod = "shutdown")
    public RedissonClient redissonClient() {
        Config config = new Config();
        config.useSingleServer()
                .setAddress("redis://" + redisHost + ":" + redisPort)
                .setPassword(redisPassword)
                .setDatabase(database)
                .setConnectionPoolSize(64)
                .setConnectionMinimumIdleSize(16);
        return Redisson.create(config);
    }
}
```

- [ ] **Step 3: 编译验证 order-service**

```bash
mvn -pl order-service compile -DskipTests
```

- [ ] **Step 4: Commit**

```bash
git add order-service/pom.xml order-service/src/main/java/com/freshmart/order/config/RedissonConfig.java
git commit -m "feat(order): 添加 Redisson 依赖和配置，支持分布式锁"
```

---

### Task 2: order-service InventoryPreloadRunner 加分布式锁

**Files:**
- Modify: `order-service/src/main/java/com/freshmart/order/runner/InventoryPreloadRunner.java`

**Interfaces:**
- Consumes: `RedissonClient` bean from Task 1
- Produces: 无新增接口，行为变为多实例安全

- [ ] **Step 1: 修改 InventoryPreloadRunner 加分布式锁**

将 `InventoryPreloadRunner.java` 替换为：

```java
package com.freshmart.order.runner;

import com.freshmart.order.entity.Inventory;
import com.freshmart.order.mapper.InventoryMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/**
 * 启动时将 MySQL 库存数据预加载到 Redis。
 * 使用 Redisson 分布式锁，防止多实例重复预热。
 */
@Slf4j
@Component
@RequiredArgsConstructor
@Order(1)
public class InventoryPreloadRunner implements CommandLineRunner {

    private final InventoryMapper inventoryMapper;
    private final RedisTemplate<String, Object> redisTemplate;
    private final RedissonClient redissonClient;

    static final String INVENTORY_KEY_PREFIX = "inventory:";
    private static final String PRELOAD_LOCK_KEY = "preload:inventory";
    private static final long LOCK_HOLD_SECONDS = 300;

    @Override
    public void run(String... args) {
        RLock lock = redissonClient.getLock(PRELOAD_LOCK_KEY);
        try {
            if (!lock.tryLock(0, LOCK_HOLD_SECONDS, TimeUnit.SECONDS)) {
                log.info("其他实例已执行库存预热，跳过");
                return;
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return;
        }

        try {
            log.info("========== 预热库存数据到 Redis ==========");
            long start = System.currentTimeMillis();

            List<Inventory> list = inventoryMapper.selectList(null);
            if (list.isEmpty()) {
                log.warn("库存表无数据，跳过预热");
                return;
            }

            for (Inventory inv : list) {
                Map<String, Object> data = new HashMap<>();
                data.put("stock", inv.getStock());
                data.put("version", inv.getVersion());
                redisTemplate.opsForHash().putAll(INVENTORY_KEY_PREFIX + inv.getProductId(), data);
            }

            log.info("========== 库存预热完成: {} 条, 耗时 {} ms ==========",
                    list.size(), System.currentTimeMillis() - start);
        } catch (Exception e) {
            log.error("库存预热失败", e);
        }
    }
}
```

- [ ] **Step 2: 编译验证 order-service**

```bash
mvn -pl order-service compile -DskipTests
```

- [ ] **Step 3: Commit**

```bash
git add order-service/src/main/java/com/freshmart/order/runner/InventoryPreloadRunner.java
git commit -m "feat(order): InventoryPreloadRunner 加 Redisson 分布式锁防多实例重复预热"
```

---

### Task 3: marketing-service CouponPreloadRunner 加分布式锁

**Files:**
- Modify: `marketing-service/src/main/java/com/freshmart/marketing/runner/CouponPreloadRunner.java`

**Interfaces:**
- Consumes: `RedissonClient` bean（已有 `RedissonConfig`）
- Produces: 无新增接口，行为变为多实例安全

- [ ] **Step 1: 修改 CouponPreloadRunner 加分布式锁**

将 `CouponPreloadRunner.java` 替换为：

```java
package com.freshmart.marketing.runner;

import com.freshmart.marketing.entity.Coupon;
import com.freshmart.marketing.entity.UserCoupon;
import com.freshmart.marketing.mapper.CouponMapper;
import com.freshmart.marketing.mapper.UserCouponMapper;
import com.freshmart.marketing.service.CouponService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;
import org.springframework.boot.CommandLineRunner;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Component;

import com.freshmart.common.ThreadPoolUtil;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;

/**
 * 服务启动后预热数据到 Redis:
 * 1. 优惠券模板（coupon 表）— 几百条，全量加载
 * 2. 用户优惠券领取记录（user_coupon 表）— 4000 万用户，分批 + 多线程加载
 *
 * 使用 Redisson 分布式锁，防止多实例重复预热。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class CouponPreloadRunner implements CommandLineRunner {

    private final CouponMapper couponMapper;
    private final UserCouponMapper userCouponMapper;
    private final CouponService couponService;
    private final RedisTemplate<String, Object> redisTemplate;
    private final RedissonClient redissonClient;

    /** 每批次查询 MySQL 的记录数 */
    private static final int DB_PAGE_SIZE = 5000;
    /** Redis Pipeline 每批写入条数 */
    private static final int REDIS_BATCH_SIZE = 500;

    private static final String USER_COUPONS_KEY = "user:coupons:";
    private static final String PRELOAD_LOCK_KEY = "preload:coupon";
    private static final long LOCK_HOLD_SECONDS = 300;

    @Override
    public void run(String... args) {
        RLock lock = redissonClient.getLock(PRELOAD_LOCK_KEY);
        try {
            if (!lock.tryLock(0, LOCK_HOLD_SECONDS, TimeUnit.SECONDS)) {
                log.info("其他实例已执行优惠券预热，跳过");
                return;
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return;
        }

        try {
            // 1. 预热优惠券模板
            preloadCouponTemplates();

            // 2. 预热用户优惠券
            preloadUserCoupons();
        } catch (Exception e) {
            log.error("优惠券预热失败", e);
        }
    }

    /** 预热优惠券模板（几百条，快速完成） */
    private void preloadCouponTemplates() {
        log.info("========== [1/2] 预热优惠券模板 ==========");
        long start = System.currentTimeMillis();

        List<Coupon> coupons = couponMapper.selectList(
                new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<Coupon>()
                        .eq(Coupon::getStatus, 1)
        );

        if (coupons.isEmpty()) {
            log.warn("未发现启用的优惠券，跳过");
            return;
        }

        for (Coupon c : coupons) {
            couponService.syncToRedis(c);
        }

        log.info("========== 优惠券模板预热完成: {} 张, 耗时 {} ms ==========",
                coupons.size(), System.currentTimeMillis() - start);
    }

    /** 预热用户优惠券（4000 万用户，分批 + 多线程 + Pipeline） */
    private void preloadUserCoupons() {
        log.info("========== [2/2] 预热用户优惠券到 Redis ==========");
        long start = System.currentTimeMillis();

        long totalCount = userCouponMapper.countUnused();
        if (totalCount == 0) {
            log.warn("无用户优惠券数据，跳过预热");
            return;
        }
        log.info("待预热用户优惠券总记录数: {}", totalCount);

        AtomicLong loadedCount = new AtomicLong(0);
        long totalPages = (totalCount + DB_PAGE_SIZE - 1) / DB_PAGE_SIZE;
        CountDownLatch latch = new CountDownLatch((int) totalPages);

        for (long offset = 0; offset < totalCount; offset += DB_PAGE_SIZE) {
            final long currentOffset = offset;
            ThreadPoolUtil.execute(() -> {
                try {
                    List<UserCoupon> page = userCouponMapper.selectByPage(currentOffset, DB_PAGE_SIZE);
                    batchWriteToRedis(page);
                    long done = loadedCount.addAndGet(page.size());
                    if (done % 50000 == 0 || done >= totalCount) {
                        log.info("预热进度: {}/{} ({:.1f}%)", done, totalCount,
                                done * 100.0 / totalCount);
                    }
                } catch (Exception e) {
                    log.error("预热失败 offset={}", currentOffset, e);
                } finally {
                    latch.countDown();
                }
            });
        }

        try {
            latch.await();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }

        log.info("========== 用户优惠券预热完成: {} 条, 耗时 {} ms ==========",
                loadedCount.get(), System.currentTimeMillis() - start);
    }

    /** Pipeline 批量写入 Redis: user:coupons:{userId} → Set<couponId> */
    private void batchWriteToRedis(List<UserCoupon> list) {
        Map<Long, List<Long>> userCouponMap = new HashMap<>();
        for (UserCoupon uc : list) {
            userCouponMap.computeIfAbsent(uc.getUserId(), k -> new ArrayList<>())
                    .add(uc.getCouponId());
        }

        redisTemplate.executePipelined(
                (org.springframework.data.redis.connection.RedisConnection connection) -> {
                    int batch = 0;
                    for (Map.Entry<Long, List<Long>> entry : userCouponMap.entrySet()) {
                        String key = USER_COUPONS_KEY + entry.getKey();
                        byte[][] values = entry.getValue().stream()
                                .map(String::valueOf)
                                .map(String::getBytes)
                                .toArray(byte[][]::new);
                        connection.sAdd(key.getBytes(), values);
                        batch++;
                        if (batch % REDIS_BATCH_SIZE == 0) {
                            connection.closePipeline();
                            connection.openPipeline();
                        }
                    }
                    return null;
                });
    }
}
```

- [ ] **Step 2: 编译验证 marketing-service**

```bash
mvn -pl marketing-service compile -DskipTests
```

- [ ] **Step 3: Commit**

```bash
git add marketing-service/src/main/java/com/freshmart/marketing/runner/CouponPreloadRunner.java
git commit -m "feat(marketing): CouponPreloadRunner 加 Redisson 分布式锁防多实例重复预热"
```

---

### Task 4: marketing-service 集成 xxl-job 依赖、配置和 Executor

**Files:**
- Modify: `marketing-service/pom.xml`
- Modify: `marketing-service/src/main/resources/application.yml`
- Create: `marketing-service/src/main/java/com/freshmart/marketing/config/XxlJobConfig.java`

**Interfaces:**
- Produces: `XxlJobSpringExecutor` bean，自动注册到 xxl-job Admin
- 后续 Task 的 `@XxlJob` 注解方法由此 Executor 调度

- [ ] **Step 1: 在 marketing-service/pom.xml 添加 xxl-job 依赖**

在 `<dependencies>` 标签内、`</dependencies>` 之前插入：

```xml
        <!-- xxl-job 分布式定时任务 -->
        <dependency>
            <groupId>com.xuxueli</groupId>
            <artifactId>xxl-job-core</artifactId>
            <version>2.4.1</version>
        </dependency>
```

- [ ] **Step 2: 在 application.yml 添加 xxl-job 配置**

在 `marketing-service/src/main/resources/application.yml` 末尾追加：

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

- [ ] **Step 3: 创建 XxlJobConfig**

新建 `marketing-service/src/main/java/com/freshmart/marketing/config/XxlJobConfig.java`：

```java
package com.freshmart.marketing.config;

import com.xxl.job.core.executor.impl.XxlJobSpringExecutor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Slf4j
@Configuration
public class XxlJobConfig {

    @Value("${xxl.job.admin.addresses}")
    private String adminAddresses;

    @Value("${xxl.job.executor.appname}")
    private String appname;

    @Value("${xxl.job.executor.port}")
    private int port;

    @Value("${xxl.job.executor.logpath}")
    private String logpath;

    @Value("${xxl.job.executor.logretentiondays}")
    private int logretentiondays;

    @Bean
    public XxlJobSpringExecutor xxlJobSpringExecutor() {
        log.info(">>>>>>>>>>> xxl-job executor init: appname={}, admin={}",
                appname, adminAddresses);
        XxlJobSpringExecutor executor = new XxlJobSpringExecutor();
        executor.setAdminAddresses(adminAddresses);
        executor.setAppname(appname);
        executor.setPort(port);
        executor.setLogPath(logpath);
        executor.setLogRetentionDays(logretentiondays);
        return executor;
    }
}
```

- [ ] **Step 4: 编译验证**

```bash
mvn -pl marketing-service compile -DskipTests
```

- [ ] **Step 5: Commit**

```bash
git add marketing-service/pom.xml marketing-service/src/main/resources/application.yml marketing-service/src/main/java/com/freshmart/marketing/config/XxlJobConfig.java
git commit -m "feat(marketing): 集成 xxl-job-core，配置 Executor 注册到 Admin"
```

---

### Task 5: Mapper 新增过期处理方法 + Job Handler 实现

**Files:**
- Modify: `marketing-service/src/main/java/com/freshmart/marketing/mapper/CouponMapper.java`
- Modify: `marketing-service/src/main/java/com/freshmart/marketing/mapper/UserCouponMapper.java`
- Create: `marketing-service/src/main/java/com/freshmart/marketing/job/CouponExpireJob.java`

**Interfaces:**
- Consumes: `CouponMapper.disableExpired(shardIndex, shardTotal)`, `UserCouponMapper.markExpired(shardIndex, shardTotal)`
- Produces: `CouponExpireJob` — 注册到 xxl-job Admin 的 `couponExpireJob` Handler

- [ ] **Step 1: CouponMapper 添加 disableExpired 方法**

将 `CouponMapper.java` 替换为：

```java
package com.freshmart.marketing.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.freshmart.marketing.entity.Coupon;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface CouponMapper extends BaseMapper<Coupon> {

    /** 分片禁用过期优惠券模板 */
    @Update("UPDATE coupon SET status = 0 WHERE end_time < NOW() AND status = 1 "
            + "AND id % #{shardTotal} = #{shardIndex}")
    int disableExpired(@Param("shardIndex") int shardIndex, @Param("shardTotal") int shardTotal);
}
```

- [ ] **Step 2: UserCouponMapper 添加 markExpired 方法**

将 `UserCouponMapper.java` 替换为：

```java
package com.freshmart.marketing.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.freshmart.marketing.entity.UserCoupon;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

@Mapper
public interface UserCouponMapper extends BaseMapper<UserCoupon> {

    /** 分页查询用户优惠券（用于批量预热到 Redis） */
    @Select("SELECT user_id, coupon_id FROM user_coupon WHERE status = 0 LIMIT #{offset}, #{limit}")
    List<UserCoupon> selectByPage(@Param("offset") long offset, @Param("limit") int limit);

    /** 统计未使用的用户优惠券总数 */
    @Select("SELECT COUNT(*) FROM user_coupon WHERE status = 0")
    long countUnused();

    /** 分片标记过期用户优惠券（关联 coupon 表的 end_time 或 status） */
    @Update("UPDATE user_coupon uc "
            + "INNER JOIN coupon c ON uc.coupon_id = c.id "
            + "SET uc.status = 2 "
            + "WHERE uc.status = 0 "
            + "AND (c.end_time < NOW() OR c.status = 0) "
            + "AND uc.id % #{shardTotal} = #{shardIndex}")
    int markExpired(@Param("shardIndex") int shardIndex, @Param("shardTotal") int shardTotal);
}
```

- [ ] **Step 3: 创建 CouponExpireJob**

新建 `marketing-service/src/main/java/com/freshmart/marketing/job/CouponExpireJob.java`：

```java
package com.freshmart.marketing.job;

import com.freshmart.marketing.mapper.CouponMapper;
import com.freshmart.marketing.mapper.UserCouponMapper;
import com.xxl.job.core.context.XxlJobHelper;
import com.xxl.job.core.handler.annotation.XxlJob;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Component;

import java.util.Set;

/**
 * 优惠券过期处理任务 — xxl-job 分片广播
 *
 * Cron: 每天凌晨 2:00
 * 路由策略: 分片广播
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class CouponExpireJob {

    private final CouponMapper couponMapper;
    private final UserCouponMapper userCouponMapper;
    private final RedisTemplate<String, Object> redisTemplate;

    private static final String COUPON_STOCK_KEY = "coupon:stock:";
    private static final String COUPON_INFO_KEY = "coupon:info:";
    private static final String COUPON_LOCK_KEY = "coupon:lock:";

    @XxlJob("couponExpireJob")
    public void execute() {
        int shardIndex = XxlJobHelper.getShardIndex();
        int shardTotal = XxlJobHelper.getShardTotal();

        log.info("========== 优惠券过期处理开始: shardIndex={}, shardTotal={} ==========",
                shardIndex, shardTotal);

        // Step 1: 禁用过期优惠券模板
        int disabledCount = couponMapper.disableExpired(shardIndex, shardTotal);
        log.info("禁用过期优惠券模板: {} 条", disabledCount);

        // Step 2: 标记过期用户优惠券
        int expiredCount = userCouponMapper.markExpired(shardIndex, shardTotal);
        log.info("标记过期用户优惠券: {} 条", expiredCount);

        // Step 3: 清理 Redis 中过期券缓存（扫描 coupon:info:* 中 endTime 已过的 key）
        int cleanedCount = cleanExpiredRedisCache();
        log.info("清理 Redis 过期券缓存: {} 个", cleanedCount);

        String msg = String.format("处理完成: 禁用模板=%d, 过期用户券=%d, 清理缓存=%d",
                disabledCount, expiredCount, cleanedCount);
        log.info("========== 优惠券过期处理完成: {} ==========", msg);
        XxlJobHelper.handleSuccess(msg);
    }

    /** 清理 Redis 中过期优惠券的缓存 key */
    private int cleanExpiredRedisCache() {
        int count = 0;
        try {
            Set<String> infoKeys = redisTemplate.keys(COUPON_INFO_KEY + "*");
            if (infoKeys == null || infoKeys.isEmpty()) {
                return 0;
            }
            for (String key : infoKeys) {
                Object statusObj = redisTemplate.opsForHash().get(key, "status");
                if (statusObj != null && "0".equals(statusObj.toString())) {
                    String couponId = key.substring(COUPON_INFO_KEY.length());
                    redisTemplate.delete(COUPON_STOCK_KEY + couponId);
                    redisTemplate.delete(COUPON_INFO_KEY + couponId);
                    redisTemplate.delete(COUPON_LOCK_KEY + couponId);
                    count++;
                    log.debug("清理过期券缓存: couponId={}", couponId);
                }
            }
        } catch (Exception e) {
            log.error("清理 Redis 过期券缓存失败", e);
        }
        return count;
    }
}
```

- [ ] **Step 4: 编译验证**

```bash
mvn -pl marketing-service compile -DskipTests
```

- [ ] **Step 5: Commit**

```bash
git add marketing-service/src/main/java/com/freshmart/marketing/mapper/CouponMapper.java \
        marketing-service/src/main/java/com/freshmart/marketing/mapper/UserCouponMapper.java \
        marketing-service/src/main/java/com/freshmart/marketing/job/CouponExpireJob.java
git commit -m "feat(marketing): 实现优惠券过期分片广播任务 CouponExpireJob"
```

---

### Task 6: 整体编译验证

- [ ] **Step 1: 全量编译**

```bash
mvn compile -DskipTests
```

期待: BUILD SUCCESS

- [ ] **Step 2: Commit（如有未提交内容）**

```bash
git status
```
