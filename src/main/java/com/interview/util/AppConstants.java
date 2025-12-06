package com.interview.util;

public final class AppConstants {
    private AppConstants() {}

    // Configuration Keys
    public static final String KEY_HTTP_PORT = "HTTP_PORT";
    public static final String KEY_TARGET_HOST = "TARGET_API_HOST";
    public static final String KEY_TARGET_PORT = "TARGET_API_PORT"; // New Key
    public static final String KEY_SSL_ENABLED = "SSL_ENABLED";

    // Defaults
    public static final int DEFAULT_HTTP_PORT = 8080;
    public static final String DEFAULT_TARGET_HOST = "jsonplaceholder.typicode.com";
    public static final int DEFAULT_TARGET_PORT = 443; // Default to HTTPS port
    public static final boolean DEFAULT_SSL_ENABLED = true;

    // Paths
    public static final String API_PATH_POSTS = "/posts/";
    public static final String API_PATH_USERS = "/users/";
    
    // IDs
    public static final String TARGET_POST_ID = "1";
    public static final String TARGET_USER_ID = "1";
}