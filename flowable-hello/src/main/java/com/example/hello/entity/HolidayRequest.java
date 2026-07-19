package com.example.hello.entity;

import lombok.Data;
import java.util.Date;

@Data
public class HolidayRequest {
    private String id;
    private String processInstanceId;
    private String applyUser;
    private Integer days;
    private String reason;
    private String status;
    private Date createTime;
    private Date updateTime;
}