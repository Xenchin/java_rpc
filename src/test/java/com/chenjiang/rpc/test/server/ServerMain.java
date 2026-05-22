package com.chenjiang.rpc.test.server;

import com.chenjiang.rpc.server.RpcServerFactory;

public class ServerMain {
    public static void main(String[] args) throws InterruptedException {
        RpcServerFactory serverFactory = new RpcServerFactory("rpc-server.yaml");
        serverFactory.start("127.0.0.1", 18080);
    }
}
