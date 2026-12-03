# C4 Component Runtime

```mermaid
flowchart TB
    lifecycle[Lifecycle Coordinator]
    pre[Pre Startup Hook]
    post[Post Startup Hook]
    destroy[Pre Destroy Hook]
    runtime[Mcp Runtime]
    http[Http Server]
    stdio[Stdio Server]

    lifecycle --> pre
    pre --> runtime
    lifecycle --> post
    post --> http
    post --> stdio
    lifecycle --> destroy
    destroy --> runtime
    runtime --> http
    runtime --> stdio
```

## Lifecycle Mapping

- `IGuicePreStartup`: load config, build runtime services, validate capability metadata.
- `IGuicePostStartup`: start configured transports after successful boot checks.
- `IGuicePreDestroy`: stop accepting traffic, drain in-flight work, and close transports.
