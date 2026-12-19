// SPDX-License-Identifier: Apache-2.0
package com.guicedee.mcp.protocol;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.NullNode;
import tools.jackson.databind.node.ObjectNode;
import com.guicedee.mcp.capabilities.CapabilityRegistry;
import com.guicedee.mcp.runtime.McpConfig;
import com.guicedee.mcp.runtime.SessionState;
import com.guicedee.mcp.runtime.SessionStore;
import java.util.Set;
import org.jspecify.annotations.Nullable;

public final class JsonRpcProtocolEngine {
    private static final Set<String> CAPABILITY_METHODS = Set.of(
            "tools/list",
            "tools/call",
            "resources/list",
            "resources/templates/list",
            "resources/read",
            "prompts/list",
            "prompts/get",
            "completion/complete"
    );

    private final ObjectMapper mapper;
    private final McpConfig config;
    private final SessionStore sessions;
    private final CapabilityRegistry capabilities;
    private final CursorCodec cursorCodec;

    public JsonRpcProtocolEngine(
            ObjectMapper mapper,
            McpConfig config,
            SessionStore sessions,
            CapabilityRegistry capabilities,
            CursorCodec cursorCodec
    ) {
        this.mapper = mapper;
        this.config = config;
        this.sessions = sessions;
        this.capabilities = capabilities;
        this.cursorCodec = cursorCodec;
    }

    public ProtocolResponse handlePayload(JsonNode payload, TransportContext transportContext) {
        sessions.evictExpired();
        if (payload.isArray()) {
            return handleBatch((ArrayNode) payload, transportContext);
        }
        if (payload.isObject()) {
            return handleSingleRequest((ObjectNode) payload, transportContext);
        }
        return ProtocolResponse.of(200, buildErrorEnvelope(NullNode.getInstance(), JsonRpcErrorCodes.INVALID_REQUEST,
                "Invalid Request", java.util.Map.of("reason", "envelope")), null);
    }

    public ObjectNode buildErrorEnvelope(@Nullable JsonNode id, int code, String message, @Nullable Object data) {
        ObjectNode response = mapper.createObjectNode();
        response.put("jsonrpc", "2.0");
        response.set("id", id == null ? NullNode.getInstance() : id.deepCopy());
        ObjectNode error = response.putObject("error");
        error.put("code", code);
        error.put("message", message);
        if (data != null) {
            error.set("data", mapper.valueToTree(data));
        }
        return response;
    }

    public boolean deleteSession(String sessionId) {
        return sessions.delete(sessionId);
    }

    private ProtocolResponse handleBatch(ArrayNode batch, TransportContext transportContext) {
        if (batch.isEmpty()) {
            return ProtocolResponse.of(200, buildErrorEnvelope(NullNode.getInstance(), JsonRpcErrorCodes.INVALID_REQUEST,
                    "Invalid Request", java.util.Map.of("reason", "empty-batch")), null);
        }

        ArrayNode responses = mapper.createArrayNode();
        String sessionHeader = null;

        for (JsonNode entry : batch) {
            if (!entry.isObject()) {
                responses.add(buildErrorEnvelope(NullNode.getInstance(), JsonRpcErrorCodes.INVALID_REQUEST,
                        "Invalid Request", java.util.Map.of("reason", "batch-item")));
                continue;
            }
            ProtocolResponse item = handleSingleRequest((ObjectNode) entry, transportContext);
            if (item.sessionIdHeader() != null && sessionHeader == null) {
                sessionHeader = item.sessionIdHeader();
            }
            if (item.responseBody() != null) {
                responses.add(item.responseBody());
            }
        }

        if (responses.isEmpty()) {
            return new ProtocolResponse(202, null, sessionHeader);
        }
        return new ProtocolResponse(200, responses, sessionHeader);
    }

    private ProtocolResponse handleSingleRequest(ObjectNode request, TransportContext transportContext) {
        JsonNode id = request.get("id");
        boolean notification = isNotification(id);

        try {
            String jsonRpc = getRequiredText(request, "jsonrpc", "jsonrpc");
            if (!"2.0".equals(jsonRpc)) {
                throw new JsonRpcException(JsonRpcErrorCodes.INVALID_REQUEST, "Invalid Request",
                        java.util.Map.of("field", "jsonrpc"));
            }

            String method = getRequiredText(request, "method", "method");
            if (method.isBlank()) {
                throw new JsonRpcException(JsonRpcErrorCodes.INVALID_REQUEST, "Invalid Request",
                        java.util.Map.of("field", "method"));
            }

            ObjectNode params = paramsAsObject(request.get("params"));
            RouteResult routeResult = route(method, params, transportContext, notification);

            if (routeResult.notificationOnly || notification) {
                return new ProtocolResponse(202, null, routeResult.sessionHeader);
            }

            ObjectNode response = mapper.createObjectNode();
            response.put("jsonrpc", "2.0");
            response.set("id", id == null ? NullNode.getInstance() : id.deepCopy());
            response.set("result", routeResult.result == null ? NullNode.getInstance() : routeResult.result);
            return new ProtocolResponse(200, response, routeResult.sessionHeader);
        } catch (JsonRpcException ex) {
            return new ProtocolResponse(200, buildErrorEnvelope(id, ex.code(), ex.getMessage(), ex.data()), null);
        } catch (Exception ex) {
            return new ProtocolResponse(200, buildErrorEnvelope(id, JsonRpcErrorCodes.INTERNAL_ERROR, "Internal error",
                    java.util.Map.of("reason", ex.getClass().getSimpleName())), null);
        }
    }

