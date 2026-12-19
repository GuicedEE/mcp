// SPDX-License-Identifier: Apache-2.0
package com.guicedee.mcp.runtime;

import com.guicedee.client.services.lifecycle.IGuicePreStartup;
import io.vertx.core.Future;
import java.util.List;

public final class McpPreStartup implements IGuicePreStartup<McpPreStartup> {
    @Override
    public List<Future<Boolean>> onStartup() {
        RuntimeHolder.getOrCreate();
        return List.of(Future.succeededFuture(Boolean.TRUE));
    }
}
