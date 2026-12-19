# Implementation Guides

This guide explains how to apply project rules for the GuicedEE MCP server.

The Maven build consumes GuicedEE 2.4.1 through `guicedee.version`; the MCP server retains its independent 0.1.0-SNAPSHOT version.
The GuicedEE BOM manages Vert.x, Jackson and Log4j dependencies together; local pins must not mix older runtime libraries with the 2.4.1 stack.
Jackson object property names are collections; iterate them with `forEach` when listing prompt arguments or validating object schemas. HTTP parsing catches `JacksonException` to preserve malformed-JSON responses. Compiler Plugin 3.14.1 supports the Java 25 class files used by GuicedEE 2.4.1.

## 1. Start with Architecture Contracts

- Load `architecture/README.md` and every `architecture/*.rules.md` file.
- Confirm endpoint `https://mcp.guicedee.com/mcp` and protocol target `2025-11-25`.
- Validate that design changes are reflected in `architecture/compliance-matrix.md`.

## 2. Protocol Core Guide

- Build a JSON-RPC 2.0 engine that supports both single and batch requests.
- Enforce handshake sequence:
  1. `initialize`
  2. `notifications/initialized`
- Reject capability calls before initialized state is reached.
- Keep error responses stable with redacted `data` payloads.

Reference: `docs/mcp-contracts.md`.

## 3. Capability Surface Guide

- Register tools/resources/prompts/completion at startup.
- Keep catalogs deterministic and sorted.
- Validate tool and prompt arguments against explicit JSON schemas.
- Keep completion responses bounded and deterministic.

Reference: `docs/mcp-contracts.md`.

## 4. Transport Guide

- Streamable HTTP:
  - Implement `/mcp` for `POST`, optional SSE `GET`, and `DELETE`.
  - Support case-insensitive `Mcp-Session-Id` header matching.
- Stdio:
  - Use newline-delimited JSON-RPC messages.
  - Write protocol data only to stdout.
  - Route logs to stderr only.

References: `architecture/transport-streamable-http.rules.md`, `architecture/transport-stdio.rules.md`.

## 5. Lifecycle and JPMS Guide

- Map runtime boot to GuicedEE lifecycle hooks:
  - Pre-startup builds runtime and registries.
  - Post-startup starts active transports.
  - Pre-destroy drains and shuts down resources.
- Keep SPI registration in both `module-info.java` and `META-INF/services`.

References: `architecture/architecture-lifecycle.rules.md`, `architecture/module-info.rules.md`.

## 6. Safety and Operations Guide

- Open mode requires handshake gating plus abuse controls.
- Enforce host and optional origin checks.
- Apply per-client and per-method limits.
- Do not add telemetry exporters or health endpoints by default.
- Use Log4j2 structured logs with request and session correlation fields.

References: `architecture/security-authz.rules.md`, `architecture/observability-operations.rules.md`.

## 7. Testing Guide

- Cover protocol conformance, capability contracts, transport behavior, and safety regressions.
- Run tests in CI and block merges on failing gates.

Reference: `docs/test-strategy.md`.

## Loop Links

- Pact: `PACT.md`
- Glossary: `GLOSSARY.md`
- Rules: `RULES.md`
- Implementation: `IMPLEMENTATION.md`
- Prompt seed: `docs/PROMPT_REFERENCE.md`

## Application configuration

MCP keys resolve from JVM properties, OS environment, .env.local, .env and application defaults in order. Annotation strings accept bare keys and placeholders. See [runtime implementation](IMPLEMENTATION.md#application-configuration).
