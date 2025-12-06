package com.interview.service;

import com.interview.config.AppConfig;
import com.interview.util.AppConstants;
import io.vertx.circuitbreaker.CircuitBreaker;
import io.vertx.circuitbreaker.CircuitBreakerOptions;
import io.vertx.core.Future;
import io.vertx.core.Vertx;
import io.vertx.core.buffer.Buffer;
import io.vertx.core.json.JsonObject;
import io.vertx.ext.web.client.HttpResponse;
import io.vertx.ext.web.client.WebClient;
import io.vertx.ext.web.client.WebClientOptions;

public class ExternalApiService {

    private final WebClient webClient;
    private final CircuitBreaker circuitBreaker;
    private final AppConfig config;

    public ExternalApiService(Vertx vertx, AppConfig config) {
        this.config = config;

        WebClientOptions clientOptions = new WebClientOptions()
            .setUserAgent("Vertx-Gateway/1.0")
            .setKeepAlive(true)
            .setSsl(config.isSslEnabled())
            .setTrustAll(true); 

        this.webClient = WebClient.create(vertx, clientOptions);

        this.circuitBreaker = CircuitBreaker.create("external-api-breaker", vertx,
            new CircuitBreakerOptions()
                .setMaxFailures(3)
                .setTimeout(5000)
                .setFallbackOnFailure(true)
                .setResetTimeout(10000)
        );
    }

    public Future<String> getPostTitle(String postId) {
        return executeGet(AppConstants.API_PATH_POSTS + postId, "title");
    }

    public Future<String> getAuthorName(String userId) {
        return executeGet(AppConstants.API_PATH_USERS + userId, "name");
    }

    private Future<String> executeGet(String uri, String extractField) {
        return circuitBreaker.executeWithFallback(promise -> {
            // FIX: Use config.externalApiPort() instead of 443
            webClient.get(config.externalApiPort(), config.externalApiHost(), uri)
                .send()
                .onSuccess(response -> {
                    try {
                        validateResponse(response, uri);
                        JsonObject body = response.bodyAsJsonObject();
                        String value = body.getString(extractField);
                        
                        if (value == null) {
                            promise.fail("Field '" + extractField + "' missing in response from " + uri);
                        } else {
                            promise.complete(value);
                        }
                    } catch (Exception e) {
                        promise.fail(e);
                    }
                })
                .onFailure(promise::fail);
        }, t -> {
            throw new RuntimeException("Upstream failure for " + uri + ": " + t.getMessage());
        });
    }

    private void validateResponse(HttpResponse<Buffer> response, String uri) {
        if (response.statusCode() != 200) {
            throw new RuntimeException("Invalid HTTP Status: " + response.statusCode() + " from " + uri);
        }
        String contentType = response.getHeader("Content-Type");
        if (contentType == null || !contentType.contains("application/json")) {
            throw new RuntimeException("Invalid Content-Type: " + contentType + " from " + uri);
        }
    }
}