package com.chenjiang.rpc.test.server;

import com.chenjiang.rpc.test.TestApi;

public class TestService implements TestApi {
    @Override
    public String show(String ss) {
        return ss + "   <========";
    }
}
