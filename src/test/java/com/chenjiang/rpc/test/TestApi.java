package com.chenjiang.rpc.test;

import com.chenjiang.rpc.annotation.RpcService;

@RpcService
public interface TestApi {
    String show(String ss);
}
