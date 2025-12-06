package com.interview.config;

import com.interview.util.AppConstants;
import io.vertx.core.json.JsonObject;
import java.util.Objects;

public record AppConfig(
    int serverPort,
    String externalApiHost,
    int externalApiPort, // New Field
    boolean isSslEnabled
) {
    public static AppConfig from(JsonObject json) {
        Objects.requireNonNull(json, "Config JSON cannot be null");
        return new AppConfig(
            json.getInteger(AppConstants.KEY_HTTP_PORT, AppConstants.DEFAULT_HTTP_PORT),
            json.getString(AppConstants.KEY_TARGET_HOST, AppConstants.DEFAULT_TARGET_HOST),
            // Load Port from Config or use Default (443)
            json.getInteger(AppConstants.KEY_TARGET_PORT, AppConstants.DEFAULT_TARGET_PORT),
            json.getBoolean(AppConstants.KEY_SSL_ENABLED, AppConstants.DEFAULT_SSL_ENABLED)
        );
    }
}