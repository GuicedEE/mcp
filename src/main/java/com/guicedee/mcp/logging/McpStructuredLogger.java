// SPDX-License-Identifier: Apache-2.0
package com.guicedee.mcp.logging;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.jspecify.annotations.Nullable;

public final class McpStructuredLogger {
    private static final Logger LOG = LogManager.getLogger("mcp");

    private McpStructuredLogger() {
    }

    public static void logStartup(String transportMode, String endpoint, String protocolRevision) {
        LOG.info(
                "event=startup transportMode={} endpoint={} protocolRevision={}",
                transportMode,
                endpoint,
                protocolRevision
        );
    }

    public static void logShutdown(String transportMode) {
        LOG.info("event=shutdown transportMode={}", transportMode);
    }

    public static void logRequest(
            @Nullable String requestId,
            @Nullable String sessionId,
            String clientIp,
            String method,
            long durationMs,
            String outcome
    ) {
        LOG.info(
                "requestId={} sessionId={} clientIp={} method={} durationMs={} outcome={}",
                requestId,
                sessionId,
                clientIp,
                method,
                durationMs,
                outcome
        );
    }

    public static void logWarning(String message, Object... args) {
        LOG.warn(message, args);
    }

    public static void logError(String message, Throwable throwable) {
        LOG.error(message, throwable);
    }
}
