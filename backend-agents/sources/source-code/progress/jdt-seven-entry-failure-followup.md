# Progress: JDT seven-entry failure follow-up

- Status: COMPLETE (bounded investigation; no production fix)
- Agent role: GPT-6 Sol/xhigh debugging and documentation
- Started: 2026-09-28
- Last updated: 2026-09-28
- Scope: Continue the user-authorized investigation of two definition failures affecting seven entries. Preserve production timeout, cache and navigation behavior; gather detailed observations in an isolated driver.
- Owning plan: Fixed-source technical acceptance follow-up, not the full business-generation plan.
- Approved inputs: Existing R0/R1, official 106-JAR classpath/effective POM, fixed commit and installed JDT.
- Current branch/worktree: codex/technical-analysis-cli-vue-deps; existing dirty work preserved.

## Completed

- Rechecked prior two-session results and current exception/cache implementation.
- Read-only parallel audit assigned; no second heavy process.
- Seven-entry experiment running through production `session.catalog/collect`, using canonical `/private/var/folders` LSP URIs and leaving stderr unread as production does.
- Reproduced a 30-second `TimeoutException` at physical request89, `StringUtil.java#290:30` (`new ArrayList<Long>()`). Its original future returned successfully with `[]` after51,404ms.
- `/material/delete` and `/material/batchUpdate` subsequently failed by replaying the cached exception despite that successful late completion. This establishes stale failure propagation in the current experiment, not the unknown trigger of the original R1 failures.
- Native sampling captured; Java attach diagnostics denied/timed out. stderr remained945bytes at the three completed entries, so pipe saturation is not established.
- All seven selected entries finished: three contexts saved, four exceptions caused by request89 timeout or its stale cache. 2,891 physical queries eventually completed normally;705 cache hits; one physical wait exceeded30seconds. Total830.734seconds.
- The two original R1 failure positions succeeded through the production URI/navigation path (6ms and15ms). Historical trigger still unknown.
- Updated durable experiment report, current acceptance link and existing query-failure backlog subsection. No separate duplicate issue or production change.

## Current state

The session is closed and driver exited0. Investigation confirmed stale timeout failure propagation after late normal response. The underlying JDT delay is not localized; no further full or targeted run is pending. Formal outputs remain unchanged.

## Changed files

- This progress file.
- Ignored `.workspace/jdt-two-query-diagnosis-20260928/DefinitionFailureProbe.java` diagnostic instrumentation.
- `docs/supplements/jdt-definition-query-failure-experiment.md`
- `docs/supplements/technical-analysis-fixed-source-acceptance.md`
- `docs/supplements/implementation-lessons-and-followups.md` existing §21.3

## Verification

Raw experiment: `.workspace/jdt-two-query-diagnosis-20260928/seven-entries-1/`. No production tests/builds or business calls. The original two-query probe used a noncanonical URI alias; current collection uses production URI construction, so this comparison removes that earlier limitation.

Input hash still matches R1 (`0ee9b7f57c7cb409433625753825438893e9796a4b1453b50edc532c3bee4bb9`); protected more-findings hash remains `59b8381e7e81e3105ed6c6a8d93ce1dbea0247735bf1e6227d8f842b0d1d7f8e`. Raw stderr could not be read after close (`Stream closed`); byte counts, workspace log, query journal and native sample retained. Do not claim a saved stderr file for this run.

## Decisions

- Do not equate a successful fresh query with historical repair.
- Do not regenerate formal R1/R2/R3 or run all entries.
- Keep stderr handling equivalent to production during the selected-entry run; capture it on shutdown.
- A production behavior change remains separate from this investigation.

## Blockers

Original failure records do not retain the trigger. Current timeout/late-success/cache mechanism is confirmed; why the physical query took51seconds remains under investigation.

## Exact next action

Report confirmed findings and proposed narrow adapter handling. Production retry/cache changes require their own direct tests and contract update; do not silently implement a new policy during this diagnosis.

## Plan closeout destinations

- Findings: docs/supplements/jdt-definition-query-failure-experiment.md
- Unresolved issue: docs/supplements/implementation-lessons-and-followups.md
