package com.chenjiang.rpc.server;

public class RpcServiceDefinition {
    private final Class<?> interfaceClass;
    private final Object implementation;
    private final int id;

    public RpcServiceDefinition(Class<?> interfaceClass, Object implementation, int id) {
        this.interfaceClass = interfaceClass;
        this.implementation = implementation;
        this.id = id;
    }

    public Class<?> getInterfaceClass() {
        return interfaceClass;
    }

    public Object getImplementation() {
        return implementation;
    }

    public int getId() {
        return id;
    }
}
