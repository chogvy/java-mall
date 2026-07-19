package com.example.demo;

import com.example.demo.client.IotClient;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class NettyClientApplication implements CommandLineRunner {

    private final IotClient iotClient;

    public NettyClientApplication(IotClient iotClient) {
        this.iotClient = iotClient;
    }

    public static void main(String[] args) {
        SpringApplication.run(NettyClientApplication.class, args);
    }

    @Override
    public void run(String... args) {
        // 在独立线程中启动 Netty 客户端，避免阻塞 Spring Boot 启动
        Thread clientThread = new Thread(iotClient::connect, "netty-client-thread");
        clientThread.setDaemon(false);
        clientThread.start();
    }
}
