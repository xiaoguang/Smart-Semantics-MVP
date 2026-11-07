# Progress: external compilation-input GREEN implementation

- Status: COMPLETE (Stage 1 production scope)
- Agent role: Stage 1 production implementation, Terra / xhigh
- Model: GPT-5.6 Terra / xhigh
- Started: 2026-09-27
- Last updated: 2026-09-27
- Scope: Named external `java.compilationInput` reader, exact R0/effective-scope and export provenance validation, explicit per-module Java environment, and rejection of retired `AUTO_MAVEN` configuration. No customer Maven/JDT/model execution and no R2/R3 or Vue work.
- Owning plan: [technical analysis CLI, dependency preparation, and Vue cleanup](../docs/plans/technical-analysis-cli-and-vue-cleanup-design.md)
- Approved inputs: Source Code Agent instructions, [dependency preparation contract](../docs/modules/technical-analysis/dependency-preparation.md), direct RED tests, and the assigned Stage 1 implementation brief.
- Current branch/worktree: `codex/technical-analysis-cli-vue-deps`, formal source-code checkout

## Completed

- Recorded the pre-existing dirty worktree without changing unrelated paths.
- Read the source-scoped instructions, Stage 1 dependency contract, approved cleanup design, and Luna's direct RED contracts.
- Implemented the named `java.compilationInput` reader and a public, actual per-module Java environment handoff. It validates exact R0/source-preparation/effective-scope binding, R0 build-file SHA-256s, successful export, source roots, ordered classpath files, JAR readability, target JDK/version/release, and explicit source-module edges.
- Replaced the configured Java dependency selection with `java.compilationInput`; any retired `java.dependencyPreparation` is rejected as unsupported before Java can invoke a resolver.
- Removed the embedded Maven preparation path and its exclusive ModelBuilder/Resolver/connector/transport dependencies and tests after a production/test consumer search. Kept `maven-model`: `ApplicationProfileDetector` needs it only to read static framework clues from already verified POM text.
- Implemented queue identity over the raw input, classpath-export contents, ordered JAR digests, target-JDK release metadata, project fingerprint, compiler setting, and source-module edges. Execution recomputes that reference before reading the environment and is coded to save `JAVA_COMPILATION_INPUT_CHANGED` when it no longer matches; the needed queue-then-mutate lifecycle test remains unimplemented.
- Observed Luna's direct RED baseline: 7 tests, 7 expected failures, 0 errors. The focused GREEN rerun after the execution-time identity guard reported both direct classes green (5 reader tests and 2 configuration tests).

## Current state

- The reader returns `JavaReadinessPreparation.Result.environment()` to the technical coordinator seam. C2 still owns binding that environment to an actual JDT workspace; a READY C1 result consequently reaches the existing not-connected boundary rather than starting JDT.
- The direct fixture now places `modules/common/pom.xml` in `VerifiedSourceTextSet` and matches its digest. No external temporary build-file digest is accepted as provenance.
- Existing broad `TechnicalAnalysisSourceAdmissionTest` fixture YAMLs still describe `AUTO_MAVEN`; they compile but are not part of the two direct C1 contracts. They must be migrated before that broader class is next run, rather than allowing the retired configuration back into production.

## Self-review

- `JavaCompilationInputReader` returns structured `BLOCKED` problems for missing/non-text source, scope, build-file, export, module, classpath, and JDK fields. It does not let malformed JSON use `text(...)` to escape directly from the reader.
- The build-file proof compares a declared snapshot-relative path and SHA-256 with the actual `VerifiedSourceTextSet` document; an external temporary file with matching bytes is not a substitute for R0 provenance.
- A source/test/POM audit found no remaining Java consumer of the removed ModelBuilder/Resolver/connector/transport route. The only retained runtime Maven import is `ApplicationProfileDetector`'s `maven-model` parser for already verified POM source text.
- `TechnicalAnalysisConfiguredRuntime` records the effective-environment digest at queue time and recomputes it before execution. Its lifecycle behavior is intentionally recorded as unverified until a direct queue-then-mutate test is supplied.
- `git diff --check` over the modified tracked POM/design documents returned clean. A source/POM `rg` found no remaining retired Maven preparer/Resolver/transport reference; it deliberately retains only `maven-model` and `ApplicationProfileDetector`'s static-POM parser.
- No JDT navigation algorithm, Vue code, R2/R3 execution, customer Maven, JDT process, or business model was changed or run. No commit was created.

## Changed files

