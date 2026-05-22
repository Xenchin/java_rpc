package com.chenjiang.rpc.server;

import com.chenjiang.rpc.config.*;
import com.chenjiang.rpc.netty.RpcMessageDecoder;
import com.chenjiang.rpc.netty.RpcMessageEncoder;
import com.chenjiang.rpc.netty.RpcServerHandler;
import com.chenjiang.rpc.registry.RedisRpcRegistry;
import com.chenjiang.rpc.registry.RpcRegistry;
import com.chenjiang.rpc.registry.ServiceInstance;
import com.chenjiang.rpc.scan.RpcScanner;
import com.chenjiang.rpc.wire.RpcRequest;
import com.chenjiang.rpc.wire.RpcResponse;
import io.netty.bootstrap.ServerBootstrap;
import io.netty.channel.*;
import io.netty.channel.nio.NioEventLoopGroup;
import io.netty.channel.socket.SocketChannel;
import io.netty.channel.socket.nio.NioServerSocketChannel;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.lang.reflect.Method;
import java.util.List;
import java.util.Map;
import java.util.concurrent.*;

public class RpcServerFactory {
    private static final Logger LOG = LoggerFactory.getLogger(RpcServerFactory.class);
    private static final int HEARTBEAT_INTERVAL_SECONDS = 10;

    private final RpcRegistryConfig registryConfig;
    private RpcRegistry registry;
    private EventLoopGroup bossGroup;
    private EventLoopGroup workerGroup;
    private Channel serverChannel;
    private ExecutorService businessExecutor;
    private ScheduledExecutorService heartbeatExecutor;

    private String host;
    private int port;
    private final Map<String, RpcServiceDefinition> services = new ConcurrentHashMap<>();
    private final MethodCache methodCache = new MethodCache(); // 使用方法缓存优化
    private RpcYamlConfig config;

    public RpcServerFactory() {
        this("rpc.yaml");
    }

    public RpcServerFactory(String configPath) {
        config = new RpcYamlLoader().load(configPath);
        registryConfig = RpcConfigFactory.createRegistryConfig(config);
    }

    public ExecutorService getBusinessExecutor() {
        return businessExecutor;
    }

    public void registerService(RpcServiceDefinition definition) {
        String key = serviceKey(definition.getInterfaceClass().getName(), definition.getId());
        services.put(key, definition);
    }

    public void registerProvider(Class<?> interfaceClass, Object implementation, int id) {
        RpcServiceDefinition definition = new RpcServiceDefinition(interfaceClass, implementation, id);
        registerService(definition);
    }

    public void start(String host, int port) throws InterruptedException {
        this.host = host;
        this.port = port;

        registry = new RedisRpcRegistry(registryConfig);

        int cores = Runtime.getRuntime().availableProcessors();
        // 优化：增加业务线程池大小，使用更高效的队列
        businessExecutor = new ThreadPoolExecutor(
                cores * 4, cores * 8,
                60L, TimeUnit.SECONDS,
                new LinkedBlockingQueue<>(2000),
                new ThreadPoolExecutor.CallerRunsPolicy());

        bossGroup = new NioEventLoopGroup(1);
        workerGroup = new NioEventLoopGroup(0); // 0表示使用默认（2*cores）

        ServerBootstrap bootstrap = new ServerBootstrap();
        bootstrap.group(bossGroup, workerGroup)
                .channel(NioServerSocketChannel.class)
                .childHandler(new ChannelInitializer<SocketChannel>() {
                    @Override
                    protected void initChannel(SocketChannel ch) {
                        ch.pipeline()
                                .addLast(new RpcMessageDecoder())
                                .addLast(new RpcMessageEncoder())
                                .addLast(new RpcServerHandler(RpcServerFactory.this));
                    }
                })
                // 优化：添加Netty性能调优参数
                .option(ChannelOption.SO_BACKLOG, 1024) // 增加TCP连接队列
                .childOption(ChannelOption.SO_KEEPALIVE, true) // 开启TCP KeepAlive
                .childOption(ChannelOption.TCP_NODELAY, true) // 禁用Nagle算法，减少延迟
                .childOption(ChannelOption.SO_RCVBUF, 64 * 1024) // 增加接收缓冲区
                .childOption(ChannelOption.SO_SNDBUF, 64 * 1024); // 增加发送缓冲区

        RpcScanner scanner = new RpcScanner(this);
        List<String> basePackages = config.getScan().getBasePackages();
        for (String basePackage : basePackages) {
            scanner.scanAndRegister(basePackage);
        }

        ChannelFuture future = bootstrap.bind(host, port).sync();
        serverChannel = future.channel();
        registerToRegistry();
        startHeartbeat();
        LOG.info("RPC server started at {}:{}", host, port);
    }

    public void stop() {
        if (heartbeatExecutor != null) {
            heartbeatExecutor.shutdown();
        }
        unregisterFromRegistry();
        if (businessExecutor != null) {
            businessExecutor.shutdown();
        }
        if (serverChannel != null) {
            serverChannel.close();
        }
        if (workerGroup != null) {
            workerGroup.shutdownGracefully();
        }
        if (bossGroup != null) {
            bossGroup.shutdownGracefully();
        }
    }

    public RpcResponse handleRequest(RpcRequest request) {
        RpcResponse response = new RpcResponse();
        response.setRequestId(request.getRequestId());
        RpcServiceDefinition definition = services.get(request.getServiceKey());
        if (definition == null) {
            response.setErrorMessage("service not found: " + request.getServiceKey());
            return response;
        }
        try {
            Object target = definition.getImplementation();
            // 使用MethodCache优化反射查找
            Method method = methodCache.getMethod(target.getClass(), request.getMethodName(), request.getParamTypes());
            Object result = method.invoke(target, request.getArgs());
            response.setResult(result);
        } catch (Exception e) {
            response.setErrorMessage(e.getMessage());
            LOG.error("RPC invoke error: {}", request, e);
        }
        return response;
    }

    private void registerToRegistry() {
        if (registry == null) {
            return;
        }
        for (String serviceKey : services.keySet()) {
            registry.register(new ServiceInstance(serviceKey, host, port));
        }
    }

    private void unregisterFromRegistry() {
        if (registry == null) {
            return;
        }
        for (String serviceKey : services.keySet()) {
            registry.unregister(new ServiceInstance(serviceKey, host, port));
        }
    }

    private void startHeartbeat() {
        if (registry == null || services.isEmpty()) {
            return;
        }
        heartbeatExecutor = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "rpc-registry-heartbeat");
            t.setDaemon(true);
            return t;
        });
        heartbeatExecutor.scheduleWithFixedDelay(() -> {
            for (String serviceKey : services.keySet()) {
                try {
                    registry.refresh(serviceKey);
                } catch (Exception e) {
                    LOG.warn("Heartbeat refresh failed: {}", serviceKey, e);
                }
            }
        }, HEARTBEAT_INTERVAL_SECONDS, HEARTBEAT_INTERVAL_SECONDS, TimeUnit.SECONDS);
    }

    private String serviceKey(String interfaceName, int id) {
        return interfaceName + ":" + id;
    }
}
