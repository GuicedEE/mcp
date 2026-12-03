# Testing and Conformance Rules - GuicedEE MCP Server

Purpose: define the minimum verification bar for protocol correctness and production safety.

## Protocol conformance tests
- Validate handshake flow:
  - `initialize` success and negotiated revision,
  - `notifications/initialized` gating,
  - rejection of pre-handshake capability calls.
- Validate JSON-RPC behavior:
  - parse errors, invalid requests, method-not-found, invalid params, internal errors,
  - single and batch request handling,
  - request id preservation.
- Validate utility flows (`ping`, cancellation, progress signaling when supported).

## Capability tests
- Tools:
  - `tools/list` stability and schema validity,
  - `tools/call` success/failure paths, timeout and cancellation behavior.
- Resources:
  - `resources/list`, `resources/templates/list`, `resources/read`,
  - list-changed and updated notifications.
- Prompts and completions:
  - `prompts/list`, `prompts/get`, `completion/complete`,
  - argument validation and deterministic ordering checks.

## Transport tests
- Stdio:
  - framing correctness, stderr/stdout separation, graceful shutdown.
- Streamable HTTP:
  - `POST` request/response behavior,
  - SSE stream behavior for `GET`,
  - session lifecycle with `Mcp-Session-Id`,
  - `DELETE` session termination behavior when stateful mode is active.

## Open-access safety tests
- Validate unauthenticated access succeeds for declared capabilities after handshake completion.
- Validate handshake gating still blocks pre-initialization capability calls.
- Rate-limit and abuse-control behavior under attack-like traffic.
- Secret redaction checks for logs and error payloads.

## Load and resilience tests
- Run sustained load at expected and peak concurrency.
- Inject downstream faults and verify graceful degradation.
- Verify event-loop utilization remains within safe bounds under load.

## CI gate policy
- Block merges/releases on failing conformance, safety, or load gates.
- Publish test artifacts and pass/fail trends for regression tracking.

See also: `./protocol-baseline.rules.md`, `./capabilities.rules.md`, `./deployment.rules.md`, `../../../platform/testing/README.md`.
