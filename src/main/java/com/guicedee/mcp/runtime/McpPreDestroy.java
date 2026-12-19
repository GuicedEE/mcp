// SPDX-License-Identifier: Apache-2.0
package com.guicedee.mcp.runtime;

import com.guicedee.client.services.lifecycle.IGuicePreDestroy;

public final class McpPreDestroy implements IGuicePreDestroy<McpPreDestroy> {
    @Override
    public void onDestroy() {
        // Take the runtime first so a failing stop can never leave this generation's runtime behind for the next.
        McpRuntime runtime = RuntimeHolder.take();
        if (runtime != null) {
            runtime.stop();
        }
    }
}
