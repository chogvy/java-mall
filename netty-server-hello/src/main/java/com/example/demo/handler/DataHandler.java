package com.example.demo.handler;

import com.example.demo.model.DeviceMessage;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.SimpleChannelInboundHandler;
import io.netty.handler.timeout.IdleState;
import io.netty.handler.timeout.IdleStateEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class DataHandler extends SimpleChannelInboundHandler<DeviceMessage> {
    
    private static final Logger log = LoggerFactory.getLogger(DataHandler.class);
    
    // 使用独立线程池处理耗时操作，避免阻塞Netty的IO线程
    private static final ExecutorService businessPool = Executors.newFixedThreadPool(100);
    
    // 存储设备ID到Channel属性
    private static final io.netty.util.AttributeKey<Integer> DEVICE_ID_KEY = 
            io.netty.util.AttributeKey.valueOf("deviceId");
    
    @Override
    public void channelActive(ChannelHandlerContext ctx) throws Exception {
        log.info("新设备连接: {}", ctx.channel().remoteAddress());
    }
    
    @Override
    public void channelInactive(ChannelHandlerContext ctx) throws Exception {
        Integer deviceId = ctx.channel().attr(DEVICE_ID_KEY).get();
        if (deviceId == null) {
            log.info("设备断开（未注册）: remote={}", ctx.channel().remoteAddress());
        } else {
            log.info("设备断开: deviceId={}, remote={}", deviceId, ctx.channel().remoteAddress());
        }
    }
    
    @Override
    protected void channelRead0(ChannelHandlerContext ctx, DeviceMessage msg) throws Exception {
        // 判断是否是心跳包
        if ("{\"type\":\"ping\"}".equals(msg.getJsonData())) {
            log.debug("设备[{}] 收到心跳****", msg.getDeviceId());  // 或者改成 info
            // 心跳包不进入业务处理
            return;
        }

        // 存储设备ID到Channel属性
        ctx.channel().attr(DEVICE_ID_KEY).set(msg.getDeviceId());
        
        log.info("收到设备[{}]数据: {}", msg.getDeviceId(), msg.getJsonData());
        
        // 异步处理耗时操作
        businessPool.submit(() -> {
            try {
                saveToDatabase(msg);
                sendToKafka(msg);
            } catch (Exception e) {
                log.error("处理设备[{}]数据失败", msg.getDeviceId(), e);
            }
        });
        
        // ========== 关键修复：发送响应给客户端 ==========
        // 确保发送成功，失败时记录日志但不关闭连接
        ctx.writeAndFlush("OK\n").addListener(future -> {
            if (future.isSuccess()) {
                log.info("响应已发送给设备[{}]", msg.getDeviceId());
            } else {
                log.error("发送响应给设备[{}]失败", msg.getDeviceId(), future.cause());
                // 注意：这里不关闭连接，让客户端决定是否重连
            }
        });
        log.debug("=======服务端单次接收已完成====");
    }
    
    /**
     * 心跳超时处理
     */
    @Override
    public void userEventTriggered(ChannelHandlerContext ctx, Object evt) throws Exception {
        if (evt instanceof IdleStateEvent) {
            IdleStateEvent event = (IdleStateEvent) evt;
            if (event.state() == IdleState.READER_IDLE) {
                Integer deviceId = ctx.channel().attr(DEVICE_ID_KEY).get();
                log.warn("设备[{}] 60秒无心跳，断开连接", deviceId != null ? deviceId : "未知");
                ctx.close();
            }
        }
    }
    
    @Override
    public void exceptionCaught(ChannelHandlerContext ctx, Throwable cause) throws Exception {
        Integer deviceId = ctx.channel().attr(DEVICE_ID_KEY).get();
        log.error("设备[{}] 发生异常", deviceId != null ? deviceId : "未知", cause);
        ctx.close();
    }
    
    // ==================== 业务模拟方法 ====================
    
    private void saveToDatabase(DeviceMessage msg) {
        // 模拟数据库存储
        try {
            // 假设存储耗时10ms
            Thread.sleep(10);
            log.info("设备[{}] 数据已存入数据库", msg.getDeviceId());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
    
    private void sendToKafka(DeviceMessage msg) {
        // 模拟Kafka发送
        try {
            // 假设发送耗时5ms
            Thread.sleep(5);
            log.info("设备[{}] 数据已发送到Kafka", msg.getDeviceId());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}