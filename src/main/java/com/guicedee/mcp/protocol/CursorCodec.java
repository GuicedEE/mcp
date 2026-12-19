// SPDX-License-Identifier: Apache-2.0
package com.guicedee.mcp.protocol;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Base64;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

public final class CursorCodec {
    private static final String ALGORITHM = "HmacSHA256";

    private final String secret;

    public CursorCodec(String secret) {
        this.secret = secret;
    }

    public String encode(String scope, int offset, long expiresEpochSeconds) {
        String payload = scope + "|" + offset + "|" + expiresEpochSeconds;
        String signature = sign(payload);
        String token = payload + "|" + signature;
        return Base64.getUrlEncoder().withoutPadding().encodeToString(token.getBytes(StandardCharsets.UTF_8));
    }

    public DecodedCursor decode(String token, String expectedScope) {
        String decoded;
        try {
            decoded = new String(Base64.getUrlDecoder().decode(token), StandardCharsets.UTF_8);
        } catch (IllegalArgumentException ex) {
            throw new JsonRpcException(JsonRpcErrorCodes.INVALID_PARAMS, "Invalid params", java.util.Map.of("cursor", "malformed"));
        }

        String[] parts = decoded.split("\\|", 4);
        if (parts.length != 4) {
            throw new JsonRpcException(JsonRpcErrorCodes.INVALID_PARAMS, "Invalid params", java.util.Map.of("cursor", "format"));
        }

        String scope = parts[0];
        int offset;
        long expires;
        try {
            offset = Integer.parseInt(parts[1]);
            expires = Long.parseLong(parts[2]);
        } catch (NumberFormatException ex) {
            throw new JsonRpcException(JsonRpcErrorCodes.INVALID_PARAMS, "Invalid params", java.util.Map.of("cursor", "numeric"));
        }

        String signature = parts[3];
        String payload = scope + "|" + offset + "|" + expires;
        if (!signature.equals(sign(payload))) {
            throw new JsonRpcException(JsonRpcErrorCodes.INVALID_PARAMS, "Invalid params", java.util.Map.of("cursor", "signature"));
        }

        if (!scope.equals(expectedScope)) {
            throw new JsonRpcException(JsonRpcErrorCodes.INVALID_PARAMS, "Invalid params", java.util.Map.of("cursor", "scope"));
        }

        if (Instant.now().getEpochSecond() > expires) {
            throw new JsonRpcException(JsonRpcErrorCodes.INVALID_PARAMS, "Invalid params", java.util.Map.of("cursor", "expired"));
        }

        return new DecodedCursor(scope, offset, expires);
    }

    private String sign(String payload) {
        try {
            Mac mac = Mac.getInstance(ALGORITHM);
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), ALGORITHM));
            byte[] digest = mac.doFinal(payload.getBytes(StandardCharsets.UTF_8));
            return Base64.getUrlEncoder().withoutPadding().encodeToString(digest);
        } catch (Exception ex) {
            throw new JsonRpcException(JsonRpcErrorCodes.INTERNAL_ERROR, "Internal error", java.util.Map.of("reason", "cursor-signing"));
        }
    }

    public record DecodedCursor(String scope, int offset, long expiresEpochSeconds) {
    }
}
