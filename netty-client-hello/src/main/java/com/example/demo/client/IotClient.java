package com.example.demo.client;

import com.example.demo.handler.ClientInitializer;
import io.netty.bootstrap.Bootstrap;
import io.netty.channel.Channel;
import io.netty.channel.ChannelFuture;
import io.netty.channel.ChannelFutureListener;
import io.netty.channel.EventLoopGroup;
import io.netty.channel.nio.NioEventLoopGroup;
import io.netty.channel.socket.nio.NioSocketChannel;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.annotation.PreDestroy;
import java.util.concurrent.TimeUnit;

@Component
public class IotClient {

    private static final Logger log = LoggerFactory.getLogger(IotClient.class);

    @Value("${netty.client.host:localhost}")
    private String host;

    @Value("${netty.client.port:8888}")
    private int port;

    @Value("${netty.client.device-id:12345}")
    private int deviceId;

    private EventLoopGroup group;
    private Bootstrap bootstrap;
    private Channel channel;
    private volatile boolean isReconnecting = false;

    public IotClient() {
        group = new NioEventLoopGroup();
        bootstrap = new Bootstrap();
        bootstrap.group(group)
                .channel(NioSocketChannel.class)
                .handler(new ClientInitializer(deviceId, this));
    }

    public int getDeviceId() {
        return deviceId;
    }

    /**
     * 启动客户端，连接服务器（阻塞当前线程直到连接关闭）
     */
    public void connect() {
        try {
            ChannelFuture future = bootstrap.connect(host, port).sync();
            channel = future.channel();
            log.info("设备[{}] 客户端启动成功，连接目标: {}:{}", deviceId, host, port);

            // 等待连接关闭
            channel.closeFuture().sync();
        } catch (InterruptedException e) {
            log.error("连接被中断", e);
            Thread.currentThread().interrupt();
        } finally {
            shutdown();
        }
    }

    /**
     * 断线重连（异步，非阻塞）
     */
    public void reconnect() {
        if (isReconnecting) {
            log.debug("设备[{}] 正在重连中，跳过本次重连请求", deviceId);
            return;
        }

        if (group == null || group.isShutdown()) {
            log.error("设备[{}] EventLoopGroup 已关闭，无法重连", deviceId);
            return;
        }

        isReconnecting = true;
        log.info("设备[{}] 开始重连...", deviceId);

        bootstrap.connect(host, port).addListener((ChannelFutureListener) future -> {
            isReconnecting = false;

            if (future.isSuccess()) {
                channel = future.channel();
                log.info("设备[{}] 重连成功", deviceId);
            } else {
                log.error("设备[{}] 重连失败: {}", deviceId, future.cause().getMessage());
                if (!group.isShutdown()) {
                    group.schedule(this::reconnect, 5, TimeUnit.SECONDS);
                }
            }
        });
    }

    @PreDestroy
    public void shutdown() {
        log.info("设备[{}] 正在关闭...", deviceId);
        if (channel != null && channel.isActive()) {
            channel.close();
        }
        if (group != null && !group.isShutdown()) {
            group.shutdownGracefully();
        }
        log.info("设备[{}] 客户端已关闭", deviceId);
    }

    public EventLoopGroup getEventLoopGroup() {
        return group;
    }
}
