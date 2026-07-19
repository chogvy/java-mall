package com.example.demo.handler;

import com.example.demo.codec.ProtocolEncoder;
import com.example.demo.client.IotClient;
import io.netty.channel.ChannelInitializer;
import io.netty.channel.socket.SocketChannel;
import io.netty.handler.codec.LineBasedFrameDecoder;
import io.netty.handler.codec.string.StringDecoder;
import io.netty.handler.codec.string.StringEncoder;
import io.netty.handler.timeout.IdleStateHandler;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.TimeUnit;

public class ClientInitializer extends ChannelInitializer<SocketChannel> {
    
    private final int deviceId;
    private final IotClient client;
    
    public ClientInitializer(int deviceId, IotClient client) {
        this.deviceId = deviceId;
        this.client = client;
    }
    
    @Override
    protected void initChannel(SocketChannel ch) throws Exception {
        ch.pipeline()
                // 空闲检测
                .addLast(new IdleStateHandler(0, 30, 0, TimeUnit.SECONDS))

                // 入站：处理服务端响应（以换行符分隔）
                .addLast(new LineBasedFrameDecoder(1024))
                .addLast(new StringDecoder(StandardCharsets.UTF_8))

                // 出站：自定义协议编码器（只负责发送）
                .addLast(new ProtocolEncoder(deviceId))

                // 业务处理器
                .addLast(new ClientHandler(deviceId, client));
    }
}