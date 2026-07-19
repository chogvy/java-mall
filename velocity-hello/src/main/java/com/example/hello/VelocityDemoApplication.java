package com.example.hello;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class VelocityDemoApplication {
    public static void main(String[] args) {
        SpringApplication.run(VelocityDemoApplication.class, args);
        System.out.println("========================================");
        System.out.println("Velocity Demo 启动成功！");
        System.out.println("访问: http://localhost:8080/api/velocity/hello");
        System.out.println("========================================");
    }
}