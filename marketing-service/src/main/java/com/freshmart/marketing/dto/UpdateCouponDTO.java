package com.freshmart.marketing.dto;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class UpdateCouponDTO {
    private String name;
    private BigDecimal value;
    private BigDecimal minAmount;
    private Integer totalCount;
    private Integer remainingCount;
    private Integer perUserLimit;
    private Integer status;
}
