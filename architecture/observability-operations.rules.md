# Runtime Diagnostics Rules - GuicedEE MCP Server (No Telemetry)

Purpose: keep MCP runtime behavior operable without observability/telemetry stacks.

## Diagnostics baseline
- Do not implement metrics exporters, tracing pipelines, or telemetry shipping.
- Do not add OpenTelemetry, Micrometer, Prometheus, or external APM dependencies unless explicitly requested.
- Keep runtime diagnostics local to process logs and CI validation outputs.

## Logging
- Log in structured JSON with stable keys:
  - `requestId`, `sessionId`, `clientIp`, `method`, `durationMs`, `outcome`.
- Keep protocol payload logging opt-in and redact by default.
- Route all logs through stderr for stdio mode and centralized appenders for HTTP mode.
- Keep log levels static from startup configuration; do not require runtime log-level mutation APIs.

## Health and readiness policy
- Do not add dedicated health/readiness HTTP endpoints for this project by default.
- Treat successful MCP handshake and request processing as the primary runtime readiness signal.
- If a deployment platform later requires probes, add them only as an explicit follow-up requirement.

## Operational runbooks
- Define runbooks for:
  - handshake failures,
  - stream disconnect spikes,
  - elevated tool timeout rates,
  - abusive-traffic spike scenarios.
- Include per-runbook rollback and temporary mitigation steps.

## Release checks
- Validate protocol conformance, open-access safety, and load behavior before release.
- Publish release evidence through CI artifacts and test outputs (no telemetry dashboards required).

See also: `./deployment.rules.md`, `./testing-conformance.rules.md`, `./security-authz.rules.md`.
