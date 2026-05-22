package com.chenjiang.rpc.config;

public class RpcConfigFactory {
    private RpcConfigFactory() {
    }

    public static RpcRegistryConfig createRegistryConfig(RpcYamlConfig config) {
        RpcRegistryConfig registryConfig = new RpcRegistryConfig();
        if (config != null && config.getRedis() != null) {
            registryConfig.setRedisHost(config.getRedis().getHost());
            registryConfig.setRedisPort(config.getRedis().getPort());
            registryConfig.setRedisPassword(config.getRedis().getPassword());
            registryConfig.setRedisDatabase(config.getRedis().getDatabase());
            registryConfig.setRedisTimeoutMs(config.getRedis().getTimeoutMs());
        }
        return registryConfig;
    }

    public static RpcClientConfig createClientConfig(RpcYamlConfig config) {
        RpcClientConfig clientConfig = new RpcClientConfig();
        if (config != null && config.getClient() != null) {
            clientConfig.setConnectTimeoutMs(config.getClient().getConnectTimeoutMs());
            clientConfig.setRequestTimeoutMs(config.getClient().getRequestTimeoutMs());
            clientConfig.setReconnectIntervalMs(config.getClient().getReconnectIntervalMs());
            clientConfig.setHeartbeatIntervalMs(config.getClient().getHeartbeatIntervalMs());
        }
        return clientConfig;
    }

    public static RpcServerConfig createServerConfig(RpcYamlConfig config) {
        RpcServerConfig serverConfig = new RpcServerConfig();
        if (config != null && config.getServer() != null) {
            serverConfig.setHost(config.getServer().getHost());
            serverConfig.setPort(config.getServer().getPort());
        }
        return serverConfig;
    }
}
