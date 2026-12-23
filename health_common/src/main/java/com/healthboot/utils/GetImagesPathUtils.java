package com.healthboot.utils;

import java.io.File;
import java.nio.file.Path;
import java.nio.file.Paths;

public class GetImagesPathUtils {
    private static final String SYSTEM_PROPERTY_KEY = "health.images.path";
    private static final String ENVIRONMENT_VARIABLE_KEY = "HEALTH_IMAGES_PATH";

    private GetImagesPathUtils() {
    }

    public static String getPath() {
        String configuredPath = System.getProperty(SYSTEM_PROPERTY_KEY);
        if (isBlank(configuredPath)) {
            configuredPath = System.getenv(ENVIRONMENT_VARIABLE_KEY);
        }
        if (!isBlank(configuredPath)) {
            return ensureTrailingSeparator(configuredPath);
        }
        Path fallbackPath = Paths.get(System.getProperty("user.dir"),
                "health_backend",
                "src",
                "main",
                "resources",
                "static",
                "images");
        return ensureTrailingSeparator(fallbackPath.toString());
    }

    private static boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }

    private static String ensureTrailingSeparator(String path) {
        if (path.endsWith(File.separator)) {
            return path;
        }
        return path + File.separator;
    }
}
