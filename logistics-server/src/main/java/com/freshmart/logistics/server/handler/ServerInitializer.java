package com.freshmart.logistics.server.handler;

import com.freshmart.logistics.server.codec.ProtocolDecoder;
import io.netty.channel.ChannelInitializer;
import io.netty.channel.socket.SocketChannel;
import io.netty.handler.codec.string.StringEncoder;
import io.netty.handler.timeout.IdleStateHandler;

import java.util.concurrent.TimeUnit;

public class ServerInitializer extends ChannelInitializer<SocketChannel> {

    @Override
    protected void initChannel(SocketChannel ch) {
        ch.pipeline()
                // 60秒无读数据，触发 READER_IDLE 事件
                .addLast(new IdleStateHandler(60, 0, 0, TimeUnit.SECONDS))
                // 协议解码器
                .addLast(new ProtocolDecoder())
                // 响应编码
                .addLast(new StringEncoder())
                // 业务处理器
                .addLast(new DataHandler());
    }
}
