package com.freshmart.logistics.simulator.codec;

import io.netty.buffer.ByteBuf;
import io.netty.channel.ChannelHandlerContext;
import io.netty.handler.codec.MessageToByteEncoder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.charset.StandardCharsets;

/**
 * 自定义二进制协议编码器
 * 协议格式: [骑手ID(4字节)] + [数据长度(4字节)] + [JSON数据(UTF-8)]
 */
public class ProtocolEncoder extends MessageToByteEncoder<String> {

    private static final Logger log = LoggerFactory.getLogger(ProtocolEncoder.class);
    private final int riderId;

    public ProtocolEncoder(int riderId) {
        this.riderId = riderId;
    }

    @Override
    protected void encode(ChannelHandlerContext ctx, String jsonData, ByteBuf out) {
        log.debug("编码器: riderId={}, data={}", riderId, jsonData);
        byte[] dataBytes = jsonData.getBytes(StandardCharsets.UTF_8);
        out.writeInt(riderId);
        out.writeInt(dataBytes.length);
        out.writeBytes(dataBytes);
    }
}
