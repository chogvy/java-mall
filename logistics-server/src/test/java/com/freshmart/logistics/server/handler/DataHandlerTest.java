package com.freshmart.logistics.server.handler;

import com.alibaba.fastjson.JSON;
import com.freshmart.logistics.server.mapper.LogisticsTrackMapper;
import com.freshmart.logistics.server.model.LogisticsReport;
import io.netty.channel.Channel;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelFuture;
import io.netty.handler.timeout.IdleState;
import io.netty.handler.timeout.IdleStateEvent;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.net.InetSocketAddress;
import java.util.HashMap;
import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@DisplayName("物流数据处理器单元测试")
class DataHandlerTest {

    private DataHandler handler;
    private ChannelHandlerContext ctx;
    private Channel channel;

    @BeforeEach
    void setUp() {
        handler = new DataHandler();

        ctx = mock(ChannelHandlerContext.class);
        channel = mock(Channel.class);
        when(ctx.channel()).thenReturn(channel);
        when(channel.remoteAddress()).thenReturn(new InetSocketAddress("127.0.0.1", 12345));
    }

    @Test
    @DisplayName("channelActive — 骑手上线打印日志")
    void channelActive_shouldLog() {
        handler.channelActive(ctx);
        verify(ctx, atLeastOnce()).channel();
    }

    @Test
    @DisplayName("channelInactive — 骑手下线打印日志（未注册）")
    void channelInactive_unregistered_shouldLog() {
        handler.channelInactive(ctx);
        verify(ctx, atLeastOnce()).channel();
    }

    @Test
    @DisplayName("channelRead0 — 处理正常位置上报消息")
    void channelRead0_validReport_shouldProcess() throws Exception {
        Map<String, Object> jsonMap = new HashMap<>();
        jsonMap.put("orderId", "ORD001");
        jsonMap.put("lat", 39.9042);
        jsonMap.put("lng", 116.4074);
        jsonMap.put("temp", 2.5);
        String jsonData = JSON.toJSONString(jsonMap);
        LogisticsReport report = new LogisticsReport(10086, jsonData);

        // 注入 mock mapper
        LogisticsTrackMapper mockMapper = mock(LogisticsTrackMapper.class);
        when(mockMapper.insert(any())).thenReturn(1);
        DataHandler.setTrackMapper(mockMapper);

        when(ctx.writeAndFlush(anyString())).thenReturn(mock(ChannelFuture.class));

        handler.channelRead0(ctx, report);

        // 验证位置数据已入库（注意：由于使用线程池，需要等待）
        verify(ctx, timeout(3000).atLeastOnce()).writeAndFlush(anyString());
    }

    @Test
    @DisplayName("channelRead0 — 心跳消息不应入库")
    void channelRead0_ping_shouldNotSave() throws Exception {
        Map<String, Object> jsonMap = new HashMap<>();
        jsonMap.put("type", "ping");
        String jsonData = JSON.toJSONString(jsonMap);
        LogisticsReport report = new LogisticsReport(10086, jsonData);

        LogisticsTrackMapper mockMapper = mock(LogisticsTrackMapper.class);
        DataHandler.setTrackMapper(mockMapper);

        when(ctx.writeAndFlush(anyString())).thenReturn(mock(ChannelFuture.class));

        handler.channelRead0(ctx, report);

        verify(mockMapper, never()).insert(any());
    }

    @Test
    @DisplayName("userEventTriggered — 读空闲超时应断开连接")
    void userEventTriggered_readerIdle_shouldCloseConnection() {
        IdleStateEvent event = mock(IdleStateEvent.class);
        when(event.state()).thenReturn(IdleState.READER_IDLE);

        handler.userEventTriggered(ctx, event);

        verify(ctx, times(1)).close();
    }

    @Test
    @DisplayName("userEventTriggered — 写空闲不应断开连接")
    void userEventTriggered_writerIdle_shouldNotCloseConnection() {
        IdleStateEvent event = mock(IdleStateEvent.class);
        when(event.state()).thenReturn(IdleState.WRITER_IDLE);

        handler.userEventTriggered(ctx, event);

        verify(ctx, never()).close();
    }

    @Test
    @DisplayName("exceptionCaught — 异常应关闭连接")
    void exceptionCaught_shouldCloseConnection() {
        handler.exceptionCaught(ctx, new RuntimeException("网络异常"));

        verify(ctx, times(1)).close();
    }
}
