// SPDX-License-Identifier: Apache-2.0
module com.guicedee.mcp.server {
    requires com.guicedee.client;
    requires com.guicedee.vertx.web;
    requires transitive tools.jackson.core;
    requires tools.jackson.databind;
    requires io.vertx.core;
    requires io.vertx.web;
    requires java.net.http;
    requires org.apache.logging.log4j;
    requires static org.jspecify;

    exports com.guicedee.mcp.runtime;
    exports com.guicedee.mcp.protocol;
    exports com.guicedee.mcp.capabilities;
    exports com.guicedee.mcp.transport.http;
    exports com.guicedee.mcp.transport.stdio;
    exports com.guicedee.mcp.security;
    exports com.guicedee.mcp.logging;

    uses com.guicedee.vertx.web.spi.VertxRouterConfigurator;

    provides com.guicedee.vertx.web.spi.VertxRouterConfigurator
        with com.guicedee.mcp.transport.http.McpRouterConfigurator;
    provides com.guicedee.client.services.lifecycle.IGuiceModule
        with com.guicedee.mcp.runtime.McpServerModule;
    provides com.guicedee.client.services.lifecycle.IGuicePreStartup
        with com.guicedee.mcp.runtime.McpPreStartup;
    provides com.guicedee.client.services.lifecycle.IGuicePostStartup
        with com.guicedee.mcp.runtime.McpPostStartup;
    provides com.guicedee.client.services.lifecycle.IGuicePreDestroy
        with com.guicedee.mcp.runtime.McpPreDestroy;
}
