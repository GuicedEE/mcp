# Project Rules GuicedEE MCP

This file defines project-specific rules for the GuicedEE MCP server.

## Scope

- Repository role: host project consuming the `rules/` submodule.
- Runtime target: `https://mcp.guicedee.com/mcp`.
- Protocol target: MCP revision `2025-11-25`.
- Change policy: forward-only updates.

## Stage Workflow

- Documentation-first stage gates are mandatory.
- Stage approvals for this project are optional.
- If no response is received after one reminder, continue with documented defaults.
- Junie sessions auto-approve stage gates.

## Selected Stack

- Java 25 LTS
  - `rules/generative/language/java/java-25.rules.md`
  - `rules/generative/language/java/build-tooling.md`
- Maven build
- Vert.x 5
  - `rules/generative/backend/vertx/README.md`
- GuicedEE Core Client Web topics
  - `rules/generative/backend/guicedee/README.md`
  - `rules/generative/backend/guicedee/client/README.md`
  - `rules/generative/backend/guicedee/web/README.md`
  - `rules/generative/backend/guicedee/vertx/README.md`
- Fluent API strategy
  - CRTP is mandatory
  - `rules/generative/backend/fluent-api/crtp.rules.md`
  - Builder pattern is not used in this project
- Structural topics
  - Logging: `rules/generative/backend/logging/README.md`
  - JSpecify: `rules/generative/backend/jspecify/README.md`

## Architecture Source of Truth

- `architecture/README.md`
- `architecture/architecture-lifecycle.rules.md`
- `architecture/protocol-baseline.rules.md`
- `architecture/capabilities.rules.md`
- `architecture/transport-stdio.rules.md`
- `architecture/transport-streamable-http.rules.md`
- `architecture/security-authz.rules.md`
- `architecture/observability-operations.rules.md`
- `architecture/deployment.rules.md`
- `architecture/testing-conformance.rules.md`
- `architecture/module-info.rules.md`
- `architecture/GLOSSARY.md`

## Capability and Transport Contract Rules

- Implement and test: `initialize`, `notifications/initialized`, `ping`.
- Enforce JSON-RPC 2.0 envelopes for single and batch requests.
- Expose and test:
  - `tools/list`, `tools/call`
  - `resources/list`, `resources/templates/list`, `resources/read`
  - `prompts/list`, `prompts/get`
  - `completion/complete`
- Transport requirements:
  - Stdio newline-delimited JSON-RPC with strict stdout protocol and stderr logs separation.
  - Streamable HTTP on `/mcp` with `POST`, optional SSE `GET`, `DELETE` for stateful session cleanup.

## Security and Runtime Operations

- Open-access runtime posture with handshake gating.
- Host and optional origin allowlist checks.
- Coarse per client and per method rate limits.
- Strict input schema validation for tool and prompt arguments.
- Redact secrets in logs and errors.
- Do not add telemetry stack metrics tracing exporters or health endpoints unless explicitly requested.

## JPMS and SPI Rules

- Provide module descriptor and service registration with `module-info.java` plus `META-INF/services`.
- Wire lifecycle hooks:
  - `IGuicePreStartup`
  - `IGuicePostStartup`
  - `IGuicePreDestroy`
- Use minimal exports and avoid cyclic module boundaries.

## Environment and CI

- Maintain `.env.example` using `rules/generative/platform/secrets-config/env-variables.md` guidance.
- Keep CI pipeline with conformance and transport tests.
- Declare required secrets in CI documentation when needed.

## Project Artifact Loop

- `PACT.md`
- `GLOSSARY.md`
- `RULES.md`
- `GUIDES.md`
- `IMPLEMENTATION.md`
- `docs/PROMPT_REFERENCE.md`
