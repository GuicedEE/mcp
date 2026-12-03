# Stage 3 Implementation Plan

## Build and Module Plan

Single JPMS module with strict package boundaries for phase one:

- `com.guicedee.mcp.runtime`
- `com.guicedee.mcp.protocol`
- `com.guicedee.mcp.capabilities`
- `com.guicedee.mcp.transport.http`
- `com.guicedee.mcp.transport.stdio`
- `com.guicedee.mcp.security`
- `com.guicedee.mcp.logging`

Compatibility lifecycle interfaces are implemented for GuicedEE lifecycle mapping under:

- `com.guicedee.client.services.interfaces`
- `com.guicedee.client.services.lifecycle`
- `com.guicedee.vertx.web.spi`

## Ordered Slices

1. Protocol core
- JSON parser and validator
- handshake gate
- utility methods
- error mapping

2. Capability surface
- deterministic registries
- schema validation
- tool resource prompt completion handlers

3. Transports
- stdio adapter
- streamable HTTP adapter on `/mcp`

4. Safety and operations hardening
- host origin rate controls
- redaction-safe errors and logs
- lifecycle shutdown draining

5. Verification and CI
- test suites from `docs/test-strategy.md`
- GitHub Actions Maven test workflow

## Build Wiring

- Maven compiler release set to Java 25.
- JPMS enabled with `module-info.java`.
- Log4j2 configured for structured logs.

## Environment Plan

- `.env.example` documents required runtime variables.
- Runtime supports explicit transport mode, session mode, protocol target, limits, and allowlists.

## Risk and Mitigation

- Risk: open-access abuse spikes
  - Mitigation: host allowlist plus method rate limits
- Risk: session mismatch in stateful mode
  - Mitigation: explicit session id checks and clear errors
- Risk: future protocol revision drift
  - Mitigation: revision pinning and targeted compatibility tests
