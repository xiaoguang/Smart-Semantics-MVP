# Progress: technical retired material route green

- Status: COMPLETE — scoped implementation and direct verification finished; no fixed-customer-source acceptance implied.
- Agent role: production implementation
- Model: gpt-5.6-terra / xhigh
- Started: 2026-09-27
- Last updated: 2026-09-27
- Scope: Retire the obsolete configured `plan-materials` → direct `materials-only` production route after the three R1/R2/R3 technical commands have fixture coverage. Preserve historical `READING_MATERIALS_ONLY` output readers, RepositoryRunStateV4 readers, and configured inspect/artifact behavior.
- Owning plan: docs/plans/technical-analysis-cli-and-vue-cleanup-design.md (C8)
- Approved inputs: Luna's RED `SourceAnalysisConfiguredEntryPointTest#retiredPlanMaterialsIsRejectedBeforeLoadingConfiguration` (1 test, 1 behavioral failure because the old command still loaded configuration); root's bounded deletion instructions.
- Current branch/worktree: `codex/technical-analysis-cli-vue-deps` / formal source-code checkout

## Completed

- Read the complete scoped `AGENTS.md`, the active technical README/CLI contract, the retirement plan, and the supplied RED test.
- Audited consumers: `PersistedTechnicalRunExecutor` is used only by `SourceAnalysisExecution.executeMaterialsOnly`; `TechnicalAnalysisWorkflow` and `TechnicalAnalysisWorkflowResult` are used only by that executor and their two dedicated runtime tests.
- Confirmed historical `READING_MATERIALS_ONLY` run-output and public-query tests create/read saved outputs directly and do not depend on the retired configured route. They remain in scope as retained historical readers.
- Removed configured and direct CLI `plan-materials` handling and the `materials-only` dispatch; configured rejection now occurs immediately after argument parsing and before configuration probing.
- Removed the exclusive one-shot wrapper/configuration/result production types and their dedicated workflow tests; retained shared JDT, canonical publication, persistence, material-builder, run-output and query code.
- Updated legacy configuration-negative tests so they enter `activities` only to reach the same shared validation boundary; removed tests whose sole contract was the retired `materials-only` execution behavior.
- Updated current technical, source-preparation and Java-engine documentation so it distinguishes the retired producer from historical read-only compatibility and fixed-source work still pending.

## Changed files

- Production: `SourceAnalysisCli`, `SourceAnalysisExecution`, and `RepositoryRunConfiguration`.
- Deleted production: `PersistedTechnicalRunConfiguration`, `PersistedTechnicalRunExecutor`, `TechnicalAnalysisWorkflow`, and `TechnicalAnalysisWorkflowResult`.
- Deleted tests: `TechnicalAnalysisWorkflowTest` and `TechnicalAnalysisWorkflowSelectedEntryExecutionTest`.
- Direct tests: `ConfiguredSourceAnalysisRuntimeTest` and `SourceAnalysisModelJobsConfigurationTest`; the retirement/direct-CLI contract tests are Luna-owned fixtures.
- Durable docs: root `README.md`, Step05 description, technical README/CLI contract, source-preparation README, Java-engine integration guide, and repository-run README.
- Progress: this file.

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| `SourceAnalysisConfiguredEntryPointTest#retiredPlanMaterialsIsRejectedBeforeLoadingConfiguration` (Luna) | RED | 1 test, 1 behavioral failure: the old command still loaded configuration. |
| Same selector after retirement patch | GREEN | 1 test, 0 failures/errors/skips; 24.508 s Maven total. |
| `SourceAnalysisCliContractTest#rejectsRetiredPlanMaterialsWithoutInvokingThePublicAgent` | GREEN | 1 test, 0 failures/errors/skips; 3.070 s Maven total. |
| `ConfiguredSourceAnalysisRuntimeTest#rejectsInvalidEngineAndUnknownConfigurationBeforeCreatingRunOrLaunchingTools` | GREEN | 1 test, 0 failures/errors/skips; 2.929 s Maven total. |
| `SourceAnalysisModelJobsConfigurationTest#strictYamlParsingRejectsASecondDocumentBeforeStateOrProviderAccess+oldRootAndSecondProviderConfigAreRejectedInModelExecutionMode` | GREEN | 2 tests, 0 failures/errors/skips; 2.954 s Maven total. |
| `LocalRepositoryAnalysisAgentExecutionTest#finishesAMaterialsOnlyRunWithoutStartingActivitiesProcessesOrAReport` | GREEN | 1 test, 0 failures/errors/skips; 2.927 s Maven total. |
| `ModelBatchAnalysisRunOutputTest#roundTripsReadingMaterialsOnlyOutputWithV5ManifestAndNoLegacyCompletion` | GREEN | 1 test, 0 failures/errors/skips; 2.789 s Maven total. |
| `PublicBusinessArtifactQueryContractTest#materialsOnlyRunExposesOnlyItsBusinessMaterialsWithoutCallingTheReader` | GREEN | 1 test, 0 failures/errors/skips; 2.923 s Maven total. |
| `git diff --check` plus scoped reference audit | GREEN | no whitespace errors; no source/test consumer remains for the four deleted exclusive production types. |

## Decisions

- Keep `READING_MATERIALS_ONLY`, `RepositoryRunStateV4`, and existing historical inspect/artifact readers. They are persisted-output compatibility, not live `plan-materials` execution.
- Do not delete shared JDT, publication, persistence, or material-builder code merely because the retired wrapper called it.

## Blockers

- None in this scope.

## Exact next action

- Fixed-source Maven/JDT/Vue-to-SQL acceptance remains a separate, unrun workflow.

## Resume checks

- Re-read this file and the durable CLI contract before later alias/address-mapping work; do not restore a `materials-only` producer to service historical readers.

## Plan closeout destinations

- Durable decisions: docs/modules/technical-analysis/README.md, docs/modules/technical-analysis/cli-and-runtime.md, README.md, tools/repository-run/README.md, and the Step05 consumer description.
- Remaining issues: route deletion does not prove fixed-source Maven/JDT/Vue-to-SQL acceptance.
- Verification and output references: only named retirement selectors; no customer Maven/JDT/Node/model execution.
