# Progress: source-preparation-step5-consumer-tests

- Status: COMPLETE
- Agent role: test-first Step 5 consumer contract tests
- Model: GPT-6 Sol
- Started: 2026-09-26
- Last updated: 2026-09-26
- Scope: Add explicit selected-basis model-batch persistence coverage, v4 source-selection loader coverage, and this progress file. Do not edit production code or run Maven.
- Owning plan: docs/plans/source-preparation-implementation-plan.md, Step 5
- Approved inputs: Current source-preparation design/contracts and existing fixtures; no customer source/JDT/model calls
- Current branch/worktree: Formal source-code checkout; shared dirty worktree

## Completed

- Read root/backend/source-code instructions, the Step 5 plan and source-preparation module contracts; checked root and module Git status before edits.
- Static inspection confirms config loading currently supports only repository-run-config-v2/v3; `PersistedTechnicalRunExecutor` does not validate a selected basis before opening its engine; `DefaultBusinessProcessDiscovery` opens saved material and proceeds to catalog discovery without an admission check.
- Parent approved the v4 selector loader fallback instead of copying a large full-configuration fixture, with whole-load integration explicitly remaining uncovered.

## Current state

- Added the legacy-v2-to-explicit-prepared-basis model-batch persistence test and the package-private source-selection-loader seam tests.
- The source-selection fixture does not exercise the full `RepositoryRunConfiguration.load` path; the v4 whole-load/source-field projection contract remains uncovered because the complete fixture would duplicate a large unrelated config fixture.

## Changed files

- src/test/java/org/sourceanalysis/app/adapter/cli/RepositoryRunConfigurationSourceBasisTest.java
- src/test/java/org/sourceanalysis/app/adapter/cli/ConfiguredSourceAnalysisRuntimeTest.java
- progress/source-preparation-step5-consumer-tests.md

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| `git status --short` (repository root and formal module) | Read-only check | Pre-existing frontend, Activity, source-preparation, docs, and fixture changes preserved |
| Static source/test inspection | Completed | Source config, request binding, technical executor and process discovery paths reviewed; no Maven/build command run per task scope |

## Decisions

- Legacy v2 model-batch promotion must bind the explicitly supplied prepared basis, discard the old registration field from the v3 wire branch, and retain the current policy.
- Verify the promoted basis survives a real run-store queue, close, reopen, and canonical request-v3 serialization.
- Prefer the small source-selection load seam; do not duplicate the large complete configuration fixture in this test.

## Blockers

- `modelBatchRequest(legacyV2Source, selectedPreparedBasis, currentPolicy)` and `loadSourceSelection(schema, source)` are absent at static inspection. Expected RED is based on missing APIs; no test/build was run to observe runtime failure, per instruction.

## Exact next action

- Parent can implement against these test signatures. Suggested selectors: `ConfiguredSourceAnalysisRuntimeTest#modelBatchBindsExplicitPreparedBasisToLegacyV2RequestAndPersistsRequestV3`, `RepositoryRunConfigurationSourceBasisTest#packagePrivateSourceLoaderAcceptsV4SelectionWithoutWholeConfigurationFixture`, and `RepositoryRunConfigurationSourceBasisTest#packagePrivateSourceLoaderRejectsV4SelectionMixedWithLegacySourceFields`. Maven was not run.

## Resume checks

- Re-read this progress file and `git status --short`; preserve all unrelated changes.
- Confirm no production file changed and no Maven process was started.

## Handoff

- Configuration selector: `RepositoryRunConfigurationSourceBasisTest`; expected RED is the absent `RepositoryRunConfiguration.parseSourceSelection(String, ObjectNode)` / `SourceSelection` accessors, plus the mutual-exclusion contract.
- Model-batch selector: `ConfiguredSourceAnalysisRuntimeTest#modelBatchBindsExplicitPreparedBasisToLegacyV2RequestAndPersistsRequestV3`; expected RED is the missing three-argument promotion seam or failure to persist explicit basis as request-v3.
- Configuration loader selectors: the two `RepositoryRunConfigurationSourceBasisTest#packagePrivateSourceLoader...` methods; expected RED is the absent `loadSourceSelection(String, ObjectNode)` seam or failure to reject legacy source fields in v4.
- Not covered here: full `RepositoryRunConfiguration.load` v4 integration, including null legacy source accessors and rejection of a v4 document mixing legacy source fields.

## Plan closeout destinations

- Durable decisions: docs/modules/source-preparation/ and owning Step 5 design
- Remaining issues: progress/source-preparation-execution.md and the plan's Step 5 backlog
- Verification and output references: this test handoff and parent progress
