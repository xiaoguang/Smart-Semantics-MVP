# Progress: schema-target-group-tests

- Status: COMPLETE
- Agent role: Test author (exact correction-target factoring)
- Model: gpt-5.6-luna / xhigh
- Started: 2026-10-19
- Last updated: 2026-10-19
- Scope: Add RED behavior tests for populated REFERENCE/BUSINESS_BINDING correction-target factoring; no production edits or verification runs.
- Owning plan: docs/plans/evidence-ontology-use-first-implementation.md
- Approved inputs: Frozen populated `cases()` fixtures, generated schemas, and the root coordination inbox/brief for `schema-target-group-tests-v1`.
- Current branch/worktree: Shared worktree; no commit or worktree operation authorized.

## Completed

- Read the scoped AGENTS instructions, owning plan, dispatch brief, target test, fixture helpers, and current root inbox.
- Confirmed the current test already covers all four kinds, 12 contexts, and both reference/business variants through `cases()`.
- Added three test behaviors: grouped closed alternatives with nested exact targets, positive/correction association and rejection checks, and finite expansion equivalence.

## Current state

- Production correction schemas are currently unfactored; the new factoring assertion is intentionally expected to be RED until Terra changes production.
- The test design excludes only `targetPriorRef` when comparing common branch shape, preserves field order, and does not assert definition names or byte thresholds.
- The root inbox additionally requires entity `REPORT_ONLY`-only behavior and same-category nonentity owner crosspair rejection where the fixture provides those records.
- The finite proof reconstructs expected target/action pairs from registered prerequisite record directories, independently of schema grouping.

## Changed files

- `src/test/java/org/sourceanalysis/app/analysis/interpretation/ontology/OntologyUseSchemaCompatibilityTest.java`
- `progress/schema-target-group-tests.md`

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| None | Not run by assignment | Root runs the exact tests serially after authoring. No Maven, Provider, model, network, or full-suite command was run. |

## Decisions

- Cover populated `REFERENCE` and `BUSINESS_BINDING` schemas; locate nested reference correction arrays without changing production fixtures.
- Reconstruct finite expected target/action branches from `OntologyUsePrerequisites.completeRecordDirectory`, then compare them with inner-target expansion.
- Validate unknown fields, wrong action/target associations, entity nonreplaceability, and same-category owner crosspairs through parse and canonical reopen rejection.

## Blockers

- Verification is intentionally deferred to root per assignment.
- Same-category owner pairs, entity targets, and cross-category payload mutation checks are conditional when the frozen fixture does not expose the corresponding record; availability was not verified because test execution was prohibited.

## Exact next action

- Root should run the three new tests serially and record the intentional RED/GREEN result:
  - `populatedReferenceAndBusinessBindingCorrectionTargetsFactorOnlyTargetPriorRef`
  - `populatedReferenceAndBusinessBindingFixturesKeepCorrectionTargetReplacementAssociationsStrict`
  - `populatedReferenceAndBusinessBindingCorrectionTargetGroupingHasExactFiniteExpansion`

## Resume checks

- Read the root inbox before every edit, any verification, and final handoff.
- Confirm only the assigned test and this progress file changed; do not run Maven, Provider, full suite, or unrelated checks.

## Plan closeout destinations

- Durable decisions: Root-owned plan/design documentation.
- Remaining issues: Root-owned implementation handoff for Terra.
- Verification and output references: Root-owned exact-test receipt and RED/GREEN record.
