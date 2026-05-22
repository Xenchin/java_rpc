package com.chenjiang.rpc.test.client;

import com.chenjiang.rpc.client.RpcClientFactory;
import com.chenjiang.rpc.test.TestApi;

public class ClientMain {
    public static void main(String[] args) {
        RpcClientFactory rpcClientFactory = new RpcClientFactory("rpc-client.yaml");
        try {
            rpcClientFactory.start();
            TestApi proxy = rpcClientFactory.getProxy(TestApi.class);
            System.out.println(proxy.show("hello world"));
        } finally {
            rpcClientFactory.shutdown();
        }
    }
}
