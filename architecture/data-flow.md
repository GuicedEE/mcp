# Data Flow

```mermaid
flowchart LR
    req[Client JSON RPC Request] --> ingress[Transport Ingress]
    ingress --> parse[Parse and Validate]
    parse --> gate[Handshake Gate]
    gate --> dispatch[Capability Dispatch]
    dispatch --> exec[Handler Execution]
    exec --> redact[Redaction and Error Mapping]
    redact --> out[JSON RPC Response]
    dispatch --> audit[Structured Audit Event]
    audit --> logs[Log Sink]
```

## Data Boundaries

- Untrusted input boundary: transport ingress.
- Trusted execution boundary: capability handlers after validation.
- Redaction boundary: error and log serialization.
