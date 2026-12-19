// SPDX-License-Identifier: Apache-2.0
package com.guicedee.mcp.runtime;

import com.guicedee.client.IGuiceContext;
import java.net.ConnectException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/**
 * Owner-level evidence for GuicedEE/GuicedVertxWeb#4 (MCP) through the whole injector: pre-startup creates the
 * runtime, post-startup starts it, and {@code destroy()} must stop it through {@link McpPreDestroy}. Generation A
 * serves an MCP session on an ephemeral loopback port, is destroyed, and generation B starts a fresh runtime that
 * knows nothing of A's session. The MCP listener binds port {@code 0} (surefire sets {@code MCP_HTTP_PORT=0}) and the
 * shared web server is moved to its own free loopback port, so nothing binds {@code 0.0.0.0:8080}.
 */
class McpInjectorCycleTest {
    private static final String HOST = "127.0.0.1";
    private static final String INITIALIZE =
            "{\"jsonrpc\":\"2.0\",\"id\":1,\"method\":\"initialize\",\"params\":{\"protocolVersion\":\"2025-11-25\"}}";
    private static final String INITIALIZED = "{\"jsonrpc\":\"2.0\",\"method\":\"notifications/initialized\",\"params\":{}}";
    private static final String LIST = "{\"jsonrpc\":\"2.0\",\"id\":2,\"method\":\"tools/list\",\"params\":{}}";

    private static int freePort() throws Exception {
        try (var socket = new ServerSocket(0, 1, InetAddress.getByName(HOST))) {
            return socket.getLocalPort();
        }
    }

    private static void start() throws Exception {
        IGuiceContext.registerModule(McpInjectorCycleTest.class);
        var context = IGuiceContext.instance();
        context.inject();
        context.getLoadingFinished().toCompletionStage().toCompletableFuture().get(20, TimeUnit.SECONDS);
    }

    private static HttpResponse<String> post(HttpClient client, int port, String body, String session) throws Exception {
        var request = HttpRequest.newBuilder(URI.create("http://" + HOST + ":" + port + "/mcp"))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body));
        if (session != null) request.header("Mcp-Session-Id", session);
        return client.send(request.build(), HttpResponse.BodyHandlers.ofString());
    }

    private static void assertRefused(int port) throws Exception {
        try (var closed = new Socket()) {
            assertThrows(ConnectException.class, () -> closed.connect(new InetSocketAddress(HOST, port), 3000));
        }
    }

    @Test
    void injectorGenerationsDoNotShareRuntimeSessionsOrListeners() throws Exception {
        // The 2.6.0 release injector stays stopped after destroy(); the snapshot starts a new generation.
        // Run with -Pcore-2.8 to build against the 2.8.0-SNAPSHOT coordinates.
        assumeTrue(
                "com.guicedee".equals(System.getProperty("guicedee.groupId")),
                "needs the snapshot injector, which re-initializes after destroy (mvn -Pcore-2.8 test)");
        assertEquals("0", System.getenv("MCP_HTTP_PORT"), "surefire must pin the MCP listener to an ephemeral port");
        Map<String, String> previous = new HashMap<>();
        for (String key : new String[] {"HTTP_HOST", "HTTP_PORT", "HTTP_ENABLED", "HTTPS_ENABLED"})
            previous.put(key, System.getProperty(key));
        var client = HttpClient.newBuilder().version(HttpClient.Version.HTTP_1_1).build();
        try {
            System.setProperty("HTTP_HOST", HOST);
            System.setProperty("HTTP_ENABLED", "true");
            System.setProperty("HTTPS_ENABLED", "false");

            // ---- A
            System.setProperty("HTTP_PORT", Integer.toString(freePort()));
            start();
            var runtimeA = RuntimeHolder.getRequired();
            int portA = runtimeA.httpPort();
            assertTrue(portA > 0 && portA != 8080, "A's MCP listener bound " + portA);
            var init = post(client, portA, INITIALIZE, null);
            assertEquals(200, init.statusCode(), init.body());
            String sessionA = init.headers().firstValue("Mcp-Session-Id").orElseThrow();
            assertEquals(202, post(client, portA, INITIALIZED, sessionA).statusCode());
            assertEquals(200, post(client, portA, LIST, sessionA).statusCode());

            IGuiceContext.instance().destroy();
            assertRefused(portA);
            assertThrows(IllegalStateException.class, RuntimeHolder::getRequired, "A's runtime survived destroy");

            // ---- B
            System.setProperty("HTTP_PORT", Integer.toString(freePort()));
            start();
            var runtimeB = RuntimeHolder.getRequired();
            assertNotSame(runtimeA, runtimeB, "B reused A's runtime");
            int portB = runtimeB.httpPort();
            assertTrue(portB > 0 && portB != 8080, "B's MCP listener bound " + portB);
            var replay = post(client, portB, LIST, sessionA);
            assertFalse(
                    replay.statusCode() == 200 && replay.body().contains("\"tools\""),
                    "A's session served B: " + replay.body());
            var initB = post(client, portB, INITIALIZE, null);
            assertEquals(200, initB.statusCode(), initB.body());
            assertNotEquals(sessionA, initB.headers().firstValue("Mcp-Session-Id").orElseThrow());
        } finally {
            try {
                IGuiceContext.instance().destroy();
            } finally {
                client.close();
                previous.forEach((key, value) -> {
                    if (value == null) System.clearProperty(key);
                    else System.setProperty(key, value);
                });
            }
        }
        assertThrows(IllegalStateException.class, RuntimeHolder::getRequired, "B's runtime survived destroy");
    }
}
