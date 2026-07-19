package com.example.demo;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class CanalHelloApplication {

	public static void main(String[] args) {
		SpringApplication.run(CanalHelloApplication.class, args);
		System.out.println("启动成功");
	}

}
