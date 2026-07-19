package com.example.hello.dto;


import lombok.Data;

import java.util.Map;

@Data
public class RenderRequest {
    private String templatePath;
    private Map<String, Object> data;
    
}