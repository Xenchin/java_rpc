package com.chenjiang.rpc.wire;

import com.esotericsoftware.kryo.Kryo;
import com.esotericsoftware.kryo.io.Input;
import com.esotericsoftware.kryo.io.Output;
import org.objenesis.strategy.StdInstantiatorStrategy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;

/**
 * 基于Kryo的高性能序列化器
 * 相比Java原生序列化性能提升3-5倍
 */
public class KryoCodec {
    private static final Logger LOG = LoggerFactory.getLogger(KryoCodec.class);
    
    // 使用ThreadLocal保证线程安全，避免频繁创建Kryo实例
    private static final ThreadLocal<Kryo> KRYO_THREAD_LOCAL = ThreadLocal.withInitial(() -> {
        Kryo kryo = new Kryo();
        kryo.setReferences(false); // 禁用引用跟踪，提升性能
        kryo.setRegistrationRequired(false); // 不要求预先注册类
        kryo.setInstantiatorStrategy(new StdInstantiatorStrategy());
        
        // 注册常用类以提升性能
        kryo.register(String.class);
        kryo.register(byte[].class);
        kryo.register(int[].class);
        kryo.register(long[].class);
        kryo.register(double[].class);
        kryo.register(float[].class);
        kryo.register(boolean[].class);
        kryo.register(java.util.ArrayList.class);
        kryo.register(java.util.HashMap.class);
        kryo.register(java.util.HashSet.class);
        kryo.register(java.util.concurrent.ConcurrentHashMap.class);
        
        // 注册RPC核心类
        kryo.register(RpcRequest.class);
        kryo.register(RpcResponse.class);
        kryo.register(RpcHeartbeat.class);
        
        return kryo;
    });

    /**
     * 序列化对象为字节数组
     */
    public byte[] encode(Object obj) throws IOException {
        if (obj == null) {
            return new byte[0];
        }
        
        Kryo kryo = KRYO_THREAD_LOCAL.get();
        try (ByteArrayOutputStream baos = new ByteArrayOutputStream();
             Output output = new Output(baos, 4096)) {
            kryo.writeClassAndObject(output, obj);
            output.flush();
            return baos.toByteArray();
        }
    }

    /**
     * 反序列化字节数组为对象
     */
    public Object decode(byte[] bytes) throws IOException {
        if (bytes == null || bytes.length == 0) {
            return null;
        }
        
        Kryo kryo = KRYO_THREAD_LOCAL.get();
        try (Input input = new Input(new ByteArrayInputStream(bytes))) {
            return kryo.readClassAndObject(input);
        }
    }

    /**
     * 清理ThreadLocal，防止内存泄漏（在应用关闭时调用）
     */
    public static void clearThreadLocal() {
        KRYO_THREAD_LOCAL.remove();
    }
}
