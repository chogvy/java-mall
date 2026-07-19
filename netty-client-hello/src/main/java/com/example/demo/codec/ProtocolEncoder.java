package com.example.demo.codec;

import io.netty.buffer.ByteBuf;
import io.netty.channel.ChannelHandlerContext;
import io.netty.handler.codec.MessageToByteEncoder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.charset.StandardCharsets;

/**
 * 自定义协议编码器
 * 协议格式: [设备ID(4字节)] + [数据长度(4字节)] + [JSON数据(UTF-8)]
 */
public class ProtocolEncoder extends MessageToByteEncoder<String> {
    private static final Logger log = LoggerFactory.getLogger(ProtocolEncoder.class);
    private final int deviceId;
    
    public ProtocolEncoder(int deviceId) {
        this.deviceId = deviceId;
    }
    
    @Override
    protected void encode(ChannelHandlerContext ctx, String jsonData, ByteBuf out) throws Exception {
        log.info("编码器被调用，设备ID: {}, 数据: {}", deviceId, jsonData);

        byte[] dataBytes = jsonData.getBytes(StandardCharsets.UTF_8);
        int dataLength = dataBytes.length;
        
        // 写入设备ID（4字节，网络字节序）
        out.writeInt(deviceId);
        // 写入数据长度（4字节）
        out.writeInt(dataLength);
        // 写入JSON数据
        out.writeBytes(dataBytes);
    }
}