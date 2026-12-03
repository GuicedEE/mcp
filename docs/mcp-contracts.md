# MCP Contracts and Design Validation

## Protocol Envelope

- Request object fields:
  - `jsonrpc`: must be `2.0`
  - `method`: non-empty string
  - `params`: object or omitted
  - `id`: string, number, or null for notifications
- Response object fields:
  - `jsonrpc`: `2.0`
  - `id`: mirrors request id
  - either `result` or `error`

## Handshake Contract

### initialize

Input sketch:

```json
{
  "protocolVersion": "2025-11-25",
  "clientInfo": {
    "name": "example-client",
    "version": "1.0.0"
  }
}
```

Output sketch:

```json
{
  "protocolVersion": "2025-11-25",
  "serverInfo": {
    "name": "guicedee-mcp",
    "version": "0.1.0"
  },
  "capabilities": {
    "tools": {"listChanged": false},
    "resources": {"listChanged": false, "subscribe": false},
    "prompts": {"listChanged": false},
    "completion": {}
  }
}
```

### notifications/initialized

- No response body.
- Marks session ready for capability methods.

## Capability Contracts

### tools/list

Returns deterministic tool metadata:

- `name`
- `description`
- `inputSchema`
- optional `outputSchema`

### tools/call

Input sketch:

```json
{
  "name": "echo",
  "arguments": {"message": "hello"}
}
```

Output sketch:

```json
{
  "content": [{"type": "text", "text": "hello"}],
  "isError": false
}
```

### resources/list

Input supports optional pagination:

```json
{"cursor": "opaque-token", "limit": 20}
```

Output sketch:

```json
{
  "resources": [{"uri": "mcp://server/info", "name": "server-info", "mimeType": "text/plain"}],
  "nextCursor": null
}
```

### resources/templates/list

Returns template catalog:

```json
{
  "resourceTemplates": [{"uriTemplate": "mcp://docs/{name}", "name": "docs-by-name"}]
}
```

### resources/read

Input:

```json
{"uri": "mcp://server/info"}
```

Output:

```json
{
  "contents": [{"uri": "mcp://server/info", "mimeType": "text/plain", "text": "..."}]
}
```

### prompts/list and prompts/get

- `prompts/list` returns prompt metadata and argument descriptions.
- `prompts/get` validates arguments and returns prompt messages.

### completion/complete

Input sketch:

```json
{
  "ref": {"type": "prompt", "name": "summarize"},
  "argument": {"name": "tone", "value": "con"}
}
```

Output sketch:

```json
{
  "completion": {
    "values": ["concise", "conversational"],
    "total": 2,
    "hasMore": false
  }
}
```

## Error Model

- Parse error: `-32700`
- Invalid request: `-32600`
- Method not found: `-32601`
- Invalid params: `-32602`
- Internal error: `-32603`
- Request cancelled: `-32800`
- Handshake not complete: server-specific `-32002`
- Rate limited: server-specific `-32029`

Error `data` objects include machine-readable fields and are redacted.
