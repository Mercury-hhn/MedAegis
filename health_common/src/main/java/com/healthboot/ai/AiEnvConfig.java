package com.healthboot.ai;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 统一的 AI 运行时配置读取器：
 * 优先级：环境变量 > JVM System Property > 本地忽略文件 .env.health.local > 默认值。
 * 绝不将任何真实 API Key 或密码硬编码至 Git 跟踪源码中。
 */
public final class AiEnvConfig {

    private static volatile Map<String, String> localEnvCache;

    private AiEnvConfig() {
    }

    public static String get(String envKey, String propertyKey, String defaultValue) {
        String value = clean(System.getenv(envKey));
        if (value != null) {
            return value;
        }
        if (propertyKey != null && !propertyKey.trim().isEmpty()) {
            value = clean(System.getProperty(propertyKey));
            if (value != null) {
                return value;
            }
        }
        value = clean(getLocalEnv().get(envKey));
        if (value != null) {
            return value;
        }
        return defaultValue;
    }

    public static int getInt(String envKey, String propertyKey, int defaultValue) {
        String raw = get(envKey, propertyKey, null);
        if (raw == null) {
            return defaultValue;
        }
        try {
            return Integer.parseInt(raw.trim());
        } catch (NumberFormatException ignored) {
            return defaultValue;
        }
    }

    public static void clearCache() {
        localEnvCache = null;
    }

    private static String clean(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private static Map<String, String> getLocalEnv() {
        Map<String, String> cached = localEnvCache;
        if (cached != null) {
            return cached;
        }
        synchronized (AiEnvConfig.class) {
            if (localEnvCache == null) {
                localEnvCache = Collections.unmodifiableMap(loadLocalEnv());
            }
            return localEnvCache;
        }
    }

    private static Map<String, String> loadLocalEnv() {
        Map<String, String> values = new LinkedHashMap<>();
        Path[] candidates = new Path[] {
                Paths.get(".env.health.local").toAbsolutePath().normalize(),
                Paths.get("..", ".env.health.local").toAbsolutePath().normalize()
        };
        for (Path candidate : candidates) {
            if (!Files.exists(candidate) || !Files.isRegularFile(candidate)) {
                continue;
            }
            try {
                for (String rawLine : Files.readAllLines(candidate, StandardCharsets.UTF_8)) {
                    if (rawLine == null) {
                        continue;
                    }
                    String line = rawLine.trim();
                    if (line.isEmpty() || line.startsWith("#")) {
                        continue;
                    }
                    String[] parts = line.split("=", 2);
                    if (parts.length != 2) {
                        continue;
                    }
                    String key = parts[0].trim();
                    String value = parts[1].trim();
                    if (!key.isEmpty() && !value.isEmpty() && !values.containsKey(key)) {
                        values.put(key, value);
                    }
                }
            } catch (IOException ignored) {
            }
            if (!values.isEmpty()) {
                break;
            }
        }
        return values;
    }
}
