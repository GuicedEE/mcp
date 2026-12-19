// SPDX-License-Identifier: Apache-2.0
package com.guicedee.mcp.protocol;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;
import com.guicedee.mcp.support.TestSupport;
import java.util.Map;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

class ProtocolConformanceTest {
    @Test
    void initializeHandshakeAndPingFlow() {
        TestSupport.EngineBundle bundle = TestSupport.newEngineBundle(Map.of());

        ObjectNode initialize = bundle.mapper().createObjectNode();
        initialize.put("jsonrpc", "2.0");
        initialize.put("id", 1);
        initialize.put("method", "initialize");
        initialize.putObject("params").put("protocolVersion", "2025-11-25");

        ProtocolResponse initializeResponse = bundle.engine()
                .handlePayload(initialize, new TransportContext(TransportKind.HTTP, "127.0.0.1", null));

        Assertions.assertEquals(200, initializeResponse.statusCode());
        Assertions.assertNotNull(initializeResponse.sessionIdHeader());

        String sessionId = initializeResponse.sessionIdHeader();

        ObjectNode toolsList = bundle.mapper().createObjectNode();
        toolsList.put("jsonrpc", "2.0");
        toolsList.put("id", 2);
        toolsList.put("method", "tools/list");
        toolsList.putObject("params");

        ProtocolResponse blocked = bundle.engine()
                .handlePayload(toolsList, new TransportContext(TransportKind.HTTP, "127.0.0.1", sessionId));
        assertErrorCode(blocked, JsonRpcErrorCodes.HANDSHAKE_NOT_COMPLETE);

        ObjectNode initialized = bundle.mapper().createObjectNode();
        initialized.put("jsonrpc", "2.0");
        initialized.put("method", "notifications/initialized");
        initialized.putObject("params");

        ProtocolResponse initializedResponse = bundle.engine()
                .handlePayload(initialized, new TransportContext(TransportKind.HTTP, "127.0.0.1", sessionId));

        Assertions.assertEquals(202, initializedResponse.statusCode());
        Assertions.assertNull(initializedResponse.responseBody());

        ObjectNode ping = bundle.mapper().createObjectNode();
        ping.put("jsonrpc", "2.0");
        ping.put("id", "ping-1");
        ping.put("method", "ping");
        ping.putObject("params");

        ProtocolResponse pingResponse = bundle.engine()
                .handlePayload(ping, new TransportContext(TransportKind.HTTP, "127.0.0.1", sessionId));

        Assertions.assertEquals(true, pingResponse.responseBody().get("result").get("ok").asBoolean());
    }

    @Test
    void batchRequestIdPreservationAndErrorHandling() {
        TestSupport.EngineBundle bundle = TestSupport.newEngineBundle(Map.of());

        ObjectNode initialize = bundle.mapper().createObjectNode();
        initialize.put("jsonrpc", "2.0");
        initialize.put("id", "init");
        initialize.put("method", "initialize");
        initialize.putObject("params");
        ProtocolResponse initResponse = bundle.engine()
                .handlePayload(initialize, new TransportContext(TransportKind.HTTP, "127.0.0.1", null));

        String sessionId = initResponse.sessionIdHeader();

        ObjectNode initialized = bundle.mapper().createObjectNode();
        initialized.put("jsonrpc", "2.0");
        initialized.put("method", "notifications/initialized");
        initialized.putObject("params");
        bundle.engine().handlePayload(initialized, new TransportContext(TransportKind.HTTP, "127.0.0.1", sessionId));

        ArrayNode batch = bundle.mapper().createArrayNode();

        ObjectNode ping = bundle.mapper().createObjectNode();
        ping.put("jsonrpc", "2.0");
        ping.put("id", 1);
        ping.put("method", "ping");
        ping.putObject("params");
        batch.add(ping);

        ObjectNode unknown = bundle.mapper().createObjectNode();
        unknown.put("jsonrpc", "2.0");
        unknown.put("id", 2);
        unknown.put("method", "unknown/method");
        unknown.putObject("params");
        batch.add(unknown);

        ObjectNode notification = bundle.mapper().createObjectNode();
        notification.put("jsonrpc", "2.0");
        notification.put("method", "ping");
        notification.putObject("params");
        batch.add(notification);

        ProtocolResponse batchResponse = bundle.engine()
                .handlePayload(batch, new TransportContext(TransportKind.HTTP, "127.0.0.1", sessionId));

        Assertions.assertEquals(200, batchResponse.statusCode());
        Assertions.assertTrue(batchResponse.responseBody().isArray());
        Assertions.assertEquals(2, batchResponse.responseBody().size());

        JsonNode first = batchResponse.responseBody().get(0);
        JsonNode second = batchResponse.responseBody().get(1);

        Assertions.assertEquals(1, first.get("id").asInt());
        Assertions.assertEquals(2, second.get("id").asInt());
        Assertions.assertEquals(JsonRpcErrorCodes.METHOD_NOT_FOUND, second.get("error").get("code").asInt());
    }

    @Test
    void invalidRequestEnvelopeIsRejected() {
        TestSupport.EngineBundle bundle = TestSupport.newEngineBundle(Map.of());

        ObjectNode invalid = bundle.mapper().createObjectNode();
        invalid.put("jsonrpc", "2.0");
        invalid.put("id", "x");

        ProtocolResponse response = bundle.engine()
                .handlePayload(invalid, new TransportContext(TransportKind.HTTP, "127.0.0.1", null));

        assertErrorCode(response, JsonRpcErrorCodes.INVALID_REQUEST);
        Assertions.assertEquals("x", response.responseBody().get("id").asText());

        JsonNode nonObject = bundle.mapper().valueToTree("not-an-object");
        ProtocolResponse nonObjectResponse = bundle.engine()
                .handlePayload(nonObject, new TransportContext(TransportKind.HTTP, "127.0.0.1", null));

        assertErrorCode(nonObjectResponse, JsonRpcErrorCodes.INVALID_REQUEST);
        Assertions.assertTrue(nonObjectResponse.responseBody().get("id").isNull());
    }

    private void assertErrorCode(ProtocolResponse response, int expectedCode) {
        Assertions.assertNotNull(response.responseBody());
        Assertions.assertTrue(response.responseBody().has("error"));
        Assertions.assertEquals(expectedCode, response.responseBody().get("error").get("code").asInt());
    }
}
