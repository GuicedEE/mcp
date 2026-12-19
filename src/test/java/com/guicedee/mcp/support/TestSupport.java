// SPDX-License-Identifier: Apache-2.0
package com.guicedee.mcp.support;

import tools.jackson.databind.ObjectMapper;
import com.guicedee.mcp.capabilities.CapabilityRegistry;
import com.guicedee.mcp.protocol.CursorCodec;
import com.guicedee.mcp.protocol.JsonRpcProtocolEngine;
import com.guicedee.mcp.runtime.McpConfig;
import com.guicedee.mcp.runtime.SessionStore;
import java.util.HashMap;
import java.util.Map;

public final class TestSupport {
    private TestSupport() {
    }

    public static EngineBundle newEngineBundle(Map<String, String> overrides) {
        Map<String, String> env = new HashMap<>();
        env.put("MCP_PROTOCOL_REVISION", "2025-11-25");
        env.put("MCP_TRANSPORT_MODE", "http");
        env.put("MCP_STATEFUL_SESSIONS", "true");
        env.put("MCP_HTTP_ALLOWED_HOSTS", "localhost,127.0.0.1,mcp.guicedee.com");
        env.put("MCP_HTTP_ALLOWED_ORIGINS", "");
        env.put("MCP_RATE_LIMIT_PER_MINUTE", "120");
        env.put("MCP_SESSION_TTL_SECONDS", "900");
        env.put("MCP_MAX_LIST_LIMIT", "50");
        env.put("MCP_CURSOR_SECRET", "test-secret");
        env.putAll(overrides);

        McpConfig config = McpConfig.fromEnvironment(env);
        ObjectMapper mapper = new ObjectMapper();
        SessionStore sessionStore = new SessionStore(config);
        CapabilityRegistry registry = new CapabilityRegistry(mapper, config);
        CursorCodec cursorCodec = new CursorCodec(config.cursorSecret());
        JsonRpcProtocolEngine engine = new JsonRpcProtocolEngine(mapper, config, sessionStore, registry, cursorCodec);

        return new EngineBundle(config, mapper, sessionStore, registry, cursorCodec, engine);
    }

    public record EngineBundle(
            McpConfig config,
            ObjectMapper mapper,
            SessionStore sessionStore,
            CapabilityRegistry registry,
            CursorCodec cursorCodec,
            JsonRpcProtocolEngine engine
    ) {
    }
}
