// SPDX-License-Identifier: Apache-2.0
package com.guicedee.mcp.capabilities;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;
import com.guicedee.mcp.capabilities.schema.SimpleSchemaValidator;
import com.guicedee.mcp.protocol.CursorCodec;
import com.guicedee.mcp.protocol.JsonRpcErrorCodes;
import com.guicedee.mcp.protocol.JsonRpcException;
import com.guicedee.mcp.runtime.McpConfig;
import com.guicedee.mcp.runtime.SessionState;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

public final class CapabilityRegistry {
    @FunctionalInterface
    private interface ToolExecutor {
        ObjectNode execute(ObjectNode arguments, SessionState sessionState);
    }

    private record ToolDefinition(
            String name,
            String description,
            ObjectNode inputSchema,
            ObjectNode outputSchema,
            ToolExecutor executor,
            boolean readOnlyHint,
            boolean destructiveHint,
            boolean idempotentHint,
            boolean openWorldHint
    ) {
    }

    private record ResourceDefinition(String uri, String name, String description, String mimeType, String text) {
    }

    private record PromptDefinition(String name, String description, ObjectNode argumentsSchema) {
    }

    private final ObjectMapper mapper;
    private final McpConfig config;
    private final Map<String, ToolDefinition> tools;
    private final Map<String, ResourceDefinition> resources;
    private final Map<String, PromptDefinition> prompts;

    public CapabilityRegistry(ObjectMapper mapper, McpConfig config) {
        this.mapper = mapper;
        this.config = config;
        this.tools = new TreeMap<>();
        this.resources = new TreeMap<>();
        this.prompts = new TreeMap<>();
        registerDefaults();
    }

    public ObjectNode listTools(ObjectNode params, SessionState session, CursorCodec cursorCodec) {
        ArrayNode full = mapper.createArrayNode();
        for (ToolDefinition tool : tools.values()) {
            ObjectNode item = mapper.createObjectNode();
            item.put("name", tool.name);
            item.put("description", tool.description);
            item.set("inputSchema", tool.inputSchema.deepCopy());
            item.set("outputSchema", tool.outputSchema.deepCopy());
            item.put("readOnlyHint", tool.readOnlyHint);
            item.put("destructiveHint", tool.destructiveHint);
            item.put("idempotentHint", tool.idempotentHint);
            item.put("openWorldHint", tool.openWorldHint);
            full.add(item);
        }
        return paginate("tools", full, params, session, "tools/list", cursorCodec);
    }

    public ObjectNode callTool(ObjectNode params, SessionState session) {
        String name = requiredText(params, "name", "name");
        ToolDefinition tool = tools.get(name);
        if (tool == null) {
            throw new JsonRpcException(JsonRpcErrorCodes.INVALID_PARAMS,
                    "Invalid params", Map.of("field", "name", "reason", "unknown-tool"));
        }

        ObjectNode arguments = optionalObject(params.get("arguments"));
        List<String> validationErrors = SimpleSchemaValidator.validate(tool.inputSchema, arguments);
        if (!validationErrors.isEmpty()) {
            throw new JsonRpcException(JsonRpcErrorCodes.INVALID_PARAMS,
                    "Invalid params", Map.of("validationErrors", validationErrors));
        }

        return tool.executor.execute(arguments, session);
    }

    public ObjectNode listResources(ObjectNode params, SessionState session, CursorCodec cursorCodec) {
        ArrayNode full = mapper.createArrayNode();
        for (ResourceDefinition resource : resources.values()) {
            ObjectNode item = mapper.createObjectNode();
            item.put("uri", resource.uri);
            item.put("name", resource.name);
            item.put("description", resource.description);
            item.put("mimeType", resource.mimeType);
            full.add(item);
        }
        return paginate("resources", full, params, session, "resources/list", cursorCodec);
    }

    public ObjectNode listResourceTemplates(ObjectNode params, SessionState session, CursorCodec cursorCodec) {
        ArrayNode full = mapper.createArrayNode();
        ObjectNode template = mapper.createObjectNode();
        template.put("uriTemplate", "mcp://docs/{name}");
        template.put("name", "docs-by-name");
        template.put("description", "Resolve host documentation by name");
        full.add(template);
        return paginate("resourceTemplates", full, params, session, "resources/templates/list", cursorCodec);
    }

    public ObjectNode readResource(ObjectNode params, SessionState session) {
        String uri = requiredText(params, "uri", "uri");
        ResourceDefinition staticResource = resources.get(uri);
        String resolvedText;
        String resolvedUri = uri;

        if (staticResource != null) {
            resolvedText = staticResource.text;
        } else if (uri.startsWith("mcp://docs/")) {
            String name = uri.substring("mcp://docs/".length());
            if (!name.matches("[a-zA-Z0-9_-]+")) {
                throw new JsonRpcException(JsonRpcErrorCodes.INVALID_PARAMS,
                        "Invalid params", Map.of("field", "uri", "reason", "invalid-template-value"));
            }
            resolvedText = "Documentation placeholder for " + name + ".";
        } else {
            throw new JsonRpcException(JsonRpcErrorCodes.INVALID_PARAMS,
                    "Invalid params", Map.of("field", "uri", "reason", "unknown-resource"));
        }

        ObjectNode content = mapper.createObjectNode();
        content.put("uri", resolvedUri);
        content.put("mimeType", "text/plain");
        content.put("text", resolvedText);

        ObjectNode result = mapper.createObjectNode();
        ArrayNode contents = result.putArray("contents");
        contents.add(content);
        return result;
    }

