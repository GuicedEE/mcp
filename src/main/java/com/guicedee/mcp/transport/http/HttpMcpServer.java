// SPDX-License-Identifier: Apache-2.0
package com.guicedee.mcp.transport.http;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.node.NullNode;
import tools.jackson.databind.node.ObjectNode;
import com.guicedee.mcp.logging.McpStructuredLogger;
import com.guicedee.mcp.protocol.JsonRpcErrorCodes;
import com.guicedee.mcp.protocol.JsonRpcProtocolEngine;
import com.guicedee.mcp.protocol.ProtocolResponse;
import com.guicedee.mcp.protocol.TransportContext;
import com.guicedee.mcp.protocol.TransportKind;
import com.guicedee.mcp.runtime.McpConfig;
import com.guicedee.mcp.security.SafetyPolicy;
import com.guicedee.vertx.web.spi.VertxRouterConfigurator;
import io.vertx.core.Vertx;
import io.vertx.core.http.HttpServer;
import io.vertx.core.http.HttpServerRequest;
import io.vertx.core.http.HttpServerResponse;
import io.vertx.ext.web.Router;
import io.vertx.ext.web.RoutingContext;
import io.vertx.ext.web.handler.BodyHandler;
import tools.jackson.core.JacksonException;
import java.time.Instant;
import java.util.Map;
import java.util.ServiceLoader;
import java.util.concurrent.TimeUnit;
import org.jspecify.annotations.Nullable;

public final class HttpMcpServer {
    private final Vertx vertx;
    private final ObjectMapper mapper;
    private final McpConfig config;
    private final JsonRpcProtocolEngine engine;
    private final SafetyPolicy safetyPolicy;

    private HttpServer server;
    private int actualPort;

    public HttpMcpServer(
            Vertx vertx,
            ObjectMapper mapper,
            McpConfig config,
            JsonRpcProtocolEngine engine,
            SafetyPolicy safetyPolicy
    ) {
        this.vertx = vertx;
        this.mapper = mapper;
        this.config = config;
        this.engine = engine;
        this.safetyPolicy = safetyPolicy;
    }

    public synchronized void start() {
        Router router = Router.router(vertx);
        router.route().handler(BodyHandler.create().setBodyLimit(config.maxRequestBytes()));
        router.post("/mcp").handler(this::handlePost);
        router.get("/mcp").handler(this::handleSse);
        router.delete("/mcp").handler(this::handleDelete);

        for (VertxRouterConfigurator<?> configurator : ServiceLoader.load(VertxRouterConfigurator.class)) {
            Router configuredRouter = configurator.builder(router);
            if (configuredRouter != null) {
                router = configuredRouter;
            }
        }

        server = vertx.createHttpServer().requestHandler(router);

        try {
            server.listen(config.httpPort(), config.httpHost())
                    .toCompletionStage()
                    .toCompletableFuture()
                    .get(10, TimeUnit.SECONDS);
            actualPort = server.actualPort();
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to start HTTP MCP server", ex);
        }
    }

    public synchronized void stop() {
        if (server == null) {
            return;
        }
        try {
            server.close()
                    .toCompletionStage()
                    .toCompletableFuture()
                    .get(10, TimeUnit.SECONDS);
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to stop HTTP MCP server", ex);
        }
    }

    public int actualPort() {
        return actualPort;
    }

