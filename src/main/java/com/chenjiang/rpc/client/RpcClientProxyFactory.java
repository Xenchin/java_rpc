package com.chenjiang.rpc.client;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Proxy;

public class RpcClientProxyFactory {


    @SuppressWarnings("unchecked")
    public static  <T> T createProxy(Class<T> interfaceClass, int id,RpcClient client) {
        InvocationHandler handler = new RpcInvocationHandler(interfaceClass, id, client);
        return (T) Proxy.newProxyInstance(interfaceClass.getClassLoader(), new Class[]{interfaceClass}, handler);
    }
}
