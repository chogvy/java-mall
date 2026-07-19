package com.example.demo.dto;

import lombok.Data;

@Data
public class TransactionMessageDTO {
    private String transactionId;
    private String orderNo;
    /** 业务类型：ORDER_CREATION, REFUND 等，用于 executeLocalTransaction 路由 */
    private String bizType;
}