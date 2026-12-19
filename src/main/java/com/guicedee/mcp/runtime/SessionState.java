// SPDX-License-Identifier: Apache-2.0
package com.guicedee.mcp.runtime;

import java.time.Instant;

public final class SessionState {
    public enum HandshakeStage {
        NEW,
        INITIALIZE_COMPLETE,
        INITIALIZED
    }

    private final String sessionId;
    private final Instant createdAt;
    private volatile Instant lastSeenAt;
    private volatile Instant expiresAt;
    private volatile String protocolRevision;
    private volatile HandshakeStage handshakeStage;

    public SessionState(String sessionId, String protocolRevision, long ttlSeconds) {
        Instant now = Instant.now();
        this.sessionId = sessionId;
        this.protocolRevision = protocolRevision;
        this.createdAt = now;
        this.lastSeenAt = now;
        this.expiresAt = now.plusSeconds(ttlSeconds);
        this.handshakeStage = HandshakeStage.NEW;
    }

    public String sessionId() {
        return sessionId;
    }

    public String protocolRevision() {
        return protocolRevision;
    }

    public HandshakeStage handshakeStage() {
        return handshakeStage;
    }

    public Instant expiresAt() {
        return expiresAt;
    }

    public void touch(long ttlSeconds) {
        Instant now = Instant.now();
        lastSeenAt = now;
        expiresAt = now.plusSeconds(ttlSeconds);
    }

    public void markInitializeComplete(String revision, long ttlSeconds) {
        protocolRevision = revision;
        handshakeStage = HandshakeStage.INITIALIZE_COMPLETE;
        touch(ttlSeconds);
    }

    public void markInitialized(long ttlSeconds) {
        handshakeStage = HandshakeStage.INITIALIZED;
        touch(ttlSeconds);
    }

    public boolean isExpired() {
        return Instant.now().isAfter(expiresAt);
    }

    public boolean isInitialized() {
        return handshakeStage == HandshakeStage.INITIALIZED;
    }

    public boolean isInitializeComplete() {
        return handshakeStage == HandshakeStage.INITIALIZE_COMPLETE || handshakeStage == HandshakeStage.INITIALIZED;
    }

    public Instant createdAt() {
        return createdAt;
    }

    public Instant lastSeenAt() {
        return lastSeenAt;
    }
}
