# Progress: bounded current refiner

- Status: COMPLETE
- Agent role: narrow scope/budget execution seam and direct tests
- Model: inherited GPT-6
- Started: 2026-11-01
- Last updated: 2026-11-02
- Scope: OntologyBusinessRefiner.java, new OntologyBoundedCurrentRefinerTest.java, this handoff only
- Owning plan: docs/plans/evidence-ontology-current-record-correction-subplan.md
- Approved inputs: parent's bounded execution-seam assignment; existing refiner/budget/attempt contracts
- Current branch/worktree: shared dirty worktree; existing refiner source is untracked prototype material and preserved before edits

## Completed

Checked assigned paths before edits and inspected actual executeInternal/execution. Wrote four tests and observed all four fail for the missing bounded method after a successful targeted Java17 compile. Added the narrow scope/budget delegation only after RED. The full input was used only for scope() and budget() within the original methods; fast public adapters retain their original v2/version checks.

## Current state

The original bounded signature/behavior remains intact. Package requireJournal now binds Core to the exact Store instance and run. executeBoundedCurrentWithReport returns an immutable invocation-local report; only actual call(...) job closures can add a started count from their returned transport result. Existing completed/reuse/unknown branches contribute zero even when a saved reading records requestStarted=true. The local AtomicInteger is not stored on the Refiner; no ledger, Provider binding or scheduler was added. Six new Core/Refiner cases observed intended RED and all 14 directly related cases passed GREEN.

## Changed files

- progress/bounded-current-refiner.md
- src/main/java/org/sourceanalysis/app/analysis/knowledge/OntologyBusinessRefiner.java
- src/test/java/org/sourceanalysis/app/analysis/knowledge/OntologyBoundedCurrentRefinerTest.java

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| git status --short -- assigned paths | inspected | existing Refiner.java retained; new test/progress absent |
| Java17 run-bounded-tests.py red | intended RED | compile exit 0; four cases fail at missing executeBoundedCurrent |
| Java17 run-bounded-tests.py green | passed | compile exit 0; four tests passed, no skips/failures |
| before/current source whitespace check | clean | no diagnostics; expected content-difference exit 1 |
| Java17 run-new-request-tests.py red + six new selectors | intended RED | compile exit 0; missing new Core/Refiner seam failures only |
| Java17 run-new-request-tests.py green | passed | 14/14 direct Core+Refiner cases, no skips/failures |

Private before-image/runner/logs/receipts are under `.workspace/ontology-current-record-correction-implementation-20261101/bounded-refiner/`: `red-{compile,junit}.log`, `red-result.json`, `green-{compile,junit}.log`, `green-result.json`, `source-verification.json`, `refiner.diff`. Final reusable classes including the package test fixture are in `bounded-refiner/green`; full classpath is `bounded-refiner/green-classpath.txt`. Schema validation emits the existing SLF4J no-provider warning; all assertions pass.

Latest reusable classes including shared fixture are `.workspace/ontology-current-record-correction-implementation-20261101/new-request/green`; full CP is `new-request/green-classpath.txt`. New before-images, source diff, command runner and RED/GREEN/source-verification receipts are retained in that sibling new-request directory. The source receipt proves legacy public adapter bodies and the execution/call/raw/ledger/normalization tail remain exact. Slot was released after the 5691ms JUnit GREEN.

## Decisions

Add package-private executeBoundedCurrent(scope,budget,reads,attempts,readingBudget,scopedFast), with no explicit exact-reuse parameter and no partial OntologyRefinementInput. Share the existing implementation by passing only immutable scope/budget; preserve public adapters/version checks, existing same-job reuse, raw-before-normalize, ledgers and budgets. This seam grants no current-record/source/authentication authority. Scripted test Provider only; business/model/source-analysis calls: none.

The new current seam requires the inherited ReadingBudgetBinding and supplies Map.of() for explicit cross-job exact reuse; completed exact same-job reopening remains the original existing() path. Tests seed actual synthetic record-attempt/origin/shared-pool records via real Store operations and never hand-create a replacement ledger or partial refinement input.

At parent's request, the new test provides package-only reusable helpers: static fixture(Path,String,int) and execute(Fixture,PreparedRead), plus Fixture getters for the exact policy/source set/run/store/request/response/binding and providerCalls/capturedRequest/rawWasSavedBeforeReturn. This lets directly related saved-candidate tests reuse the same actual scripted execution without duplicating a Provider or rebuilding another source set. No production surface was widened.

The report counts a malformed but physically started captured response as one, and completed reuse, unknown STARTED, and reservation rejection as zero. A fatal thrown execution does not produce a report; existing journal/budget failure handling remains unchanged. Tests verify exact same journal instance/run, raw persistence, actual call count and immutable readings.

## Blockers

None locally. Current/source/history authority remains in Core's actual target guards; Runtime owns the existing shared-budget/model binding.

## Exact next action

Parent consumes NewExecution.modelStarts from actual per-invocation report and performs the real-cap smoke. No further source or heavy verification is pending here.

## Resume checks

Check parent slot and current source before compile or production edits.

## Plan closeout destinations

- Durable decisions: owning current-record design maintained by parent
- Remaining issues: parent subplan/backlog
- Verification and output references: parent delivery record

Keep while the owning plan is active.
