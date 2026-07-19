package com.freshmart.refund.dto;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class StartRefundDTO {
    private Long userId;
    private String orderNo;
    private BigDecimal refundAmount;
    private String refundReason;
}
