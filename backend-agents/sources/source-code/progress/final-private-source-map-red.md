# Progress: final-private-source-map-red

- Status: COMPLETE
- Agent role: Luna/xhigh — focused import regression test
- Model: gpt-5.6-luna / xhigh
- Started: 2026-10-23
- Last updated: 2026-10-23
- Scope: Add only the source-map retention regression to `OntologyRefinementImportTest.java`.
- Owning plan: Original two-layer plan, fixed 395, user-approved; final private source-map retention regression.
- Approved inputs: Existing `actual-private-import-receipt-v2.json` and its physically declared source-map artifacts; no live/model/customer execution.
- Current branch/worktree: `codex/technical-analysis-cli-vue-deps`; preserve unrelated worktree changes.

## Completed

- Read the root coordination inbox; no updates.
- Read source-scoped instructions and the assigned import test.
- Confirmed the actual receipt contains existing single and composite source-map declarations, with no per-part source-map declarations.

## Current state

- The production import boundary verifies source-map files but current private record construction emits empty `sourceMapRefs`.
- The first immutable targeted attempt reached test compilation and exposed only an AssertJ API mismatch (`JsonNode` has no `isArray()` assertion method); no behavior result was obtained.
- Add one focused behavior test covering exact physical source-map JSON retention, stable refs through `toJson`/`reopen`, and both private single/composite records.

## Changed files

- `src/test/java/org/sourceanalysis/app/analysis/knowledge/OntologyRefinementImportTest.java` — focused regression added and RED established.
- `progress/final-private-source-map-red.md` — this handoff.

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| Read-only fixture inspection | PASS | Actual receipt has 390 items, 48 composites, 464 parts; selected single/composite source maps are physically declared. |
| Targeted RED | PASS (meaningful RED) | `python3 .workspace/ontology-two-layer-implementation-20261023/verification/serial_verify.py python3 .workspace/ontology-two-layer-implementation-20261023/verification/run_tests_on_snapshot.py final-private-source-map-red-rerun .workspace/ontology-two-layer-implementation-20261023/verification/final-related79-current/classpath.txt org.sourceanalysis.app.analysis.knowledge.OntologyRefinementImportTest` compiled successfully and ran 4 tests: 3 existing passed; the new test failed only because private `sourceMapRefs` was empty (`Expected size: 1 but was: 0`). |

## Decisions

- Use existing `actualProjection`, `loaded`, `canonicalBaseFor`, and `record` helpers.
- Use one selected `SINGLE_RESPONSE` and one selected `COMPOSITE_REFERENCE` fixture; resolve expected JSON from each receipt-declared physical source-map path.
- Do not invent or assert per-part source maps; the composite assertion covers only its selected combined source map.
- Do not hardcode a source-map reference prefix; assert record refs resolve to stored root `sourceMaps` entries and remain byte-for-byte stable after reopen.

## Blockers

- None.

## Exact next action

- Report the RED result and immutable output paths to root; production repair is outside this role.

## Resume checks

- Re-read the coordination inbox before any edit, heavy verification, and final handoff.
- Confirm only the assigned test and this progress file changed from this task.

## Plan closeout destinations

- Durable decisions: owning two-layer implementation plan.
- Remaining issues: root coordination inbox / owning plan if RED remains.
- Verification and output references: this progress file and the immutable verification output directory.
