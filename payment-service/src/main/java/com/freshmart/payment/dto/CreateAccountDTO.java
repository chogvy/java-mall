package com.freshmart.payment.dto;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class CreateAccountDTO {

    /** 账号（如 zhangsan） */
    private String accountNo;

    /** 用户名 */
    private String username;

    /** 初始余额 */
    private BigDecimal balance;
}
