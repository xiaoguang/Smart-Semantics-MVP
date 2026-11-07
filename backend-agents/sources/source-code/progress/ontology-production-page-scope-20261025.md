# Progress: ontology production page scope

- Status: COMPLETE (finite page-scope selector only)
- Agent role: bounded Java scope-selection work unit
- Model: GPT-6 Sol / xhigh coordination; Luna / xhigh tests; Terra / xhigh production
- Started: 2026-10-25
- Last updated: 2026-10-25
- Scope: OntologyTaskPlanner, finite OntologyUseScopeSelection, direct page-driven selection tests, and the input-contract scope-selection section
- Owning plan: docs/plans/evidence-ontology-production-remediation-implementation.md
- Approved inputs: real saved materials and manifest contracts, frozen fixture; no customer raw input
- Current branch/worktree: shared existing checkout; no new branch or worktree

## Completed

- Read scoped repository guidance, progress template, and approved plan.
- Inspected shared worktree status before edits; unrelated changes retained.
- Fixed the proposed typed selector signature against real `OntologyUseMaterials` and `UseTaskManifest` APIs.
- Luna/xhigh generated the bounded direct JUnit file through the logged-in ChatGPT fast runner. Reviewer renamed one misleading test method; its assertion stayed unchanged.

## Current state

- Root's first serial behavior GREEN passed all six page-selection tests. The seventh bounded-reader test then produced only the two expected missing-method diagnostics. Terra added two package-private array copies and changed the selector to read only those; root's serial follow-up passed seven page-selection tests and six adjacent material-owner tests. Luna then created a private typed Java harness under W for the historical 370/395 comparison; its first root compilation found one unmatched parenthesis before loading historical data, and Luna corrected only that syntax. Root's locked 6GB Java rerun passed the actual typed comparison: default 29 entries/370 tasks and two additional entries 31/395, with exact page/entry/task sets, zero missing/extra tasks, zero new dependency additions/gaps, and saved source-map/native-manifest SHA agreement. The first external `/usr/bin/time -l` failed after Java exit on sandbox `sysctl kern.clockrate`, but root independently reran the same Java harness via Python `getrusage`: child exit 0 in 50.724 seconds and one-process peak RSS 5,462,085,632 bytes (5.09 GiB), with `-Xmx6g`. This establishes selector/golden correctness, not scoped end-to-end throughput or memory improvement. Independent Sol scope review found no selector C/I; its one adjacent temporary executor-guard Critical was fixed under a separate test-first work unit and Sol confirmed resolution. Formal scoped execution is tracked separately.

## Changed files

- progress/ontology-production-page-scope-20261025.md
- src/test/java/org/sourceanalysis/app/analysis/interpretation/ontology/OntologyPageDrivenSelectionTest.java
- .workspace/ontology-production-remediation-20261025/briefs/page-scope-tests.md
- src/main/java/org/sourceanalysis/app/analysis/interpretation/ontology/OntologyTaskPlanner.java
- src/main/java/org/sourceanalysis/app/analysis/interpretation/ontology/OntologyUseScopeSelection.java
- src/main/java/org/sourceanalysis/app/analysis/interpretation/ontology/OntologyUseMaterials.java
- docs/modules/evidence-ontology/source-first-input-contract.md
- .workspace/ontology-production-remediation-20261025/briefs/page-scope-implementation.md
- .workspace/ontology-production-remediation-20261025/historical-typed-scope-golden/HistoricalTypedScopeGolden.java
- .workspace/ontology-production-remediation-20261025/historical-typed-scope-golden/HistoricalTypedScopeGolden-README.md

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| `run_development.py page-scope-tests-01 tests ...` | Failed before model response | Default sandbox denied Codex local state initialization; preserved receipt. |
| `run_development.py page-scope-tests-02 tests ...` | Completed | Luna/xhigh, ChatGPT, fast; business calls 0; original response preserved. |
| JUnit `OntologyPageDrivenSelectionTest` | Passed in later rows | Root coordinates targeted RED and GREEN serially. |
| Root direct RED at `verification/page-scope-red` | Expected failure | 15 missing type/method compiler diagnostics; root inspected receipt. |
| `run_development.py page-scope-implementation-01 implementation ...` | Completed | Terra/xhigh, ChatGPT, fast; business calls 0; original response preserved. |
| Root first GREEN at `verification/page-scope-green` | Passed | Six direct page-selection tests. |
| `run_development.py page-scope-bounded-read-tests-01 tests ...` | Completed | Luna/xhigh, ChatGPT, fast; business calls 0; seventh direct test added. |
| Root bounded-reader RED at `verification/page-scope-bounded-read-red` | Expected failure | Four references to two missing package-level accessors only. |
| `run_development.py page-scope-bounded-read-implementation-01 implementation ...` | Completed | Terra/xhigh, ChatGPT, fast; business calls 0; bounded copies only. |
| Root bounded GREEN at `verification/page-scope-bounded-green` | Passed | Seven page-selection tests and six material-owner tests, no skips. |
| `run_development.py historical-typed-scope-golden-luna-01 tests ...` | Completed | Luna/xhigh, ChatGPT, fast; private Java harness and README, business calls 0; original response preserved. |
| Root first private historical harness compile at `verification/historical-typed-scope-golden` | Syntax failure before loading data | One extra `)` in audit scenario map insertion; not a typed selection outcome. |
| `run_development.py historical-typed-scope-golden-luna-syntax-02 tests ...` | Completed | Luna/xhigh, ChatGPT, fast; removed the one extra parenthesis only; business calls 0, original response preserved. |
| Root second private historical typed Java run | Java PASS; external measurement failed | Actual selector matched historical 29/370 and 31/395 with exact task sets and native manifest canonical SHA; `/usr/bin/time -l` lacked sandbox `sysctl` permission after Java finished, so no RSS is claimed. |
| Root direct Python-measured historical typed Java run at `verification/historical-typed-scope-golden-direct` | PASS | Java child exit 0, 50.724 seconds, one-process peak RSS 5,462,085,632 bytes (5.09 GiB) under `-Xmx6g`; exact 29/370 and 31/395, missing/extra 0, gaps/dependency additions 0, saved SHA agreement. |

## Decisions

- Keep global technical index and saved manifest intact; selection operates on the saved graph.
- Test contract: `OntologyTaskPlanner.selectFrontendUses(materials, manifest, additionalEntryIds)` returns `OntologyUseScopeSelection` with typed entry, direct/final/excluded task, dependency addition, gap and defensive receipt accessors.
- True before copy of input contract saved under `.workspace/ontology-production-remediation-20261025/before/docs/modules/evidence-ontology/`; root baseline planner file matched exact pre-edit SHA.
- Root authorized one additional production file, `OntologyUseMaterials`, solely for two bounded defensive package-level readers of useInventory and aliases.uses; its root before file already exists.

## Blockers

- None identified yet.

## Exact next action

- The finite page selector and typed historical golden are accepted. Continue staged kind/v4 work in its separate unit without calling this historical selector measurement an execution throughput proof.

## Resume checks

- Recheck owned files and shared worktree before further edits.

## Plan closeout destinations

- Durable decisions: input contract scope-selection section.
- Remaining issues: progress record and root coordination.
- Verification and output references: this progress file and root's serial test output.
