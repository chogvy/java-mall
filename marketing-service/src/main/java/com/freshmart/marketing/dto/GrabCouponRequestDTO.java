package com.freshmart.marketing.dto;

import lombok.Data;

@Data
public class GrabCouponRequestDTO {
    private Long userId;
    private Long couponId;
}
