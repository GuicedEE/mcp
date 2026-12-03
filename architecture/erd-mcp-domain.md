# ERD MCP Domain

```mermaid
erDiagram
    MCP_SESSION ||--o{ REQUEST_AUDIT : tracks
    MCP_SESSION ||--o{ RATE_WINDOW : uses
    CAPABILITY_CATALOG ||--o{ TOOL_DEFINITION : contains
    CAPABILITY_CATALOG ||--o{ RESOURCE_DEFINITION : contains
    CAPABILITY_CATALOG ||--o{ PROMPT_DEFINITION : contains

    MCP_SESSION {
      string session_id
      string protocol_revision
      boolean initialized
      datetime created_at
      datetime last_seen_at
      datetime expires_at
    }

    REQUEST_AUDIT {
      string request_id
      string session_id
      string method
      string client_ip
      int duration_ms
      string outcome
      datetime created_at
    }

    RATE_WINDOW {
      string key
      int request_count
      datetime window_started_at
    }

    CAPABILITY_CATALOG {
      string catalog_version
      datetime loaded_at
    }

    TOOL_DEFINITION {
      string name
      string description
      string input_schema_hash
    }

    RESOURCE_DEFINITION {
      string uri
      string description
    }

    PROMPT_DEFINITION {
      string name
      string description
    }
```

## Notes

- Runtime is primarily in-memory.
- Entities above are logical runtime structures used for architecture validation and tests.
