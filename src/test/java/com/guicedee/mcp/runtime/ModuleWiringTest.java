// SPDX-License-Identifier: Apache-2.0
package com.guicedee.mcp.runtime;

import com.guicedee.client.services.lifecycle.IGuiceModule;
import com.guicedee.client.services.lifecycle.IGuicePostStartup;
import com.guicedee.client.services.lifecycle.IGuicePreDestroy;
import com.guicedee.client.services.lifecycle.IGuicePreStartup;
import com.guicedee.vertx.web.spi.VertxRouterConfigurator;
import java.util.Set;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/** The module declares every lifecycle provider; read from the descriptor so the test needs no {@code uses}. */
class ModuleWiringTest {
    private static Set<String> providers(Class<?> service) {
        var module = McpRuntime.class.getModule();
        Assertions.assertTrue(module.isNamed(), "the tests must run on the module path");
        return module.getDescriptor().provides().stream()
                .filter(provides -> provides.service().equals(service.getName()))
                .flatMap(provides -> provides.providers().stream())
                .collect(java.util.stream.Collectors.toSet());
    }

    @Test
    void serviceProvidersAreDiscoverable() {
        Assertions.assertEquals(Set.of("com.guicedee.mcp.runtime.McpServerModule"), providers(IGuiceModule.class));
        Assertions.assertEquals(Set.of("com.guicedee.mcp.runtime.McpPreStartup"), providers(IGuicePreStartup.class));
        Assertions.assertEquals(Set.of("com.guicedee.mcp.runtime.McpPostStartup"), providers(IGuicePostStartup.class));
        Assertions.assertEquals(Set.of("com.guicedee.mcp.runtime.McpPreDestroy"), providers(IGuicePreDestroy.class));
        Assertions.assertEquals(
                Set.of("com.guicedee.mcp.transport.http.McpRouterConfigurator"), providers(VertxRouterConfigurator.class));
    }
}
