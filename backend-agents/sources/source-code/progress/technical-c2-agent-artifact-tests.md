# Progress: Technical C2 Agent/artifact RED tests

- Status: C2 RED ESTABLISHED
- Agent role: Test owner; tests/fixtures/docs only, no production changes
- Started: 2026-09-26
- Scope: FAILED technical-run inspection and exact installed concrete artifact reads through the real Agent and canonical stores; verify BLOCKED output is persisted before Agent marks the run FAILED
- Owning plan: `docs/plans/technical-analysis-cli-and-vue-cleanup-design.md`, C2
- Current branch/worktree: `codex/technical-analysis-cli-vue-deps`, shared source-code checkout

## Contract under test

- A FAILED technical run may still expose its persisted technical output and only the concrete files named by publications actually present in that output.
- The reader must reopen installed module receipts/payloads and apply the exact `TechnicalArtifactQueryKey` filename allowlist; an absent step publication, unknown/private key, or business artifact key is rejected.
- The Agent execution path must save a BLOCKED technical output and then transition the run to FAILED, so the output remains inspectable after execution.

## Current state

- Added a real-store/Agent test for installed module 5/6 files and rejection of an uninstalled APPLICATION_PROFILE or business artifact query.
- Added a separate enum-closure assertion for the concrete ten-file query keys.
- Added a second test using `LocalRepositoryAnalysisAgent.executeStep`, a real run registry, and a coordinator returning a BLOCKED technical output. It asserts FAILED lifecycle and a freshly reopened identical output.
- The lifecycle test uses existing `PREPARE_MATERIALS` only to exercise the generic output persistence/terminal-state path; it does not claim the technical operation is formally routed. The future technical intent/CLI integration still needs its own test when that contract is added.
- Corrected three test-local compilation issues found on the first selector invocation; the rerun contains only missing production-contract symbols.
- Final selector RED is due to missing `TechnicalArtifactQueryKey`, `CompletedTechnicalArtifactReader`, `TechnicalCheckpointArtifactReader`, and `ArtifactView.technicalArtifactQueryKey()`; test methods did not execute. The Maven slot is released.
- No Maven command has been started for this selector; waiting for the parent to finish the JDT helper selector before taking the serialized Maven slot.

## Changed files

- `progress/technical-c2-agent-artifact-tests.md`
- `src/test/java/org/sourceanalysis/app/runtime/TechnicalArtifactQueryAgentTest.java`
- `docs/modules/technical-analysis/cli-and-runtime.md`

## Verification

| Command | Result | Notes |
| --- | --- | --- |
| `git status --short` | completed before this edit | Shared worktree has extensive pre-existing and parallel changes; preserved them. |
| `mvn -Dmaven.repo.local=/private/tmp/source-analysis-technical-m2 -o -t .mvn/toolchains.local.xml -DskipITs -Dtest=TechnicalArtifactQueryAgentTest test` | expected RED | After test-local fixes, `testCompile` failed with 12 missing-symbol errors for the frozen typed technical query/reader seam; no test method ran. |
| `git diff --check -- src/test/java/org/sourceanalysis/app/runtime/TechnicalArtifactQueryAgentTest.java progress/technical-c2-agent-artifact-tests.md docs/modules/technical-analysis/cli-and-runtime.md` | passed | No whitespace errors in edited test/progress/docs paths. |

## Constraints

- Do not edit production code owned by Terra.
- Do not run customer build/model code or the full suite.
- The C2 artifact/Agent RED handoff is ready; wait for the parent to schedule the next serialized work.
