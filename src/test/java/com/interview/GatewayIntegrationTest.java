package com.interview;

import com.interview.config.AppConfig;
import com.interview.util.AppConstants;
import com.interview.verticle.GatewayVerticle;
import io.vertx.core.Vertx;
import io.vertx.core.http.HttpServer;
import io.vertx.core.json.JsonObject;
import io.vertx.ext.web.client.WebClient;
import io.vertx.junit5.VertxExtension;
import io.vertx.junit5.VertxTestContext;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

@ExtendWith(VertxExtension.class)
class GatewayIntegrationTest {

    private HttpServer mockExternalServer;
    
    // Define ports to avoid conflicts with running apps
    private static final int MOCK_SERVER_PORT = 9090;
    private static final int GATEWAY_TEST_PORT = 8081;

    @BeforeEach
    void setup(Vertx vertx, VertxTestContext testContext) {
        // 1. Create a Mock Server to simulate JSONPlaceholder
        mockExternalServer = vertx.createHttpServer().requestHandler(req -> {
            req.response().putHeader("Content-Type", "application/json");
            
            // Handle /posts/1
            if (req.path().equals(AppConstants.API_PATH_POSTS + AppConstants.TARGET_POST_ID)) {
                req.response()
                   .setStatusCode(200)
                   .end(new JsonObject().put("title", "Test Title").encode());
            } 
            // Handle /users/1
            else if (req.path().equals(AppConstants.API_PATH_USERS + AppConstants.TARGET_USER_ID)) {
                req.response()
                   .setStatusCode(200)
                   .end(new JsonObject().put("name", "Test User").encode());
            } 
            // Handle Unknown Paths
            else {
                req.response().setStatusCode(404).end();
            }
        });

        // 2. Start Mock Server -> Then Deploy Gateway
        mockExternalServer.listen(MOCK_SERVER_PORT)
            .compose(v -> {
                // Prepare Config: Point Gateway to our local Mock Server
                JsonObject testConfigJson = new JsonObject()
                    .put(AppConstants.KEY_HTTP_PORT, GATEWAY_TEST_PORT)
                    .put(AppConstants.KEY_TARGET_HOST, "localhost")
                    // CRITICAL FIX: Override default 443 with our Mock Port 9090
                    .put(AppConstants.KEY_TARGET_PORT, MOCK_SERVER_PORT) 
                    .put(AppConstants.KEY_SSL_ENABLED, false);      
                
                AppConfig testConfig = AppConfig.from(testConfigJson);
                
                // Deploy the Gateway Verticle
                return vertx.deployVerticle(new GatewayVerticle(testConfig));
            })
            .onComplete(testContext.succeedingThenComplete());
    }

    @AfterEach
    void tearDown(Vertx vertx, VertxTestContext testContext) {
        // Shut down the mock server and close Vert.x context
        mockExternalServer.close()
            .onComplete(ar -> vertx.close(testContext.succeedingThenComplete()));
    }

    @Test
    @DisplayName("Success: Should aggregate title and name from Mock Server")
    void testAggregateSuccess(Vertx vertx, VertxTestContext testContext) {
        WebClient client = WebClient.create(vertx);

        // Call the Gateway at localhost:8081/aggregate
        client.get(GATEWAY_TEST_PORT, "localhost", "/aggregate")
            .send()
            .onComplete(testContext.succeeding(response -> {
                testContext.verify(() -> {
                    // 1. Assert Status Code
                    assertEquals(200, response.statusCode(), "Status should be 200 OK");
                    
                    // 2. Assert Body Content
                    JsonObject body = response.bodyAsJsonObject();
                    assertNotNull(body, "Response body should not be null");
                    assertEquals("Test Title", body.getString("post_title"));
                    assertEquals("Test User", body.getString("author_name"));
                    
                    testContext.completeNow();
                });
            }));
    }

    @Test
    @DisplayName("Resilience: Should return 503 if Upstream is down")
    void testUpstreamFailure(Vertx vertx, VertxTestContext testContext) {
        WebClient client = WebClient.create(vertx);

        // Intentionally close the mock server to simulate a crash/outage
        mockExternalServer.close().onComplete(v -> {
            
            // Call Gateway expecting failure
            client.get(GATEWAY_TEST_PORT, "localhost", "/aggregate")
                .send()
                .onComplete(testContext.succeeding(response -> {
                    testContext.verify(() -> {
                        // The Circuit Breaker or Connection Refused should result in 503
                        assertEquals(503, response.statusCode(), "Should return 503 Service Unavailable");
                        
                        JsonObject body = response.bodyAsJsonObject();
                        assertNotNull(body);
                        // Depending on your error handling logic, check for specific error message
                        // Note: actual message might vary slightly based on Circuit Breaker state
                        // so we check that an error field exists.
                        assertNotNull(body.getValue("error")); 
                        
                        testContext.completeNow();
                    });
                }));
        });
    }
}