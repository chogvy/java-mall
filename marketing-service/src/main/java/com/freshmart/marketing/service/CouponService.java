package com.freshmart.marketing.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.freshmart.marketing.entity.Coupon;
import com.freshmart.marketing.entity.UserCoupon;
import com.freshmart.marketing.mapper.CouponMapper;
import com.freshmart.marketing.mapper.UserCouponMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.TimeUnit;

@Slf4j
@Service
@RequiredArgsConstructor
public class CouponService extends ServiceImpl<CouponMapper, Coupon> {

    private final CouponMapper couponMapper;
    private final UserCouponMapper userCouponMapper;
    private final RedissonClient redissonClient;
    private final RedisTemplate<String, Object> redisTemplate;

    private static final String COUPON_STOCK_KEY = "coupon:stock:";       // coupon:stock:{id}
    private static final String COUPON_INFO_KEY = "coupon:info:";         // coupon:info:{id}
    private static final String USER_COUPONS_KEY = "user:coupons:";       // user:coupons:{userId}
    private static final String COUPON_LOCK_KEY = "coupon:lock:";         // coupon:lock:{id}

    // ==================== 抢优惠券 ====================

    /**
     * 高并发抢优惠券 — 使用 Redisson 分布式锁 + Redis 原子扣减
     *
     * 流程:
     * 1. 分布式锁锁定该优惠券
     * 2. 检查用户是否已领取过、是否超过限领数量
     * 3. Redis DECR 原子扣减库存
     * 4. 记录用户领取关系
     * 5. 异步持久化到 MySQL
     */
    public GrabResult grabCoupon(Long userId, Long couponId) {
        String lockKey = COUPON_LOCK_KEY + couponId;
        String stockKey = COUPON_STOCK_KEY + couponId;
        String userKey = USER_COUPONS_KEY + userId;

        RLock lock = redissonClient.getLock(lockKey);

        try {
            // 尝试加锁，最多等待 2 秒，锁持有时间 5 秒
            if (!lock.tryLock(2, 5, TimeUnit.SECONDS)) {
                return GrabResult.fail("系统繁忙，请稍后再试");
            }

            // 1. 检查优惠券库存
            Object stockObj = redisTemplate.opsForValue().get(stockKey);
            int stock = stockObj != null ? Integer.parseInt(stockObj.toString()) : 0;
            if (stock <= 0) {
                return GrabResult.fail("优惠券已抢完");
            }

            // 2. 检查用户是否已领取
            Boolean alreadyGrabbed = redisTemplate.opsForSet().isMember(userKey, couponId.toString());
            if (Boolean.TRUE.equals(alreadyGrabbed)) {
                return GrabResult.fail("您已领取过该优惠券");
            }

            // 3. 检查每人限领数量
            Map<Object, Object> infoMap = redisTemplate.opsForHash().entries(COUPON_INFO_KEY + couponId);
            int perUserLimit = Integer.parseInt(infoMap.getOrDefault("perUserLimit", "1").toString());
            long userCouponCount = redisTemplate.opsForSet().size(userKey);
            if (userCouponCount >= perUserLimit && perUserLimit > 0) {
                return GrabResult.fail("已达到领取上限（每人限领" + perUserLimit + "张）");
            }

            // 4. 检查优惠券是否过期
            if (infoMap.containsKey("endTime")) {
                LocalDateTime endTime = LocalDateTime.parse(infoMap.get("endTime").toString());
                if (LocalDateTime.now().isAfter(endTime)) {
                    return GrabResult.fail("优惠券已过期");
                }
            }

            // 5. Redis 原子扣减库存
            Long remaining = redisTemplate.opsForValue().decrement(stockKey);
            if (remaining == null || remaining < 0) {
                // 库存不足，回滚
                redisTemplate.opsForValue().increment(stockKey);
                return GrabResult.fail("优惠券已抢完");
            }

            // 6. 记录用户领取关系
            redisTemplate.opsForSet().add(userKey, couponId.toString());

            // 7. 异步写 MySQL
            String couponName = infoMap.getOrDefault("name", "").toString();
            asyncPersistUserCoupon(userId, couponId, couponName);

            log.info("抢券成功: userId={}, couponId={}, 剩余库存={}", userId, couponId, remaining);
            return GrabResult.success(couponId, remaining);

        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return GrabResult.fail("系统异常");
        } finally {
            if (lock.isHeldByCurrentThread()) {
                lock.unlock();
            }
        }
    }

