# C4 Context

```mermaid
flowchart LR
    user[External MCP Client]
    aiide[AI IDE Hosts]
    edge[Edge TLS Proxy]
    mcp[GuicedEE MCP Service]
    rules[Rules Repository Submodule]
    logs[Central Log Sink]

    user --> edge
    aiide --> edge
    edge --> mcp
    mcp --> logs
    mcp --> rules
```

## Notes

- All internet traffic enters through edge TLS before app dispatch.
- The server is open-access but still enforces handshake and safety controls.
- Rules content remains a development-time source of truth and is not exposed directly as unauthenticated runtime internals.
