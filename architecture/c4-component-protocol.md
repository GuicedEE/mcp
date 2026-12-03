# C4 Component Protocol Core

```mermaid
flowchart LR
    parser[Json Parser]
    validator[Json Rpc Validator]
    handshake[Handshake Gate]
    router[Method Router]
    errors[Error Mapper]
    response[Response Builder]

    parser --> validator
    validator --> handshake
    handshake --> router
    router --> response
    validator --> errors
    handshake --> errors
    router --> errors
    errors --> response
```

## Critical Responsibilities

- Parser and validator guarantee JSON-RPC 2.0 envelope correctness.
- Handshake gate blocks capability calls before `notifications/initialized`.
- Router dispatches to capability handlers and utility methods such as `ping`.
- Error mapper emits deterministic JSON-RPC error objects with redacted data.
