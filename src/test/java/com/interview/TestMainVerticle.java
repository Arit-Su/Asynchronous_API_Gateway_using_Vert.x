package com.interview;

import com.interview.config.AppConfig;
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

@ExtendWith(VertxExtension.class)
class GatewayIntegrationTest {

    private HttpServer mockExternalServer;
    private static final int MOCK_SERVER_PORT = 9090;
    private static final int GATEWAY_PORT = 8081;

    @BeforeEach
    void setup(Vertx vertx, VertxTestContext testContext) {
        // 1. Create a Mock Server to simulate JsonPlaceholder
        mockExternalServer = vertx.createHttpServer().requestHandler(req -> {
            req.response().putHeader("Content-Type", "application/json");
            
            if (req.path().equals("/posts/1")) {
                req.response().end(new JsonObject().put("title", "Test Title").encode());
            } else if (req.path().equals("/users/1")) {
                req.response().end(new JsonObject().put("name", "Test User").encode());
            } else {
                req.response().setStatusCode(404).end();
            }
        });

        // 2. Start Mock Server, then Start Gateway
        mockExternalServer.listen(MOCK_SERVER_PORT)
            .compose(v -> {
                // Config pointing to localhost mock
                JsonObject jsonConfig = new JsonObject()
                    .put("HTTP_PORT", GATEWAY_PORT)
                    .put("EXTERNAL_API_HOST", "localhost")
                    .put("SSL_ENABLED", false); // Mock is HTTP
                
                return vertx.deployVerticle(new GatewayVerticle(AppConfig.from(jsonConfig)));
            })
            .onComplete(testContext.succeedingThenComplete());
    }

    @AfterEach
    void tearDown(Vertx vertx, VertxTestContext testContext) {
        mockExternalServer.close().onComplete(ar -> vertx.close(testContext.succeedingThenComplete()));
    }

    @Test
    @DisplayName("Success: Should aggregate title and name")
    void testAggregateSuccess(Vertx vertx, VertxTestContext testContext) {
        WebClient client = WebClient.create(vertx);

        client.get(GATEWAY_PORT, "localhost", "/aggregate")
            .send()
            .onComplete(testContext.succeeding(resp -> {
                testContext.verify(() -> {
                    assertEquals(200, resp.statusCode());
                    JsonObject body = resp.bodyAsJsonObject();
                    assertEquals("Test Title", body.getString("post_title"));
                    assertEquals("Test User", body.getString("author_name"));
                    testContext.completeNow();
                });
            }));
    }
}