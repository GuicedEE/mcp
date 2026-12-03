# Migration Notes

## Initial Baseline

This is the first implementation baseline for this repository.

## Planned Forward Migrations

- If protocol revision changes, add compatibility adapter paths and versioned tests.
- If stateful session scale-out is required, externalize session storage and preserve current headers and contracts.
- If additional tools or resources are added, keep deterministic catalogs and schema-first validation.

## Compatibility Policy

- Forward-only updates.
- No backward stubs unless explicitly requested by product policy.
