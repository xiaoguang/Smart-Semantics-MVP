# Progress: effective Maven project-settings handoff GREEN

- Status: COMPLETE
- Agent role: Narrow external compilation-input production implementation, Terra / xhigh
- Model: GPT-5.6 Terra / xhigh
- Started: 2026-09-28
- Last updated: 2026-09-28
- Scope: Require each external Java compilation module to bind its declared source root and compiler setting to a named Maven-produced effective POM, without Maven execution or model evaluation in Java.
- Owning plan: [technical analysis CLI, dependency preparation, and Vue cleanup](../docs/plans/technical-analysis-cli-and-vue-cleanup-design.md)
- Approved inputs: Source Code Agent instructions, dependency-preparation contract, and Luna's direct `JavaCompilationInputReaderTest` RED fixtures.
- Current branch/worktree: `codex/technical-analysis-cli-vue-deps`, formal source-code checkout

## Completed

- Read the scoped instructions, current external-input reader, Maven model API already retained by the project, direct RED fixtures, and dependency-preparation contract.
- Confirmed `maven-model` 3.9.15 supplies `MavenXpp3Reader`, `Build.getSourceDirectory()`, and build plugin declarations; this is a read-only XML binding, not Maven model construction or evaluation.
- Confirmed the RED fixture requires `effectivePomFile`, `effectivePomSha256`, and `mavenProjectDirectory`; its local project `pom.xml` is byte-identical to the R0 build-file document.
- Implemented the reader gate: it verifies the external Maven project-directory POM against the R0 module POM digest, checks effective-POM bytes and Maven identity, maps its concrete source directory to R0, and requires matching compiler settings.
- Updated the shared formal external-input fixture to emit a same-project synthetic effective POM rather than bypassing the new gate.
- Ran the direct reader class GREEN: eight tests passed. The first attempt stopped at main compilation because two new private evidence helpers were omitted; no test ran, and the one declaration-only correction was followed by the passing rerun.
- Ran the configured-runtime target-platform regression with the updated valid effective-POM fixture: it retained its existing blocked target-platform assertion.
- Added the missing formal classpath-only admission case by narrowing the prior generic input-failure fixture. It records the new stable project-settings code through the public output and saved module-5 readiness while asserting that neither JDT nor customer plugin code starts.

## Current state

- The reader now fails closed unless a named effective POM proves exactly one source-directory mapping and exactly one release or source/target compiler setting.
- Direct reader and formal configured-runtime admission coverage are complete for this gate. The implementation remains deliberately limited to a single concrete source root and compiler-plugin setting per module.

## Changed files

- `progress/technical-effective-pom-settings-green.md`
- `src/main/java/org/sourceanalysis/app/analysis/code/JavaCompilationInputReader.java`
- `src/test/java/org/sourceanalysis/app/adapter/cli/TechnicalAnalysisSourceAdmissionTest.java`
- `docs/modules/technical-analysis/dependency-preparation.md`

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| Luna's `JavaCompilationInputReaderTest` direct RED | expected RED | Classpath-only input returned `READY`; the new test requires `BLOCKED` with `JAVA_COMPILATION_INPUT_PROJECT_SETTINGS_UNVERIFIED`. |
| `mvn -Dmaven.repo.local=/private/tmp/source-analysis-technical-m2 -o -t .mvn/toolchains.local.xml -DskipITs -Dtest=JavaCompilationInputReaderTest test` | pass after one compile-only correction | 8 tests, 0 failures/errors/skips; BUILD SUCCESS in 41.518 s. The prior invocation failed at main compile with 7 missing helper symbols and ran no tests. |
| `mvn -Dmaven.repo.local=/private/tmp/source-analysis-technical-m2 -o -t .mvn/toolchains.local.xml -DskipITs -Dtest=TechnicalAnalysisSourceAdmissionTest#collectCodeConfigurationForwardsExternalCompilationTargetIntoReadiness test` | pass | 1 test, 0 failures/errors/skips; BUILD SUCCESS in 27.943 s. |
| `mvn -Dmaven.repo.local=/private/tmp/source-analysis-technical-m2 -o -t .mvn/toolchains.local.xml -DskipITs -Dtest=TechnicalAnalysisSourceAdmissionTest#classpathOnlyExternalCompilationInputSavesBlockedR1BeforeFailingRun test` | pass | 1 test, 0 failures/errors/skips; BUILD SUCCESS in 28.909 s. |
| Scoped `git diff --check` and untracked-file whitespace checks | pass | No whitespace errors in the reader, formal fixture, progress record, or durable handoff document. |

## Decisions

- Java reads only named external files and their bytes. It will not invoke Maven, resolve parents or profiles, inspect repositories, download artifacts, or infer settings from the raw R0 POM.
- Unknown, duplicate, expression-valued, malformed, or conflicting project settings are blocked rather than guessed.
- A nonempty `sourceModuleDependencies` list remains an external declaration. This task does not add Maven dependency interpretation; the durable contract now states that multi-module source edges are not independently proven by this gate.

## Blockers

- Fixed-customer-source admission still requires user-authorized Maven effective-POM output and remains outside this fixture-only change.
- Maven configurations that place compiler levels only in executions, expose several compiler plugins, retain property expressions, or have more than one production source root are intentionally blocked rather than evaluated.

## Exact next action

- Hand the bounded effective-POM contract back to the parent; do not run fixed-customer Maven, JDT, or a broad suite from this task.

## Resume checks

- Preserve pre-existing shared worktree changes and do not modify Luna's test fixture.
- Use only the isolated offline Maven repository and direct selector approved by the parent.

## Plan closeout destinations

- Durable decisions: `docs/modules/technical-analysis/dependency-preparation.md`.
- Remaining issues: user-authorized fixed-source Maven evaluated settings and JDT navigation acceptance.
- Verification and output references: this handoff and the targeted Surefire report.
