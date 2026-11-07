# Progress: source analysis CLI capability discovery

- Status: COMPLETE
- Agent role: bounded CLI capability work unit
- Model: GPT-6 Sol / xhigh coordination; Luna / xhigh tests; Terra / xhigh production
- Started: 2026-10-25
- Last updated: 2026-10-25
- Scope: SourceAnalysisCli, finite SourceAnalysisCliCapabilities, direct capability tests, and current-facts capability section in stage orchestration design
- Owning plan: docs/plans/evidence-ontology-production-remediation-implementation.md
- Approved inputs: current CLI parser/dispatcher and artifact contracts; no customer raw
- Current branch/worktree: shared existing checkout; no new branch or worktree

## Completed

- Rechecked root worktree status; unrelated changes preserved.
- Identified the unique CLI source and stage-orchestration contract owner.
- Inspected actual configured parser/dispatcher, technical/source/ontology routes, and artifact key enums.
- Luna/xhigh produced the direct JUnit test from a self-contained, source-free brief; reviewer corrected one false target assertion. The model performed no repository read commands.

## Current state

- Root's direct serial RED ran 12 tests: 6 passed and 6 failed because the standalone discovery forms returned exit 2. Receipt: `verification/cli-capabilities-red/results.json`.
- The discovery entry paths and finite catalog are implemented. Root's direct, legacy-routing, and fresh-main verification passed. This bounded CLI discovery unit is complete; unified execution-result JSON and new reading-kind commands remain separate work.

## Changed files

- progress/ontology-production-cli-capabilities-20261025.md
- src/test/java/org/sourceanalysis/app/adapter/cli/SourceAnalysisCliCapabilitiesTest.java
- .workspace/ontology-production-remediation-20261025/briefs/cli-capabilities-tests-source-free.md
- src/main/java/org/sourceanalysis/app/adapter/cli/SourceAnalysisCliCapabilities.java
- src/main/java/org/sourceanalysis/app/adapter/cli/SourceAnalysisCli.java
- docs/modules/source-analysis-stage-orchestration.md (capability discovery current-facts paragraph only)

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| `run_development.py cli-capabilities-tests-01 tests ...` | Auto-review rejected before start | External model source-read brief considered sensitive export; no process or model call. |
| `run_development.py cli-capabilities-tests-source-free-01 tests ...` | Completed | Luna/xhigh, ChatGPT, fast; no repository read commands; business calls 0. |
| Direct JUnit selector (root) | RED | 12 tests; 6 passed, 6 failed on the missing standalone discovery forms. `verification/cli-capabilities-red/results.json` |
| Baseline comparison; `git diff --check -- SourceAnalysisCli.java` | Passed | Pre-edit CLI matched the requested baseline; the post-edit baseline diff contains only the discovery insertion. |
| Direct JUnit selector (root) | GREEN | `verification/cli-capabilities-green/results.json`: 12 tests passed, 0 failures, 0 skips; two owned production classes compiled. |
| Legacy configured-entry selectors (root) | GREEN | `verification/cli-capabilities-legacy-green/results.json`: 10/10 historical entry tests and 3/3 technical admission tests passed. |
| Fresh packaged main probes (root) | Passed | `verification/cli-capabilities-fresh-main/receipt.json`: five separate processes; help, version, default/explicit JSON returned 0 and unsupported format returned controlled 2, no customer config or business calls. |
| Two new files Spotless apply/check (root) | Passed | `verification/cli-capabilities-format/receipt.json`: both commands exited 0. |
| Formatted direct JUnit selector (root) | GREEN | `verification/cli-capabilities-formatted-green/results.json`: 12/12 passed, no skips. |

## Decisions

- Discovery must run before `--config` parsing and avoid Store/Provider/customer tool initialization.
- Only implemented command syntax is advertised as callable; future stages remain descriptive.
- `start --target` supports current ontology targets under ontology configuration; Activity/Process targets belong to `execute-step`.
- The finite catalog checks its advertised technical operations against the existing dispatch predicate; artifact names indicate query keys, not guaranteed per-run outputs.
- Compared the CLI to `.workspace/ontology-production-remediation-20261025/before/src/main/java/org/sourceanalysis/app/adapter/cli/SourceAnalysisCli.java` before editing: no differences. The existing ontology routing is preserved.

## Blockers

- Original model-writing brief was rejected by automatic approval review for allowing private source export. A source-free bounded brief was approved and used; no remaining approval blocker for test creation.
- No implementation blocker remains in this bounded unit. Unified command-result JSON and later stage commands are separate plan work.

## Exact next action

- Preserve this completed discovery behavior while the root integrates later CLI result and stage features.

## Resume checks

- Recheck owned files and root's serial test receipts before any production edits.

## Plan closeout destinations

- Durable decisions: docs/modules/source-analysis-stage-orchestration.md current-facts capability subsection.
- Remaining issues: root-owned unified command-result and later reading-kind/v12 wiring.
- Verification and output references: this progress file and root's serial test receipts.
