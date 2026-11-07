# Progress: P05 calculation callers — bounded regression tests

- Status: COMPLETE
- Agent role: TEST AUTHOR ONLY
- Model: gpt-5.6-luna/xhigh
- Started: 2026-10-18
- Last updated: 2026-10-18
- Scope: Add one neutral P05 computation-navigation regression for related aggregate callers and direct-return arithmetic, plus the named request-byte accounting assertions. No production changes, compilation, test execution, analysis rerun, source scan, model call, network access, sub-agent, or commit.
- Owning plan: docs/plans/evidence-ontology-use-first-implementation.md
- Approved inputs: nearest AGENTS.md files, current root coordination inbox, prior p03-p05-exact-request-tests progress, source-first input contract §8.8, existing P02/P03/P05 test seams and fixtures.
- Current branch/worktree: shared worktree with unrelated concurrent changes preserved.

## Completed

- Read the assigned AGENTS instructions, current coordination inbox, prior completed P03/P05 exact-request progress, the §8.8 byte-accounting clarification, and the bounded caller brief.
- Confirmed the existing exact count-one computation fixture and prior P03/P05 tests must remain unchanged.
- Added a separate neutral fixture variant with `readState`, `doubleCount`, `assignOnly`, and a mapper declaration. Its saved Java call fact and existing-shape mapper binding produce actual P02 `JAVA_CALL` and `PERSISTENCE_BINDING` edges through `prepareUses`.
- Added one direct P05 regression covering actual `prepareUses` → `planUses` → `prepareUse` navigation: related aggregate caller and direct-return arithmetic are candidates; `assignOnly` and mapper declaration are source context only; query and callee references retain exact source refs and honest technical states; all relevant bodies remain in `bodyStore`.
- Added the named §8.8 measurement assertions for the canonical prerequisite array, model-visible organization remainder, and private organization receipt, while retaining the private receipt alias assertion.

## Current state

- The test and fixture edits are complete and remain test-only.
- The neutral variant is motivated by the native full-status caller gap recorded by root, but contains no native names, business answers, or source excerpts.

## Changed files

- `src/test/java/org/sourceanalysis/app/analysis/interpretation/ontology/OntologyUseTestFixture.java`
- `src/test/java/org/sourceanalysis/app/analysis/interpretation/ontology/OntologyUseRequestFactoryTest.java`
- `progress/ontology-use-p05-calculation-caller-tests.md`

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| Compilation, tests, Maven, analysis rerun | NOT RUN | Explicitly reserved for root; no verification claim. |

## Decisions

- Keep the original `p03ComputationNavigation()` exact count-one fixture unchanged and add a separate variant.
- Use saved Java call facts and the existing binding wire shape to make P02 produce the caller→mapper→statement edges; do not hand-author P03 graph links or semantic labels.
- Assert only navigation states and source/body closure (`LEXICAL_CANDIDATE`, `NOT_VERIFIED`, and preserved source text), not business interpretation.
- Add the §8.8 measurements as canonical byte arithmetic over the actual prepared input, bodyStore array, prerequisite array, and private receipt.

## Blockers

- None for test authoring. Root owns the stable Java 17 compile and focused RED/GREEN capture after Terra's production changes.

## Exact next action

Root should compile the changed test set with the stable Java 17 classpath, capture the new focused RED/GREEN result, and coordinate any production handoff to Terra. Do not infer behavioral status from this unrun handoff.

## Resume checks

- Re-read the current root inbox before any further edit, verification, or handoff.
- Preserve all unrelated worktree changes and do not alter production sources.

## Plan closeout destinations

- Durable decisions: owning evidence-ontology input contract/design.
- Remaining issues: root/Terra focused compilation and behavioral verification.
- Verification and output references: root-owned W=.workspace/ontology-use-implementation-20261018 receipts.