    public ObjectNode listPrompts(ObjectNode params, SessionState session, CursorCodec cursorCodec) {
        ArrayNode full = mapper.createArrayNode();
        for (PromptDefinition prompt : prompts.values()) {
            ObjectNode item = mapper.createObjectNode();
            item.put("name", prompt.name);
            item.put("description", prompt.description);
            ArrayNode arguments = item.putArray("arguments");

            JsonNode properties = prompt.argumentsSchema.get("properties");
            List<String> required = new ArrayList<>();
            JsonNode requiredNode = prompt.argumentsSchema.get("required");
            if (requiredNode != null && requiredNode.isArray()) {
                for (JsonNode node : requiredNode) {
                    required.add(node.asText());
                }
            }
            if (properties != null && properties.isObject()) {
                properties.propertyNames().forEach(argumentName -> {
                    ObjectNode argument = mapper.createObjectNode();
                    argument.put("name", argumentName);
                    argument.put("required", required.contains(argumentName));
                    arguments.add(argument);
                });
            }
            full.add(item);
        }
        return paginate("prompts", full, params, session, "prompts/list", cursorCodec);
    }

    public ObjectNode getPrompt(ObjectNode params, SessionState session) {
        String name = requiredText(params, "name", "name");
        PromptDefinition prompt = prompts.get(name);
        if (prompt == null) {
            throw new JsonRpcException(JsonRpcErrorCodes.INVALID_PARAMS,
                    "Invalid params", Map.of("field", "name", "reason", "unknown-prompt"));
        }

        ObjectNode arguments = optionalObject(params.get("arguments"));
        List<String> validationErrors = SimpleSchemaValidator.validate(prompt.argumentsSchema, arguments);
        if (!validationErrors.isEmpty()) {
            throw new JsonRpcException(JsonRpcErrorCodes.INVALID_PARAMS,
                    "Invalid params", Map.of("validationErrors", validationErrors));
        }

        String topic = requiredText(arguments, "topic", "arguments.topic");
        String tone = optionalText(arguments.get("tone"), "concise");

        ObjectNode messageContent = mapper.createObjectNode();
        messageContent.put("type", "text");
        messageContent.put("text", "Summarize topic '" + topic + "' in a " + tone + " tone.");

        ObjectNode message = mapper.createObjectNode();
        message.put("role", "user");
        message.set("content", messageContent);

        ObjectNode result = mapper.createObjectNode();
        result.put("description", prompt.description);
        result.putArray("messages").add(message);
        return result;
    }

    public ObjectNode complete(ObjectNode params, SessionState session) {
        ObjectNode ref = requiredObject(params.get("ref"), "ref");
        ObjectNode argument = requiredObject(params.get("argument"), "argument");

        String refType = requiredText(ref, "type", "ref.type");
        String refName = requiredText(ref, "name", "ref.name");
        String argName = requiredText(argument, "name", "argument.name");
        String argValue = optionalText(argument.get("value"), "");

        List<String> values = List.of();
        if ("prompt".equals(refType) && "summarize".equals(refName) && "tone".equals(argName)) {
            values = List.of("concise", "conversational", "formal", "technical", "brief");
        }

        List<String> filtered = values.stream()
                .filter(value -> value.toLowerCase(Locale.ROOT).startsWith(argValue.toLowerCase(Locale.ROOT)))
                .toList();

        int limit = parseLimit(params);
        int end = Math.min(limit, filtered.size());
        List<String> limited = filtered.subList(0, end);

        ObjectNode completion = mapper.createObjectNode();
        ArrayNode resultValues = completion.putArray("values");
        for (String value : limited) {
            resultValues.add(value);
        }
        completion.put("total", limited.size());
        completion.put("hasMore", filtered.size() > limit);

        ObjectNode result = mapper.createObjectNode();
        result.set("completion", completion);
        return result;
    }

