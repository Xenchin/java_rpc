package com.chenjiang.rpc.registry;

import java.io.Serializable;

public class ServiceInstance implements Serializable {
    private static final long serialVersionUID = 1L;

    private String serviceKey;
    private String host;
    private int port;

    public ServiceInstance() {
    }

    public ServiceInstance(String serviceKey, String host, int port) {
        this.serviceKey = serviceKey;
        this.host = host;
        this.port = port;
    }

    public String getServiceKey() {
        return serviceKey;
    }

    public void setServiceKey(String serviceKey) {
        this.serviceKey = serviceKey;
    }

    public String getHost() {
        return host;
    }

    public void setHost(String host) {
        this.host = host;
    }

    public int getPort() {
        return port;
    }

    public void setPort(int port) {
        this.port = port;
    }
}
