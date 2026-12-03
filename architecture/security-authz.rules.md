# Open Access and Safety Rules - GuicedEE MCP Server

Purpose: define the runtime safety baseline for a public, unauthenticated MCP endpoint.

## Access baseline
- Operate `https://mcp.guicedee.com/mcp` in open-access mode (no required login).
- Do not require bearer tokens, API keys, or per-user identity for baseline capability calls.
- Keep protocol gating in place: only allow capability calls after handshake completion.

## Capability exposure model
- Publish one global capability surface for all callers.
- Do not implement per-principal or per-tenant authorization in open mode.
- Guard experimental or high-cost capabilities with explicit feature flags.

## Input and output safety
- Validate all tool/resource/prompt inputs with JSON Schema before execution.
- Enforce strict URI and template argument validation to prevent traversal and injection paths.
- Sanitize tool outputs before returning them to callers.
- Redact secrets, credentials, and internal topology in error payloads.

## HTTP transport safeguards
- Validate `Host` and optionally `Origin` headers to reduce abuse and misrouting risk.
- Enforce HTTPS at the edge.
- Apply coarse rate/concurrency limits by IP, session, and method to preserve availability.
- Keep CORS policy aligned with intended client usage; avoid permissive wildcards unless explicitly required.

## Session handling in open mode
- Support `Mcp-Session-Id` for stateful session continuity without identity binding.
- Expire inactive sessions with short, explicit TTL windows.
- In stateless mode, keep handlers idempotent and independent of prior caller identity.

## Secret management
- Load any downstream integration credentials from environment variables or secret stores.
- Fail startup if required secrets for enabled integrations are missing or malformed.
- Never commit operational secrets to source control.

## Incident response and audits
- Emit audit events for throttling, malformed payload spikes, and sensitive tool execution.
- Preserve request/session correlation ids in audit logs.
- Keep incident playbooks for abusive traffic spikes and emergency feature-flag shutdowns.

See also: `../../../platform/secrets-config/env-variables.md`, `./observability-operations.rules.md`, `./deployment.rules.md`.
