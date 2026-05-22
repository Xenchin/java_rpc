package com.chenjiang.rpc.wire;

import java.io.Serializable;

public class RpcHeartbeat implements Serializable {
    private static final long serialVersionUID = 1L;

    private final long timestamp = System.currentTimeMillis();

    public long getTimestamp() {
        return timestamp;
    }
}
