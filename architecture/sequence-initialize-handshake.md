# Sequence Initialize Handshake

```mermaid
sequenceDiagram
    participant Client
    participant Edge
    participant HttpAdapter
    participant Protocol
    participant SessionStore

    Client->>Edge: POST /mcp initialize
    Edge->>HttpAdapter: Forward request
    HttpAdapter->>Protocol: Handle initialize
    Protocol->>SessionStore: Create session
    SessionStore-->>Protocol: Session id
    Protocol-->>HttpAdapter: Initialize result with capabilities
    HttpAdapter-->>Edge: 200 + Mcp-Session-Id
    Edge-->>Client: Initialize response

    Client->>Edge: POST /mcp notifications/initialized
    Edge->>HttpAdapter: Forward request with session header
    HttpAdapter->>Protocol: Mark session initialized
    Protocol->>SessionStore: Update handshake state
    HttpAdapter-->>Client: 202 Accepted
```

## Failure Path

- Capability calls before initialized state return JSON-RPC method error indicating handshake not complete.
