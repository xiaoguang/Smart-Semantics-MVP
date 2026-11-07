# Progress: ontology page scope to versioned freeze

- Status: COMPLETE (finite scope queue/freeze and temporary execution guard only)
- Agent role: serial owner of the unified scoped v12 ontology branch
- Model: GPT-6 Sol / xhigh coordination; Luna / xhigh tests; Terra / xhigh implementation; all development calls fast
- Started: 2026-10-25
- Last updated: 2026-10-25
- Scope: new scoped branch in OntologyConfiguredRuntime, OntologyRunInputs, OntologyRuntimeCodec, ontology request dispatch in FileSystemAnalysisRunRegistry, directly related tests and input contract
- Owning plan: docs/plans/evidence-ontology-production-remediation-implementation.md
- Approved inputs: saved source/test/design contracts; no customer raw or historical large manifest
- Current branch/worktree: existing shared checkout; no new branch or worktree

## Completed

- Root reserved OntologyConfiguredRuntime and the ontology request-v8 input/codec/registry seam for this serial work unit; Hydration owns Preparer/Validator.
- Traced the current v5 configuration, v7 request, v8 private freeze, and saved use-manifest preparation order.
- Recorded one finite, shared v12 field set and current scoped selection sequence in the input contract.
- Luna/xhigh/fast created the direct four-test scoped request/codec/freeze file from the two-entry synthetic fixture; reviewer corrected one test-helper return type before RED.
- The first root RED exposed a missing realpath normalization in the new fixture test, matching an existing macOS-specific fixture precondition; corrected only that test. The first result is not accepted as feature RED.
- Root's physical-path re-RED has two expected new-feature failures and two passes; the existing legacy start positive control separately passed. Luna/xhigh/fast added a fifth direct-Agent test that exercises the saved request through the formal Agent and expects an explicit pre-Provider scoped-stage gate.

## Current state

- The physical-path feature RED was established for v8 decoding and scoped start. Root verified the narrow v8 codec and legacy start 2/2 GREEN, and separately compiled the provisional preparation seam with two legacy entry tests 2/2 GREEN (`verification/scoped-preparation-seam-legacy-green`).
- Scoped SINGLE start connects full use preparation and page selection, applies nonempty old SINGLE restrictions, retains actual dependency closure, freezes v12 and queues the matching v8 request. Root compiled and ran its four direct selectors 4/4 GREEN (`verification/scoped-selection-start-green`) before the latest changes. The selection receipt remains the full planner candidate receipt; the separate final-ref digest records any narrowing.
- The bounded v12 reopen/preflight implementation is now in source: strict streamed v12 dispatch validates its closed orchestration, identity and digests; scoped preflight recomputes from saved arguments and frontend identities and compares the full frozen document, reference, request and source basis. Nonempty old restrictions now use the existing expansion API without copying the manifest to read mappings. Root compiled and ran six direct selectors 6/6 GREEN (`verification/scoped-selection-reopen-green`), including the repaired two-entry narrowing fixture and valid reopened preflight with receipt/final-ref drift rejection. Scoped v8/v12 can queue and reopen; a temporary executor guard explicitly rejects execution before Provider pending the real kind/protocol consumer. Root then ran the seven direct scoped selectors 7/7 GREEN (`verification/scoped-agent-stage-guard-green`), including the formal Agent guard, and the directly covering old single→catalog→JSON/Markdown/HTML chain 1/1 GREEN (`verification/scoped-guard-legacy-execution-green`).
- Independent Sol/xhigh/fast read-only review `scope-core-sol-review-01` found one Critical in the temporary guard: `PersistedOntologyRunExecutor.execute` diverted to the legacy technical executor when `useExecutionContext` was null, before the guard in `executeUses`; a scoped v8 request with a real legacy singleton ref could reach Provider through direct Agent. Luna/xhigh/fast added an exact null-context direct-Agent regression. Root compiled and observed accurate behavior RED at `verification/scoped-null-context-guard-red`: the real execute call threw no exception, confirming bypass. Terra/xhigh/fast `scope-core-null-context-guard-terra-01` moved the temporary guard into `execute()` immediately after request/lifecycle checks and before source loading or any context branch, removing the inner guard. Root's serial `verification/scoped-null-context-guard-green` compiled the executor and passed 9/9: new null-context direct Agent, seven scoped tests, and old configured single→catalog→three-format chain, with no skips/container failures. Sol's narrow read-only follow-up `scope-core-guard-sol-followup-01` confirmed the original Critical resolved and found no remaining C/I in the guard relocation. Future real staged consumer must be reviewed again when it replaces the temporary guard.

## Changed files