- `pom.xml`
- `src/main/java/org/sourceanalysis/app/adapter/cli/TechnicalAnalysisConfiguredRuntime.java`
- `src/main/java/org/sourceanalysis/app/analysis/code/JavaCompilationEnvironment.java`
- `src/main/java/org/sourceanalysis/app/analysis/code/JavaCompilationEnvironmentComposer.java`
- `src/main/java/org/sourceanalysis/app/analysis/code/JavaCompilationEnvironmentStatus.java`
- `src/main/java/org/sourceanalysis/app/analysis/code/JavaCompilationInputReader.java`
- `src/main/java/org/sourceanalysis/app/analysis/code/JavaCompilationModuleEnvironment.java`
- `src/main/java/org/sourceanalysis/app/analysis/code/JavaCompilationTarget.java`
- `src/main/java/org/sourceanalysis/app/analysis/code/JavaModuleTargetPlatform.java`
- `src/main/java/org/sourceanalysis/app/analysis/code/JavaReadinessPreparation.java`
- `src/main/java/org/sourceanalysis/app/analysis/code/SourceModuleDependency.java`
- `docs/modules/technical-analysis/dependency-preparation.md`
- `docs/plans/technical-analysis-cli-and-vue-cleanup-design.md`
- `progress/technical-external-input-green.md`
- Deleted retired exclusive code/tests: `JavaDependencyPreparer.java`, `JavaCompilationEnvironmentComposerTest.java`, `JavaDependencyPreparerC1DTest.java`, `JavaDependencyPreparerC3BoundaryTest.java`, `JavaDependencyPreparerC3FixtureRepository.java`, `JavaReadinessPreparationConfiguredRepositoryTest.java`, and `JavaReadinessPreparationTargetPlatformTest.java`.

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| Luna's focused RED command from `progress/technical-external-compilation-input-tests.md` | expected RED before production changes | 7 tests, 7 failures, 0 errors: missing reader/config seam plus accepted `AUTO_MAVEN`. |
| `mvn -Dmaven.repo.local=/private/tmp/source-analysis-technical-m2 -o -t .mvn/toolchains.local.xml -DskipITs -Dtest=JavaCompilationInputReaderTest,TechnicalCompilationInputConfigurationTest test` | pass (initial run) | Surefire reported `JavaCompilationInputReaderTest`: 5/5 and `TechnicalCompilationInputConfigurationTest`: 2/2, all with 0 failures/errors. |
| Same command after final execution-time identity changes | pass | Surefire XML dated 2026-09-27T12:05:40-0230 reports 5/5 reader tests and 2/2 configuration tests, with 0 failures/errors. These tests do not exercise queue-then-mutate execution identity. |

The two new direct classes are `JavaCompilationInputReaderTest` (five contracts: ready ordered modules, wrong R0, wrong scope, missing classpath/JDK, R0 build digest/export failure) and `TechnicalCompilationInputConfigurationTest` (two contracts: reject `AUTO_MAVEN`, accept only absolute `compilationInput`). The seven RED cases were all those contracts before the seam existed. Retired direct tests (`JavaCompilationEnvironmentComposerTest`, `JavaDependencyPreparerC1DTest`, `JavaDependencyPreparerC3BoundaryTest`, `JavaReadinessPreparationConfiguredRepositoryTest`, and `JavaReadinessPreparationTargetPlatformTest`) were removed with their exclusive Maven route, so their older `target/surefire-reports` files were not reused as post-change verification.

## Decisions

- Keep Stage 1 to an explicit JSON file reader. It verifies named paths and declarations but never invokes Maven, resolves POM semantics, scans a Maven cache, or downloads dependencies.
- Treat the exact verified R0 build-file content, not an arbitrary external path's hash, as the provenance proof.
- Keep host paths out of request-reference fields, while accurately treating them as opaque `compilationInputDigest`/`VerifiedJavaProject.fingerprint()` inputs. The execution-time recheck makes a relocation or in-place classpath/JAR/JDK change a saved blocker rather than stale-run reuse.

## Blockers

- A direct lifecycle contract must queue a run, mutate classpath/JAR/JDK input, execute it, and assert saved `JAVA_COMPILATION_INPUT_CHANGED`. The code guard is present but is not claimed as verified by the seven C1 tests. The parent will schedule that contract with the next suitable test batch.

## Exact next action

- Hand off the C2 JDT bridge, the queue-mutation lifecycle contract, and the broader AUTO_MAVEN fixture migration as explicit remaining work.

## Handoff

- Final Stage 1 production edits are limited to the files listed above plus the retired exclusive files listed as deleted. Luna owns the two direct test classes; their current green result is verification evidence, not an edit attributed to this task.
- No further Maven build will run from this task. The parent may release the serial build slot to Luna's Stage 2 RED work.
- Known gaps are deliberately narrow: C2/Stage 2 must bind the returned `JavaCompilationEnvironment` to the JDT workspace, because a C1 `READY` currently reaches the existing not-connected boundary rather than completing `collect-code`; Stage 4 must exercise the persisted technical run and prove queue-then-mutate yields saved `JAVA_COMPILATION_INPUT_CHANGED`; and the older source-admission YAML fixtures must move from `AUTO_MAVEN` to a valid external input before that test class runs.

## Resume checks

- Recheck `git status --short` before each edit and preserve unrelated changes.
- Run only `JavaCompilationInputReaderTest`, `TechnicalCompilationInputConfigurationTest`, and directly affected tests using the isolated offline Maven cache.

## Plan closeout destinations

- Durable decisions: technical-analysis dependency preparation and CLI design documents.
- Remaining issues: Maven removal consumer audit, JDT bridge, diagnostic policy, R2/R3, and Vue work.
- Verification and output references: this progress file and the parent-task handoff.
