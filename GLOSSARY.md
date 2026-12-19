# Project Glossary

This glossary is the host index for project terminology.

## Glossary Precedence Policy

- Topic glossaries under `rules/` are authoritative within their own scope.
- The host `GLOSSARY.md` is an index and minimal aggregator.
- When definitions differ, topic glossary definitions override host summaries.
- Keep duplication low; prefer links to topic glossaries.

## Topic Sources

- MCP architecture glossary: `architecture/GLOSSARY.md`
- GuicedEE glossary: `rules/generative/backend/guicedee/GLOSSARY.md`
- Vert.x glossary: `rules/generative/backend/vertx/README.md`
- JSpecify glossary: `rules/generative/backend/jspecify/GLOSSARY.md`
- Fluent API glossary: `rules/generative/backend/fluent-api/GLOSSARY.md`
- Java glossary: `rules/generative/language/java/GLOSSARY.md`

## Enforced Local Terms

- MCP handshake: `initialize` request, server initialize result, then `notifications/initialized`.
- Streamable HTTP: MCP transport on `/mcp` using `POST`, optional SSE `GET`, and `DELETE` for session termination.
- Session header: `Mcp-Session-Id`.
- Open-access mode: unauthenticated capability usage after successful handshake gating.
- CRTP: fluent API style returning `(J) this`; builder pattern is not used for this project.
- JSpecify default: `@NullMarked` package baseline with explicit `@Nullable` only when contractually required.

## Prompt Language Alignment

- WebAwesome mappings are not active in this project scope because WebAwesome is not selected.
- CRTP routing is active: if fluent API generation is needed, generate CRTP setters and avoid `@Builder`.

## Loop Links

- Pact: `PACT.md`
- Rules: `RULES.md`
- Guides: `GUIDES.md`
- Implementation: `IMPLEMENTATION.md`
- Prompt reference: `docs/PROMPT_REFERENCE.md`

## Application configuration

McpDefaults is the application annotation for MCP configuration fallbacks. See the [guide](GUIDES.md#application-configuration).
