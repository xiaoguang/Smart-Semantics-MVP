# Progress: immutable technical result list contracts

- Status: COMPLETE
- Agent role: direct test author, Luna / xhigh
- Model: GPT-6 Luna / xhigh
- Started: 2026-09-27
- Last updated: 2026-09-27
- Scope: add only the missing direct defensive-copy tests for `TechnicalRunOutput.problems()` and both `CodeReadingMaterialSet.FrontendSelection` lists; migrate the test-owned readiness reflection helper to the current two-argument method. No production edits.
- Owning plan: [technical analysis CLI and Vue cleanup](../docs/plans/technical-analysis-cli-and-vue-cleanup-design.md)
- Approved inputs: source-code instructions, TDD guidance, and parent task assignment
- Current branch/worktree: `codex/technical-analysis-cli-vue-deps`, formal source-code checkout

## Completed

- Confirmed the existing problem-list test uses `List.of` and does not check defensive copy or accessor immutability.
- Confirmed no direct `FrontendSelection` test mutates either constructor input or returned list.
- Located the test-only reflection helper which calls private `javaReadinessRequest(ReadySourcePreparation)`; it is used by three focused readiness tests.

## Current state

- Added the two direct value-contract tests with existing non-empty fixture data and migrated the helper to reflect the actual two-argument method with `technicalJavaConfig()` output. The parent released the single named Maven run slot.

## Changed files

- `src/test/java/org/sourceanalysis/app/runtime/TechnicalAnalysisRunOutputV8Test.java`
- `src/test/java/org/sourceanalysis/app/analysis/material/CodeReadingMaterialFrontendV2Test.java`
- `src/test/java/org/sourceanalysis/app/adapter/cli/TechnicalAnalysisSourceAdmissionTest.java`
- `docs/modules/technical-analysis/cli-and-runtime.md`
- `docs/analysis-steps/05-business-flows.md`
- `progress/technical-list-immutability-tests.md`

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| Initial combined command | Partial: 2 named tests passed; 1 selector typo did not match | `CodeReadingMaterialFrontendV2Test#frontendSelectionSnapshotsInputListsAndReturnsUnmodifiableLists` and `TechnicalAnalysisSourceAdmissionTest#collectCodeConfigurationForwardsExternalCompilationTargetIntoReadiness` each passed 1/1 (Maven 32.409 s). `TechnicalRunOutputV8Test` was a typo and matched no class. |
| `mvn -Dmaven.repo.local=/private/tmp/source-analysis-technical-m2 -o -t .mvn/toolchains.local.xml -DskipITs '-Dtest=TechnicalAnalysisRunOutputV8Test#problemsSnapshotsInputAndReturnsUnmodifiableList' test` | GREEN | Tests run: 1, failures/errors/skips: 0 (Maven 2.980 s). |

## Decisions

- Verify behavior through non-empty immutable result values, not by inspecting constructors or bytecode.
- Keep the old one-argument private reflection target out of tests; invoke the current two-argument method with the parsed `TechnicalJavaConfig` value.

## Blockers

- None.

## Exact next action

- Report the three GREEN direct outcomes and the minimal test-only readiness reflection migration to the parent/Terra; stop without production edits or another build.

## Resume checks

- Re-read this progress record and inspect Git status before resuming.
- Do not edit production classes or run a broader suite.

## Plan closeout destinations

- Durable decisions: `docs/modules/technical-analysis/cli-and-runtime.md` and `docs/analysis-steps/05-business-flows.md`.
- Remaining issues: any residual static analyzer findings stay with the production cleanup owner.
- Verification and output references: this progress record and parent-task handoff.
