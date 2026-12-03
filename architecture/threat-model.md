# Threat Model

## Trust Boundaries

- Internet callers to edge proxy.
- Edge proxy to application transport adapters.
- Protocol layer to capability handlers.
- Runtime logs to operational sink.

## Key Threats and Controls

- Malformed JSON-RPC payload flood
  - Control: request size limits, parser failures mapped to stable errors, coarse rate limits.
- Capability abuse via anonymous access
  - Control: handshake gating, per method rate limits, bounded completion outputs, strict schema validation.
- Header spoofing and host confusion
  - Control: host allowlist checks and optional origin validation.
- Secret leakage in responses or logs
  - Control: redact sensitive values in error payloads and structured logs.
- Session fixation or replay
  - Control: random session identifiers, TTL expiry, and explicit `DELETE /mcp` termination.

## Residual Risks

- Open-access traffic can still create load spikes; capacity controls and canary rollout gates are mandatory.
- Stateful sessions require careful horizontal scaling strategy if multi-node routing is introduced.
