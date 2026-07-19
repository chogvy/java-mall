package com.freshmart.order.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("transaction_message")
public class TransactionMessage {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String transactionId;
    private String orderNo;
    private String bizType;
    private Integer status; // 0-未知 1-已提交 2-已回滚 3-人工处理
    private Integer retryCount;
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
}
