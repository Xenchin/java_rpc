# JAVA_RPC

基于 Netty + JDK 动态代理实现的轻量级 Java RPC 框架，支持透明化远程调用、Redis 服务注册发现。

#### 特性

- **高性能序列化**: 默认使用Kryo序列化，性能是Java原生的3-5倍
- **连接池管理**: 自定义Channel连接池，支持连接复用、健康检查、自动清理
- **异步调用**: 支持同步和异步两种调用模式，提升并发性能
- **服务注册发现**: 基于Redis的服务注册与发现，支持TTL和心跳续约
- **自动扫描**: 自动扫描@RpcService注解，简化服务注册
- **配置灵活**: 支持YAML配置文件，可灵活调整各项参数

#### 技术栈

- **网络传输**: Netty 4.2（NIO、长连接、心跳保活）
- **序列化**: Kryo高性能序列化（支持切换Java原生序列化）
- **服务注册发现**: Redis（Set 结构存储，TTL + 心跳续约）
- **动态代理**: JDK `Proxy.newProxyInstance` + `InvocationHandler`
- **连接池**: 自定义Channel连接池（连接复用、健康检查、自动清理）
- **配置**: SnakeYAML 读取 `rpc.yaml`

#### 架构

```
┌─────────────┐                    ┌─────────────────┐
│  Client App  │                    │   Redis (注册中心) │
│  (Proxy调用)  │──── lookup ──────│ rpc:service:*   │
└──────┬──────┘                    └─────────────────┘
       │ RpcRequest (Netty TCP)             ▲
       ▼                          register  │
┌─────────────┐                    ┌───────┴─────────┐
│  Server App  │                    │   Server App     │
│  (反射调用)   │                    │   (反射调用)      │
└─────────────┘                    └─────────────────┘
```

#### 快速开始

**1. 定义接口**

```java
@RpcService
public interface TestApi {
    String show(String msg);
}
```

**2. 服务端实现**

```java
public class TestService implements TestApi {
    @Override
    public String show(String msg) {
        return msg + " <-- server processed";
    }
}

public class ServerApp {
    public static void main(String[] args) throws InterruptedException {
        RpcServerFactory factory = new RpcServerFactory();
        factory.start("127.0.0.1", 18080);
        // 自动扫描 @RpcService 接口实现并注册到 Redis
    }
}
```

**3. 客户端调用**

```java
public class ClientApp {
    public static void main(String[] args) {
        RpcClientFactory factory = new RpcClientFactory();
        factory.start();
        TestApi proxy = factory.getProxy(TestApi.class);
        
        // 同步调用（阻塞）
        String result = proxy.show("hello world");  // 透明远程调用
        
        // 异步调用（非阻塞）
        CompletableFuture<Object> future = proxy.showAsync("hello async");
        future.thenAccept(res -> System.out.println("Async result: " + res));
        
        factory.shutdown();
    }
}
```

#### 配置文件

```yaml
# src/main/resources/rpc.yaml
redis:
  host: 127.0.0.1
  port: 6379
  password: ""
  database: 0
  timeoutMs: 10000

client:
  connectTimeoutMs: 3000
  requestTimeoutMs: 5000
  reconnectIntervalMs: 5000

server:
  host: 0.0.0.0
  port: 18080

scan:
  basePackages:
    - com.example.service

mode:
  enableClient: true
  enableServer: true
```

#### 项目结构

```
src/main/java/com/chenjiang/rpc/
├── annotation/RpcService.java     # @RpcService 注解
├── client/
│   ├── ChannelPool.java             # Netty Channel连接池
│   ├── RpcClient.java               # 客户端通道管理，同步/异步调用
│   ├── RpcClientFactory.java        # 客户端工厂，代理缓存
│   ├── RpcClientProxyFactory.java   # JDK 动态代理工厂
│   └── RpcInvocationHandler.java    # 代理调用处理器
├── config/                        # YAML 配置读取与模型
├── netty/
│   ├── RpcMessageEncoder.java     # 消息编码（长度 + 序列化）
│   ├── RpcMessageDecoder.java     # 消息解码（最大帧长 10MB）
│   ├── RpcServerHandler.java      # 服务端处理器（异步线程池）
│   └── RpcClientHandler.java      # 客户端处理器（CompletableFuture）
├── registry/
│   ├── RpcRegistry.java           # 注册中心接口
│   └── RedisRpcRegistry.java      # Redis 实现（TTL + 心跳）
├── scan/RpcScanner.java           # 类路径扫描，自动注册服务
├── server/
│   ├── RpcServerFactory.java      # 服务端工厂（方法缓存 + 异步执行）
│   └── RpcServiceDefinition.java  # 服务定义模型
└── wire/
    ├── KryoCodec.java               # Kryo高性能序列化器
    ├── RpcCodec.java                # 统一编解码器（支持Kryo/Java原生）
    ├── RpcRequest.java              # 请求协议
    ├── RpcResponse.java             # 响应协议
    ├── RpcHeartbeat.java            # 心跳消息

src/test/java/com/chenjiang/rpc/test/
├── TestApi.java                   # 示例接口
├── server/ServerMain.java         # 服务端测试入口
├── server/TestService.java        # 示例实现
└── client/ClientMain.java         # 客户端测试入口
```

#### 运行测试

```bash
# 1. 启动 Redis
# 2. 启动服务端
mvn exec:java -Dexec.mainClass="com.chenjiang.rpc.test.server.ServerMain" -Dexec.classpathScope=test

# 3. 启动客户端（新终端）
mvn exec:java -Dexec.mainClass="com.chenjiang.rpc.test.client.ClientMain" -Dexec.classpathScope=test
```
