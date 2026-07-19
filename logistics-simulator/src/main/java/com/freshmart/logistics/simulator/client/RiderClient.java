package com.freshmart.logistics.simulator.client;

import com.freshmart.logistics.simulator.handler.ClientInitializer;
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
public class RiderClient {

    private static final Logger log = LoggerFactory.getLogger(RiderClient.class);

    @Value("${netty.server.host:localhost}")
    private String host;

    @Value("${netty.server.port:8888}")
    private int port;

    @Value("${netty.server.rider-id:10086}")
    private int riderId;

    private EventLoopGroup group;
    private Bootstrap bootstrap;
    private Channel channel;

    public RiderClient() {
        group = new NioEventLoopGroup();
        bootstrap = new Bootstrap();
        bootstrap.group(group)
                .channel(NioSocketChannel.class);
    }

    public void connect() {
        while (!group.isShutdown()) {
            bootstrap.handler(new ClientInitializer(riderId));
            try {
                ChannelFuture future = bootstrap.connect(host, port).sync();
                if (future.isSuccess()) {
                    channel = future.channel();
                    log.info("骑手[{}] 上线成功，连接物流网关: {}:{}", riderId, host, port);
                    channel.closeFuture().sync();
                    log.warn("骑手[{}] 下线，准备重连...", riderId);
                }
            } catch (InterruptedException e) {
                log.error("连接被中断", e);
                Thread.currentThread().interrupt();
                break;
            } catch (Exception e) {
                log.error("骑手[{}] 连接物流网关失败: {}:{} - {}, 5秒后重试",
                        riderId, host, port, e.getMessage());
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
        log.info("骑手[{}] 正在下线...", riderId);
        if (channel != null && channel.isActive()) {
            channel.close();
        }
        if (group != null && !group.isShutdown()) {
            group.shutdownGracefully();
        }
        log.info("骑手[{}] 已下线", riderId);
    }
}
