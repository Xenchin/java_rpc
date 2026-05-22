package com.chenjiang.rpc.netty;

import com.chenjiang.rpc.wire.RpcCodec;
import io.netty.buffer.ByteBuf;
import io.netty.channel.ChannelHandlerContext;
import io.netty.handler.codec.MessageToByteEncoder;

/**
 * RPC消息编码器
 * 优化：使用ThreadLocal复用RpcCodec实例，减少对象创建
 */
public class RpcMessageEncoder extends MessageToByteEncoder<Object> {

    @Override
    protected void encode(ChannelHandlerContext ctx, Object msg, ByteBuf out) throws Exception {
        // 优化：使用ThreadLocal的RpcCodec实例，避免每次创建新对象
        byte[] body = RpcCodec.getInstance().encode(msg);
        out.writeInt(body.length);
        out.writeBytes(body);
    }
}
