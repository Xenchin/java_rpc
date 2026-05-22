package com.chenjiang.rpc.netty;

import com.chenjiang.rpc.wire.RpcCodec;
import io.netty.buffer.ByteBuf;
import io.netty.channel.ChannelHandlerContext;
import io.netty.handler.codec.ByteToMessageDecoder;

import java.util.List;

/**
 * RPC消息解码器
 * 优化：使用ThreadLocal复用RpcCodec实例，减少对象创建
 */
public class RpcMessageDecoder extends ByteToMessageDecoder {
    private static final int MAX_FRAME_LENGTH = 10 * 1024 * 1024; // 10 MB

    @Override
    protected void decode(ChannelHandlerContext ctx, ByteBuf in, List<Object> out) throws Exception {
        if (in.readableBytes() < 4) {
            return;
        }
        in.markReaderIndex();
        int length = in.readInt();
        if (length <= 0 || length > MAX_FRAME_LENGTH) {
            ctx.close();
            return;
        }
        if (in.readableBytes() < length) {
            in.resetReaderIndex();
            return;
        }
        // 优化：直接从ByteBuf读取，减少一次字节数组拷贝
        byte[] body = new byte[length];
        in.readBytes(body);
        // 优化：使用ThreadLocal的RpcCodec实例
        Object decoded = RpcCodec.getInstance().decode(body);
        out.add(decoded);
    }
}
