# Progress: full-run zero-provider verifier

- Status: COMPLETE
- Agent role: Private streaming/per-file verification tool and direct fixtures
- Model: GPT-6 Sol / xhigh
- Started: 2026-10-20
- Last updated: 2026-10-20
- Scope: NEW/FullRunVerification.java, direct test, bounded real smoke and usage documentation
- Owning plan: Parent full evidence V2 execution; full physical verification is parent-owned at terminal
- Approved inputs: Scope-index metadata, selected/progress, existing report receipts and individual saved artifacts
- Current branch/worktree: Shared current worktree
- Product generation/model calls: none

## Completed

- Read V2Closeout and current FullEvidenceReport snapshot/call receipt contracts.
- Chose lightweight task/dependency metadata, per-candidate reads and digest-only parent-history cache.
- Read Git status before changes.

## Current state

Building a bounded verifier. It will never read the 324 MB source graph or call FullRunner/Provider. IN_PROGRESS and terminal closure are separate, with explicit missing candidates and uncertain calls.

## Changed files

- progress/all-evidence-run-verification-20261020.md
- NEW/FullRunVerification.java
- NEW/FullRunVerificationTest.java
- NEW/full-run-verification.md
- NEW/run-verification-tests/ and a bounded real smoke output only

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| Read-only contract trace | Complete | Scope, selected, report/calls timing and correction ownership inspected |

## Decisions

- Public whole-run expects 2314 tasks and a formal all terminal plus a fresh same-root report; partial smoke cannot claim closure.
- Exclude only actualPriorAnswer, actualLocalDiagnostics, actualReviewOpinions, localCorrectionRound, activeUse and actualDeclaredRecords when comparing initial audit input with corrected generation scope.
- Parent histories are keyed by exact task/kind/canonical content, never names; old V2 reuse is limited to verified 19-item proof.
- Consume report concurrency counts and verify call-directory timing/state; do not build another concurrency algorithm.

## Blockers

None. Full actual execution is not run by this subtask.

## Exact next action

Create direct RED fixtures, implement, run narrow fixtures and verify only explicitly selected real tasks.

## Resume checks

- Read this progress and verify existing output destinations.
- Do not modify active selected, progress, raw answers, original experiments or current Provider sessions.

## Plan closeout destinations

- Durable decisions: full-run-verification.md
- Remaining issues: Parent-owned terminal full run
- Verification and output references: run-verification-tests and bounded smoke

Delivered: NEW/FullRunVerification.java, FullRunVerificationTest.java and full-run-verification.md; compiled to NEW/classes. Streaming scope rows and report calls, exact actual-call/raw/canonical/audit/correction/parent-history binding, old V2 reuse gates/current request receipt, typed directory preservation, sourceMap/limited/inherited/supplement references, and explicit terminal/uncertain/missing dispositions. No model, production, old answer or active selected writes.

Verification: compiled stub behavior RED retained, final targeted synthetic fixture suite GREEN, including scope/raw/round4/stale-report/ungated-old rejection, quote diagnostics and finite scope. Two actual stage1 tasks (L0007, L002254) read only: checked=2, selected=2, bindingErrors=0; IN_PROGRESS and wholeRunVerified=false. Actual full-run was not executed. Logs NEW/run-verification-tests and NEW/run-verification-smoke-v2.
