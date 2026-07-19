package com.example.demo;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class OrderServiceHelloApplication {

	public static void main(String[] args) {
		SpringApplication.run(OrderServiceHelloApplication.class, args);
		System.out.println("========================================");
		System.out.println("  订单服务启动成功！");
		System.out.println("  API 文档: http://localhost:8081/api/test/status");
		System.out.println("  Sentinel Dashboard: http://localhost:8080");
		System.out.println("  Nacos: http://localhost:8848/nacos");
		System.out.println("========================================");
	}

}
