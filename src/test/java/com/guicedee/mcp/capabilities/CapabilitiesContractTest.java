// SPDX-License-Identifier: Apache-2.0
package com.guicedee.mcp.capabilities;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.ObjectNode;
import com.guicedee.mcp.protocol.JsonRpcErrorCodes;
import com.guicedee.mcp.protocol.ProtocolResponse;
import com.guicedee.mcp.protocol.TransportContext;
import com.guicedee.mcp.protocol.TransportKind;
import com.guicedee.mcp.support.TestSupport;
import java.util.Map;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

class CapabilitiesContractTest {
    @Test
    void toolsResourcesPromptsAndCompletionContracts() {
        TestSupport.EngineBundle bundle = TestSupport.newEngineBundle(Map.of());
        String sessionId = initializeAndNotify(bundle);

        ObjectNode toolsList = request(bundle, 10, "tools/list", bundle.mapper().createObjectNode());
        ProtocolResponse toolsListResponse = bundle.engine()
                .handlePayload(toolsList, new TransportContext(TransportKind.HTTP, "127.0.0.1", sessionId));
        Assertions.assertTrue(toolsListResponse.responseBody().get("result").get("tools").size() >= 1);

        ObjectNode callArgs = bundle.mapper().createObjectNode();
        callArgs.put("name", "echo");
        callArgs.putObject("arguments").put("message", "hello");

        ObjectNode callTool = request(bundle, 11, "tools/call", callArgs);
        ProtocolResponse toolCallResponse = bundle.engine()
                .handlePayload(callTool, new TransportContext(TransportKind.HTTP, "127.0.0.1", sessionId));
        Assertions.assertEquals("hello",
                toolCallResponse.responseBody().get("result").get("content").get(0).get("text").asText());

        ObjectNode badCallArgs = bundle.mapper().createObjectNode();
        badCallArgs.put("name", "echo");
        badCallArgs.putObject("arguments");

        ObjectNode badCall = request(bundle, 12, "tools/call", badCallArgs);
        ProtocolResponse badCallResponse = bundle.engine()
                .handlePayload(badCall, new TransportContext(TransportKind.HTTP, "127.0.0.1", sessionId));
        Assertions.assertEquals(JsonRpcErrorCodes.INVALID_PARAMS,
                badCallResponse.responseBody().get("error").get("code").asInt());

        ObjectNode resourcesList = request(bundle, 13, "resources/list", bundle.mapper().createObjectNode());
        ProtocolResponse resourcesResponse = bundle.engine()
                .handlePayload(resourcesList, new TransportContext(TransportKind.HTTP, "127.0.0.1", sessionId));
        Assertions.assertTrue(resourcesResponse.responseBody().get("result").get("resources").size() >= 1);

        ObjectNode resourcesReadParams = bundle.mapper().createObjectNode();
        resourcesReadParams.put("uri", "mcp://server/info");
        ObjectNode resourcesRead = request(bundle, 14, "resources/read", resourcesReadParams);
        ProtocolResponse readResponse = bundle.engine()
                .handlePayload(resourcesRead, new TransportContext(TransportKind.HTTP, "127.0.0.1", sessionId));
        Assertions.assertTrue(readResponse.responseBody().get("result").get("contents").get(0).get("text").asText().contains("GuicedEE MCP"));

        ObjectNode promptsList = request(bundle, 15, "prompts/list", bundle.mapper().createObjectNode());
        ProtocolResponse promptsListResponse = bundle.engine()
                .handlePayload(promptsList, new TransportContext(TransportKind.HTTP, "127.0.0.1", sessionId));
        Assertions.assertTrue(promptsListResponse.responseBody().get("result").get("prompts").size() >= 1);

        ObjectNode promptGetParams = bundle.mapper().createObjectNode();
        promptGetParams.put("name", "summarize");
        promptGetParams.putObject("arguments").put("topic", "MCP").put("tone", "formal");
        ObjectNode promptGet = request(bundle, 16, "prompts/get", promptGetParams);
        ProtocolResponse promptGetResponse = bundle.engine()
                .handlePayload(promptGet, new TransportContext(TransportKind.HTTP, "127.0.0.1", sessionId));
        Assertions.assertTrue(promptGetResponse.responseBody().get("result").get("messages").get(0)
                .get("content").get("text").asText().contains("MCP"));

        ObjectNode completionParams = bundle.mapper().createObjectNode();
        completionParams.putObject("ref").put("type", "prompt").put("name", "summarize");
        completionParams.putObject("argument").put("name", "tone").put("value", "con");
        ObjectNode completion = request(bundle, 17, "completion/complete", completionParams);
        ProtocolResponse completionResponse = bundle.engine()
                .handlePayload(completion, new TransportContext(TransportKind.HTTP, "127.0.0.1", sessionId));
        Assertions.assertTrue(completionResponse.responseBody().get("result").get("completion").get("values").size() >= 1);
    }

    private String initializeAndNotify(TestSupport.EngineBundle bundle) {
        ObjectNode initialize = request(bundle, 1, "initialize", bundle.mapper().createObjectNode());
        ProtocolResponse initResponse = bundle.engine()
                .handlePayload(initialize, new TransportContext(TransportKind.HTTP, "127.0.0.1", null));
        String sessionId = initResponse.sessionIdHeader();

        ObjectNode initialized = bundle.mapper().createObjectNode();
        initialized.put("jsonrpc", "2.0");
        initialized.put("method", "notifications/initialized");
        initialized.putObject("params");
        bundle.engine().handlePayload(initialized, new TransportContext(TransportKind.HTTP, "127.0.0.1", sessionId));

        return sessionId;
    }

    private ObjectNode request(TestSupport.EngineBundle bundle, int id, String method, JsonNode params) {
        ObjectNode request = bundle.mapper().createObjectNode();
        request.put("jsonrpc", "2.0");
        request.put("id", id);
        request.put("method", method);
        request.set("params", params);
        return request;
    }
}
