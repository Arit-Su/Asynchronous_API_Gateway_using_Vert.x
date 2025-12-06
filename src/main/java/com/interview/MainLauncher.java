package com.interview;

import com.interview.config.AppConfig;
import com.interview.verticle.GatewayVerticle;
import io.vertx.config.ConfigRetriever;
import io.vertx.config.ConfigRetrieverOptions;
import io.vertx.config.ConfigStoreOptions;
import io.vertx.core.Vertx;
import io.vertx.core.impl.logging.Logger;
import io.vertx.core.impl.logging.LoggerFactory;
import io.vertx.core.json.JsonArray;
import io.vertx.core.json.JsonObject;

public class MainLauncher {

    private static final Logger LOGGER = LoggerFactory.getLogger(MainLauncher.class);

    public static void main(String[] args) {
        Vertx vertx = Vertx.vertx();

        // Load config from Environment Variables (Priority)
        ConfigStoreOptions envStore = new ConfigStoreOptions()
            .setType("env")
            .setConfig(new JsonObject().put("keys", new JsonArray()
                .add("HTTP_PORT")
                .add("EXTERNAL_API_HOST")
            ));

        ConfigRetriever retriever = ConfigRetriever.create(vertx, 
            new ConfigRetrieverOptions().addStore(envStore));

        retriever.getConfig()
            .onSuccess(json -> {
                AppConfig config = AppConfig.from(json);
                vertx.deployVerticle(new GatewayVerticle(config))
                    .onSuccess(id -> LOGGER.info("Deployment successful. ID: " + id))
                    .onFailure(err -> LOGGER.error("Deployment failed", err));
            })
            .onFailure(err -> LOGGER.error("Config load failed", err));
    }
}