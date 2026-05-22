package com.chenjiang.rpc.registry;

import java.util.List;

public interface RpcRegistry {
    void register(ServiceInstance instance);

    void unregister(ServiceInstance instance);

    List<ServiceInstance> lookup(String serviceKey);

    void refresh(String serviceKey);

    void close();
}
