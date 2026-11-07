# Progress: technical immutable list static-analysis cleanup

- Status: COMPLETE
- Agent role: production implementation, Terra / xhigh
- Model: GPT-5.6 Terra / xhigh
- Started: 2026-09-27
- Last updated: 2026-09-27
- Scope: remove the obsolete one-argument private readiness helper and make the three public list accessors explicitly defensive for SpotBugs, without changing their ordering, contents, or data contracts.
- Owning plan: [technical analysis CLI and Vue cleanup](../docs/plans/technical-analysis-cli-and-vue-cleanup-design.md)
- Approved inputs: scoped source-code instructions, parent assignment, and Luna's direct immutable-list contracts.
- Current branch/worktree: `codex/technical-analysis-cli-vue-deps`, formal source-code checkout

## Completed

- Read the scoped instructions, checked the shared dirty worktree, and preserved unrelated changes.
- Verified that production invokes only `javaReadinessRequest(ReadySourcePreparation, TechnicalJavaConfig)`; the single-argument helper has no remaining production or test caller.
- Re-read the supplied direct contract evidence: the two immutable-list tests and the migrated readiness reflection test are GREEN.

## Current state

- The narrow production patch and its targeted verification are complete. It keeps constructor snapshots and output ordering intact while making the public immutable views explicit to static analysis.

## Changed files

- `src/main/java/org/sourceanalysis/app/adapter/cli/TechnicalAnalysisConfiguredRuntime.java`
- `src/main/java/org/sourceanalysis/app/analysis/material/CodeReadingMaterialSet.java`
- `src/main/java/org/sourceanalysis/app/runtime/TechnicalRunOutput.java`
- `docs/modules/technical-analysis/cli-and-runtime.md`
- `docs/analysis-steps/05-business-flows.md`
- `progress/technical-list-immutability-green.md`

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| Luna's three supplied direct selectors | GREEN | The two immutable-list contracts and migrated two-argument readiness reflection contract passed as recorded in `technical-list-immutability-tests.md`. |
| `git diff --check` | GREEN | No whitespace errors after the production and documentation patch. |
| `mvn -o -t .mvn/toolchains.local.xml -Dmaven.repo.local=/private/tmp/source-analysis-technical-m2 -DskipITs '-Dtest=CodeReadingMaterialFrontendV2Test#frontendSelectionSnapshotsInputListsAndReturnsUnmodifiableLists' test` | GREEN | 1 test, 0 failures/errors/skips (Surefire report updated after the production patch). |
| `mvn -o -t .mvn/toolchains.local.xml -Dmaven.repo.local=/private/tmp/source-analysis-technical-m2 -DskipITs '-Dtest=TechnicalAnalysisRunOutputV8Test#problemsSnapshotsInputAndReturnsUnmodifiableList' test` | GREEN | 1 test, 0 failures/errors/skips; BUILD SUCCESS in 9.661 s. |
| `mvn -o -t .mvn/toolchains.local.xml -Dmaven.repo.local=/private/tmp/source-analysis-technical-m2 -DskipITs '-Dtest=TechnicalAnalysisSourceAdmissionTest#collectCodeConfigurationForwardsExternalCompilationTargetIntoReadiness' test` | GREEN | 1 test, 0 failures/errors/skips; BUILD SUCCESS in 8.447 s. |
| `mvn -o -t .mvn/toolchains.local.xml -Dmaven.repo.local=/private/tmp/source-analysis-technical-m2 -Pquality -DskipUTs -DskipITs spotless:check spotbugs:check` | GREEN evidence | Spotless reported 686 clean Java files; completed SpotBugs XML reported 0 bugs. |
| `mvn -o -t .mvn/toolchains.local.xml -Dmaven.repo.local=/private/tmp/source-analysis-technical-m2 -Pquality -DskipUTs -DskipITs spotbugs:check` | GREEN | `BugInstance size is 0`, `Error size is 0`, BUILD SUCCESS in 42.251 s. |

## Decisions

- Keep constructor snapshots and list ordering unchanged; explicit accessors use `List.copyOf` only to make the already-public immutable contract visible to static analysis.
- Do not suppress SpotBugs or change any navigation, Maven, or frontend behavior.

## Blockers

- None.

## Exact next action

- Hand off the exact changes and targeted evidence to the parent; do not run broader tests.

## Resume checks

- Re-check shared Git status and the three direct tests before any further edit.
- Do not run a full suite or customer tool.

## Plan closeout destinations

- Durable decisions: `docs/modules/technical-analysis/cli-and-runtime.md` and `docs/analysis-steps/05-business-flows.md`.
- Remaining issues: broader quality and full-suite verification remain intentionally out of scope.
- Verification and output references: this progress record and `technical-list-immutability-tests.md`.
