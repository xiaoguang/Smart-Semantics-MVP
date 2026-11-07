# Progress: unit14-browser-formula-implementation

- Status: COMPLETE
- Agent role: Production implementation
- Model: gpt-5.6-terra (normal speed; default service tier; fast mode disabled)
- Started: 2026-10-27
- Last updated: 2026-10-27
- Scope: Minimal saved-business-detail rendering repair in `OntologyCatalogRenderer` only: retain formula expressions, expose saved field identifiers only within field containers, and correct the default relationship-direction heading.
- Owning plan: `docs/plans/evidence-ontology-production-remediation-implementation.md`, Unit 14
- Approved inputs: The final section of `docs/modules/evidence-ontology/current-record-handoff.md`; existing Unit 14 renderer tests supplied by the parent/Luna.
- Current branch/worktree: Pre-existing dirty worktree; do not alter unrelated paths.

## Completed

- Read the module instructions, Unit 14 plan context, and the handoff section "保存内容到HTML的无损业务展示".
- Confirmed the current renderer filters nested browser records through `BROWSER_RECORD_FIELDS`, recursively suppresses `key`/`id`/`recordKey`/`facetId` in `valueInto`, and labels default saved endpoints as `已保存的引用方向`.

## Current state

- The bounded production edit is complete.
- No generative-model invocation, source capture, runner, compilation, or test execution occurred; parent owns the prescribed serial verification.

## Changed files

- `progress/unit14-browser-formula-implementation.md` (this scoped handoff)
- `src/main/java/org/sourceanalysis/app/analysis/knowledge/OntologyCatalogRenderer.java`

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| Structural source inspection (`rg`) | Passed | `expression`, `表达式`, narrow field-container `字段标识`, and `关系记录方向` occur at the intended seams. |
| Compilation/tests | Not run | Deferred to parent; assignment prohibits compilation and tests. |

## Decisions

- Add `expression` only to the existing browser record allowlist; retain existing `textContent` rendering and all private/raw/support filtering.
- Carry a narrow field-container context through recursive object and array rendering so only saved `key` values in `fields`, `connectionFields`, or `fieldConnections` render as `字段标识`.
- Do not infer referential semantics or disclose record identifiers outside that context.
- Rename only the default saved from/to section to `关系记录方向`; explicit `referenceDirection` and `businessDirection` remain unchanged.
- The existing array branch continues to pass the same field name into every item, so the narrow field-container context reaches object entries inside arrays without changing reference resolution or endpoint data.

## Blockers

- None.

## Exact next action

- Parent runs the direct Luna renderer tests, then its independent render/reopen check if those tests pass.

## Resume checks

- Confirm the only production diff is `src/main/java/org/sourceanalysis/app/analysis/knowledge/OntologyCatalogRenderer.java`.
- Do not run tests or compilation; parent owns serial verification.

## Plan closeout destinations

- Durable decisions: Unit 14 handoff/design already defines the bounded behavior.
- Remaining issues: Parent must run supplied direct renderer tests and independent render/reopen verification.
- Verification and output references: Parent-owned Unit 14 verification artifacts.
