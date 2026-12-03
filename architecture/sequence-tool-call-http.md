# Sequence Tool Call HTTP

```mermaid
sequenceDiagram
    participant Client
    participant Edge
    participant Safety
    participant Protocol
    participant ToolRegistry
    participant Logger

    Client->>Edge: POST /mcp tools/call
    Edge->>Safety: Host origin and rate checks
    Safety-->>Edge: Allow
    Edge->>Protocol: Route JSON RPC request
    Protocol->>ToolRegistry: Validate schema and execute tool
    ToolRegistry-->>Protocol: Tool result
    Protocol->>Logger: Structured request log
    Protocol-->>Edge: JSON RPC result
    Edge-->>Client: 200 application/json
```

## Guarded Path

- If rate limit is exceeded, safety returns a throttled error and protocol execution is skipped.
