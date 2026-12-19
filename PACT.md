---
version: 1.0
date: 2026-02-08
title: GuicedEE MCP Collaboration Pact
project: GuicedEE MCP Server
authors: [GuicedEE Team, AI Assistants]
---

# Human AI Collaboration Pact

This pact defines how the GuicedEE MCP server is designed and delivered in this repository.

## Purpose

- Build a production MCP server for `https://mcp.guicedee.com/mcp` using Java 25, Vert.x 5, and GuicedEE lifecycle conventions.
- Keep documentation and implementation tightly linked so future prompts and changes remain deterministic.

## Working Model

- Documentation-first, stage-gated workflow is mandatory.
- Stage approvals are optional in this project run; when no reply is received after one reminder, continue with documented defaults.
- Junie sessions bypass stage STOP gates and continue automatically with the bypass documented.
- Changes are forward-only and must update all related references in one change set.

## Traceability Loop

- `PACT.md` -> `GLOSSARY.md` -> `RULES.md` -> `GUIDES.md` -> `IMPLEMENTATION.md` -> `architecture/README.md` -> `docs/PROMPT_REFERENCE.md`
- Every major edit must preserve this loop.

## Selected Technical Baseline

- Java 25 LTS with Maven
- Vert.x 5 runtime transports: Streamable HTTP and stdio
- GuicedEE lifecycle mapping (`IGuicePreStartup`, `IGuicePostStartup`, `IGuicePreDestroy`)
- MCP protocol revision target: `2025-11-25`
- Capability surface: tools, resources, prompts, completion
- Logging: Log4j2
- Nullness: JSpecify
- Fluent API strategy: CRTP
- Observability policy: no telemetry stack by default

## Related Artifacts

- `GLOSSARY.md`
- `RULES.md`
- `GUIDES.md`
- `IMPLEMENTATION.md`
- `architecture/README.md`
- `docs/PROMPT_REFERENCE.md`

## Application configuration

Application defaults preserve external MCP configuration precedence. See [terminology](GLOSSARY.md#application-configuration).
