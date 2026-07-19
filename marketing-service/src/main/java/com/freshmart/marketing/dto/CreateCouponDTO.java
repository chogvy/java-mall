package com.freshmart.marketing.dto;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class CreateCouponDTO {
    private String name;
    private String type;
    private BigDecimal value;
    private BigDecimal minAmount;
    private Integer totalCount;
    private Integer perUserLimit;
    private String startTime;
    private String endTime;
}
