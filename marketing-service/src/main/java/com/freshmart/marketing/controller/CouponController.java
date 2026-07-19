package com.freshmart.marketing.controller;

import com.freshmart.marketing.dto.CreateCouponDTO;
import com.freshmart.marketing.dto.GrabCouponRequestDTO;
import com.freshmart.marketing.dto.UpdateCouponDTO;
import com.freshmart.marketing.entity.Coupon;
import com.freshmart.marketing.service.CouponService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/api/coupons")
@RequiredArgsConstructor
public class CouponController {

    private final CouponService couponService;

    // ==================== 用户端 ====================

    /** 抢优惠券 — 高并发: Redisson 分布式锁 + Redis 原子 DECR */
    @PostMapping("/grab")
    public Map<String, Object> grab(@RequestBody GrabCouponRequestDTO dto) {
        log.info("用户 {} 抢优惠券 {}", dto.getUserId(), dto.getCouponId());

        CouponService.GrabResult result = couponService.grabCoupon(dto.getUserId(), dto.getCouponId());

        Map<String, Object> response = new HashMap<>();
        response.put("code", result.isSuccess() ? 200 : 500);
        response.put("message", result.getMessage());
        response.put("data", result);
        return response;
    }

    /** 查询用户已领取的优惠券 */
    @GetMapping("/user/{userId}")
    public Map<String, Object> userCoupons(@PathVariable Long userId) {
        List<Map<String, Object>> coupons = couponService.getUserCoupons(userId);
        Map<String, Object> response = new HashMap<>();
        response.put("code", 200);
        response.put("data", coupons);
        response.put("count", coupons.size());
        return response;
    }

    /** 查询所有可用优惠券 */
    @GetMapping
    public Map<String, Object> listAvailable() {
        List<Coupon> coupons = couponService.list(
                new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<Coupon>()
                        .eq(Coupon::getStatus, 1)
                        .gt(Coupon::getRemainingCount, 0)
        );
        Map<String, Object> response = new HashMap<>();
        response.put("code", 200);
        response.put("data", coupons);
        return response;
    }

    // ==================== 管理端 ====================

    /** 创建优惠券 */
    @PostMapping("/admin")
    public Map<String, Object> create(@RequestBody CreateCouponDTO dto) {
        Coupon coupon = new Coupon();
        coupon.setName(dto.getName());
        coupon.setType(dto.getType());
        coupon.setValue(dto.getValue());
        coupon.setMinAmount(dto.getMinAmount());
        coupon.setTotalCount(dto.getTotalCount());
        coupon.setPerUserLimit(dto.getPerUserLimit());
        if (dto.getStartTime() != null) coupon.setStartTime(LocalDateTime.parse(dto.getStartTime()));
        if (dto.getEndTime() != null) coupon.setEndTime(LocalDateTime.parse(dto.getEndTime()));

        Coupon created = couponService.createCoupon(coupon);
        Map<String, Object> response = new HashMap<>();
        response.put("code", 200);
        response.put("message", "优惠券创建成功");
        response.put("data", created);
        return response;
    }

    /** 更新优惠券（修改后自动同步 Redis） */
    @PutMapping("/admin/{id}")
    public Map<String, Object> update(@PathVariable Long id, @RequestBody UpdateCouponDTO dto) {
        Coupon coupon = new Coupon();
        coupon.setId(id);
        coupon.setName(dto.getName());
        coupon.setValue(dto.getValue());
        coupon.setMinAmount(dto.getMinAmount());
        coupon.setTotalCount(dto.getTotalCount());
        coupon.setRemainingCount(dto.getRemainingCount());
        coupon.setPerUserLimit(dto.getPerUserLimit());
        coupon.setStatus(dto.getStatus());

        boolean updated = couponService.updateCoupon(coupon);
        Map<String, Object> response = new HashMap<>();
        response.put("code", updated ? 200 : 500);
        response.put("message", updated ? "更新成功" : "更新失败");
        return response;
    }

    /** 删除优惠券 */
    @DeleteMapping("/admin/{id}")
    public Map<String, Object> delete(@PathVariable Long id) {
        couponService.deleteCoupon(id);
        Map<String, Object> response = new HashMap<>();
        response.put("code", 200);
        response.put("message", "删除成功");
        return response;
    }

    /** 手动同步单张优惠券到 Redis */
    @PostMapping("/admin/sync/{id}")
    public Map<String, Object> sync(@PathVariable Long id) {
        Coupon coupon = couponService.getById(id);
        if (coupon == null) {
            Map<String, Object> response = new HashMap<>();
            response.put("code", 404);
            response.put("message", "优惠券不存在");
            return response;
        }
        couponService.syncToRedis(coupon);
        Map<String, Object> response = new HashMap<>();
        response.put("code", 200);
        response.put("message", "同步成功");
        return response;
    }

    /** 重新预热全部优惠券 */
    @PostMapping("/admin/reload")
    public Map<String, Object> reload() {
        List<Coupon> coupons = couponService.list(
                new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<Coupon>()
                        .eq(Coupon::getStatus, 1)
        );
        int count = 0;
        for (Coupon c : coupons) {
            couponService.syncToRedis(c);
            count++;
        }
        Map<String, Object> response = new HashMap<>();
        response.put("code", 200);
        response.put("message", "已重新加载 " + count + " 张优惠券");
        return response;
    }
}
