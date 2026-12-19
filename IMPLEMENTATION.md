# Implementation Overview

This document describes the current project implementation layout and traceability.

## Current Structure

- Runtime and lifecycle orchestration under `src/main/java/com/guicedee/mcp/runtime`
- JSON-RPC protocol core under `src/main/java/com/guicedee/mcp/protocol`
- Capability registry and handlers under `src/main/java/com/guicedee/mcp/capabilities`
- Streamable HTTP transport under `src/main/java/com/guicedee/mcp/transport/http`
- Stdio transport under `src/main/java/com/guicedee/mcp/transport/stdio`
- Safety controls under `src/main/java/com/guicedee/mcp/security`
- Log helpers and configuration under `src/main/java/com/guicedee/mcp/logging`
- Lifecycle compatibility interfaces under `src/main/java/com/guicedee/client/services/interfaces` and `src/main/java/com/guicedee/client/services/lifecycle`

## Build and Runtime

- Build tool: Maven
- Java target: 25
- GuicedEE dependency baseline: 2.4.1; Jackson property-name iteration follows the collection API documented in `GUIDES.md`.
- Module descriptor: `src/main/java/module-info.java`
- Service registration: `src/main/resources/META-INF/services/*`

## MCP Architecture Compliance

- `architecture/architecture-lifecycle.rules.md`
  - mapped to runtime lifecycle hooks and startup/shutdown coordinator classes
- `architecture/protocol-baseline.rules.md`
  - mapped to protocol parser, handshake gate, error mapper, and batch processor
- `architecture/capabilities.rules.md`
  - mapped to deterministic registries and strict argument schema validation
- `architecture/transport-stdio.rules.md`
  - mapped to newline stdio adapter and stdout/stderr separation
- `architecture/transport-streamable-http.rules.md`
  - mapped to `/mcp` `POST`, optional SSE `GET`, and `DELETE` session handling
- `architecture/security-authz.rules.md`
  - mapped to host origin checks, rate limits, and redaction controls
- `architecture/observability-operations.rules.md`
  - mapped to Log4j2 structured logs with no telemetry stack
- `architecture/deployment.rules.md`
  - mapped to environment-driven config and CI release gate checks
- `architecture/testing-conformance.rules.md`
  - mapped to protocol, transport, capability, and safety test suites
- `architecture/module-info.rules.md`
  - mapped to JPMS module descriptor and SPI provider registration

## Related Documents

- Pact: `PACT.md`
- Glossary: `GLOSSARY.md`
- Rules: `RULES.md`
- Guides: `GUIDES.md`
- Prompt reference: `docs/PROMPT_REFERENCE.md`
- Implementation plan: `docs/IMPLEMENTATION_PLAN.md`
- Test strategy: `docs/test-strategy.md`

## Application configuration

McpConfig.fromCurrentEnvironment resolves keys through the shared client Environment. The map overload remains isolated. See [rules](RULES.md#environment-and-ci).
