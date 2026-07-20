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
        log.info("xxl-job 开始执行定时任务 couponExpireJob");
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

        // Step 3: 清理 Redis 中过期券缓存（扫描 coupon:info:* 中 status=0 的 key）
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
