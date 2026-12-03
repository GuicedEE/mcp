package com.guicedee.mcp.runtime;

import com.guicedee.client.services.lifecycle.IGuicePreDestroy;

public final class McpPreDestroy implements IGuicePreDestroy<McpPreDestroy> {
    @Override
    public void onDestroy() {
        RuntimeHolder.getRequired().stop();
        RuntimeHolder.clear();
    }
}
