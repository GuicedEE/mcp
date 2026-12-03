# Agent Workspace Policy

This file is the canonical provider-agnostic policy for this repository.

## Required Context (Pin First)

1. `RULES.md` sections 4, 5, Document Modularity Policy, and 6
2. `README.md`
3. `skills.md`
4. `docs/PROMPT_REFERENCE.md`

## Operating Rules

- Use documentation-first delivery with stage gates.
- Stage approvals for this project are optional; if no reply after one reminder, continue with documented defaults.
- Junie sessions bypass STOP gates and continue automatically while documenting the bypass.
- Apply forward-only edits and update all impacted links in the same change.
- Keep traceability loops closed across `PACT.md`, `GLOSSARY.md`, `RULES.md`, `GUIDES.md`, and `IMPLEMENTATION.md`.

## Skill Routing

1. `.claude/skills/rules-repo-conventions/SKILL.md`
2. `.claude/skills/rules-catalog/SKILL.md`

## Validation Commands

```bash
.claude/skills/rules-catalog/scripts/build-rules-catalog.sh
.claude/skills/rules-catalog/scripts/check-rules-catalog.sh
.claude/skills/rules-catalog/scripts/check-agent-workspaces.sh
```

## Provider Adapters

- Claude: `.claude/skills/**` + `skills.md`
- Copilot: `.github/copilot-instructions.md`
- Cursor: `.cursor/rules.md`
- Junie: `.junie/guidelines.md`
- AI Assistant: `.aiassistant/rules/`
- Codex CLI: `AGENTS.md` + `skills.md` + `RULES.md` + `README.md`
