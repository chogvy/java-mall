package com.example.demo.handler;

import com.example.demo.codec.ProtocolDecoder;
import io.netty.channel.ChannelInitializer;
import io.netty.channel.socket.SocketChannel;
import io.netty.handler.codec.string.StringEncoder;
import io.netty.handler.timeout.IdleStateHandler;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.charset.StandardCharsets;
import java.util.concurrent.TimeUnit;

public class ServerInitializer extends ChannelInitializer<SocketChannel> {
    
    private static final Logger log = LoggerFactory.getLogger(ServerInitializer.class);
    
    @Override
    protected void initChannel(SocketChannel ch) throws Exception {
        log.debug("初始化连接管道: {}", ch.remoteAddress());
        
        ch.pipeline()
            // 空闲检测：60秒未读数据则触发 READER_IDLE 事件
            .addLast(new IdleStateHandler(60, 0, 0, TimeUnit.SECONDS))
            
            // 入站：自定义协议解码器
            .addLast(new ProtocolDecoder())
            
            // 出站：字符串编码器（用于发送响应给客户端）
            // 注意：这个编码器必须添加，否则 writeAndFlush("OK\n") 会失败
            .addLast(new StringEncoder(StandardCharsets.UTF_8))
            
            // 业务处理器
            .addLast(new DataHandler());
    }
}