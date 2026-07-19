package com.freshmart.logistics.server;

import com.freshmart.logistics.server.server.LogisticsGatewayServer;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
@MapperScan("com.freshmart.logistics.server.mapper")
public class LogisticsServerApplication implements CommandLineRunner {

    private final LogisticsGatewayServer gatewayServer;

    public LogisticsServerApplication(LogisticsGatewayServer gatewayServer) {
        this.gatewayServer = gatewayServer;
    }

    public static void main(String[] args) {
        SpringApplication.run(LogisticsServerApplication.class, args);
    }

    @Override
    public void run(String... args) {
        Thread serverThread = new Thread(() -> {
            gatewayServer.start();
            gatewayServer.awaitShutdown();
        }, "logistics-gateway-thread");
        serverThread.setDaemon(false);
        serverThread.start();
    }
}