    private RouteResult route(String method, ObjectNode params, TransportContext context, boolean notification) {
        if ("$/cancelRequest".equals(method) || "notifications/cancelled".equals(method)) {
            return RouteResult.notification();
        }

        if (CAPABILITY_METHODS.contains(method)) {
            SessionState session = resolveCapabilitySession(context);
            JsonNode result = switch (method) {
                case "tools/list" -> capabilities.listTools(params, session, cursorCodec);
                case "tools/call" -> capabilities.callTool(params, session);
                case "resources/list" -> capabilities.listResources(params, session, cursorCodec);
                case "resources/templates/list" -> capabilities.listResourceTemplates(params, session, cursorCodec);
                case "resources/read" -> capabilities.readResource(params, session);
                case "prompts/list" -> capabilities.listPrompts(params, session, cursorCodec);
                case "prompts/get" -> capabilities.getPrompt(params, session);
                case "completion/complete" -> capabilities.complete(params, session);
                default -> throw new JsonRpcException(JsonRpcErrorCodes.METHOD_NOT_FOUND,
                        "Method not found", java.util.Map.of("method", method));
            };
            return RouteResult.result(result, null);
        }

        return switch (method) {
            case "initialize" -> {
                if (notification) {
                    throw new JsonRpcException(JsonRpcErrorCodes.INVALID_REQUEST,
                            "Invalid Request", java.util.Map.of("reason", "initialize-requires-id"));
                }
                String sessionId = resolveInitializeSessionId(context);
                String negotiatedRevision = config.protocolRevisionTarget();
                sessions.createOrGet(sessionId, negotiatedRevision);
                sessions.markInitializeComplete(sessionId, negotiatedRevision);

                ObjectNode result = mapper.createObjectNode();
                result.put("protocolVersion", negotiatedRevision);
                ObjectNode serverInfo = result.putObject("serverInfo");
                serverInfo.put("name", "guicedee-mcp");
                serverInfo.put("version", "0.1.0");

                ObjectNode capabilitiesNode = result.putObject("capabilities");
                capabilitiesNode.putObject("tools").put("listChanged", false);
                ObjectNode resourcesNode = capabilitiesNode.putObject("resources");
                resourcesNode.put("listChanged", false);
                resourcesNode.put("subscribe", false);
                capabilitiesNode.putObject("prompts").put("listChanged", false);
                capabilitiesNode.putObject("completion");

                String responseHeader = config.statefulSessions() && context.transportKind() == TransportKind.HTTP
                        ? sessionId
                        : null;
                yield RouteResult.result(result, responseHeader);
            }
            case "notifications/initialized" -> {
                String sessionId = requireSessionId(context);
                sessions.markInitialized(sessionId);
                yield RouteResult.notification();
            }
            case "ping" -> {
                ObjectNode result = mapper.createObjectNode();
                result.put("ok", true);
                result.put("protocolVersion", config.protocolRevisionTarget());
                yield RouteResult.result(result, null);
            }
            default -> throw new JsonRpcException(JsonRpcErrorCodes.METHOD_NOT_FOUND,
                    "Method not found", java.util.Map.of("method", method));
        };
    }

    private SessionState resolveCapabilitySession(TransportContext context) {
        if (config.statefulSessions()) {
            String sessionId = requireSessionId(context);
            sessions.requireInitialized(sessionId);
            return sessions.require(sessionId);
        }

        String statelessSessionId = "stateless-" + context.clientId();
        SessionState state = sessions.createOrGet(statelessSessionId, config.protocolRevisionTarget());
        state.markInitialized(config.sessionTtlSeconds());
        return state;
    }

    private String resolveInitializeSessionId(TransportContext context) {
        if (!config.statefulSessions()) {
            return "stateless-" + context.clientId();
        }
        if (context.transportKind() == TransportKind.STDIO) {
            return SessionStore.STDIO_SESSION;
        }
        if (context.sessionId() != null && sessions.lookup(context.sessionId()).isPresent()) {
            return context.sessionId();
        }
        return sessions.createSession(config.protocolRevisionTarget()).sessionId();
    }

    private String requireSessionId(TransportContext context) {
        if (!config.statefulSessions()) {
            return "stateless-" + context.clientId();
        }
        if (context.transportKind() == TransportKind.STDIO) {
            return SessionStore.STDIO_SESSION;
        }
        if (context.sessionId() == null || context.sessionId().isBlank()) {
            throw new JsonRpcException(JsonRpcErrorCodes.HANDSHAKE_NOT_COMPLETE,
                    "Handshake not complete", java.util.Map.of("reason", "session-header-missing"));
        }
        return context.sessionId();
    }

    private static boolean isNotification(@Nullable JsonNode id) {
        return id == null || id.isNull();
    }

    private String getRequiredText(ObjectNode node, String fieldName, String reasonField) {
        JsonNode value = node.get(fieldName);
        if (value == null || !value.isTextual()) {
            throw new JsonRpcException(JsonRpcErrorCodes.INVALID_REQUEST, "Invalid Request",
                    java.util.Map.of("field", reasonField));
        }
        return value.asText();
    }

    private ObjectNode paramsAsObject(@Nullable JsonNode params) {
        if (params == null || params.isNull()) {
            return mapper.createObjectNode();
        }
        if (!params.isObject()) {
            throw new JsonRpcException(JsonRpcErrorCodes.INVALID_PARAMS,
                    "Invalid params", java.util.Map.of("field", "params"));
        }
        return (ObjectNode) params;
    }

    private record RouteResult(@Nullable JsonNode result, boolean notificationOnly, @Nullable String sessionHeader) {
        static RouteResult result(JsonNode result, @Nullable String sessionHeader) {
            return new RouteResult(result, false, sessionHeader);
        }

        static RouteResult notification() {
            return new RouteResult(null, true, null);
        }
    }
}
