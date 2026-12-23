package com.healthboot.service.impl;

import org.springframework.util.StringUtils;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

final class AiRuntimeConfig {

    private static volatile Map<String, String> localEnvCache;

    private AiRuntimeConfig() {
    }

    static String get(String envKey, String propertyKey, String defaultValue) {
        String value = clean(System.getenv(envKey));
        if (value != null) {
            return value;
        }

        value = clean(System.getProperty(propertyKey));
        if (value != null) {
            return value;
        }

        value = clean(getLocalEnv().get(envKey));
        if (value != null) {
            return value;
        }
        return defaultValue;
    }

    private static String clean(String value) {
        if (!StringUtils.hasText(value)) {
            return null;
        }
        return value.trim();
    }

    private static Map<String, String> getLocalEnv() {
        Map<String, String> cached = localEnvCache;
        if (cached != null) {
            return cached;
        }
        synchronized (AiRuntimeConfig.class) {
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
