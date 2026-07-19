package com.freshmart.payment.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("account")
public class Account {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 账号（如 "zhangsan", "lisi"） */
    private String accountNo;

    /** 用户名 */
    private String username;

    /** 余额 */
    private BigDecimal balance;

    /** 乐观锁版本号 — 高并发转账关键字段 */
    @Version
    private Integer version;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
}
