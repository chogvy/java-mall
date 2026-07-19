package com.example.hello;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class FlowableHelloApplication {

	public static void main(String[] args) {
		SpringApplication.run(FlowableHelloApplication.class, args);
		System.out.println("Flowable with SQLite 启动成功！");
	}

}
