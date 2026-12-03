# Architecture Compliance Matrix

| Requirement Source | Requirement Summary | Stage 1 Evidence | Planned Code Module | Planned Test Coverage |
|---|---|---|---|---|
| `architecture/architecture-lifecycle.rules.md` | Lifecycle split and startup shutdown ordering | `architecture/c4-component-runtime.md`, `architecture/sequence-initialize-handshake.md` | `com.guicedee.mcp.runtime` | `LifecycleBootstrapTest` |
| `architecture/protocol-baseline.rules.md` | JSON-RPC correctness, handshake gating, errors, batch | `architecture/c4-component-protocol.md`, `architecture/sequence-initialize-handshake.md` | `com.guicedee.mcp.protocol` | `ProtocolConformanceTest` |
| `architecture/capabilities.rules.md` | tools/resources/prompts/completion contracts | `architecture/erd-mcp-domain.md`, `architecture/dependency-map.md` | `com.guicedee.mcp.capabilities` | `CapabilitiesContractTest` |
| `architecture/transport-stdio.rules.md` | newline JSON-RPC framing and stderr logs | `architecture/c4-container.md` | `com.guicedee.mcp.transport.stdio` | `StdioTransportTest` |
| `architecture/transport-streamable-http.rules.md` | `/mcp` POST GET DELETE behavior | `architecture/c4-container.md`, `architecture/sequence-tool-call-http.md` | `com.guicedee.mcp.transport.http` | `HttpTransportTest` |
| `architecture/security-authz.rules.md` | open-access controls, schema validation, redaction | `architecture/threat-model.md`, `architecture/data-flow.md` | `com.guicedee.mcp.security` | `OpenAccessSafetyTest` |
| `architecture/observability-operations.rules.md` | structured logs and no telemetry stack | `architecture/dependency-map.md` | `com.guicedee.mcp.logging` | `LoggingPolicyTest` |
| `architecture/deployment.rules.md` | environment separation and rollout gates | `architecture/dependency-map.md` | `docs and CI workflows` | `ci workflow gates` |
| `architecture/testing-conformance.rules.md` | protocol, capability, transport, safety, load tests | this matrix and `docs/test-strategy.md` | `src/test/java` suites | full Maven test profile |
| `architecture/module-info.rules.md` | JPMS boundaries and SPI providers | `architecture/c4-component-runtime.md` | `module-info.java`, `META-INF/services` | `ModuleWiringTest` |
| `architecture/GLOSSARY.md` | canonical MCP terminology | `GLOSSARY.md`, `architecture/glossary-composition-plan.md` | all modules | terminology checks in docs review |
