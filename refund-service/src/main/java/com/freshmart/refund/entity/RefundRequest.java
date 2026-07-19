package com.freshmart.refund.entity;

import lombok.Data;

import java.math.BigDecimal;
import java.util.Date;

@Data
public class RefundRequest {
    private String id;
    private String processInstanceId;
    private Long userId;
    private String orderNo;
    private BigDecimal refundAmount;
    private String refundReason;
    private String status;
    private Date createTime;
    private Date updateTime;
}
