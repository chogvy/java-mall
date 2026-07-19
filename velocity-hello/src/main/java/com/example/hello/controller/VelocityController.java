package com.example.hello.controller;

import com.example.hello.dto.RenderRequest;
import com.example.hello.service.VelocityService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;

@RequiredArgsConstructor
@RestController
@RequestMapping("/api/velocity")
public class VelocityController {
    private final VelocityService velocityService;

    /**
     * 渲染 hello.vm 模板
     * GET /api/velocity/hello
     */
    @GetMapping("/hello")
    public String renderHello() {
        Map<String, Object> data = new HashMap<>();
        data.put("name", "Velocity 新手");
        data.put("date", LocalDate.now());
        data.put("message", "欢迎使用 Spring Boot + Velocity！");
        
        return velocityService.renderTemplate("templates/hello.vm", data);
    }

    /**
     * 动态渲染模板
     * POST /api/velocity/render
     */
    @PostMapping("/render")
    public Map<String, Object> renderDynamic(@RequestBody RenderRequest request) {
        String result = velocityService.renderTemplate(
            request.getTemplatePath(), 
            request.getData()
        );
        
        Map<String, Object> response = new HashMap<>();
        response.put("code", 200);
        response.put("html", result);
        return response;
    }

}

