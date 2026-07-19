package com.example.demo.codec;

import com.example.demo.model.DeviceMessage;
import io.netty.buffer.ByteBuf;
import io.netty.channel.ChannelHandlerContext;
import io.netty.handler.codec.ByteToMessageDecoder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;

/**
 * 自定义协议解码器
 * 协议格式: [设备ID(4字节)] + [数据长度(4字节)] + [JSON数据]
 */
public class ProtocolDecoder extends ByteToMessageDecoder {
    
    private static final Logger log = LoggerFactory.getLogger(ProtocolDecoder.class);
    private static final int MAX_DATA_LENGTH = 10240; // 最大10KB
    
    @Override
    protected void decode(ChannelHandlerContext ctx, ByteBuf in, List<Object> out) throws Exception {
        // 至少需要8字节：设备ID(4) + 数据长度(4)
        if (in.readableBytes() < 8) {
            return;
        }
        
        // 标记读位置，以便回退
        in.markReaderIndex();
        
        // 读取设备ID
        int deviceId = in.readInt();
        // 读取数据长度
        int dataLength = in.readInt();
        
        // 校验数据长度合法性
        if (dataLength < 0 || dataLength > MAX_DATA_LENGTH) {
            log.warn("非法数据长度: {}, 设备ID: {}, 关闭连接", dataLength, deviceId);
            ctx.close();
            return;
        }
        
        // 检查是否收到完整数据
        if (in.readableBytes() < dataLength) {
            // 数据不完整，回退并等待更多数据
            in.resetReaderIndex();
            return;
        }
        
        // 读取JSON数据
        byte[] jsonBytes = new byte[dataLength];
        in.readBytes(jsonBytes);
        String jsonData = new String(jsonBytes, java.nio.charset.StandardCharsets.UTF_8);
        
        log.debug("成功解码设备[{}]数据: {}", deviceId, jsonData);
        
        // 构造消息对象
        DeviceMessage message = new DeviceMessage(deviceId, jsonData);
        out.add(message);
    }
    
    @Override
    public void exceptionCaught(ChannelHandlerContext ctx, Throwable cause) throws Exception {
        log.error("解码异常", cause);
        ctx.close();
    }
}