    private void registerDefaults() {
        ObjectNode echoInputSchema = mapper.createObjectNode();
        echoInputSchema.put("type", "object");
        echoInputSchema.put("additionalProperties", false);
        ObjectNode echoProps = echoInputSchema.putObject("properties");
        echoProps.putObject("message").put("type", "string");
        echoInputSchema.putArray("required").add("message");

        ObjectNode echoOutputSchema = mapper.createObjectNode();
        echoOutputSchema.put("type", "object");

        tools.put("echo", new ToolDefinition(
                "echo",
                "Echoes the provided message.",
                echoInputSchema,
                echoOutputSchema,
                (arguments, ignored) -> {
                    ObjectNode result = mapper.createObjectNode();
                    ObjectNode entry = mapper.createObjectNode();
                    entry.put("type", "text");
                    entry.put("text", arguments.get("message").asText());
                    result.putArray("content").add(entry);
                    result.put("isError", false);
                    return result;
                },
                true,
                false,
                true,
                false
        ));

        resources.put("mcp://server/info", new ResourceDefinition(
                "mcp://server/info",
                "server-info",
                "Static server metadata",
                "text/plain",
                "GuicedEE MCP server endpoint https://mcp.guicedee.com/mcp"
        ));

        resources.put("mcp://server/revision", new ResourceDefinition(
                "mcp://server/revision",
                "server-revision",
                "Default protocol revision",
                "text/plain",
                config.protocolRevisionTarget()
        ));

        ObjectNode summarizeSchema = mapper.createObjectNode();
        summarizeSchema.put("type", "object");
        summarizeSchema.put("additionalProperties", false);
        ObjectNode summarizeProps = summarizeSchema.putObject("properties");
        summarizeProps.putObject("topic").put("type", "string");
        summarizeProps.putObject("tone").put("type", "string");
        summarizeSchema.putArray("required").add("topic");

        prompts.put("summarize", new PromptDefinition(
                "summarize",
                "Build a summarization prompt with tone control.",
                summarizeSchema
        ));
    }

    private ObjectNode paginate(
            String fieldName,
            ArrayNode source,
            ObjectNode params,
            SessionState session,
            String scope,
            CursorCodec cursorCodec
    ) {
        int limit = parseLimit(params);
        int offset = 0;
        String expectedScope = scope + ":" + session.sessionId();

        JsonNode cursorNode = params.get("cursor");
        if (cursorNode != null && !cursorNode.isNull()) {
            if (!cursorNode.isTextual()) {
                throw new JsonRpcException(JsonRpcErrorCodes.INVALID_PARAMS,
                        "Invalid params", Map.of("field", "cursor", "reason", "type"));
            }
            CursorCodec.DecodedCursor decoded = cursorCodec.decode(cursorNode.asText(), expectedScope);
            offset = decoded.offset();
        }

        if (offset < 0 || offset > source.size()) {
            throw new JsonRpcException(JsonRpcErrorCodes.INVALID_PARAMS,
                    "Invalid params", Map.of("field", "cursor", "reason", "offset"));
        }

        int end = Math.min(offset + limit, source.size());
        ArrayNode page = mapper.createArrayNode();
        for (int i = offset; i < end; i++) {
            page.add(source.get(i));
        }

        ObjectNode result = mapper.createObjectNode();
        result.set(fieldName, page);
        if (end < source.size()) {
            long expiry = Instant.now().plusSeconds(config.sessionTtlSeconds()).getEpochSecond();
            result.put("nextCursor", cursorCodec.encode(expectedScope, end, expiry));
        }
        return result;
    }

    private int parseLimit(ObjectNode params) {
        JsonNode limitNode = params.get("limit");
        if (limitNode == null || limitNode.isNull()) {
            return Math.min(20, config.maxListLimit());
        }
        if (!limitNode.canConvertToInt()) {
            throw new JsonRpcException(JsonRpcErrorCodes.INVALID_PARAMS,
                    "Invalid params", Map.of("field", "limit", "reason", "type"));
        }
        int limit = limitNode.asInt();
        if (limit < 1 || limit > config.maxListLimit()) {
            throw new JsonRpcException(JsonRpcErrorCodes.INVALID_PARAMS,
                    "Invalid params", Map.of("field", "limit", "reason", "range"));
        }
        return limit;
    }

    private ObjectNode requiredObject(JsonNode node, String fieldName) {
        if (node == null || !node.isObject()) {
            throw new JsonRpcException(JsonRpcErrorCodes.INVALID_PARAMS,
                    "Invalid params", Map.of("field", fieldName));
        }
        return (ObjectNode) node;
    }

    private ObjectNode optionalObject(JsonNode node) {
        if (node == null || node.isNull()) {
            return mapper.createObjectNode();
        }
        if (!node.isObject()) {
            throw new JsonRpcException(JsonRpcErrorCodes.INVALID_PARAMS,
                    "Invalid params", Map.of("field", "arguments", "reason", "type"));
        }
        return (ObjectNode) node;
    }

    private String requiredText(ObjectNode node, String fieldName, String reasonField) {
        JsonNode value = node.get(fieldName);
        if (value == null || !value.isTextual() || value.asText().isBlank()) {
            throw new JsonRpcException(JsonRpcErrorCodes.INVALID_PARAMS,
                    "Invalid params", Map.of("field", reasonField));
        }
        return value.asText();
    }

    private String optionalText(JsonNode node, String fallback) {
        if (node == null || node.isNull()) {
            return fallback;
        }
        if (!node.isTextual()) {
            throw new JsonRpcException(JsonRpcErrorCodes.INVALID_PARAMS,
                    "Invalid params", Map.of("reason", "expected-text"));
        }
        return node.asText();
    }
}
