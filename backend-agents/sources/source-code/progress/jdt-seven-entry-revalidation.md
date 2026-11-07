# Progress: Seven-entry revalidation and slow JDT query diagnosis

- Status: BOUNDED_VERIFICATION_FINISHED_WITH_OPEN_ROOT_CAUSE
- Agent role: debug and verification
- Model: GPT-6 Sol / xhigh
- Started: 2026-09-29
- Last updated: 2026-09-29
- Scope: Recheck exactly seven previously failed entry seeds and record JDT startup JFR; no production algorithm change or formal artifact overwrite.
- Owning plan: technical-analysis-cli-and-vue-cleanup-design; bounded user-requested follow-up.
- Approved inputs: existing technical-v2.yaml, fixed R0, official Maven outputs, seven saved R1 entry seeds.
- Current branch/worktree: codex/technical-analysis-cli-vue-deps; formal source-code directory.

## Completed

- Read existing timeout experiment, fixed client contract and current dirty workspace.
- Located existing process-isolation injection seam for profiling JDT without production changes.

## Current state

Seven-entry production-collector run finished in ignored `attempt-1`: six returned contexts, batchSetStatus timed out. A definition in LogService took 50.629s and returned normally; later consumers reused the late success. JFR records two definition threads waiting in `waitForLifecycleJobs -> JobManager.join`, while Eclipse workers are idle. Worker-3's ThreadEnd is recorded immediately after its wait ends. The specific lifecycle job state/scheduling cause is not yet established. Historical 51.404s itself has no Java stack capture.

The bounded one-entry jobs-trace attempts 2 and 3 failed before JDT session startup: a diagnostic prefix reader rejected JFR and Equinox bootstrap output. That reader was removed after checking LSP4J's existing parser. Attempt-4 then completed batchSetStatus: 40 methods, 138 calls, 350 RPCs, no remote failure, max request 9.457s. Its LogService query took 27ms. All seven entries now have returned contexts across two sessions, not one clean seven-entry pass.

Installed FrameworkDebugOptions does not consume the osgi.tracefile property into its output file; trace writer falls back to stdout. Last bounded follow-up attempt-5 added a transparent buffered stdout tee. Its #89 StringUtil definition took 52.308s, returning [] after the caller timed out. JFR confirms lifecycle join wait again; Worker-7 was awakened then ended, all other workers were sleeping. Actual stdout records options loaded but no Jobs schedule/start/end trace. This bounds the root-cause claim to lifecycle waiting, not a proven scheduler defect. No additional run is planned in this request.

## Changed files

- This progress file.
- Ignored DefinitionFailureProbe.java: optional JFR startup instrumentation only.
- Ignored JfrWaitReport.java: uses JDK RecordingFile to extract stacks and wait totals.
- Ignored jobs.options: existing Eclipse job tracing switches for one follow-up entry, not a production config change.
- Updated durable experiment, fixed-source acceptance follow-up and backlog §21.3; historical run outcomes preserved.

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| Current git status | inspected | pre-existing changes preserved |
| Seven-entry collector attempt-1 | exit 0; per-entry 6 success / 1 timeout | 2,992 normal final RPC completions, 1,373 cache hits |
| First-entry attempt-4 | exit 0; entry success | 40 methods, 138 calls; 350 normal RPC completions |
| First-entry attempt-5 | exit 0; entry timeout | 89 normal final completions; definition52.308s; JFR lifecycle wait |
| Protected document / old R3 hashes | unchanged | recorded in root tool output |

## Decisions

- Same source, 106-JAR input, Java 8 target and 30-second query timeout.
- No Maven, customer build, Activity, business model or whole-repository rerun.
- Separate returned entry material from semantic/link accuracy and from formal publication.

## Blockers

Exact lifecycle job identity and scheduling cause remain unverified. Two slow JFR windows locate the wait but do not prove the worker-retirement hypothesis. First entry still unstable; seven returned contexts do not equal stable full acceptance.

## Exact next action

Report bounded findings and the unresolved scheduler cause. No active JDT process or additional rerun; do not replace formal coverage with combined diagnostic contexts.

## Resume checks

Check active process and latest events before restarting; never overwrite previous experiment folders.

## Plan closeout destinations

- Durable decisions: existing JDT engine design only if verified contract changes are needed.
- Remaining issues: implementation-lessons-and-followups.md.
- Verification and output references: jdt-definition-query-failure-experiment.md.
