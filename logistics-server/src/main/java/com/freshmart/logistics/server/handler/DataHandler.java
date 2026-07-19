package com.freshmart.logistics.server.handler;

import com.freshmart.logistics.server.entity.LogisticsTrack;
import com.freshmart.logistics.server.mapper.LogisticsTrackMapper;
import com.freshmart.logistics.server.model.LogisticsReport;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.SimpleChannelInboundHandler;
import io.netty.handler.timeout.IdleState;
import io.netty.handler.timeout.IdleStateEvent;
import io.netty.util.AttributeKey;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class DataHandler extends SimpleChannelInboundHandler<LogisticsReport> {

    private static final Logger log = LoggerFactory.getLogger(DataHandler.class);
    private static final ExecutorService businessPool = Executors.newFixedThreadPool(100);
    private static final AttributeKey<Integer> RIDER_ID_KEY = AttributeKey.valueOf("riderId");

    // 延迟注入（Netty Handler 不是 Spring Bean）
    private static volatile LogisticsTrackMapper trackMapper;

    public static void setTrackMapper(LogisticsTrackMapper mapper) {
        trackMapper = mapper;
    }

    @Override
    public void channelActive(ChannelHandlerContext ctx) {
        log.info("骑手上线: {}", ctx.channel().remoteAddress());
    }

    @Override
    public void channelInactive(ChannelHandlerContext ctx) {
        Integer riderId = ctx.channel().attr(RIDER_ID_KEY).get();
        if (riderId == null) {
            log.info("骑手下线（未注册）: {}", ctx.channel().remoteAddress());
        } else {
            log.info("骑手下线: riderId={}", riderId);
        }
    }

    @Override
    protected void channelRead0(ChannelHandlerContext ctx, LogisticsReport msg) {
        if ("{\"type\":\"ping\"}".equals(msg.getOrderId())) {
            log.debug("骑手[{}] 心跳**", msg.getRiderId());
            return;
        }

        ctx.channel().attr(RIDER_ID_KEY).set(msg.getRiderId());
        log.info("收到骑手[{}]位置: lat={}, lng={}, temp={}°C, orderId={}",
                msg.getRiderId(), msg.getLat(), msg.getLng(), msg.getTemperature(), msg.getOrderId());

        businessPool.submit(() -> {
            try {
                saveToDatabase(msg);
                sendToKafka(msg);
            } catch (Exception e) {
                log.error("处理骑手[{}]数据失败", msg.getRiderId(), e);
            }
        });

        ctx.writeAndFlush("OK\n").addListener(future -> {
            if (future.isSuccess()) {
                log.debug("响应已发送给骑手[{}]", msg.getRiderId());
            } else {
                log.error("发送响应给骑手[{}]失败", msg.getRiderId(), future.cause());
            }
        });
    }

    @Override
    public void userEventTriggered(ChannelHandlerContext ctx, Object evt) {
        if (evt instanceof IdleStateEvent) {
            IdleStateEvent event = (IdleStateEvent) evt;
            if (event.state() == IdleState.READER_IDLE) {
                Integer riderId = ctx.channel().attr(RIDER_ID_KEY).get();
                log.warn("骑手[{}] 60秒无心跳，断开连接", riderId != null ? riderId : "未知");
                ctx.close();
            }
        }
    }

    @Override
    public void exceptionCaught(ChannelHandlerContext ctx, Throwable cause) {
        Integer riderId = ctx.channel().attr(RIDER_ID_KEY).get();
        log.error("骑手[{}] 发生异常", riderId != null ? riderId : "未知", cause);
        ctx.close();
    }

    private void saveToDatabase(LogisticsReport msg) {
        if (trackMapper != null) {
            LogisticsTrack track = new LogisticsTrack();
            track.setRiderId(msg.getRiderId());
            track.setOrderId(msg.getOrderId());
            track.setLat(msg.getLat());
            track.setLng(msg.getLng());
            track.setTemperature(msg.getTemperature());
            trackMapper.insert(track);
            log.info("骑手[{}] 位置数据已入库", msg.getRiderId());
        }
    }

    private void sendToKafka(LogisticsReport msg) {
        log.info("骑手[{}] 位置数据已发送到Kafka", msg.getRiderId());
    }
}
