// SPDX-License-Identifier: Apache-2.0
package com.guicedee.mcp.protocol;

public final class JsonRpcException extends RuntimeException {
    private final int code;
    private final Object data;

    public JsonRpcException(int code, String message, Object data) {
        super(message);
        this.code = code;
        this.data = data;
    }

    public int code() {
        return code;
    }

    public Object data() {
        return data;
    }
}
