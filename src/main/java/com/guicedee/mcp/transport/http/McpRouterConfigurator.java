// SPDX-License-Identifier: Apache-2.0
package com.guicedee.mcp.transport.http;

import com.guicedee.vertx.web.spi.VertxRouterConfigurator;
import io.vertx.ext.web.Router;

public final class McpRouterConfigurator implements VertxRouterConfigurator<McpRouterConfigurator> {
    @Override
    public Router builder(Router router) {
        // Host projects can add additional router hooks via SPI.
        return router;
    }
}
