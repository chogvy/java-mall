package com.example.demo.entity;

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
    private Integer status;
    private Integer retryCount;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
    private String remark;
}