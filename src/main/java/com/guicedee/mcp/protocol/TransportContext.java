// SPDX-License-Identifier: Apache-2.0
package com.guicedee.mcp.protocol;

import org.jspecify.annotations.Nullable;

public record TransportContext(TransportKind transportKind, String clientId, @Nullable String sessionId) {
}
