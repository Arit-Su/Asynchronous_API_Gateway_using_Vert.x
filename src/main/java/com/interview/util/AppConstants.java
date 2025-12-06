package com.interview.util;

public final class AppConstants {
    private AppConstants() {
        // Prevent instantiation
    }

    // Configuration Keys
    public static final String KEY_HTTP_PORT = "HTTP_PORT";
    public static final String KEY_TARGET_HOST = "TARGET_API_HOST";
    public static final String KEY_SSL_ENABLED = "SSL_ENABLED";

    // Defaults
    public static final int DEFAULT_HTTP_PORT = 8080;
    public static final String DEFAULT_TARGET_HOST = "jsonplaceholder.typicode.com";
    public static final boolean DEFAULT_SSL_ENABLED = true;

    // External API Paths
    public static final String API_PATH_POSTS = "/posts/";
    public static final String API_PATH_USERS = "/users/";

    // Business Logic Constants
    // Defined here so they can be easily changed without hunting through code
    public static final String TARGET_POST_ID = "1";
    public static final String TARGET_USER_ID = "1";
}