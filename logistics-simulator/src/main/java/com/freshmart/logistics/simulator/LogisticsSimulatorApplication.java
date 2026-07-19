package com.freshmart.logistics.simulator;

import com.freshmart.logistics.simulator.client.RiderClient;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class LogisticsSimulatorApplication implements CommandLineRunner {

    private final RiderClient riderClient;

    public LogisticsSimulatorApplication(RiderClient riderClient) {
        this.riderClient = riderClient;
    }

    public static void main(String[] args) {
        SpringApplication.run(LogisticsSimulatorApplication.class, args);
    }

    @Override
    public void run(String... args) {
        Thread riderThread = new Thread(riderClient::connect, "rider-thread");
        riderThread.setDaemon(false);
        riderThread.start();
    }
}
