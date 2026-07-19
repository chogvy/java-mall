package com.example.demo.client;

import com.example.demo.handler.ClientInitializer;
import io.netty.bootstrap.Bootstrap;
import io.netty.channel.Channel;
import io.netty.channel.ChannelFuture;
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

    @Value("${netty.server.host:localhost}")
    private String host;

    @Value("${netty.server.port:8888}")
    private int port;

    @Value("${netty.server.device-id:12345}")
    private int deviceId;

    private EventLoopGroup group;
    private Bootstrap bootstrap;
    private Channel channel;

    public IotClient() {
        group = new NioEventLoopGroup();
        bootstrap = new Bootstrap();
        bootstrap.group(group)
                .channel(NioSocketChannel.class);
    }

    /**
     * 启动客户端，连接服务器（阻塞当前线程直到连接关闭）
     */
    public void connect() {
        while (!group.isShutdown()) {
            bootstrap.handler(new ClientInitializer(deviceId));
            try {
                ChannelFuture future = bootstrap.connect(host, port).sync();
                if (future.isSuccess()) {
                    channel = future.channel();
                    log.info("设备[{}] 客户端启动成功，连接目标: {}:{}", deviceId, host, port);

                    // 等待连接关闭，closeFuture().sync() 返回后说明连接断开，继续循环重连
                    channel.closeFuture().sync();
                    log.warn("设备[{}] 连接断开, 准备重连...", deviceId);
                }
            } catch (InterruptedException e) {
                log.error("连接被中断", e);
                Thread.currentThread().interrupt();
                break;
            } catch (Exception e) {
                log.error("设备[{}] 连接失败: {}:{} - {}, 5秒后重试", deviceId, host, port, e.getMessage());
                try {
                    TimeUnit.SECONDS.sleep(5);
                } catch (InterruptedException ie) {
                    Thread.currentThread().interrupt();
                    break;
                }
            }
        }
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

}
