package com.chenjiang.rpc.wire;

import java.io.*;

/**
 * RPC编解码器（支持多种序列化方案）
 * 默认使用Kryo高性能序列化，可切换回Java原生序列化
 * 优化：使用ThreadLocal复用KryoCodec实例，减少对象创建
 */
public class RpcCodec {
    
    private static final boolean USE_KRYO = true; // 启用Kryo序列化
    // 优化：使用ThreadLocal复用KryoCodec实例，避免每次创建新对象
    private static final ThreadLocal<RpcCodec> CODEC_THREAD_LOCAL = ThreadLocal.withInitial(RpcCodec::new);
    private final KryoCodec kryoCodec = new KryoCodec();
    
    /**
     * 获取线程单例的RpcCodec实例
     */
    public static RpcCodec getInstance() {
        return CODEC_THREAD_LOCAL.get();
    }

    /**
     * 序列化对象为字节数组
     */
    public byte[] encode(Object obj) throws IOException {
        if (USE_KRYO) {
            return kryoCodec.encode(obj);
        } else {
            return javaEncode(obj);
        }
    }

    /**
     * 反序列化字节数组为对象
     */
    public Object decode(byte[] bytes) throws IOException, ClassNotFoundException {
        if (USE_KRYO) {
            return kryoCodec.decode(bytes);
        } else {
            return javaDecode(bytes);
        }
    }

    /**
     * Java原生序列化（备用方案）
     */
    private byte[] javaEncode(Object obj) throws IOException {
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        try (ObjectOutputStream out = new ObjectOutputStream(bos)) {
            out.writeObject(obj);
            out.flush();
            return bos.toByteArray();
        }
    }

    /**
     * Java原生反序列化（备用方案）
     */
    private Object javaDecode(byte[] bytes) throws IOException, ClassNotFoundException {
        try (ObjectInputStream in = new ObjectInputStream(new ByteArrayInputStream(bytes))) {
            return in.readObject();
        }
    }
}
