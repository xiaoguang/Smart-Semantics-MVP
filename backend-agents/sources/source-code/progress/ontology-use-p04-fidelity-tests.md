# Progress: P04 actual ontology-use contract fidelity regressions

- Status: CORRECTION HANDOFF
- Agent role: TEST AUTHOR ONLY
- Model: gpt-5.6-luna/xhigh
- Started: 2026-10-18
- Last updated: 2026-10-18
- Scope: Add the five user-authorized P04 direct fidelity regressions in the
  existing ontology contract test and this handoff only. Production, existing
  test methods/assertions, docs/config, builds/tests, scans, customer
  execution, network, model calls, subagents, and commits are out of scope.
- Owning plan: `docs/plans/evidence-ontology-use-first-implementation.md`, P04
- Approved inputs: `AGENTS.md`, `progress/TEMPLATE.md`,
  `docs/modules/evidence-ontology/source-first-response-contract.md`
  §§10.2, 10.3, 10.8, 10.9, the existing ontology-use test, and the new P04
  ontology production files.
- Current branch/worktree: shared worktree; pre-existing changes are preserved.

## Completed

- Read the source-scoped instructions, progress template, requested response
  contract sections, existing `OntologyUseContractTest`, and the new P04
  `OntologyUse*` production files.
- Corrected the existing test fixture helpers so `fieldPath()` emits
  `{context:{sourceRef,scopeExpression},expression}` and `binding()` emits
  the same nested context plus `kind`. No flat compatibility form is used by
  the fixture helpers.
- Preserved all existing eight test methods and their assertions.
- Added five focused direct regressions using actual response leaves and
  exact response paths:
  - `nestedFieldPathsAndBindingsAreActualLeavesAndFlatVariantsAreRejected`
  - `correctionsPreservePriorOwnersAndFixedDetailForms`
  - `prerequisitesRegisterMeasureChildrenAndProcessStepsByActualOwnerPath`
  - `crossTaskReferencesRequireExactValidCatalogTuplesWithoutCurrentTaskCatalog`
  - `completePriorRecordsAreCorrectionTargetsButNotOperationalReferences`
- Added only neutral in-class fixture helpers for actual local identity,
  property, measure, process-step, prior-snapshot, correction, and typed-ref
  shapes. The prerequisite tests cover local measure children, B measure
  children, source-selection current-detail process steps, and GENERAL_LINK
  left/right process steps.
- Read the root compile receipt and corrected the line-724 category-mismatch
  assertion by binding its intentionally invalid snapshot before a clear block
  lambda. The 13 test methods and their formal nested context shapes remain
  intact.
- Performed source-only syntax and signature inspection of the added helpers;
  no additional issue was identified. This is not a compile result.
- No generative model or other content generation is planned: none.

## Current state

- The recorded line-724 syntax error is corrected in source. The test authoring
  handoff remains intentionally uncompiled and unexecuted.
- The new tests require formal nested leaves and expose the current production
  fidelity gaps without weakening the contract or adding recursive/property
  bag assertions.

## Changed files

- `src/test/java/org/sourceanalysis/app/analysis/interpretation/ontology/OntologyUseContractTest.java`
- `progress/ontology-use-p04-fidelity-tests.md`

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| Scoped source/contract inspection | PASS | Read the requested contract sections, test, and P04 production seam. |
| Root compile-log inspection and source correction | PASS | Corrected the extra closing parenthesis at the category-mismatch assertion; the recorded diagnostic was at line 724. |
| Added-helper syntax/signature inspection | PASS (source-only) | Checked the named snapshot/block lambda and helper calls against the existing production signatures; no additional issue identified. |
| Maven/build/compile/test | NOT RUN | Root owns serial verification; explicitly prohibited for this turn. |
| Model/network/source scan/customer execution/subagents/commit | NOT RUN | None used. |

## Decisions

- Keep all assertions tied to actual `ontology`, `comparisons`, `linkResults`,
  `quantityFamilies`, `taskPrerequisites`, and typed `taskRef/category/path`
  locations. No global fact arrays, arbitrary recursive enumeration, or
  fabricated catalog text was added.
- Use complete prior response snapshots in correction fixtures. A valid local
  replacement keeps the original entity owner; a valid fixed R detail
  replacement has no free owner. Wrong local ownership, fixed-detail owner
  injection, and local/fixed context switching are direct rejects.
- Keep current-task typed refs shape-valid without inventing a current-task
  operational catalog; the cross-task rejection uses the exact missing
  `local-task/entities/999` tuple.
- Keep an excluded prior identity in the complete response but outside
  `validReferences`: its REPORT_ONLY/WITHDRAW/REPLACE correction targets are
  exercised, while an ordinary resolved reference to it and ENTITY
  WITHDRAW/REPLACE are rejected.

## Blockers

- Root owns follow-up compile and serial execution. The recorded compile log
  showed the line-724 syntax blocker; this handoff makes no compile or runtime
  claim after the source correction.
- Current production semantic blockers exposed by these tests are in
  `OntologyUseWireContract` and `OntologyUsePrerequisites`: the schema still
  contains flat `fieldPath`/`valueBinding` alternatives; correction branches
  are not bound to the complete prior record directory, exact prior owner, or
  fixed/local replacement form; local measure child paths are not fully
  classified; record refs are not constrained to exact cross-task catalog
  tuples; and complete prior records are not separated from valid operational
  refs.

## Exact next action

Root should compile the corrected test, then run the five new selectors and the
preserved eight selectors serially. Root should report concrete RED or GREEN
results; this handoff does not claim either.

## Resume checks

- Confirm only the ontology contract test and this fidelity handoff were
  authored by this turn.
- Do not run builds/tests or change production from this handoff.
- If compilation reveals a test/API mismatch, adjust only the allowed test
  class while preserving the five formal behaviors and the nested leaf shape.

## Plan closeout destinations

- Durable decisions: P04 source-first response contract and fidelity findings.
- Remaining issues: root-owned compile blockers, production semantic fixes, and
  serial verification.
- Verification and output references: the five selectors above and this
  handoff.
