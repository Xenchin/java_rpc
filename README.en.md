# JAVA_RPC

A lightweight Java RPC framework based on Netty + JDK Dynamic Proxy, supporting transparent remote calls and Redis service registration/discovery.

#### Features

- **High-Performance Serialization**: Default Kryo serialization, 3-5x faster than Java native
- **Connection Pool Management**: Custom Channel connection pool with connection reuse, health check, and auto cleanup
- **Async Calls**: Support both synchronous and asynchronous call modes for better concurrency
- **Service Registry**: Redis-based service registration and discovery with TTL and heartbeat renewal
- **Auto Scanning**: Auto-scan @RpcService annotation to simplify service registration
- **Flexible Configuration**: YAML configuration file support for flexible parameter adjustment

#### Technology Stack

- **Network**: Netty 4.2 (NIO, long connection, heartbeat keep-alive)
- **Serialization**: Kryo high-performance serialization (switchable to Java native)
- **Service Registry**: Redis (Set structure storage, TTL + heartbeat renewal)
- **Dynamic Proxy**: JDK `Proxy.newProxyInstance` + `InvocationHandler`
- **Connection Pool**: Custom Channel connection pool (connection reuse, health check, auto cleanup)
- **Configuration**: SnakeYAML reads `rpc.yaml`

#### Quick Start

**1. Define Interface**

```java
@RpcService
public interface TestApi {
    String show(String msg);
}
```

**2. Server Implementation**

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
        // Auto-scan @RpcService interface implementations and register to Redis
    }
}
```

**3. Client Invocation**

```java
public class ClientApp {
    public static void main(String[] args) {
        RpcClientFactory factory = new RpcClientFactory();
        factory.start();
        TestApi proxy = factory.getProxy(TestApi.class);
        
        // Synchronous call (blocking)
        String result = proxy.show("hello world");  // Transparent remote call
        
        // Asynchronous call (non-blocking)
        CompletableFuture<Object> future = proxy.showAsync("hello async");
        future.thenAccept(res -> System.out.println("Async result: " + res));
        
        factory.shutdown();
    }
}
```

#### Configuration File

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

#### Project Structure

```
src/main/java/com/chenjiang/rpc/
├── annotation/RpcService.java     # @RpcService annotation
├── client/
│   ├── ChannelPool.java             # Netty Channel connection pool
│   ├── RpcClient.java               # Client channel management, sync/async calls
│   ├── RpcClientFactory.java        # Client factory, proxy cache
│   ├── RpcClientProxyFactory.java   # JDK dynamic proxy factory
│   └── RpcInvocationHandler.java    # Proxy invocation handler
├── config/                        # YAML config reading and models
├── netty/
│   ├── RpcMessageEncoder.java     # Message encoding (length + serialization)
│   ├── RpcMessageDecoder.java     # Message decoding (max frame 10MB)
│   ├── RpcServerHandler.java      # Server handler (async thread pool)
│   └── RpcClientHandler.java      # Client handler (CompletableFuture)
├── registry/
│   ├── RpcRegistry.java           # Registry interface
│   └── RedisRpcRegistry.java      # Redis implementation (TTL + heartbeat)
├── scan/RpcScanner.java           # Classpath scanning, auto service registration
├── server/
│   ├── RpcServerFactory.java      # Server factory (method cache + async execution)
│   └── RpcServiceDefinition.java  # Service definition model
└── wire/
    ├── KryoCodec.java               # Kryo high-performance serializer
    ├── RpcCodec.java                # Unified codec (supports Kryo/Java native)
    ├── RpcRequest.java              # Request protocol
    ├── RpcResponse.java             # Response protocol
    ├── RpcHeartbeat.java            # Heartbeat message

src/test/java/com/chenjiang/rpc/test/
├── TestApi.java                   # Example interface
├── server/ServerMain.java         # Server test entry
├── server/TestService.java        # Example implementation
└── client/ClientMain.java         # Client test entry
```

#### Running Tests

```bash
# 1. Start Redis
# 2. Start server
mvn exec:java -Dexec.mainClass="com.chenjiang.rpc.test.server.ServerMain" -Dexec.classpathScope=test

# 3. Start client (new terminal)
mvn exec:java -Dexec.mainClass="com.chenjiang.rpc.test.client.ClientMain" -Dexec.classpathScope=test
```
