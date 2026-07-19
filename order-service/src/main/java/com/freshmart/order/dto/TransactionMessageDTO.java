package com.freshmart.order.dto;

import lombok.Data;

@Data
public class TransactionMessageDTO {
    private String transactionId;
    private String orderNo;
    private Integer retryCount;
}
