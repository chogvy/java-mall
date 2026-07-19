package com.freshmart.logistics.server.codec;

import com.freshmart.logistics.server.model.LogisticsReport;
import io.netty.buffer.ByteBuf;
import io.netty.channel.ChannelHandlerContext;
import io.netty.handler.codec.ByteToMessageDecoder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * 自定义二进制协议解码器
 * 协议格式: [骑手ID(4字节)] + [数据长度(4字节)] + [JSON数据(UTF-8)]
 */
public class ProtocolDecoder extends ByteToMessageDecoder {

    private static final Logger log = LoggerFactory.getLogger(ProtocolDecoder.class);
    private static final int MAX_FRAME_LENGTH = 10240;

    @Override
    protected void decode(ChannelHandlerContext ctx, ByteBuf in, List<Object> out) {
        if (in.readableBytes() < 8) return;

        in.markReaderIndex();
        int riderId = in.readInt();
        int dataLength = in.readInt();

        if (dataLength <= 0 || dataLength > MAX_FRAME_LENGTH) {
            log.error("非法数据长度: riderId={}, dataLength={}", riderId, dataLength);
            ctx.close();
            return;
        }

        if (in.readableBytes() < dataLength) {
            in.resetReaderIndex();
            return;
        }

        byte[] dataBytes = new byte[dataLength];
        in.readBytes(dataBytes);
        String jsonData = new String(dataBytes, StandardCharsets.UTF_8);

        LogisticsReport report = new LogisticsReport(riderId, jsonData);
        out.add(report);
    }
}
