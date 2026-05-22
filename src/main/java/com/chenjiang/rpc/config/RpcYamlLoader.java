package com.chenjiang.rpc.config;

import org.yaml.snakeyaml.Yaml;

import java.io.InputStream;

public class RpcYamlLoader {
    private static final String DEFAULT_CONFIG = "rpc.yaml";

    public RpcYamlConfig load() {
        return load(DEFAULT_CONFIG);
    }

    public RpcYamlConfig load(String configPath) {
        InputStream inputStream = Thread.currentThread().getContextClassLoader().getResourceAsStream(configPath);
        if (inputStream == null) {
            return new RpcYamlConfig();
        }
        try (inputStream) {
            Yaml yaml = new Yaml();
            RpcYamlConfig config = yaml.loadAs(inputStream, RpcYamlConfig.class);
            return config == null ? new RpcYamlConfig() : config;
        } catch (Exception e) {
            return new RpcYamlConfig();
        }
    }
}
