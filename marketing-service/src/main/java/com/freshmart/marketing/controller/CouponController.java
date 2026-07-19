package com.freshmart.marketing.controller;

import com.freshmart.common.Result;
import com.freshmart.marketing.dto.CreateCouponDTO;
import com.freshmart.marketing.dto.GrabCouponRequestDTO;
import com.freshmart.marketing.dto.GrabResult;
import com.freshmart.marketing.dto.UpdateCouponDTO;
import com.freshmart.marketing.entity.Coupon;
import com.freshmart.marketing.service.CouponService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/api/coupons")
@RequiredArgsConstructor
public class CouponController {

    private final CouponService couponService;

    // ==================== 用户端 ====================

    @PostMapping("/grab")
    public Result<GrabResult> grab(@RequestBody GrabCouponRequestDTO dto) {
        log.info("用户 {} 抢优惠券 {}", dto.getUserId(), dto.getCouponId());
        GrabResult result = couponService.grabCoupon(dto.getUserId(), dto.getCouponId());
        return new Result<>(result.isSuccess() ? 200 : 500, result.getMessage(), result);
    }

    @GetMapping("/user/{userId}")
    public Result<List<Map<String, Object>>> userCoupons(@PathVariable Long userId) {
        return Result.ok(couponService.getUserCoupons(userId));
    }

    @GetMapping
    public Result<List<Coupon>> listAvailable() {
        List<Coupon> coupons = couponService.list(
                new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<Coupon>()
                        .eq(Coupon::getStatus, 1)
                        .gt(Coupon::getRemainingCount, 0));
        return Result.ok(coupons);
    }

    // ==================== 管理端 ====================

    @PostMapping("/admin")
    public Result<Coupon> create(@RequestBody CreateCouponDTO dto) {
        Coupon coupon = new Coupon();
        coupon.setName(dto.getName());
        coupon.setType(dto.getType());
        coupon.setValue(dto.getValue());
        coupon.setMinAmount(dto.getMinAmount());
        coupon.setTotalCount(dto.getTotalCount());
        coupon.setPerUserLimit(dto.getPerUserLimit());
        if (dto.getStartTime() != null) coupon.setStartTime(LocalDateTime.parse(dto.getStartTime()));
        if (dto.getEndTime() != null) coupon.setEndTime(LocalDateTime.parse(dto.getEndTime()));
        return Result.ok("优惠券创建成功", couponService.createCoupon(coupon));
    }

    @PutMapping("/admin/{id}")
    public Result<Void> update(@PathVariable Long id, @RequestBody UpdateCouponDTO dto) {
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
        return updated ? Result.ok("更新成功", null) : Result.fail("更新失败");
    }

    @DeleteMapping("/admin/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        couponService.deleteCoupon(id);
        return Result.ok("删除成功", null);
    }

    @PostMapping("/admin/sync/{id}")
    public Result<Void> sync(@PathVariable Long id) {
        Coupon coupon = couponService.getById(id);
        if (coupon == null) return Result.notFound("优惠券不存在");
        couponService.syncToRedis(coupon);
        return Result.ok("同步成功", null);
    }

    @PostMapping("/admin/reload")
    public Result<Void> reload() {
        List<Coupon> coupons = couponService.list(
                new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<Coupon>()
                        .eq(Coupon::getStatus, 1));
        for (Coupon c : coupons) couponService.syncToRedis(c);
        return Result.ok("已重新加载 " + coupons.size() + " 张优惠券", null);
    }
}
