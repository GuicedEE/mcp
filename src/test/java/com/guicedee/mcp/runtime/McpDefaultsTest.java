// SPDX-License-Identifier: Apache-2.0
package com.guicedee.mcp.runtime;

import com.guicedee.client.Environment;
import com.guicedee.client.annotations.EnvironmentProperty;
import com.guicedee.client.annotations.McpDefaults;
import org.junit.jupiter.api.Test;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class McpDefaultsTest {
    @McpDefaults(httpPort = "1234", transportMode = "dual", statefulSessions = "false",
            httpAllowedHosts = "TEST_HOSTS", sessionTtlSeconds = "${TEST_MCP_TTL:-72}")
    @EnvironmentProperty(name = "TEST_HOSTS", value = "First, Second")
    static class App {}

    @Test
    void resolvesApplicationDefaultsAndRespectsExternalOverrides() {
        String key = "MCP_HTTP_PORT";
        String original = System.getProperty(key);
        try {
            Environment.configureApplication(App.class);
            var config = McpConfig.fromCurrentEnvironment();
            assertEquals(Set.of("first", "second"), config.allowedHosts());
            assertEquals(72, config.sessionTtlSeconds());
            assertTrue(config.enableStdio());
            assertFalse(config.statefulSessions());
            assertEquals(0, config.httpPort()); // Surefire process environment
            System.setProperty(key, "12345");
            assertEquals(12345, McpConfig.fromCurrentEnvironment().httpPort());
            assertEquals(8080, McpConfig.fromEnvironment(Map.of()).httpPort());
        } finally {
            if (original == null) System.clearProperty(key);
            else System.setProperty(key, original);
            Environment.configureApplication(McpDefaultsTest.class);
        }
    }
}
