# Test Strategy and Acceptance Criteria

## Test Suites

- `ProtocolConformanceTest`
  - initialize handshake success
  - pre-handshake capability rejection
  - ping support
  - single and batch handling
  - id preservation
  - JSON-RPC error mapping
- `CapabilitiesContractTest`
  - tools list and call validation
  - resources list templates read behavior
  - prompts list get behavior
  - completion deterministic bounded output
- `HttpTransportTest`
  - POST `/mcp`
  - optional SSE `GET /mcp`
  - session `DELETE /mcp`
  - session header handling and 202 notifications
- `StdioTransportTest`
  - newline message framing
  - response lines on stdout
  - malformed line rejection
- `OpenAccessSafetyTest`
  - host and origin checks
  - rate-limit enforcement
  - redaction checks
- `ModuleWiringTest`
  - SPI service discovery through `module-info` and `META-INF/services`

## Acceptance Criteria

- Required methods implemented and pass conformance tests.
- Capability methods are unavailable before handshake completion.
- Streamable HTTP and stdio both pass transport tests.
- Open-access safeguards are validated.
- No telemetry dependencies are introduced.
- Maven test workflow passes in CI.

## Non Goals in This Iteration

- Per-user authentication and tenant authorization.
- External telemetry exporters.
- Persistent session storage beyond in-memory runtime state.
