// SPDX-License-Identifier: Apache-2.0
package com.guicedee.mcp.runtime;

import com.guicedee.client.services.lifecycle.IGuiceModule;
import com.google.inject.Binder;

public final class McpServerModule implements IGuiceModule<McpServerModule> {
    @Override
    public void configure(Binder binder) {
        // Module exists to anchor SPI discovery; runtime wiring is performed by lifecycle hooks.
    }
}
