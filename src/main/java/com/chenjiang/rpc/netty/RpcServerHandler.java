package com.chenjiang.rpc.netty;

import com.chenjiang.rpc.server.RpcServerFactory;
import com.chenjiang.rpc.wire.RpcRequest;
import com.chenjiang.rpc.wire.RpcResponse;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.SimpleChannelInboundHandler;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.concurrent.ExecutorService;

/**
 * RPC服务端处理器
 * 优化：减少instanceof检查，优化线程池调度
 */
public class RpcServerHandler extends SimpleChannelInboundHandler<Object> {
    private static final Logger LOG = LoggerFactory.getLogger(RpcServerHandler.class);
    private final RpcServerFactory server;

    public RpcServerHandler(RpcServerFactory server) {
        this.server = server;
    }

    @Override
    protected void channelRead0(ChannelHandlerContext ctx, Object msg) {
        // 优化：直接判断类型，减少instanceof检查
        if (!(msg instanceof RpcRequest)) {
            return;
        }
        
        RpcRequest request = (RpcRequest) msg;
        ExecutorService executor = server.getBusinessExecutor();
        
        // 优化：直接使用线程池，减少判断
        if (executor != null) {
            executor.execute(() -> {
                try {
                    RpcResponse response = server.handleRequest(request);
                    ctx.writeAndFlush(response);
                } catch (Exception e) {
                    LOG.error("RPC handle error: {}", request.getRequestId(), e);
                    // 发送错误响应
                    RpcResponse errorResponse = new RpcResponse();
                    errorResponse.setRequestId(request.getRequestId());
                    errorResponse.setErrorMessage("Internal server error: " + e.getMessage());
                    ctx.writeAndFlush(errorResponse);
                }
            });
        } else {
            RpcResponse response = server.handleRequest(request);
            ctx.writeAndFlush(response);
        }
    }
}
