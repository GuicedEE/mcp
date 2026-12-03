# Dependency and Integration Map

## Runtime Dependencies

- Java 25 runtime
- Vert.x 5 core and web transport stack
- Jackson JSON processing
- Log4j2 logging
- JSpecify nullness annotations
- JUnit 5 for conformance tests

## External Integrations

- Edge TLS proxy in front of `/mcp`
- Mermaid MCP server for documentation workflows: `https://mcp.mermaidchart.com/mcp`
- Hosted MCP endpoint target: `https://mcp.guicedee.com/mcp`

## Internal Integration Contracts

- Transport adapters call protocol engine only through a single dispatcher interface.
- Protocol engine calls capability registry interfaces for tools/resources/prompts/completion.
- Lifecycle coordinator orchestrates startup and shutdown hooks.
