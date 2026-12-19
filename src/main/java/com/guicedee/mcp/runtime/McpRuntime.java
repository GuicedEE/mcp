// SPDX-License-Identifier: Apache-2.0
package com.guicedee.mcp.runtime;

import tools.jackson.databind.ObjectMapper;
import com.guicedee.mcp.capabilities.CapabilityRegistry;
import com.guicedee.mcp.logging.McpStructuredLogger;
import com.guicedee.mcp.protocol.CursorCodec;
import com.guicedee.mcp.protocol.JsonRpcProtocolEngine;
import com.guicedee.mcp.security.RateLimiter;
import com.guicedee.mcp.security.SafetyPolicy;
import com.guicedee.mcp.transport.http.HttpMcpServer;
import com.guicedee.mcp.transport.stdio.StdioMcpServer;
import io.vertx.core.Vertx;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

public final class McpRuntime {
    private final McpConfig config;
    private final Vertx vertx;
    private final JsonRpcProtocolEngine protocolEngine;
    private final HttpMcpServer httpServer;
    private final StdioMcpServer stdioServer;
    private final AtomicBoolean started;
    private final AtomicBoolean vertxClosed = new AtomicBoolean(false);

    public McpRuntime(McpConfig config) {
        this(config, System.in, System.out, System.err);
    }

    public McpRuntime(McpConfig config, InputStream stdioInput, OutputStream stdioOutput, PrintStream stdioError) {
        this.config = config;
        this.started = new AtomicBoolean(false);

        ObjectMapper mapper = new ObjectMapper();
        SessionStore sessions = new SessionStore(config);
        CapabilityRegistry capabilityRegistry = new CapabilityRegistry(mapper, config);
        CursorCodec cursorCodec = new CursorCodec(config.cursorSecret());
        this.protocolEngine = new JsonRpcProtocolEngine(mapper, config, sessions, capabilityRegistry, cursorCodec);

        RateLimiter limiter = new RateLimiter(Clock.systemUTC());
        SafetyPolicy safetyPolicy = new SafetyPolicy(config, limiter);

        this.vertx = Vertx.vertx();
        this.httpServer = new HttpMcpServer(vertx, mapper, config, protocolEngine, safetyPolicy);
        this.stdioServer = new StdioMcpServer(
                stdioInput,
                new PrintStream(stdioOutput, true, StandardCharsets.UTF_8),
                stdioError,
                mapper,
                protocolEngine
        );
    }

    public void start() {
        if (!started.compareAndSet(false, true)) {
            return;
        }

        if (config.enableHttp()) {
            httpServer.start();
        }
        if (config.enableStdio()) {
            stdioServer.start();
        }

        McpStructuredLogger.logStartup(config.transportMode().name().toLowerCase(), "/mcp", config.protocolRevisionTarget());
    }

    public void stop() {
        boolean wasStarted = started.compareAndSet(true, false);
        try {
            if (wasStarted) {
                if (config.enableStdio()) {
                    stdioServer.stop();
                }
                if (config.enableHttp()) {
                    httpServer.stop();
                }
            }
        } finally {
            // The Vert.x instance is created by the constructor, so it is released even when start() never ran
            // (a runtime created by pre-startup whose startup failed) or the transports failed to stop.
            closeVertx();
        }

        if (wasStarted) {
            McpStructuredLogger.logShutdown(config.transportMode().name().toLowerCase());
        }
    }

    private void closeVertx() {
        if (!vertxClosed.compareAndSet(false, true)) {
            return;
        }
        try {
            vertx.close()
                    .toCompletionStage()
                    .toCompletableFuture()
                    .get(10, TimeUnit.SECONDS);
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to close Vert.x runtime", ex);
        }
    }

    public int httpPort() {
        return httpServer.actualPort();
    }

    public JsonRpcProtocolEngine protocolEngine() {
        return protocolEngine;
    }

    public McpConfig config() {
        return config;
    }

    public void joinStdio(long timeoutMillis) throws InterruptedException {
        stdioServer.join(timeoutMillis);
    }
}