- docs/modules/evidence-ontology/source-first-input-contract.md (§2.1.2)
- progress/ontology-production-scope-freeze-20261025.md
- src/test/java/org/sourceanalysis/app/artifact/OntologyScopedSelectionFreezeTest.java
- .workspace/ontology-production-remediation-20261025/briefs/scope-freeze-tests-01.md
- src/main/java/org/sourceanalysis/app/adapter/cli/OntologyConfiguredRuntime.java
- src/main/java/org/sourceanalysis/app/runtime/OntologyRunInputs.java
- src/main/java/org/sourceanalysis/app/runtime/OntologyRuntimeCodec.java
- src/main/java/org/sourceanalysis/app/runtime/PersistedOntologyRunExecutor.java
- src/main/java/org/sourceanalysis/app/artifact/FileSystemAnalysisRunRegistry.java

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| Direct scoped request/codec/freeze tests | Physical-path RED | Root `verification/scoped-selection-freeze-physical-red`: 4 new tests, 2 pass and 2 expected fail at v8 codec and scoped start; legacy start positive control 1/1. Existing neutral XML fixture emitted four `Premature end of file` diagnostics. |
| `run_development.py scope-freeze-tests-01 tests ...` | Completed | Luna/xhigh, ChatGPT, fast; business calls 0; original response saved. |
| Root first direct attempt `verification/scoped-selection-freeze-red` | Invalid fixture precondition | 4 tests: 1 pass, 3 fail; two legacy setup failures occurred before v8 assertions because the new test omitted `@TempDir.toRealPath()` required by existing ontology fixtures. Test-only normalization added. |
| `run_development.py scope-freeze-agent-guard-tests-01 tests ...` | Completed | Luna/xhigh, ChatGPT, fast; one direct-Agent guard test added, business calls 0; behavioral RED awaits the first scoped start implementation. |
| First-wave wire and bounded CLI/writer edits | Not run | User reserved compilation and tests to root; no new verification result is claimed. No business model calls. |
| Scoped provisional preparation seam | 2/2 GREEN | Root `verification/scoped-preparation-seam-legacy-green`: compilation and two existing legacy entry tests on the provisional seam. |
| Complete scoped start/write change | 4/4 GREEN | Root `verification/scoped-selection-start-green`: Java 17 compile and four direct tests for v8 codec, legacy compatibility, real scoped queue/v12 freeze, and invalid scope rejection. Business calls 0. |
| Bounded reopen/preflight and old-ref mapping | 6/6 GREEN | Root `verification/scoped-selection-reopen-green`: Java 17 compile and all six direct selectors, including two-entry nonempty old-ref true subset and valid independent v12 preflight with receipt/final-ref drift rejection. No skips or container failure. Business calls 0. |
| Direct-Agent scoped execution | RED then 7/7 GREEN | Root `verification/scoped-agent-stage-guard-red`: valid v12 preflight reached legacy `expandSelection` and rejected a new use-task ref instead of the explicit stage-unavailable code. After the temporary executor guard, root compiled the actual executor and ran seven direct selectors 7/7 GREEN at `verification/scoped-agent-stage-guard-green`, with no skips or container failure. Business calls 0. |
| Legacy single→catalog execution | 1/1 GREEN | Root `verification/scoped-guard-legacy-execution-green`: actual configured CLI single, catalog and JSON/Markdown/HTML artifact read chain passed with null scope, no skips or container failure. Business calls 0. |
| Independent bounded scope-core review | 1 Critical | Sol/xhigh/fast `scope-core-sol-review-01` read only actual scoped diff, no tests or edits; null-context direct-Agent branch bypasses guard. Original answer and receipt in W/development. |
| Direct null-context Agent guard regression | Accurate RED | Luna/xhigh/fast `scope-core-null-context-guard-luna-01` added one method; root `verification/scoped-null-context-guard-red` compiled it and real execute threw no exception, demonstrating bypass. |
| Guard relocation | 9/9 GREEN | Terra/xhigh/fast `scope-core-null-context-guard-terra-01` completed after root RED, business calls 0; root `verification/scoped-null-context-guard-green` compiled executor and passed new direct Agent 1, scoped class 7, old CLI chain 1, no skips/container failures. |
| Guard relocation independent review | C/I clear | Sol/xhigh/fast `scope-core-guard-sol-followup-01` read-only, no tests; original Critical resolved, no further guard C/I. |

## Decisions

- New scope mode is explicit `--scope frontend-registered` under public config-v5; its two legacy task arrays remain present and may be empty only in that mode. Nonempty target-relevant old refs narrow, and `--include-entry` alone adds entries.
- New request-v8 and private config-v12 are separate closed versions; old v7/v8 remain exact. `OntologyRunInputs` gains nullable `ScopedSelection(mode, receiptSha256)` as its tenth component with the old nine-argument constructor retained.
- One v12 `orchestration` field set owns scope, kind, prerequisites, protocol, budget and identity, with unimplemented fields null/empty and rejected at CLI.
- Scoped `start --max-starts N` supplies a general positive budget, alongside existing `maxConcurrentJobs` and Provider `quotaScope`; no historical count or budget constant in production.
- Root reserved the next serial scoped stage vertical for this owner and specified new first-layer module `v4` on the existing Step06/Step07 addresses and three/five file sets; historical v1/v2 and refinement v3 stay closed. The target contract now records v8/v12 kind and exact prerequisite identities, LOCAL Step06 and independent COMPUTATION Step07, an inner native manifest-v1 held once in the new v2 carrier, source-aligned preparation, request fingerprint-v3, and fast-scoped Provider binding. These are design targets, not implemented behavior; root will calibrate the field choices before Luna writes direct tests.

## Blockers

- The finite v8/v12 queue/freeze and temporary pre-branch execution guard are accepted. The real kind/protocol staged consumer later replaces this guard and needs fresh direct review. Historical 370/395 typed Java golden passed under root's locked process; later kind consumers remain open.
- The new scoped v4 publisher/reader, source-aligned input-v2/fingerprint-v3, fast Provider binding and general physical-start budget remain unimplemented. Existing refinement budget has its own fixed 400/6 rules and cannot be reused as the new scoped ceiling.

## Exact next action

- The bounded typed Java historical 370/395 golden and scope-core guard review are complete. Continue the separate staged kind/prerequisite consumer against its direct RED tests while preserving the proven old execution path; do not load the large manifest in this coordinator.

## Resume checks

- Recheck root baseline and shared worktree before production changes; preserve unrelated edits.

## Plan closeout destinations

- Durable decisions: docs/modules/evidence-ontology/source-first-input-contract.md and source-analysis stage orchestration contract.
- Remaining issues: root-owned historical typed-selector golden, stage kind/prerequisite consumers and full new-process validation.
- Verification and output references: this progress and root's serial receipts.
