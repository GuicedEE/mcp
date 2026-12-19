// SPDX-License-Identifier: Apache-2.0
package com.guicedee.mcp.runtime;

import com.guicedee.mcp.protocol.JsonRpcErrorCodes;
import com.guicedee.mcp.protocol.JsonRpcException;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class SessionStore {
    public static final String STDIO_SESSION = "stdio-default";

    private final ConcurrentHashMap<String, SessionState> sessions;
    private final McpConfig config;

    public SessionStore(McpConfig config) {
        this.config = config;
        this.sessions = new ConcurrentHashMap<>();
    }

    public SessionState createSession(String protocolRevision) {
        SessionState state = new SessionState(UUID.randomUUID().toString(), protocolRevision, config.sessionTtlSeconds());
        sessions.put(state.sessionId(), state);
        return state;
    }

    public SessionState createOrGet(String sessionId, String protocolRevision) {
        return sessions.compute(sessionId, (key, existing) -> {
            if (existing == null) {
                return new SessionState(key, protocolRevision, config.sessionTtlSeconds());
            }
            existing.touch(config.sessionTtlSeconds());
            return existing;
        });
    }

    public Optional<SessionState> lookup(String sessionId) {
        SessionState state = sessions.get(sessionId);
        if (state == null) {
            return Optional.empty();
        }
        state.touch(config.sessionTtlSeconds());
        return Optional.of(state);
    }

    public SessionState require(String sessionId) {
        SessionState state = sessions.get(sessionId);
        if (state == null) {
            throw new JsonRpcException(
                    JsonRpcErrorCodes.HANDSHAKE_NOT_COMPLETE,
                    "Handshake not complete",
                    java.util.Map.of("reason", "missing-session")
            );
        }
        state.touch(config.sessionTtlSeconds());
        return state;
    }

    public void markInitializeComplete(String sessionId, String protocolRevision) {
        SessionState state = require(sessionId);
        state.markInitializeComplete(protocolRevision, config.sessionTtlSeconds());
    }

    public void markInitialized(String sessionId) {
        SessionState state = require(sessionId);
        if (!state.isInitializeComplete()) {
            throw new JsonRpcException(
                    JsonRpcErrorCodes.HANDSHAKE_NOT_COMPLETE,
                    "Handshake not complete",
                    java.util.Map.of("reason", "initialize-not-called")
            );
        }
        state.markInitialized(config.sessionTtlSeconds());
    }

    public void requireInitialized(String sessionId) {
        SessionState state = require(sessionId);
        if (!state.isInitialized()) {
            throw new JsonRpcException(
                    JsonRpcErrorCodes.HANDSHAKE_NOT_COMPLETE,
                    "Handshake not complete",
                    java.util.Map.of("reason", "initialized-not-notified")
            );
        }
    }

    public boolean delete(String sessionId) {
        return sessions.remove(sessionId) != null;
    }

    public void evictExpired() {
        sessions.entrySet().removeIf(entry -> entry.getValue().isExpired());
    }
}
