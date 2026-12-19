// SPDX-License-Identifier: Apache-2.0
package com.guicedee.mcp.runtime;

import java.util.concurrent.atomic.AtomicReference;

final class RuntimeHolder {
    private static final AtomicReference<McpRuntime> RUNTIME = new AtomicReference<>();

    private RuntimeHolder() {
    }

    static McpRuntime getOrCreate() {
        return RUNTIME.updateAndGet(existing -> existing != null ? existing : new McpRuntime(McpConfig.fromCurrentEnvironment()));
    }

    static McpRuntime getRequired() {
        McpRuntime runtime = RUNTIME.get();
        if (runtime == null) {
            throw new IllegalStateException("Runtime has not been initialized");
        }
        return runtime;
    }

    /** Removes and returns the current runtime, or {@code null} when none was created. */
    static McpRuntime take() {
        return RUNTIME.getAndSet(null);
    }

    static void clear() {
        RUNTIME.set(null);
    }
}
