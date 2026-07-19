package com.freshmart.logistics.server.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("logistics_track")
public class LogisticsTrack {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Integer riderId;
    private String orderId;
    private Double lat;
    private Double lng;
    private Double temperature;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime reportTime;
}
