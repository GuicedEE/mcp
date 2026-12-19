// SPDX-License-Identifier: Apache-2.0
package com.guicedee.mcp.transport;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import com.guicedee.mcp.transport.stdio.StdioMcpServer;
import com.guicedee.mcp.support.TestSupport;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

class StdioTransportTest {
    @Test
    void newlineDelimitedMessagesProduceStdoutResponses() throws Exception {
        TestSupport.EngineBundle bundle = TestSupport.newEngineBundle(Map.of());

        String input = String.join("\n", List.of(
                "{\"jsonrpc\":\"2.0\",\"id\":1,\"method\":\"initialize\",\"params\":{\"protocolVersion\":\"2025-11-25\"}}",
                "{\"jsonrpc\":\"2.0\",\"method\":\"notifications/initialized\",\"params\":{}}",
                "{\"jsonrpc\":\"2.0\",\"id\":2,\"method\":\"tools/list\",\"params\":{}}"
        )) + "\n";

        ByteArrayInputStream in = new ByteArrayInputStream(input.getBytes(StandardCharsets.UTF_8));
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ByteArrayOutputStream err = new ByteArrayOutputStream();

        StdioMcpServer server = new StdioMcpServer(in, new PrintStream(out, true, StandardCharsets.UTF_8),
                new PrintStream(err, true, StandardCharsets.UTF_8), bundle.mapper(), bundle.engine());

        server.start();
        server.join(2_000);

        String[] lines = out.toString(StandardCharsets.UTF_8).strip().split("\\R");
        Assertions.assertEquals(2, lines.length);

        ObjectMapper mapper = new ObjectMapper();
        JsonNode first = mapper.readTree(lines[0]);
        JsonNode second = mapper.readTree(lines[1]);

        Assertions.assertEquals("2025-11-25", first.get("result").get("protocolVersion").asText());
        Assertions.assertTrue(second.get("result").get("tools").size() >= 1);
    }

    @Test
    void malformedJsonReturnsParseError() throws Exception {
        TestSupport.EngineBundle bundle = TestSupport.newEngineBundle(Map.of());

        ByteArrayInputStream in = new ByteArrayInputStream("{bad-json}\n".getBytes(StandardCharsets.UTF_8));
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ByteArrayOutputStream err = new ByteArrayOutputStream();

        StdioMcpServer server = new StdioMcpServer(in, new PrintStream(out, true, StandardCharsets.UTF_8),
                new PrintStream(err, true, StandardCharsets.UTF_8), bundle.mapper(), bundle.engine());

        server.start();
        server.join(2_000);

        JsonNode response = new ObjectMapper().readTree(out.toString(StandardCharsets.UTF_8).trim());
        Assertions.assertEquals(-32700, response.get("error").get("code").asInt());
    }
}
