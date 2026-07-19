package com.example.hello.dto;

import lombok.Data;

@Data
public class StartProcessDTO {
    private String applyUser;
    private String managerUser;
    private Integer days;
    private String reason;
}

