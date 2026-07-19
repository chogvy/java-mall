package com.freshmart.payment.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("transfer_record")
public class TransferRecord {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 转账流水号 */
    private String transferNo;

    /** 付款方账号 */
    private String fromAccount;

    /** 收款方账号 */
    private String toAccount;

    /** 转账金额 */
    private BigDecimal amount;

    /** 状态: 0=处理中 1=成功 2=失败 */
    private Integer status;

    /** 备注 */
    private String remark;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
}