    private void handlePost(RoutingContext context) {
        long start = System.currentTimeMillis();
        HttpServerRequest request = context.request();

        String safetyError = safetyPolicy.validateHeaders(resolveHostHeader(request), request.getHeader("Origin"));
        if (safetyError != null) {
            sendPlainError(context, 403, safetyError);
            return;
        }

        String body = context.body() != null ? context.body().asString() : null;
        if (body == null || body.isBlank()) {
            JsonNode error = engine.buildErrorEnvelope(NullNode.getInstance(), JsonRpcErrorCodes.INVALID_REQUEST,
                    "Invalid Request", Map.of("reason", "empty-body"));
            context.response().setStatusCode(400).putHeader("Content-Type", "application/json").end(error.toString());
            return;
        }

        JsonNode payload;
        try {
            payload = mapper.readTree(body);
        } catch (JacksonException ex) {
            JsonNode error = engine.buildErrorEnvelope(NullNode.getInstance(), JsonRpcErrorCodes.PARSE_ERROR,
                    "Parse error", Map.of("reason", "malformed-json"));
            context.response().setStatusCode(400).putHeader("Content-Type", "application/json").end(error.toString());
            return;
        }

        String methodKey = extractMethodKey(payload);
        String clientIp = clientIp(context.request());

        if (!safetyPolicy.allowRequest(clientIp, methodKey)) {
            JsonNode error = engine.buildErrorEnvelope(extractId(payload), JsonRpcErrorCodes.RATE_LIMITED,
                    "Rate limit exceeded", Map.of("method", methodKey));
            context.response().setStatusCode(429).putHeader("Content-Type", "application/json").end(error.toString());
            return;
        }

        String sessionId = resolveSessionId(request);
        ProtocolResponse response = engine.handlePayload(payload,
                new TransportContext(TransportKind.HTTP, clientIp, sessionId));

        if (response.sessionIdHeader() != null) {
            context.response().putHeader("Mcp-Session-Id", response.sessionIdHeader());
        }

        if (response.responseBody() == null) {
            context.response().setStatusCode(Math.max(response.statusCode(), 202)).end();
            McpStructuredLogger.logRequest(textId(extractId(payload)), sessionId, clientIp, methodKey,
                    System.currentTimeMillis() - start, "accepted");
            return;
        }

        context.response()
                .setStatusCode(response.statusCode())
                .putHeader("Content-Type", "application/json")
                .end(response.responseBody().toString());

        McpStructuredLogger.logRequest(textId(extractId(payload)),
                response.sessionIdHeader() != null ? response.sessionIdHeader() : sessionId,
                clientIp,
                methodKey,
                System.currentTimeMillis() - start,
                "completed");
    }

    private void handleSse(RoutingContext context) {
        HttpServerRequest request = context.request();
        String safetyError = safetyPolicy.validateHeaders(resolveHostHeader(request), request.getHeader("Origin"));
        if (safetyError != null) {
            sendPlainError(context, 403, safetyError);
            return;
        }

        HttpServerResponse response = context.response();
        response.setChunked(true);
        response.putHeader("Content-Type", "text/event-stream");
        response.putHeader("Cache-Control", "no-cache");

        long timer = vertx.setPeriodic(config.sseHeartbeatSeconds() * 1000L, id -> {
            if (response.ended() || response.closed()) {
                vertx.cancelTimer(id);
                return;
            }
            response.write("event: heartbeat\\n");
            response.write("data: {\"ts\":\"" + Instant.now() + "\"}\\n\\n");
        });

        request.connection().closeHandler(ignored -> vertx.cancelTimer(timer));
        response.write("event: ready\\n");
        response.write("data: {\"status\":\"ok\"}\\n\\n");
    }

    private void handleDelete(RoutingContext context) {
        String sessionId = resolveSessionId(context.request());
        if (sessionId == null || sessionId.isBlank()) {
            sendPlainError(context, 400, "session-header-required");
            return;
        }
        boolean removed = engine.deleteSession(sessionId);
        if (!removed) {
            sendPlainError(context, 404, "session-not-found");
            return;
        }
        context.response().setStatusCode(204).end();
    }

    private void sendPlainError(RoutingContext context, int statusCode, String code) {
        ObjectNode error = mapper.createObjectNode();
        error.put("error", code);
        context.response().setStatusCode(statusCode).putHeader("Content-Type", "application/json").end(error.toString());
    }

    private @Nullable String resolveSessionId(HttpServerRequest request) {
        String session = request.getHeader("Mcp-Session-Id");
        if (session != null && !session.isBlank()) {
            return session;
        }
        session = request.getHeader("MCP-Session-Id");
        if (session != null && !session.isBlank()) {
            return session;
        }
        return null;
    }

    private String extractMethodKey(JsonNode payload) {
        if (payload.isObject()) {
            JsonNode method = payload.get("method");
            return method != null && method.isTextual() ? method.asText() : "unknown";
        }
        if (payload.isArray()) {
            return "batch";
        }
        return "invalid";
    }

    private @Nullable JsonNode extractId(JsonNode payload) {
        if (payload.isObject()) {
            return payload.get("id");
        }
        return NullNode.getInstance();
    }

    private String textId(@Nullable JsonNode id) {
        if (id == null || id.isNull()) {
            return "notification";
        }
        return id.isTextual() ? id.asText() : id.toString();
    }

    private String clientIp(HttpServerRequest request) {
        if (request.remoteAddress() == null) {
            return "unknown";
        }
        return request.remoteAddress().hostAddress();
    }

    private @Nullable String resolveHostHeader(HttpServerRequest request) {
        String host = request.getHeader("Host");
        if (host != null && !host.isBlank()) {
            return host;
        }
        String authority = request.getHeader(":authority");
        if (authority != null && !authority.isBlank()) {
            return authority;
        }
        return null;
    }
}
