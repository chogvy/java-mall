package com.example.demo.handler;

import com.example.demo.client.IotClient;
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
    
    private final int deviceId;
    private final IotClient client;
    private final Random random = new Random();
    
    // 重连相关
    private int reconnectAttempts = 0;
    private static final int MAX_RECONNECT_ATTEMPTS = 10;
    private static final int RECONNECT_DELAY_SECONDS = 5;
    
    // 定时任务
    private ScheduledFuture<?> heartbeatTask;
    private ScheduledFuture<?> dataSendTask;
    
    public ClientHandler(int deviceId, IotClient client) {
        this.deviceId = deviceId;
        this.client = client;
    }
    
    @Override
    public void channelActive(ChannelHandlerContext ctx) throws Exception {
        log.info("设备[{}] 已连接到服务器: {}", deviceId, ctx.channel().remoteAddress());
        reconnectAttempts = 0;  // 重置重连计数
        
        // 启动心跳任务
        startHeartbeatTask(ctx);
        // 启动数据发送任务
        startDataSendTask(ctx);

        log.info("会执行到这里吗？");
    }
    
    @Override
    public void channelInactive(ChannelHandlerContext ctx) throws Exception {
        log.warn("设备[{}] 与服务器断开连接", deviceId);
        
        // 取消定时任务
        cancelTasks();
        
        // 触发断线重连
        if (reconnectAttempts < MAX_RECONNECT_ATTEMPTS) {
            reconnectAttempts++;
            log.info("设备[{}] 第{}/{}次尝试重连，{}秒后开始...", 
                    deviceId, reconnectAttempts, MAX_RECONNECT_ATTEMPTS, RECONNECT_DELAY_SECONDS);
            
            // 延迟后重连
            ctx.executor().schedule(client::reconnect, RECONNECT_DELAY_SECONDS, TimeUnit.SECONDS);
        } else {
            log.error("设备[{}] 已达到最大重连次数({})，不再自动重连", deviceId, MAX_RECONNECT_ATTEMPTS);
        }
    }
    
    @Override
    protected void channelRead0(ChannelHandlerContext ctx, String response) throws Exception {
        // 处理服务端返回的响应
        if ("OK".equals(response.trim())) {
            log.info("设备[{}] 收到服务器确认: {}", deviceId, response);
        } else {
            log.info("设备[{}] 收到服务器消息: {}", deviceId, response);
        }
    }
    
    @Override
    public void exceptionCaught(ChannelHandlerContext ctx, Throwable cause) throws Exception {
        log.error("设备[{}] 发生异常", deviceId, cause);
        ctx.close();  // 异常时关闭连接，会触发 channelInactive
    }
    
    /**
     * 心跳超时处理
     */
    @Override
    public void userEventTriggered(ChannelHandlerContext ctx, Object evt) throws Exception {
        if (evt instanceof IdleStateEvent) {
            IdleStateEvent event = (IdleStateEvent) evt;
            if (event.state() == IdleState.WRITER_IDLE) {
                // 30秒未写入数据，发送心跳
                sendHeartbeat(ctx);
            }
        }
    }
    
    // ==================== 心跳机制 ====================
    
    private void startHeartbeatTask(ChannelHandlerContext ctx) {
        heartbeatTask = ctx.executor().scheduleAtFixedRate(() -> {
            if (ctx.channel().isActive()) {
                sendHeartbeat(ctx);
            }
        }, 30, 30, TimeUnit.SECONDS);
    }
    
    private void sendHeartbeat(ChannelHandlerContext ctx) {
        String heartbeatMsg = "{\"type\":\"ping\"}";
        ctx.writeAndFlush(heartbeatMsg);
        log.info("******设备[{}] 发送心跳******", deviceId);
    }
    
    // ==================== 数据发送 ====================
    
    private void startDataSendTask(ChannelHandlerContext ctx) {
        dataSendTask = ctx.executor().scheduleAtFixedRate(() -> {
            if (ctx.channel().isActive()) {
                String sensorData = generateSensorData();
                ctx.writeAndFlush(sensorData).addListener(future -> {
                    if (!future.isSuccess()) {
                        log.error("设备[{}] 发送数据失败", deviceId, future.cause());
                    }
                });
                log.info("设备[{}] 发送数据: {}", deviceId, sensorData);
            }
        }, 3, 10, TimeUnit.SECONDS);


    }
    
    /**
     * 模拟生成传感器数据
     */
    private String generateSensorData() {
        float temperature = 20 + random.nextFloat() * 15;
        float humidity = 40 + random.nextFloat() * 40;
        int vibration = random.nextInt(100);
        
        return String.format("{\"temp\":%.1f,\"humi\":%.1f,\"vib\":%d}",
                temperature, humidity, vibration);
    }
    
    private void cancelTasks() {
        if (heartbeatTask != null && !heartbeatTask.isCancelled()) {
            heartbeatTask.cancel(false);
        }
        if (dataSendTask != null && !dataSendTask.isCancelled()) {
            dataSendTask.cancel(false);
        }
    }
}