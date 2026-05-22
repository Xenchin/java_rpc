package com.chenjiang.rpc.registry;

import com.chenjiang.rpc.config.RpcRegistryConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import redis.clients.jedis.Jedis;
import redis.clients.jedis.JedisPool;
import redis.clients.jedis.JedisPoolConfig;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

public class RedisRpcRegistry implements RpcRegistry {
    private static final Logger LOG = LoggerFactory.getLogger(RedisRpcRegistry.class);
    private static final int REGISTRY_TTL_SECONDS = 30;

    private final JedisPool jedisPool;

    public RedisRpcRegistry(RpcRegistryConfig config) {
        JedisPoolConfig poolConfig = new JedisPoolConfig();
        poolConfig.setMaxTotal(16);
        poolConfig.setMaxIdle(8);
        poolConfig.setMaxWaitMillis(1000);
        jedisPool = new JedisPool(poolConfig, config.getRedisHost(), config.getRedisPort(),
                config.getRedisTimeoutMs(), config.getRedisPassword(), config.getRedisDatabase());
    }

    @Override
    public void register(ServiceInstance instance) {
        String key = registryKey(instance.getServiceKey());
        String value = instance.getHost() + ":" + instance.getPort();
        try (Jedis jedis = jedisPool.getResource()) {
            jedis.sadd(key, value);
            jedis.expire(key, REGISTRY_TTL_SECONDS);
        } catch (Exception e) {
            LOG.error("RPC registry register failed: {}", instance.getServiceKey(), e);
        }
    }

    @Override
    public void unregister(ServiceInstance instance) {
        String key = registryKey(instance.getServiceKey());
        String value = instance.getHost() + ":" + instance.getPort();
        try (Jedis jedis = jedisPool.getResource()) {
            jedis.srem(key, value);
        } catch (Exception e) {
            LOG.error("RPC registry unregister failed: {}", instance.getServiceKey(), e);
        }
    }

    @Override
    public void refresh(String serviceKey) {
        String key = registryKey(serviceKey);
        try (Jedis jedis = jedisPool.getResource()) {
            jedis.expire(key, REGISTRY_TTL_SECONDS);
        } catch (Exception e) {
            LOG.error("RPC registry refresh failed: {}", serviceKey, e);
        }
    }

    @Override
    public List<ServiceInstance> lookup(String serviceKey) {
        String key = registryKey(serviceKey);
        List<ServiceInstance> instances = new ArrayList<>();
        try (Jedis jedis = jedisPool.getResource()) {
            Set<String> values = jedis.smembers(key);
            if (values == null || values.isEmpty()) {
                return instances;
            }
            for (String value : values) {
                String[] parts = value.split(":");
                if (parts.length != 2) {
                    continue;
                }
                instances.add(new ServiceInstance(serviceKey, parts[0], Integer.parseInt(parts[1])));
            }
        } catch (Exception e) {
            LOG.error("RPC registry lookup failed: {}", serviceKey, e);
        }
        return instances;
    }

    @Override
    public void close() {
        jedisPool.close();
    }

    private String registryKey(String serviceKey) {
        return "rpc:service:" + serviceKey;
    }
}
