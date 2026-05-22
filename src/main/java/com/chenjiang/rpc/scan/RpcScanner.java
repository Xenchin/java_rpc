package com.chenjiang.rpc.scan;

import com.chenjiang.rpc.annotation.RpcService;
import com.chenjiang.rpc.server.RpcServerFactory;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;
import java.io.IOException;
import java.net.URL;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.Enumeration;
import java.util.HashSet;
import java.util.Set;

public class RpcScanner {
    private static final Logger LOG = LoggerFactory.getLogger(RpcScanner.class);

    private final RpcServerFactory server;

    public RpcScanner(RpcServerFactory server) {
        this.server = server;
    }

    public void scanAndRegister(String basePackage) {
        Set<Class<?>> classes = findClasses(basePackage);
        for (Class<?> clazz : classes) {
            registerProvider(clazz);
        }
    }

    private void registerProvider(Class<?> clazz) {
        try {
            if (clazz.isInterface()) {
                return;
            }
            Class<?>[] interfaces = clazz.getInterfaces();
            if (interfaces.length == 0) {
                return;
            }
            Object instance = clazz.getDeclaredConstructor().newInstance();
            for (Class<?> iface : interfaces) {
                RpcService service = iface.getAnnotation(RpcService.class);
                if (service != null) {
                    server.registerProvider(iface, instance, 0);
                }
            }
        } catch (Exception e) {
            LOG.error("Failed to register RPC provider: {}", clazz.getName(), e);
        }
    }

    private Set<Class<?>> findClasses(String basePackage) {
        String path = basePackage.replace('.', '/');
        Set<Class<?>> classes = new HashSet<>();
        try {
            Enumeration<URL> resources = Thread.currentThread().getContextClassLoader().getResources(path);
            while (resources.hasMoreElements()) {
                URL resource = resources.nextElement();
                String protocol = resource.getProtocol();
                if ("file".equals(protocol)) {
                    String filePath = URLDecoder.decode(resource.getFile(), StandardCharsets.UTF_8);
                    classes.addAll(findClassesInDirectory(new File(filePath), basePackage));
                }
                // jar protocol could be added here for JAR scanning support
            }
        } catch (IOException e) {
            throw new IllegalStateException("Failed to scan package: " + basePackage, e);
        }
        return classes;
    }

    private Set<Class<?>> findClassesInDirectory(File directory, String packageName) {
        Set<Class<?>> classes = new HashSet<>();
        if (!directory.exists() || !directory.isDirectory()) {
            return classes;
        }
        File[] files = directory.listFiles();
        if (files == null) {
            return classes;
        }
        for (File file : files) {
            if (file.isDirectory()) {
                classes.addAll(findClassesInDirectory(file, packageName + "." + file.getName()));
            } else if (file.getName().endsWith(".class")) {
                String className = packageName + '.' + file.getName().substring(0, file.getName().length() - 6);
                try {
                    classes.add(Class.forName(className));
                } catch (ClassNotFoundException e) {
                    throw new IllegalStateException("Class not found: " + className, e);
                }
            }
        }
        return classes;
    }
}
