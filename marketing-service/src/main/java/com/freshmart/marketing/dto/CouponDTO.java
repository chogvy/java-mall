package com.freshmart.marketing.dto;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class GrabCouponRequestDTO {
    /** 用户ID */
    private Long userId;
    /** 优惠券ID */
    private Long couponId;
}

@Data
class CreateCouponDTO {
    private String name;
    private String type;
    private BigDecimal value;
    private BigDecimal minAmount;
    private Integer totalCount;
    private Integer perUserLimit;
    private String startTime;
    private String endTime;
}

@Data
class UpdateCouponDTO {
    private String name;
    private BigDecimal value;
    private BigDecimal minAmount;
    private Integer totalCount;
    private Integer remainingCount;
    private Integer perUserLimit;
    private Integer status;
}
