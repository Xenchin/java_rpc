package com.chenjiang.rpc.config;

public class RpcSettings {
    private final RpcYamlConfig raw;
    private final RpcRegistryConfig registryConfig;
    private final RpcClientConfig clientConfig;
    private final RpcServerConfig serverConfig;

    public RpcSettings(RpcYamlConfig raw, RpcRegistryConfig registryConfig, RpcClientConfig clientConfig, RpcServerConfig serverConfig) {
        this.raw = raw;
        this.registryConfig = registryConfig;
        this.clientConfig = clientConfig;
        this.serverConfig = serverConfig;
    }

    public RpcYamlConfig getRaw() {
        return raw;
    }

    public RpcRegistryConfig getRegistryConfig() {
        return registryConfig;
    }

    public RpcClientConfig getClientConfig() {
        return clientConfig;
    }

    public RpcServerConfig getServerConfig() {
        return serverConfig;
    }
}
