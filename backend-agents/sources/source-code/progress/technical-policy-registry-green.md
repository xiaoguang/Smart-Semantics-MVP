# Progress: technical policy registry validation green

- Status: COMPLETE
- Agent role: production implementation, Terra / xhigh
- Model: GPT-5.6 Terra / xhigh
- Started: 2026-09-28
- Last updated: 2026-09-28
- Scope: restore the production technical policy registry's required UTF-8 sort order and preserve safe `ArtifactStoreException` codes at the configured runtime boundary.
- Owning plan: [technical analysis CLI and Vue cleanup](../docs/plans/technical-analysis-cli-and-vue-cleanup-design.md)
- Approved inputs: parent assignment, scoped instructions, and Luna's two actual RED selectors.
- Current branch/worktree: `codex/technical-analysis-cli-vue-deps`, formal source-code checkout with extensive pre-existing shared changes preserved.

## Completed

- Re-read the scoped source-code instructions and checked the dirty shared worktree before editing.
- Confirmed both actual policy inversions: `PERSISTENCE_MATERIAL_INDEX` precedes the `BUSINESS_*` group, and `REPOSITORY_KNOWLEDGE_BUSINESS_PROCESS_SOURCES_MARKDOWN` precedes `REPOSITORY_KNOWLEDGE_BUSINESS_PROCESSES`.
- Confirmed the production loader derives the registry identity from the policy content; policy reordering requires no hand-written digest update.
- Confirmed `ArtifactStoreException` exposes only published safe codes and is currently swallowed by the configured runtime's generic `RuntimeException` catch.

## Current state

- The policy list is globally sorted by the loader's documented UTF-8 comparator, and the runtime catches `ArtifactStoreException` immediately before its generic runtime catch. No policy object fields were changed. Luna's test-owned invalid policy copy verifies the stable-code boundary independently of the repaired production policy.

## Changed files

- `tools/repository-run/technical-analysis-artifact-policy-set-v1.json`
- `src/main/java/org/sourceanalysis/app/adapter/cli/TechnicalAnalysisConfiguredRuntime.java`
- `docs/modules/technical-analysis/cli-and-runtime.md`
- `progress/technical-policy-registry-green.md`

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| Luna's combined direct RED selector run | RED as intended | 2 tests: the production policy loader raised `ARTIFACT_POLICY_REGISTRY_INVALID`; configured `inspect` instead emitted `TECHNICAL_CONFIGURATION_INVALID`. |
| Static UTF-8 policy-key validation | GREEN | 48 policies, 48 unique keys, 0 ordering violations. |
| `git diff --check` | GREEN | No whitespace errors after the narrow patch. |
| `mvn -o -t .mvn/toolchains.local.xml -Dmaven.repo.local=/private/tmp/source-analysis-technical-m2 -DskipITs '-Dtest=SourceAnalysisExecutionFrozenSourceInputTest#loadsTheRepositoryTechnicalPolicySetWithTheProductionLoader,TechnicalAnalysisSourceAdmissionTest#configuredInspectPreservesInvalidArtifactPolicyRegistryCodeWithoutOpeningTools' test` | BLOCKED by fixture contradiction | Loader test passed 1/1. The second test now receives `TECHNICAL_ARGUMENTS_INVALID` because the repaired repository policy is valid and the fixture requests an absent run; it no longer reaches the intended invalid-policy boundary. |
| Same two-selector command after Luna's isolated invalid-policy fixture update | GREEN | 2 tests, 0 failures/errors/skips; BUILD SUCCESS in 27.961 s. |
| `mvn -o -t .mvn/toolchains.local.xml -Dmaven.repo.local=/private/tmp/source-analysis-technical-m2 -DskipITs '-Dtest=SourceAnalysisExecutionFrozenSourceInputTest#processInputStepStoreReopensAStoredPublicationWithTheInputPolicyRegistry,TechnicalAnalysisConfiguredEntryPointTest' test` | GREEN | 4 tests, 0 failures/errors/skips; BUILD SUCCESS in 4.099 s. |

## Decisions

- Reorder existing policy objects only; retain every policy field, schema, and loader-derived registry identity rule.
- Preserve only `ArtifactStoreException.code()` at the configured CLI boundary; do not expose exception messages or paths and do not add an error-classification layer.

## Blockers

- None.

## Exact next action

- Hand off the narrow change and targeted results to the parent; do not run broader verification.

## Resume checks

- Re-check policy order with the same UTF-8 key comparison after editing.
- Do not run customer Maven, real JDT, model, or a full suite.

## Plan closeout destinations

- Durable decisions: `docs/modules/technical-analysis/cli-and-runtime.md`.
- Remaining issues: broader quality/full-suite verification is intentionally out of scope.
- Verification and output references: this progress record and `technical-policy-registry-error-tests.md`.
