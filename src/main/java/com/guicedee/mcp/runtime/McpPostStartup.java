// SPDX-License-Identifier: Apache-2.0
package com.guicedee.mcp.runtime;

import com.guicedee.client.services.lifecycle.IGuicePostStartup;
import io.smallrye.mutiny.Uni;
import java.util.List;

public final class McpPostStartup implements IGuicePostStartup<McpPostStartup> {
    @Override
    public List<Uni<Boolean>> postLoad() {
        RuntimeHolder.getRequired().start();
        return List.of(Uni.createFrom().item(Boolean.TRUE));
    }
}
