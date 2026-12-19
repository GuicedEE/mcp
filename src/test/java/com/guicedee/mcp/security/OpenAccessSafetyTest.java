// SPDX-License-Identifier: Apache-2.0
package com.guicedee.mcp.security;

import com.guicedee.mcp.runtime.McpConfig;
import java.time.Clock;
import java.util.Map;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

class OpenAccessSafetyTest {
    @Test
    void hostOriginAndRateControlsAreApplied() {
        McpConfig config = McpConfig.fromEnvironment(Map.of(
                "MCP_HTTP_ALLOWED_HOSTS", "localhost,mcp.guicedee.com",
                "MCP_HTTP_ALLOWED_ORIGINS", "https://ide.example.com",
                "MCP_RATE_LIMIT_PER_MINUTE", "3"
        ));

        SafetyPolicy policy = new SafetyPolicy(config, new RateLimiter(Clock.systemUTC()));

        Assertions.assertNull(policy.validateHeaders("localhost:8080", "https://ide.example.com"));
        Assertions.assertEquals("host-not-allowed", policy.validateHeaders("evil.example.com", "https://ide.example.com"));
        Assertions.assertEquals("origin-not-allowed", policy.validateHeaders("localhost:8080", "https://bad.example.com"));

        Assertions.assertTrue(policy.allowRequest("127.0.0.1", "tools/list"));
        Assertions.assertTrue(policy.allowRequest("127.0.0.1", "tools/list"));
        Assertions.assertTrue(policy.allowRequest("127.0.0.1", "tools/list"));
        Assertions.assertFalse(policy.allowRequest("127.0.0.1", "tools/list"));
    }
}
