package com.freshmart.payment.dto;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class TransferRequestDTO {

    /** 付款方账号 */
    private String fromAccount;

    /** 收款方账号 */
    private String toAccount;

    /** 转账金额 */
    private BigDecimal amount;

    /** 备注 */
    private String remark;
}
