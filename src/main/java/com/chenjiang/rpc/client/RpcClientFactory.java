package com.chenjiang.rpc.client;

import com.chenjiang.rpc.config.*;
import com.chenjiang.rpc.netty.RpcClientHandler;
import com.chenjiang.rpc.netty.RpcMessageDecoder;
import com.chenjiang.rpc.netty.RpcMessageEncoder;
import com.chenjiang.rpc.registry.RedisRpcRegistry;
import com.chenjiang.rpc.registry.ServiceInstance;
import io.netty.bootstrap.Bootstrap;
import io.netty.channel.ChannelInitializer;
import io.netty.channel.ChannelOption;
import io.netty.channel.EventLoopGroup;
import io.netty.channel.nio.NioEventLoopGroup;
import io.netty.channel.socket.SocketChannel;
import io.netty.channel.socket.nio.NioSocketChannel;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

public class RpcClientFactory {

    private final RpcClientConfig clientConfig;
    private final RpcRegistryConfig registryConfig;
    private RedisRpcRegistry registry;
    private Bootstrap bootstrap;
    private final RpcClientHandler handler = new RpcClientHandler();

    private final Object LOCK = new Object();
    private final Map<String, Object> PROXIES = new ConcurrentHashMap<>();
    private EventLoopGroup group;
    private final List<RpcClient> CLIENTS = new CopyOnWriteArrayList<>();

    public RpcClientFactory() {
        this("rpc.yaml");
    }

    public RpcClientFactory(String configPath) {
        RpcYamlConfig config = new RpcYamlLoader().load(configPath);
        clientConfig = RpcConfigFactory.createClientConfig(config);
        registryConfig = RpcConfigFactory.createRegistryConfig(config);
    }

    @SuppressWarnings("unchecked")
    public <T> T getProxy(Class<T> clazz) {
        return getProxy(clazz, 0);
    }

    public <T> T getProxy(Class<T> clazz, int id) {
        String key = clazz.getName() + ":" + id;
        Object existing = PROXIES.get(key);
        if (existing != null) {
            return (T) existing;
        }
        synchronized (LOCK) {
            Object cached = PROXIES.get(key);
            if (cached != null) {
                return (T) cached;
            }
            RpcClient client = createClient(key);
            if (client == null) {
                throw new IllegalStateException("No available service instance for: " + key);
            }
            CLIENTS.add(client);
            T proxy = RpcClientProxyFactory.createProxy(clazz, id, client);
            PROXIES.put(key, proxy);
            return proxy;
        }
    }

    public RpcClient createClient(String serviceKey) {
        List<ServiceInstance> lookup = registry.lookup(serviceKey);
        if (lookup.isEmpty()) {
            return null;
        }
        ServiceInstance instance = lookup.get(0);
        return new RpcClient(bootstrap, handler, instance, clientConfig);
    }

    public void start() {
        registry = new RedisRpcRegistry(registryConfig);

        group = new NioEventLoopGroup();
        bootstrap = new Bootstrap();
        bootstrap.group(group)
                .channel(NioSocketChannel.class)
                .option(ChannelOption.CONNECT_TIMEOUT_MILLIS, clientConfig.getConnectTimeoutMs())
                .handler(new ChannelInitializer<SocketChannel>() {
                    @Override
                    protected void initChannel(SocketChannel ch) {
                        ch.pipeline()
                                .addLast(new RpcMessageDecoder())
                                .addLast(new RpcMessageEncoder())
                                .addLast(handler);
                    }
                });
    }

    public void shutdown() {
        if (group != null) {
            group.shutdownGracefully();
        }
        CLIENTS.forEach(RpcClient::shutdown);
        CLIENTS.clear();
        PROXIES.clear();
        if (registry != null) {
            registry.close();
        }
    }
}
