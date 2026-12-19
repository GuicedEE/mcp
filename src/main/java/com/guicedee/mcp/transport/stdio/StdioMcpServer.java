// SPDX-License-Identifier: Apache-2.0
package com.guicedee.mcp.transport.stdio;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.node.NullNode;
import com.guicedee.mcp.protocol.JsonRpcErrorCodes;
import com.guicedee.mcp.protocol.JsonRpcProtocolEngine;
import com.guicedee.mcp.protocol.ProtocolResponse;
import com.guicedee.mcp.protocol.TransportContext;
import com.guicedee.mcp.protocol.TransportKind;
import com.guicedee.mcp.runtime.SessionStore;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicBoolean;

public final class StdioMcpServer implements AutoCloseable {
    private final BufferedReader reader;
    private final PrintStream out;
    private final PrintStream err;
    private final ObjectMapper mapper;
    private final JsonRpcProtocolEngine engine;
    private final AtomicBoolean running;
    private volatile Thread worker;

    public StdioMcpServer(InputStream input, PrintStream out, PrintStream err, ObjectMapper mapper, JsonRpcProtocolEngine engine) {
        this.reader = new BufferedReader(new InputStreamReader(input, StandardCharsets.UTF_8));
        this.out = out;
        this.err = err;
        this.mapper = mapper;
        this.engine = engine;
        this.running = new AtomicBoolean(false);
    }

    public void start() {
        if (!running.compareAndSet(false, true)) {
            return;
        }

        worker = Thread.ofVirtual().name("mcp-stdio-listener").start(this::runLoop);
    }

    public void join(long timeoutMillis) throws InterruptedException {
        Thread local = worker;
        if (local != null) {
            local.join(timeoutMillis);
        }
    }

    public void stop() {
        running.set(false);
        Thread local = worker;
        if (local != null) {
            local.interrupt();
        }
    }

    @Override
    public void close() {
        stop();
    }

    private void runLoop() {
        try {
            String line;
            while (running.get() && (line = reader.readLine()) != null) {
                if (line.isBlank()) {
                    continue;
                }

                try {
                    JsonNode payload = mapper.readTree(line);
                    ProtocolResponse response = engine.handlePayload(
                            payload,
                            new TransportContext(TransportKind.STDIO, "local-stdio", SessionStore.STDIO_SESSION)
                    );
                    if (response.responseBody() != null) {
                        out.println(response.responseBody());
                        out.flush();
                    }
                } catch (Exception parseFailure) {
                    JsonNode response = engine.buildErrorEnvelope(
                            NullNode.getInstance(),
                            JsonRpcErrorCodes.PARSE_ERROR,
                            "Parse error",
                            java.util.Map.of("reason", "malformed-json")
                    );
                    out.println(response);
                    out.flush();
                }
            }
        } catch (IOException ioException) {
            err.println("stdio-read-failure=" + ioException.getMessage());
        } finally {
            running.set(false);
        }
    }
}
