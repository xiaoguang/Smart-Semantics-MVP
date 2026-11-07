# Progress: JDT timed-out query reuse GREEN

- Status: COMPLETE
- Agent role: scoped JDT client GREEN design and implementation owner
- Model: GPT-5.6 Terra / xhigh
- Started: 2026-09-28
- Last updated: 2026-09-28
- Scope: `JdtLanguageServerClient` pending-query cache only; no public contract, timeout, retry, or navigation-selection change.
- Owning plan: user-approved bounded follow-up to `docs/supplements/jdt-definition-query-failure-experiment.md`
- Approved inputs: current JDT client, approved `jdt-engine.md` timeout contract, saved diagnostic reproduction, and directly covering RED tests from Luna.
- Current branch/worktree: `codex/technical-analysis-cli-vue-deps`; preserve all pre-existing changes.

## Completed

- Read all applicable repository and source-agent instructions, the coordinating progress record, and the approved JDT timeout contract.
- Confirmed the root cause in the saved pre-fix client: `cachedNavigationQuery` calls `awaitQuery` before putting an entry in the cache; a caller timeout is caught and stored as terminal `CachedNavigationQuery.failure`, even though the original `CompletableFuture` can later complete normally.
- Confirmed the saved pre-fix copy matches the current production file exactly; no production file has been edited.

## Current state

- The scoped client retains one pending raw-response future and distinguishes caller-local wait timeout/interruption from an observed terminal result. It records the raw completion timestamp in a passive callback; journal finalization and cache terminalization occur only when a synchronized caller next observes that completed future.
- Minimal GREEN design: cache a pending `CompletableFuture` per query key immediately after the one physical RPC is dispatched; every caller waits on that same future with the existing query timeout. A wait timeout or interruption is journaled and returned only to that caller, while a later normal/empty result or final remote/protocol failure becomes the sole cached terminal outcome.

## Changed files

- `src/main/java/org/sourceanalysis/app/analysis/code/jdt/JdtLanguageServerClient.java`
- `progress/jdt-timeout-cache-green.md`

Luna separately changed the directly covering `JdtProjectSessionTest`; it remains outside this agent's production-file ownership.

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| Read-only source/contract inspection | PASS | Current `cachedNavigationQuery` terminalizes a wait timeout; the approved contract requires retaining the pending request. |
| Saved-copy comparison | PASS | Saved pre-fix client and current production client are identical. |
| RED handoff | PASS | Luna's three deterministic late-response tests failed for the stale cached-timeout behavior before this production edit. |
| Scoped formatter apply/check | PASS | `spotless:apply` then scoped `spotless:check` completed successfully for `JdtLanguageServerClient.java`. |
| Three RED regressions | PASS | Focused Surefire run: 3 tests, 0 failures, 0 errors. |
| Directly covering regression classes | PASS | Surefire reports: `JdtProjectSessionTest` 37, `JdtNavigationResolverTest` 2, and `EntryCodeCollectorTest` 4 tests; 43 total with 0 failures and 0 errors. |

## Decisions

- Keep one physical RPC per exact session query key. Do not retry, resend, extend the timeout, or alter entry behavior.
- Do not run a completion callback while a client monitor is held by a caller waiting on that same future. Narrow state/journal synchronization must permit completion independently of waits.
- The passive completion callback records only raw outcome and completion time. A later synchronized observation normalizes and records the final exchange, so the journal truthfully labels it as observed rather than guaranteed at receipt.
- Record interruption as `WAIT_INTERRUPTED`, distinct from `WAIT_TIMEOUT`; preserve a remote/protocol final failure's cause. An initial query supplier throw is a terminal failure.
- Session close may retain a journal containing only caller wait records for a disposed pending request; it must not fabricate a final failure or permit a late completion to reopen the journal.
- The preserved pre-fix client comparison is 147 additions and 11 deletions (net 136 lines) in the scoped production file; pre-existing dirty client changes were not altered.

## Blockers

- None.

## Exact next action

- Handoff the scoped implementation and verification evidence to the coordinator. The coordinator owns durable-document integration and any further review; do not run customer tools, a real JDT rerun, or broader suites for this bounded fix.

## Resume checks

- Preserve this handoff until whole-plan closeout. If resumed, re-read the coordinating progress and use the saved pre-fix client only to isolate this bounded change.

## Plan closeout destinations

- Durable decisions: `docs/modules/java-code-engines/jdt-engine.md`
- Remaining issues: `docs/supplements/implementation-lessons-and-followups.md`, section 21.3
- Verification and output references: `docs/supplements/jdt-definition-query-failure-experiment.md`
