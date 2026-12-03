package com.guicedee.mcp.runtime;

import com.guicedee.client.services.lifecycle.IGuicePostStartup;
import com.guicedee.client.services.lifecycle.IGuicePreDestroy;
import com.guicedee.client.services.lifecycle.IGuicePreStartup;
import com.guicedee.client.services.lifecycle.IGuiceModule;
import com.guicedee.vertx.web.spi.VertxRouterConfigurator;
import java.util.ServiceLoader;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

class ModuleWiringTest {
    @Test
    void serviceProvidersAreDiscoverable() {
        Assertions.assertTrue(ServiceLoader.load(IGuiceModule.class).findFirst().isPresent());
        Assertions.assertTrue(ServiceLoader.load(IGuicePreStartup.class).findFirst().isPresent());
        Assertions.assertTrue(ServiceLoader.load(IGuicePostStartup.class).findFirst().isPresent());
        Assertions.assertTrue(ServiceLoader.load(IGuicePreDestroy.class).findFirst().isPresent());
        Assertions.assertTrue(ServiceLoader.load(VertxRouterConfigurator.class).findFirst().isPresent());
    }
}
