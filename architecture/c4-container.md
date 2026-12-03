# C4 Container

```mermaid
flowchart TB
    subgraph platform[GuicedEE MCP Deployment]
      http[Streamable HTTP Adapter]
      stdio[Stdio Adapter]
      protocol[JSON RPC Protocol Engine]
      caps[Capability Registry]
      safety[Safety and Rate Controls]
      sessions[Session Store]
      diag[Structured Logging]
    end

    client[Remote MCP Client] --> http
    local[Local Desktop Client] --> stdio
    http --> safety
    stdio --> protocol
    safety --> protocol
    protocol --> caps
    protocol --> sessions
    caps --> protocol
    protocol --> diag
```

## Containers

- Streamable HTTP adapter serves `/mcp` for `POST`, optional SSE `GET`, and `DELETE`.
- Stdio adapter serves newline-delimited JSON-RPC for local tooling.
- Protocol engine enforces handshake gating, JSON-RPC correctness, and method routing.
- Capability registry exposes tools, resources, prompts, and completion.
- Safety controls perform host and origin checks plus rate limits.
- Session store tracks handshake state and session expiry.
