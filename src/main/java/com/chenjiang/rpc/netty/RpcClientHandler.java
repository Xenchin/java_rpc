package com.chenjiang.rpc.netty;

import com.chenjiang.rpc.client.RpcResponseFuture;
import com.chenjiang.rpc.wire.RpcResponse;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.SimpleChannelInboundHandler;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

public class RpcClientHandler extends SimpleChannelInboundHandler<Object> {
    private static final Logger LOG = LoggerFactory.getLogger(RpcClientHandler.class);
    
    // 优化：使用RpcResponseFuture替代CompletableFuture，减少对象开销
    private final ConcurrentMap<String, RpcResponseFuture> pending = new ConcurrentHashMap<>();

    public void register(String requestId, RpcResponseFuture future) {
        pending.put(requestId, future);
    }

    public void unregister(String requestId) {
        pending.remove(requestId);
    }

    @Override
    protected void channelRead0(ChannelHandlerContext ctx, Object msg) {
        if (msg instanceof com.chenjiang.rpc.wire.RpcHeartbeat) {
            return;
        }
        if (!(msg instanceof RpcResponse)) {
            return;
        }
        RpcResponse response = (RpcResponse) msg;
        // 优化：直接从Map移除并完成，减少一次查找
        RpcResponseFuture future = pending.remove(response.getRequestId());
        if (future != null) {
            future.complete(response);
        } else {
            LOG.warn("Received response for unknown request: {}", response.getRequestId());
        }
    }
}
