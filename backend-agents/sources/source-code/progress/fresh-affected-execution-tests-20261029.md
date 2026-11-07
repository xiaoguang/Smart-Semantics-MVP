# Progress: affected COMPUTATION execution test

- Status: COMPLETE
- Agent role: Test author
- Model: GPT-6
- Started: 2026-10-29
- Last updated: 2026-10-29
- Scope: Add one formal scripted CLI execution test for a single affected COMPUTATION task. Tests only; no test/build execution.
- Owning plan: Parent's T2C affected execution task.
- Approved inputs: Existing mixed dependency execution fixture/helper in `OntologyUseConfiguredRuntimeTest` and the saved-material contract.
- Current branch/worktree: Shared user-approved dirty checkout.

## Completed

- Located `OntologyUseConfiguredRuntimeTest.java` under the artifact test package.
- Added a bounded helper flag and branch that reuse the existing real mixed CATALOG fixture after the baseline full-scope CATALOG is queued and its program-issued manifest is reopened.
- Added `scopedAffectedComputationCatalogExecutesOnlyTheIssuedTaskAndReopensSubset`, selecting one independent COMPUTATION from the generated final closure, queueing a second CATALOG with the same LOCAL prerequisite and `--affected-task-ref`, then executing only that second run.
- The new assertions cover frozen v16/full-scope identity, one scripted COMPUTATION Provider request, module v9 and coverage v3, exact one-task stage/outcome, incomplete full-scope status, authenticated LOCAL prerequisite, preserved source/manifest bindings, a fresh scoped Reader, fresh task-result artifact query, and HTML artifact reopen.
- Existing helper call paths retain the legacy `false` branch and were not otherwise changed.
- After root's first run stopped on fixture ordering, changed only the two `selectedTaskRefs` comparisons: persisted Set membership versus the full generated closure, and affected request membership versus baseline request. Ordered expansion/frozen/stage arrays remain strict.

## Current state

- Test source is authored; root owns serial compilation and RED execution. The set-order fixture correction is ready for a rerun and was not executed here.
- The baseline full-scope CATALOG is queued for its actual generated manifest/scope and is never executed in this branch. Only the filtered second CATALOG is executed.

## Changed files

- `src/test/java/org/sourceanalysis/app/artifact/OntologyUseConfiguredRuntimeTest.java`
- `.workspace/fresh-recognition-thin-remediation-20261029/reports/affected-execution-tests.md`
- This progress record.

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| `git status --short` | Read-only | Shared checkout has unrelated pre-existing changes; the target test file is already modified in the shared worktree. |
| Helper/source searches and targeted source reads | Read-only | Found the existing real `ontology-single` prerequisite, queue-only full CATALOG, generated mixed manifest and fresh CLI/provider-capture seam. |
| Test/build execution | Not run by assignment | Root owns serial compile and RED run. |
| Root-reported first focused run | Fixture assertion stopped before execution | Persisted `OntologyInputs.selectedTaskRefs()` is set-valued; corrected the affected comparisons to ignore iteration order. |

## Decisions

- Reuse the existing real scripted provider and fresh CLI process helper; add a narrow bounded case only.
- Baseline full-scope CATALOG requests may be queued for manifest discovery but will never be physically executed.
- Require `ModuleReceipt.moduleVersion() == v9` and `ontology-use-coverage-v3`, per root's frozen T2 contract; do not invent a catalog producer field.
- Compare public Set-valued `selectedTaskRefs` by exact membership, while preserving order assertions for explicitly ordered frozen-scope, expansion, receipt and stage arrays.

## Blockers

- The current expected RED has not been observed by this agent; root must compile and run the exact selector serially.

## Exact next action

- Root reruns the exact focused selector, records whether it reaches the expected v16 execution guard, and routes any remaining fixture issue before accepting it as a product failure.

## Resume checks

- Do not run tests/builds or invoke live/customer models/scanners.
- Modify only `OntologyUseConfiguredRuntimeTest.java` plus this progress/report.

## Plan closeout destinations

- Durable decisions: parent T2C requirements.
- Remaining issues: subset execution/publisher/reader wiring.
- Verification and output references: `.workspace/fresh-recognition-thin-remediation-20261029/reports/affected-execution-tests.md` and root's focused run report.
