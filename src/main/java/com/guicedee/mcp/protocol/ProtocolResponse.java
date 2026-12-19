// SPDX-License-Identifier: Apache-2.0
package com.guicedee.mcp.protocol;

import tools.jackson.databind.JsonNode;
import org.jspecify.annotations.Nullable;

public record ProtocolResponse(int statusCode, @Nullable JsonNode responseBody, @Nullable String sessionIdHeader) {
    public static ProtocolResponse of(int statusCode, JsonNode responseBody, @Nullable String sessionIdHeader) {
        return new ProtocolResponse(statusCode, responseBody, sessionIdHeader);
    }

    public static ProtocolResponse notificationAccepted() {
        return new ProtocolResponse(202, null, null);
    }
}
