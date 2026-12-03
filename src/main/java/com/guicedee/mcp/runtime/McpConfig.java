package com.guicedee.mcp.runtime;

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
        return new McpConfig(
                env.getOrDefault("MCP_PROTOCOL_REVISION", "2025-11-25"),
                TransportMode.fromString(env.getOrDefault("MCP_TRANSPORT_MODE", "http")),
                parseBoolean(env, "MCP_STATEFUL_SESSIONS", true),
                env.getOrDefault("MCP_HTTP_HOST", "0.0.0.0"),
                parseInt(env, "MCP_HTTP_PORT", 8080),
                parseInt(env, "MCP_MAX_REQUEST_BYTES", 1_048_576),
                parseInt(env, "MCP_RATE_LIMIT_PER_MINUTE", 120),
                parseLong(env, "MCP_SESSION_TTL_SECONDS", 900),
                parseLong(env, "MCP_REQUEST_TIMEOUT_MS", 10_000),
                parseInt(env, "MCP_SSE_HEARTBEAT_SECONDS", 15),
                parseList(env.getOrDefault("MCP_HTTP_ALLOWED_HOSTS", "mcp.guicedee.com,localhost,127.0.0.1")),
                parseList(env.getOrDefault("MCP_HTTP_ALLOWED_ORIGINS", "")),
                env.getOrDefault("MCP_CURSOR_SECRET", "dev-cursor-secret-change-me"),
                parseInt(env, "MCP_MAX_LIST_LIMIT", 50)
        );
    }

    public static McpConfig fromCurrentEnvironment() {
        return fromEnvironment(System.getenv());
    }

    private static boolean parseBoolean(Map<String, String> env, String key, boolean fallback) {
        return Boolean.parseBoolean(env.getOrDefault(key, Boolean.toString(fallback)));
    }

    private static int parseInt(Map<String, String> env, String key, int fallback) {
        try {
            return Integer.parseInt(env.getOrDefault(key, Integer.toString(fallback)));
        } catch (NumberFormatException ignored) {
            return fallback;
        }
    }

    private static long parseLong(Map<String, String> env, String key, long fallback) {
        try {
            return Long.parseLong(env.getOrDefault(key, Long.toString(fallback)));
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
