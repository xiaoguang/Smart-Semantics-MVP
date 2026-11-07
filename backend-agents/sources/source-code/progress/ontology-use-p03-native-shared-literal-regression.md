# Progress: ontology-use-p03-native-shared-literal-regression

- Status: TEST_AUTHORED_API_CORRECTION_COMPLETE_ROOT_PRODUCTION_RED_PENDING
- Agent role: TEST AUTHOR ONLY; Luna/xhigh Fast; no children
- Model: gpt-5.6-luna/xhigh
- Started: 2026-10-18
- Last updated: 2026-10-18
- Scope: Add the finite P03 native two-entry shared physical body/literal regression and preserve the existing malformed literal-reference rejection contract. This handoff also corrects the test-only planner facade call exposed by root compilation. No production implementation or verification execution.
- Owning plan: `docs/plans/evidence-ontology-use-first-implementation.md` (P03 native multi-entry literal regression)
- Approved inputs: `AGENTS.md`, the root coordination inbox, the source-first input/response contracts, the current `OntologyUseTaskPlanner` implementation, the existing P03 tests, the existing actual Node projection helpers, and the private native preparation metadata under `.workspace/ontology-use-implementation-20261018/native-two-entry-preparation-v1/`.
- Current branch/worktree: Existing dirty worktree preserved; unrelated changes are not owned by this handoff.

## Completed

- Read the source-scoped instructions, root inbox, progress template, current source-first input/response contracts, P03 tests, P02 preparation/projector implementation, and the native preparation metadata.
- Confirmed the native failure shape: one deduplicated physical body/literal can carry unit/use/selection refs from two entries, while `OntologyUseTaskPlanner.Index.literals` currently requires exactly one entry.
- Located the existing `OntologyUseMaterialPreparationTest.actualProjectionProjector`, `actualProjectionEntry`, and page/support helpers as the native preparation route for this focused test; no copied large native fixture is needed.

## Current state

- The test is bounded to one existing P03 test class. Two actual-projection entries share the same frozen page/body/literal; saved selection metadata makes entry A match `alpha` and entry B use `beta`, so B must not receive A's candidate.
- The test asserts shared physical body/literal provenance and per-entry task/source ownership, then retains four malformed literal-row rejection checks for unknown unit, body, use, and selection refs.
- Root reported via `verification/p03-shared-literal-native-red-v1-receipt.json` that the prior failure was test compilation preparation only: line 698 called nonexistent `OntologyUseTaskPlanner.planUses`. The public facade is `OntologyTaskPlanner.planUses`, and the test helper now uses that facade. The receipt is not present in this worktree.
- The prior compile failure is not a production behavioral RED. A production RED remains pending until root reruns the corrected focused test and observes the intended native shared-literal behavior failure.
- The durable source-first input contract now records the same ownership invariant and explicitly keeps the GENERAL_LINK backend-only limitation out of this scope.
- No post-correction test, build, javac, Maven, customer tool, source scan, network, model, or reanalysis command has been run by this agent; root's pre-correction compile preparation is recorded separately below.

## Changed files

- `src/test/java/org/sourceanalysis/app/analysis/interpretation/ontology/OntologyUseTaskPlannerTest.java` (test-only API correction at line 698)
- `docs/modules/evidence-ontology/source-first-input-contract.md`
- `progress/ontology-use-p03-native-shared-literal-regression.md`

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| Required instruction and contract/source inspection | PASS | Existing native preparation and planner ownership boundaries identified |
| Test and durable-contract authoring | COMPLETE | Native two-entry shared-literal regression plus four malformed-reference assertions; no production edits |
| Root focused compile receipt | COMPILE PREPARATION FAILURE | `verification/p03-shared-literal-native-red-v1-receipt.json`; nonexistent test helper API, before test behavior |
| Test/build/javac/Maven/customer tool/source scan/network/model/reanalysis after correction | NOT RUN | Explicitly held by root; no verification release yet |
| Production behavioral RED | NOT CLAIMED | Root must rerun the corrected private isolated Java 17 selector |
| GREEN claim | NOT MADE | Root owns the authorized RED/GREEN checks |

## Decisions

- Reuse the existing actual projection helper path rather than creating a fixture framework or replaying the 20MB native material.
- Keep the test at the P03 planner seam: native preparation is asserted as the producer input; candidate and source-set ownership are asserted from `UseTaskManifest` recipes.
- Keep `GENERAL_LINK` backend-only limitation out of this change; that is a separate next scope for actual multi-page uses.
- Do not modify immutable captures, source maps, production Java, shared contracts, or customer artifacts.

## Blockers

- Verification is intentionally held by the root coordination lease. The prior receipt is compile preparation failure, not production RED; no production RED or GREEN result may be claimed from this agent.

## Exact next action

- Root should rerun the private Java 17 RED selector with the corrected test helper, then apply Terra's minimal production partition fix only if the intended native behavioral RED appears, followed by the named GREEN selector. This agent must not claim production RED or GREEN from the prior compile receipt.

## Resume checks

- Re-read the root inbox before every edit, before any verification command, and before final handoff.
- Preserve all unrelated dirty worktree changes.
- Do not run tests or compile locally; root owns the private isolated Java 17 named run.
- Do not claim production RED or GREEN from the pre-correction compile receipt; do not claim GREEN without the root receipt.

## Plan closeout destinations

- Durable decisions: source-first input contract P03 coverage note and the test's native ownership assertions.
- Remaining issues: root RED receipt, Terra's minimal production partition fix, root GREEN run, and the separate GENERAL_LINK limitation.
- Verification and output references: root-owned private named-test receipt; none exists in this handoff.
