# Progress: JDT timed-out query reuse

- Status: COMPLETE (bounded fix; customer-source revalidation remains separate)
- Agent role: coordination, design, debug and review
- Model: GPT-6 Sol / xhigh
- Started: 2026-09-28
- Last updated: 2026-09-29
- Scope: fix the confirmed stale timeout cache in the existing JDT client only.
- Owning plan: user-approved bounded follow-up to docs/supplements/jdt-definition-query-failure-experiment.md
- Approved inputs: existing code and diagnostic results; no business generation.
- Current branch/worktree: codex/technical-analysis-cli-vue-deps; preserve pre-existing changes.

## Completed

- Cause reproduced in prior experiment: one request exceeded 30 seconds, returned normally at 51.404 seconds, but its cached timeout failed three later entries.
- User approved distinguishing waiting from final failure and using a late result without duplicate requests.

## Current state

- RED confirmed from fresh JdtProjectSessionTest report: late success and pending re-access throw the old TimeoutException; late remote failure replays timeout instead of its actual error. Three direct tests fail as intended after fake startup was corrected.
- Terra implemented the pending-future cache. Three new tests pass, all 43 directly covering tests have complete passing Surefire reports, and independent scoped review found no actionable issue. No builds remain; the coordinator verified no Maven/Surefire processes before final formatting check.

## Decisions

- Keep one physical RPC per operation/position within the session, including after wait timeout.
- A caller still fails when its configured wait expires; no automatic re-run of its entry.
- Subsequent callers await the same pending request under the existing wait budget or consume its final result.
- Final remote/protocol failures remain failures; do not conflate an empty response with failure.
- Preserve cause and elapsed time in private diagnostics. No new scheduler, parser or public result format.
- Completion callback captures raw result/error and timestamp only. Terminal normalization/journal occurs on caller observation under existing synchronization; unobserved late completion is not promised a final exchange. This avoids callback/close lock or journal races without another runtime.
- Do not raise timeout or change navigation selection, partial-entry publication, Maven or model behavior.
- Product generation: none. Only directly covering tests, one build at a time.

## Changed files

- Production: JdtLanguageServerClient.java only (scope-only diff: 147 additions, 11 deletions).
- Tests: JdtProjectSessionTest.java, three new regression cases and controlled late-response peer.
- Durable contracts: AGENTS.md, docs/analysis-steps/03-program-graphs.md, docs/modules/java-code-engines/jdt-engine.md.
- Results and remaining gaps: docs/supplements/jdt-definition-query-failure-experiment.md, implementation-lessons-and-followups.md, technical-analysis-fixed-source-acceptance.md.

## Verification

- Focused RED: 3 tests; 1 assertion failure, 2 propagated stale-timeout errors. No production behavior change at that test run.
- Focused GREEN: the same three regression behaviors pass after the fix; no real JDT or product model invoked.
- Direct regression: JdtProjectSessionTest 37, JdtNavigationResolverTest 2, EntryCodeCollectorTest 4; failures/errors/skips all zero in completed Surefire reports. Worker's wrapper omitted the long Maven command's session handle and exit footer; do not claim its Maven exit was captured. The focused three-test command did return BUILD SUCCESS.
- Final coordinator verification: scoped Spotless check of both changed Java files, exit 0 / BUILD SUCCESS; git diff --check clean. No full suite or customer tool execution.
- Independent scoped static review: no actionable findings; progress/jdt-timeout-cache-review.md.
- Protected more-findings.md SHA-256 remains 59b8381e7e81e3105ed6c6a8d93ce1dbea0247735bf1e6227d8f842b0d1d7f8e.

## Blockers

- None.

## Exact next action

- Hand off the completed bounded fix. Do not claim the historical seven entries restored, JDT slow-query cause located, or whole technical plan accepted. No commits/push performed.

## Resume checks

- Check this progress and worker reports; do not repeat the completed seven-entry diagnostic run.

## Plan closeout destinations

- Durable decisions: docs/modules/java-code-engines/jdt-engine.md
- Remaining issues: docs/supplements/implementation-lessons-and-followups.md, section 21.3
- Verification: docs/supplements/jdt-definition-query-failure-experiment.md
