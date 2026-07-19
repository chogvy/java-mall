package com.example.demo.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("dead_letter_message")
public class DeadLetterMessage {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String messageId;
    private String topic;
    private String tag;
    private String messageBody;
    private String failReason;
    private LocalDateTime createTime;
}