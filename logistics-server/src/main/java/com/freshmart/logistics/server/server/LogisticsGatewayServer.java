package com.freshmart.logistics.server.server;

import com.freshmart.logistics.server.handler.ServerInitializer;
import io.netty.bootstrap.ServerBootstrap;
import io.netty.channel.ChannelFuture;
import io.netty.channel.ChannelOption;
import io.netty.channel.EventLoopGroup;
import io.netty.channel.nio.NioEventLoopGroup;
import io.netty.channel.socket.nio.NioServerSocketChannel;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.annotation.PreDestroy;

@Component
public class LogisticsGatewayServer {

    private static final Logger log = LoggerFactory.getLogger(LogisticsGatewayServer.class);

    @Value("${netty.server.port:8888}")
    private int port;

    @Value("${netty.server.boss-threads:1}")
    private int bossThreads;

    @Value("${netty.server.worker-threads:4}")
    private int workerThreads;

    @Value("${netty.server.backlog:1024}")
    private int backlog;

    private EventLoopGroup bossGroup;
    private EventLoopGroup workerGroup;
    private ChannelFuture channelFuture;

    public void start() {
        bossGroup = new NioEventLoopGroup(bossThreads);
        workerGroup = new NioEventLoopGroup(workerThreads);

        try {
            ServerBootstrap bootstrap = new ServerBootstrap();
            bootstrap.group(bossGroup, workerGroup)
                    .channel(NioServerSocketChannel.class)
                    .childHandler(new ServerInitializer())
                    .option(ChannelOption.SO_BACKLOG, backlog)
                    .childOption(ChannelOption.SO_KEEPALIVE, true)
                    .childOption(ChannelOption.TCP_NODELAY, true);

            channelFuture = bootstrap.bind(port).sync();
            log.info("物流网关启动成功，监听端口: {}", port);
        } catch (InterruptedException e) {
            log.error("物流网关启动被中断", e);
            Thread.currentThread().interrupt();
            shutdown();
        } catch (Exception e) {
            log.error("物流网关启动失败: {}", e.getMessage(), e);
            shutdown();
        }
    }

    public void awaitShutdown() {
        try {
            if (channelFuture != null) {
                channelFuture.channel().closeFuture().sync();
            }
        } catch (InterruptedException e) {
            log.info("物流网关关闭等待被中断");
            Thread.currentThread().interrupt();
        } finally {
            shutdown();
        }
    }

    @PreDestroy
    public void shutdown() {
        log.info("正在关闭物流网关...");
        if (bossGroup != null && !bossGroup.isShutdown()) {
            bossGroup.shutdownGracefully();
        }
        if (workerGroup != null && !workerGroup.isShutdown()) {
            workerGroup.shutdownGracefully();
        }
        log.info("物流网关已关闭");
    }
}