    private void asyncPersistUserCoupon(Long userId, Long couponId, String couponName) {
        new Thread(() -> {
            try {
                UserCoupon uc = new UserCoupon();
                uc.setUserId(userId);
                uc.setCouponId(couponId);
                uc.setCouponName(couponName);
                uc.setStatus(0);
                userCouponMapper.insert(uc);
                com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper<Coupon> uw =
                        new com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper<Coupon>()
                                .eq(Coupon::getId, couponId)
                                .setSql("remaining_count = remaining_count - 1");
                couponMapper.update(null, uw);
            } catch (Exception e) {
                log.error("持久化用户优惠券失败: userId={}, couponId={}", userId, couponId, e);
            }
        }, "coupon-persist-" + couponId).start();
    }

    // ==================== 优惠券管理 ====================

    /** 创建优惠券并写入 Redis */
    @Transactional
    public Coupon createCoupon(Coupon coupon) {
        coupon.setRemainingCount(coupon.getTotalCount());
        coupon.setStatus(1);
        couponMapper.insert(coupon);

        // 同步到 Redis
        syncToRedis(coupon);
        log.info("创建优惠券: id={}, name={}, 总量={}", coupon.getId(), coupon.getName(), coupon.getTotalCount());
        return coupon;
    }

    /** 更新优惠券 — 同时更新 MySQL 和 Redis */
    @Transactional
    public boolean updateCoupon(Coupon coupon) {
        int rows = couponMapper.updateById(coupon);
        if (rows > 0) {
            syncToRedis(couponMapper.selectById(coupon.getId()));
        }
        return rows > 0;
    }

    /** 删除优惠券 */
    @Transactional
    public boolean deleteCoupon(Long id) {
        couponMapper.deleteById(id);
        redisTemplate.delete(COUPON_STOCK_KEY + id);
        redisTemplate.delete(COUPON_INFO_KEY + id);
        return true;
    }

    /** 同步单个优惠券到 Redis */
    public void syncToRedis(Coupon coupon) {
        String stockKey = COUPON_STOCK_KEY + coupon.getId();
        String infoKey = COUPON_INFO_KEY + coupon.getId();

        redisTemplate.opsForValue().set(stockKey, coupon.getRemainingCount());

        Map<String, Object> info = new HashMap<>();
        info.put("id", coupon.getId().toString());
        info.put("name", coupon.getName());
        info.put("type", coupon.getType());
        info.put("value", coupon.getValue().toString());
        info.put("minAmount", coupon.getMinAmount() != null ? coupon.getMinAmount().toString() : "0");
        info.put("totalCount", coupon.getTotalCount().toString());
        info.put("perUserLimit", coupon.getPerUserLimit() != null ? coupon.getPerUserLimit().toString() : "1");
        info.put("status", coupon.getStatus().toString());
        if (coupon.getStartTime() != null) info.put("startTime", coupon.getStartTime().toString());
        if (coupon.getEndTime() != null) info.put("endTime", coupon.getEndTime().toString());
        redisTemplate.opsForHash().putAll(infoKey, info);

        log.info("优惠券同步至 Redis: id={}, 剩余={}", coupon.getId(), coupon.getRemainingCount());
    }

    /** 查询用户的优惠券列表 */
    public List<Map<String, Object>> getUserCoupons(Long userId) {
        Set<Object> couponIds = redisTemplate.opsForSet().members(USER_COUPONS_KEY + userId);
        if (couponIds == null || couponIds.isEmpty()) return Collections.emptyList();

        List<Map<String, Object>> result = new ArrayList<>();
        for (Object cid : couponIds) {
            Map<Object, Object> info = redisTemplate.opsForHash().entries(COUPON_INFO_KEY + cid);
            if (!info.isEmpty()) {
                Map<String, Object> item = new HashMap<>();
                for (Map.Entry<Object, Object> e : info.entrySet()) {
                    item.put(e.getKey().toString(), e.getValue());
                }
                result.add(item);
            }
        }
        return result;
    }

    // ==================== 结果 DTO ====================

    @lombok.Data
    @lombok.AllArgsConstructor
    @lombok.NoArgsConstructor
    public static class GrabResult {
        private boolean success;
        private Long couponId;
        private Long remaining;
        private String message;

        public static GrabResult success(Long id, Long remaining) {
            return new GrabResult(true, id, remaining, "领取成功");
        }

        public static GrabResult fail(String msg) {
            return new GrabResult(false, null, null, msg);
        }
    }
}
