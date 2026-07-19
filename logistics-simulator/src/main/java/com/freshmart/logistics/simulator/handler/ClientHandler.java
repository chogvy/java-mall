package com.freshmart.logistics.simulator.handler;

import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.SimpleChannelInboundHandler;
import io.netty.handler.timeout.IdleState;
import io.netty.handler.timeout.IdleStateEvent;
import io.netty.util.concurrent.ScheduledFuture;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Random;
import java.util.concurrent.TimeUnit;

public class ClientHandler extends SimpleChannelInboundHandler<String> {

    private static final Logger log = LoggerFactory.getLogger(ClientHandler.class);

    private final int riderId;
    private final Random random = new Random();

    private ScheduledFuture<?> heartbeatTask;
    private ScheduledFuture<?> locationReportTask;

    public ClientHandler(int riderId) {
        this.riderId = riderId;
    }

    @Override
    public void channelActive(ChannelHandlerContext ctx) {
        log.info("骑手[{}] 已连接到物流网关: {}", riderId, ctx.channel().remoteAddress());
        startHeartbeatTask(ctx);
        startLocationReportTask(ctx);
    }

    @Override
    public void channelInactive(ChannelHandlerContext ctx) {
        log.warn("骑手[{}] 与物流网关断开连接", riderId);
        cancelTasks();
    }

    @Override
    protected void channelRead0(ChannelHandlerContext ctx, String response) {
        if ("OK".equals(response.trim())) {
            log.debug("骑手[{}] 收到网关确认: OK", riderId);
        } else {
            log.info("骑手[{}] 收到网关消息: {}", riderId, response);
        }
    }

    @Override
    public void exceptionCaught(ChannelHandlerContext ctx, Throwable cause) {
        log.error("骑手[{}] 发生异常", riderId, cause);
        ctx.close();
    }

    @Override
    public void userEventTriggered(ChannelHandlerContext ctx, Object evt) {
        if (evt instanceof IdleStateEvent) {
            IdleStateEvent event = (IdleStateEvent) evt;
            if (event.state() == IdleState.WRITER_IDLE) {
                sendHeartbeat(ctx);
            }
        }
    }

    private void startHeartbeatTask(ChannelHandlerContext ctx) {
        heartbeatTask = ctx.executor().scheduleAtFixedRate(() -> {
            if (ctx.channel().isActive()) {
                sendHeartbeat(ctx);
            }
        }, 30, 30, TimeUnit.SECONDS);
    }

    private void sendHeartbeat(ChannelHandlerContext ctx) {
        ctx.writeAndFlush("{\"type\":\"ping\"}");
        log.info("******骑手[{}] 发送心跳******", riderId);
    }

    private void startLocationReportTask(ChannelHandlerContext ctx) {
        locationReportTask = ctx.executor().scheduleAtFixedRate(() -> {
            if (ctx.channel().isActive()) {
                String locationData = generateLocationData();
                ctx.writeAndFlush(locationData);
                log.info("骑手[{}] 上报位置: {}", riderId, locationData);
            }
        }, 3, 10, TimeUnit.SECONDS);
    }

    /**
     * 模拟生成骑手GPS位置 + 冷链温度数据
     */
    private String generateLocationData() {
        // 模拟骑手沿路线移动
        double baseLat = 39.90;
        double baseLng = 116.40;
        double lat = baseLat + (random.nextDouble() - 0.5) * 0.02;
        double lng = baseLng + (random.nextDouble() - 0.5) * 0.02;
        // 冷链温度 2-8°C
        double temp = 2 + random.nextDouble() * 6;

        return String.format("{\"riderId\":%d,\"orderId\":\"ORD20240101001\",\"lat\":%.4f,\"lng\":%.4f,\"temp\":%.1f}",
                riderId, lat, lng, temp);
    }

    private void cancelTasks() {
        if (heartbeatTask != null && !heartbeatTask.isCancelled()) {
            heartbeatTask.cancel(false);
        }
        if (locationReportTask != null && !locationReportTask.isCancelled()) {
            locationReportTask.cancel(false);
        }
    }
}
