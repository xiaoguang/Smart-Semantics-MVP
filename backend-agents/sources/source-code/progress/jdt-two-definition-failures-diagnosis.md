# Progress: two saved JDT definition failures

- Status: COMPLETE (bounded experiment; historical trigger remains unknown)
- Agent role: GPT-6 Sol/xhigh coordination and targeted debugging
- Started: 2026-09-28
- Last updated: 2026-09-28
- Scope: Confirm the existing wrong-call-site backlog and diagnose only the two saved definition-query failures affecting seven fixed-source entries.
- Owning plan: Fixed-source technical acceptance follow-up, explicitly requested by the user in this turn; not a full-plan rerun or production fix.
- Approved inputs: Existing fixed commit, R0/R1 records, official 106-JAR classpath, effective POM, Java 8 target and installed JDT tools.
- Current branch/worktree: Existing codex/technical-analysis-cli-vue-deps; preserve all pre-existing changes.

## Completed

- Checked worktree status and existing backlog §21.1 (`JDT-CALL-SITE-BINDING`); the nested-call wrong target is already recorded and remains unresolved.
- Confirmed all seven final coverage rows are NOT_COLLECTED with empty packetIds and the same generic JDT_QUERY_FAILED detail.
- Confirmed the original journal contains two physical failures; one was replayed from cache five times and affected six entries.
- Ran two isolated fresh JDT sessions, reversing query order in the second. Four physical definition queries succeeded; four additional adapter calls were cache hits.
- Compared both generated compilation-input files with original R1: all SHA-256 values are `0ee9b7f57c7cb409433625753825438893e9796a4b1453b50edc532c3bee4bb9`.
- Saved raw requests, responses, timing, stderr and workspace logs under `.workspace/jdt-two-query-diagnosis-20260928/`.
- Received independent read-only review of the original cache/abort behavior and experiment limitations.

## Current state

The bounded experiment is finished. The old failure was not reproduced. Failure caching and whole-entry abortion explain the seven missing entries, but old logs do not distinguish timeout from server exception. No production algorithm changed and no formal entry coverage was regenerated.

## Changed files

- This progress record.
- Backlog §21.1: clarify the observed call-site misassociation, not a missing-source warning.
- `docs/supplements/jdt-definition-query-failure-experiment.md`: exact experiment, results and limits.
- `docs/supplements/technical-analysis-fixed-source-acceptance.md`: link current diagnostic result without changing historical coverage.
- Ignored diagnostic driver and raw experiment results only; no production code.

## Verification

Both real JDT sessions returned success for the two exact locations. `more-findings.md` remains SHA-256 `59b8381e7e81e3105ed6c6a8d93ce1dbea0247735bf1e6227d8f842b0d1d7f8e`. No Maven, Activity, business-process call or repository test suite ran. The tool's own Buildship startup attempted a Gradle metadata lookup and logged UnknownHost; documented separately, not attributed as historical root cause.

## Decisions

- Reuse installed tools and existing official dependency outputs; no downloads.
- Run only one JDT process at a time. Query the two exact locations with raw failure capture, not all 339 entries.
- If the old failure does not reproduce, explicitly distinguish current successful replay from an unproven historical root cause.

## Blockers

Historical root cause cannot be recovered from the generic saved errors. The fresh-session experiment did not reproduce the original workload or query failure. This does not mark the larger technical acceptance plan complete.

## Exact next action

Report the result. Any production logging/cache behavior change or seven-entry regeneration requires a separate scoped change; do not silently expand this experiment.

## Plan closeout destinations

- Durable decisions and remaining issues: docs/supplements/implementation-lessons-and-followups.md
- Verification: focused experiment report linked from the fixed-source acceptance document.
