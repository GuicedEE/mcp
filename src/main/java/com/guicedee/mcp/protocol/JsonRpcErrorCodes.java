// SPDX-License-Identifier: Apache-2.0
package com.guicedee.mcp.protocol;

public final class JsonRpcErrorCodes {
    public static final int PARSE_ERROR = -32700;
    public static final int INVALID_REQUEST = -32600;
    public static final int METHOD_NOT_FOUND = -32601;
    public static final int INVALID_PARAMS = -32602;
    public static final int INTERNAL_ERROR = -32603;
    public static final int REQUEST_CANCELLED = -32800;
    public static final int HANDSHAKE_NOT_COMPLETE = -32002;
    public static final int RATE_LIMITED = -32029;

    private JsonRpcErrorCodes() {
    }
}
