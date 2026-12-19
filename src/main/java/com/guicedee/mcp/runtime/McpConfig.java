// SPDX-License-Identifier: Apache-2.0
package com.guicedee.mcp.runtime;

import com.guicedee.client.Environment;
import java.util.function.BiFunction;
import java.util.Arrays;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

public record McpConfig(
        String protocolRevisionTarget,
        TransportMode transportMode,
        boolean statefulSessions,
        String httpHost,
        int httpPort,
        int maxRequestBytes,
        int rateLimitPerMinute,
        long sessionTtlSeconds,
        long requestTimeoutMs,
        int sseHeartbeatSeconds,
        Set<String> allowedHosts,
        Set<String> allowedOrigins,
        String cursorSecret,
        int maxListLimit
) {
    public enum TransportMode {
        HTTP,
        STDIO,
        DUAL;

        public static TransportMode fromString(String value) {
            return switch (value.toLowerCase(Locale.ROOT)) {
                case "http" -> HTTP;
                case "stdio" -> STDIO;
                case "dual", "both" -> DUAL;
                default -> HTTP;
            };
        }
    }

    public boolean enableHttp() {
        return transportMode == TransportMode.HTTP || transportMode == TransportMode.DUAL;
    }

    public boolean enableStdio() {
        return transportMode == TransportMode.STDIO || transportMode == TransportMode.DUAL;
    }

    public static McpConfig fromEnvironment(Map<String, String> env) {
        return read(env::getOrDefault);
    }

    private static McpConfig read(BiFunction<String, String, String> env) {
        return new McpConfig(
                env.apply("MCP_PROTOCOL_REVISION", "2025-11-25"),
                TransportMode.fromString(env.apply("MCP_TRANSPORT_MODE", "http")),
                parseBoolean(env, "MCP_STATEFUL_SESSIONS", true),
                env.apply("MCP_HTTP_HOST", "0.0.0.0"),
                parseInt(env, "MCP_HTTP_PORT", 8080),
                parseInt(env, "MCP_MAX_REQUEST_BYTES", 1_048_576),
                parseInt(env, "MCP_RATE_LIMIT_PER_MINUTE", 120),
                parseLong(env, "MCP_SESSION_TTL_SECONDS", 900),
                parseLong(env, "MCP_REQUEST_TIMEOUT_MS", 10_000),
                parseInt(env, "MCP_SSE_HEARTBEAT_SECONDS", 15),
                parseList(env.apply("MCP_HTTP_ALLOWED_HOSTS", "mcp.guicedee.com,localhost,127.0.0.1")),
                parseList(env.apply("MCP_HTTP_ALLOWED_ORIGINS", "")),
                env.apply("MCP_CURSOR_SECRET", "dev-cursor-secret-change-me"),
                parseInt(env, "MCP_MAX_LIST_LIMIT", 50)
        );
    }

    public static McpConfig fromCurrentEnvironment() {
        return read(Environment::getSystemPropertyOrEnvironment);
    }

    private static boolean parseBoolean(BiFunction<String, String, String> env, String key, boolean fallback) {
        return Boolean.parseBoolean(env.apply(key, Boolean.toString(fallback)));
    }

    private static int parseInt(BiFunction<String, String, String> env, String key, int fallback) {
        try {
            return Integer.parseInt(env.apply(key, Integer.toString(fallback)));
        } catch (NumberFormatException ignored) {
            return fallback;
        }
    }

    private static long parseLong(BiFunction<String, String, String> env, String key, long fallback) {
        try {
            return Long.parseLong(env.apply(key, Long.toString(fallback)));
        } catch (NumberFormatException ignored) {
            return fallback;
        }
    }

    private static Set<String> parseList(String raw) {
        return Arrays.stream(raw.split(","))
                .map(String::trim)
                .filter(value -> !value.isEmpty())
                .map(value -> value.toLowerCase(Locale.ROOT))
                .collect(Collectors.toUnmodifiableSet());
    }
}
