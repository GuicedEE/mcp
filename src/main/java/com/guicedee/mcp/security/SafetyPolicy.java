// SPDX-License-Identifier: Apache-2.0
package com.guicedee.mcp.security;

import com.guicedee.mcp.runtime.McpConfig;
import java.util.Locale;
import java.util.Set;
import org.jspecify.annotations.Nullable;

public final class SafetyPolicy {
    private final Set<String> allowedHosts;
    private final Set<String> allowedOrigins;
    private final RateLimiter rateLimiter;
    private final int rateLimitPerMinute;

    public SafetyPolicy(McpConfig config, RateLimiter rateLimiter) {
        this.allowedHosts = config.allowedHosts();
        this.allowedOrigins = config.allowedOrigins();
        this.rateLimiter = rateLimiter;
        this.rateLimitPerMinute = config.rateLimitPerMinute();
    }

    public @Nullable String validateHeaders(@Nullable String hostHeader, @Nullable String originHeader) {
        if (!allowedHosts.isEmpty()) {
            String normalizedHost = normalizeHost(hostHeader);
            if (normalizedHost.isBlank() || !allowedHosts.contains(normalizedHost)) {
                return "host-not-allowed";
            }
        }

        if (!allowedOrigins.isEmpty() && originHeader != null && !originHeader.isBlank()) {
            String normalizedOrigin = originHeader.trim().toLowerCase(Locale.ROOT);
            if (!allowedOrigins.contains(normalizedOrigin)) {
                return "origin-not-allowed";
            }
        }

        return null;
    }

    public boolean allowRequest(String clientId, String method) {
        return rateLimiter.allow(clientId + ":" + method, rateLimitPerMinute);
    }

    private String normalizeHost(@Nullable String hostHeader) {
        if (hostHeader == null) {
            return "";
        }
        String value = hostHeader.trim().toLowerCase(Locale.ROOT);
        int colonIndex = value.indexOf(':');
        if (colonIndex > -1) {
            value = value.substring(0, colonIndex);
        }
        return value;
    }
}
