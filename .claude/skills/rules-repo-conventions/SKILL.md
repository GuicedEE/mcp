# rules-repo-conventions

Apply repository conventions for docs-first staged delivery.

## Steps

1. Load `AGENTS.md`, `skills.md`, `RULES.md`, `README.md`, and `docs/PROMPT_REFERENCE.md`.
2. Enforce forward-only updates.
3. Keep traceability loops closed across `PACT.md`, `GLOSSARY.md`, `RULES.md`, `GUIDES.md`, and `IMPLEMENTATION.md`.
4. Respect stage-gate policy: optional approvals by default; Junie bypasses STOP gates.
