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
