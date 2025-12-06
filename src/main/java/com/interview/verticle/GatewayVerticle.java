package com.interview.verticle;

import com.interview.config.AppConfig;
import com.interview.service.ExternalApiService;
import com.interview.util.AppConstants;
import io.vertx.core.AbstractVerticle;
import io.vertx.core.Future;
import io.vertx.core.Promise;
import io.vertx.core.impl.logging.Logger;
import io.vertx.core.impl.logging.LoggerFactory;
import io.vertx.core.json.JsonObject;
import io.vertx.ext.web.Router;
import io.vertx.ext.web.RoutingContext;
import io.vertx.ext.web.handler.LoggerHandler;

public class GatewayVerticle extends AbstractVerticle {

    private static final Logger LOGGER = LoggerFactory.getLogger(GatewayVerticle.class);
    private final AppConfig config;
    private ExternalApiService apiService;

    public GatewayVerticle(AppConfig config) {
        this.config = config;
    }

    @Override
    public void start(Promise<Void> startPromise) {
        this.apiService = new ExternalApiService(vertx, config);
        Router router = Router.router(vertx);

        // 1. Logging Middleware (Helps debug "Not Found" issues)
        router.route().handler(LoggerHandler.create());

        // 2. Root Handler (Fixes the immediate "404 on localhost:8080" confusion)
        router.get("/").handler(ctx -> ctx.json(new JsonObject()
            .put("message", "API Gateway is running")
            .put("endpoints", new JsonObject()
                .put("/aggregate", "Aggregates Post and User data")
                .put("/swagger", "OpenAPI Specification (Manual Load)")
            )
        ));

        // 3. Main Business Endpoint
        router.get("/aggregate").handler(this::handleAggregate);

        // 4. Global Error Handling
        router.errorHandler(500, this::handleGlobalError);

        // 5. Start Server
        vertx.createHttpServer()
            .requestHandler(router)
            .listen(config.serverPort())
            .onSuccess(server -> {
                LOGGER.info("Server started on port: " + config.serverPort());
                startPromise.complete();
            })
            .onFailure(startPromise::fail);
    }

    private void handleAggregate(RoutingContext ctx) {
        // IDs are now pulled from Constants (or could be pulled from Request Params)
        Future<String> titleFuture = apiService.getPostTitle(AppConstants.TARGET_POST_ID);
        Future<String> nameFuture = apiService.getAuthorName(AppConstants.TARGET_USER_ID);

        Future.all(titleFuture, nameFuture)
            .onSuccess(composite -> {
                JsonObject response = new JsonObject()
                    .put("post_title", composite.resultAt(0))
                    .put("author_name", composite.resultAt(1));
                
                ctx.json(response);
            })
            .onFailure(err -> {
                LOGGER.error("Aggregation failed", err);
                int code = err.getMessage().contains("Upstream failure") ? 503 : 500;
                ctx.response().setStatusCode(code).end(new JsonObject()
                    .put("error", "Aggregation Failed")
                    .put("details", err.getMessage()).encode());
            });
    }

    private void handleGlobalError(RoutingContext ctx) {
        LOGGER.error("Global Error Caught", ctx.failure());
        ctx.response().setStatusCode(500).end(new JsonObject().put("error", "Internal Error").encode());
    }
}