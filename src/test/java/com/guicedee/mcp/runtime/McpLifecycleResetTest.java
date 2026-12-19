// SPDX-License-Identifier: Apache-2.0
package com.guicedee.mcp.runtime;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.PipedInputStream;
import java.io.PipedOutputStream;
import java.io.PrintStream;
import java.net.ConnectException;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Owner-level evidence for GuicedEE/GuicedVertxWeb#4 (MCP): configuration A starts an MCP runtime, creates a session
 * and is stopped; configuration B starts its own runtime on another loopback port. Sessions, listeners and Vert.x
 * instances of A must not survive, including when a runtime was created by pre-startup and never started.
 */
class McpLifecycleResetTest {
    private static final String INITIALIZE =
            "{\"jsonrpc\":\"2.0\",\"id\":1,\"method\":\"initialize\",\"params\":{\"protocolVersion\":\"2025-11-25\"}}";
    private static final String INITIALIZED = "{\"jsonrpc\":\"2.0\",\"method\":\"notifications/initialized\",\"params\":{}}";
    private static final String LIST = "{\"jsonrpc\":\"2.0\",\"id\":2,\"method\":\"tools/list\",\"params\":{}}";

    private static McpRuntime runtime(String mode, java.io.InputStream stdio) {
        return new McpRuntime(
                McpConfig.fromEnvironment(Map.of(
                        "MCP_TRANSPORT_MODE", mode,
                        "MCP_HTTP_HOST", "127.0.0.1",
                        "MCP_HTTP_PORT", "0",
                        "MCP_HTTP_ALLOWED_HOSTS", "",
                        "MCP_RATE_LIMIT_PER_MINUTE", "120")),
                stdio,
                new ByteArrayOutputStream(),
                new PrintStream(new ByteArrayOutputStream(), true, StandardCharsets.UTF_8));
    }

    private static HttpResponse<String> post(HttpClient client, int port, String body, String session) throws Exception {
        var request = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + "/mcp"))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body));
        if (session != null) request.header("Mcp-Session-Id", session);
        return client.send(request.build(), HttpResponse.BodyHandlers.ofString());
    }

    private static List<String> threads(String... prefixes) {
        return Thread.getAllStackTraces().keySet().stream()
                .filter(Thread::isAlive)
                .map(Thread::getName)
                .filter(name -> {
                    for (String prefix : prefixes) if (name.startsWith(prefix)) return true;
                    return false;
                })
                .sorted()
                .collect(Collectors.toList());
    }

    private static List<String> vertxThreads() {
        return threads("vert.x-", "vertx-");
    }

    private static int settledVertxThreads() throws InterruptedException {
        int previous = -1;
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(10);
        while (System.nanoTime() < deadline) {
            int current = vertxThreads().size();
            if (current == previous) return current;
            previous = current;
            Thread.sleep(200);
        }
        return vertxThreads().size();
    }

    private static void awaitVertxThreads(int baseline, String when) throws InterruptedException {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(10);
        while (vertxThreads().size() > baseline && System.nanoTime() < deadline) Thread.sleep(50);
        assertEquals(baseline, vertxThreads().size(), when + ": leaked threads " + vertxThreads());
    }

    @Test
    void httpGenerationsDoNotShareSessionsListenersOrVertx() throws Exception {
        int baseline = settledVertxThreads();
        var client = HttpClient.newHttpClient();

        var a = runtime("http", new ByteArrayInputStream(new byte[0]));
        a.start();
        int portA = a.httpPort();
        var init = post(client, portA, INITIALIZE, null);
        assertEquals(200, init.statusCode());
        String sessionA = init.headers().firstValue("Mcp-Session-Id").orElseThrow();
        assertEquals(202, post(client, portA, INITIALIZED, sessionA).statusCode());
        assertEquals(200, post(client, portA, LIST, sessionA).statusCode());
        a.stop();
        try (var closed = new Socket()) {
            assertThrows(ConnectException.class, () -> closed.connect(new InetSocketAddress("127.0.0.1", portA), 3000));
        }
        awaitVertxThreads(baseline, "after A");

        var b = runtime("http", new ByteArrayInputStream(new byte[0]));
        b.start();
        try {
            int portB = b.httpPort();
            // A's session was never issued by B, so B cannot treat it as initialized.
            var replay = post(client, portB, LIST, sessionA);
            assertFalse(replay.statusCode() == 200 && replay.body().contains("\"tools\""),
                    "A's session served B: " + replay.body());
            var initB = post(client, portB, INITIALIZE, null);
            String sessionB = initB.headers().firstValue("Mcp-Session-Id").orElseThrow();
            assertNotEquals(sessionA, sessionB);
        } finally {
            b.stop();
        }
        awaitVertxThreads(baseline, "after B");
    }

    @Test
    void runtimeCreatedByPreStartupAndNeverStartedIsReleasedByPreDestroy() throws Exception {
        new McpPreDestroy().onDestroy(); // nothing created yet: must be a no-op, not a failure
        int baseline = settledVertxThreads();
        new McpPreStartup().onStartup(); // creates the runtime and its Vert.x, binds nothing
        assertFalse(vertxThreads().isEmpty() && baseline == 0, "the runtime owns a Vert.x instance");
        new McpPreDestroy().onDestroy(); // destroy without start
        awaitVertxThreads(baseline, "pre-startup without start");
        assertThrows(IllegalStateException.class, RuntimeHolder::getRequired, "holder still holds A's runtime");
        new McpPreDestroy().onDestroy(); // idempotent
    }

    @Test
    void stdioListenerEndsWithItsRuntime() throws Exception {
        try (var pipe = new PipedOutputStream();
                var input = new PipedInputStream(pipe)) {
            var runtime = runtime("stdio", input);
            runtime.start();
            long begin = System.nanoTime();
            runtime.stop();
            // The listener is a virtual thread blocked on the pipe; stop() must wake it (join returns on exit).
            runtime.joinStdio(8000);
            assertTrue(
                    TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - begin) < 6000,
                    "stdio listener was still blocked on its input after stop");
        }
    }
}
