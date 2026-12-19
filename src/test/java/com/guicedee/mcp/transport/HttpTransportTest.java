// SPDX-License-Identifier: Apache-2.0
package com.guicedee.mcp.transport;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.node.ObjectNode;
import com.guicedee.mcp.runtime.McpConfig;
import com.guicedee.mcp.runtime.McpRuntime;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.PrintStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

class HttpTransportTest {
    @Test
    void streamableHttpSupportsPostGetDelete() throws Exception {
        McpConfig config = McpConfig.fromEnvironment(Map.of(
                "MCP_TRANSPORT_MODE", "http",
                "MCP_HTTP_HOST", "127.0.0.1",
                "MCP_HTTP_PORT", "0",
                "MCP_HTTP_ALLOWED_HOSTS", "",
                "MCP_RATE_LIMIT_PER_MINUTE", "120"
        ));

        McpRuntime runtime = new McpRuntime(
                config,
                new ByteArrayInputStream(new byte[0]),
                new ByteArrayOutputStream(),
                new PrintStream(new ByteArrayOutputStream(), true, StandardCharsets.UTF_8)
        );

        runtime.start();
        int port = runtime.httpPort();
        HttpClient client = HttpClient.newHttpClient();
        ObjectMapper mapper = new ObjectMapper();

        try {
            URI uri = URI.create("http://127.0.0.1:" + port + "/mcp");

            ObjectNode initialize = mapper.createObjectNode();
            initialize.put("jsonrpc", "2.0");
            initialize.put("id", 1);
            initialize.put("method", "initialize");
            initialize.putObject("params").put("protocolVersion", "2025-11-25");

            HttpResponse<String> initResponse = post(client, uri, initialize.toString(), null);
            Assertions.assertEquals(200, initResponse.statusCode());

            String sessionId = initResponse.headers().firstValue("Mcp-Session-Id").orElseThrow();

            ObjectNode toolsBeforeInit = mapper.createObjectNode();
            toolsBeforeInit.put("jsonrpc", "2.0");
            toolsBeforeInit.put("id", 2);
            toolsBeforeInit.put("method", "tools/list");
            toolsBeforeInit.putObject("params");

            HttpResponse<String> blockedResponse = post(client, uri, toolsBeforeInit.toString(), sessionId);
            JsonNode blockedJson = mapper.readTree(blockedResponse.body());
            Assertions.assertEquals(-32002, blockedJson.get("error").get("code").asInt());

            ObjectNode initialized = mapper.createObjectNode();
            initialized.put("jsonrpc", "2.0");
            initialized.put("method", "notifications/initialized");
            initialized.putObject("params");

            HttpResponse<String> initializedResponse = post(client, uri, initialized.toString(), sessionId);
            Assertions.assertEquals(202, initializedResponse.statusCode());

            HttpResponse<String> toolsListResponse = post(client, uri, toolsBeforeInit.toString(), sessionId);
            Assertions.assertEquals(200, toolsListResponse.statusCode());
            JsonNode toolsJson = mapper.readTree(toolsListResponse.body());
            Assertions.assertTrue(toolsJson.get("result").get("tools").size() >= 1);

            HttpRequest sseRequest = HttpRequest.newBuilder(uri).GET().build();
            HttpResponse<InputStream> sseResponse = client.send(sseRequest, HttpResponse.BodyHandlers.ofInputStream());
            Assertions.assertEquals(200, sseResponse.statusCode());
            Assertions.assertTrue(sseResponse.headers().firstValue("Content-Type").orElse("").startsWith("text/event-stream"));
            sseResponse.body().close();

            HttpRequest deleteRequest = HttpRequest.newBuilder(uri)
                    .header("Mcp-Session-Id", sessionId)
                    .DELETE()
                    .build();
            HttpResponse<String> deleteResponse = client.send(deleteRequest, HttpResponse.BodyHandlers.ofString());
            Assertions.assertEquals(204, deleteResponse.statusCode());
        } finally {
            runtime.stop();
        }
    }

    private HttpResponse<String> post(HttpClient client, URI uri, String body, String sessionId) throws Exception {
        HttpRequest.Builder builder = HttpRequest.newBuilder(uri)
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body));
        if (sessionId != null) {
            builder.header("Mcp-Session-Id", sessionId);
        }
        return client.send(builder.build(), HttpResponse.BodyHandlers.ofString());
    }
}
