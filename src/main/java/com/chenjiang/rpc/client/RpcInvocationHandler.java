package com.chenjiang.rpc.client;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;

public class RpcInvocationHandler implements InvocationHandler {
    private final Class<?> interfaceClass;
    private final int id;
    private final RpcClient client;

    public RpcInvocationHandler(Class<?> interfaceClass, int id, RpcClient client) {
        this.interfaceClass = interfaceClass;
        this.id = id;
        this.client = client;
    }

    @Override
    public Object invoke(Object proxy, Method method, Object[] args) {
        String serviceKey = interfaceClass.getName() + ":" + id;
        return client.invoke(serviceKey, method.getName(), method.getParameterTypes(), args);
    }
}