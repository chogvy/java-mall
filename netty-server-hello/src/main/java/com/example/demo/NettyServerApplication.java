package com.example.demo;

import com.example.demo.server.IotGatewayServer;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class NettyServerApplication implements CommandLineRunner {

    private final IotGatewayServer gatewayServer;

    public NettyServerApplication(IotGatewayServer gatewayServer) {
        this.gatewayServer = gatewayServer;
    }

    public static void main(String[] args) {
        SpringApplication.run(NettyServerApplication.class, args);
    }

    @Override
    public void run(String... args) {
        // 在独立线程中启动 Netty 服务端，避免阻塞 Spring Boot 启动
        Thread serverThread = new Thread(() -> {
            gatewayServer.start();
            gatewayServer.awaitShutdown();
        }, "netty-server-thread");
        serverThread.setDaemon(false);
        serverThread.start();
    }
}
