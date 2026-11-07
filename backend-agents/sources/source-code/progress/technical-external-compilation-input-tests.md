# Progress: external compilation-input RED tests

- Status: COMPLETE (RED contracts delivered)
- Agent role: direct failure tests, Luna / xhigh
- Model: GPT-6 Luna / xhigh
- Started: 2026-09-27
- Last updated: 2026-09-27
- Scope: `src/test` contracts for external Maven classpath exports as named `java.compilationInput`; no production code, customer Maven/JDT/model execution, or full suite
- Owning plan: [technical analysis CLI, dependency preparation, and Vue cleanup](../docs/plans/technical-analysis-cli-and-vue-cleanup-design.md)
- Approved inputs: source-code Agent instructions and the active technical-analysis dependency/CLI contracts
- Current branch/worktree: `codex/technical-analysis-cli-vue-deps`, formal source-code checkout

## Completed

- Read root/project/backend/source-code instructions, the technical dependency-preparation and CLI design, and TDD/writing-good-tests guidance.
- Recorded the existing dirty worktree; unrelated changes remain untouched.
- Added direct RED tests for a named external compilation-input reader and the retired `AUTO_MAVEN` configuration branch.
- Added exact effective-scope binding, per-module ordered classpath, missing classpath/JDK, build-file digest, and export-status blockers.

## Current state

- The external reader seam is intentionally expressed as a reflection-backed test contract so the test compiles before production adds the new seam. Missing class/method is reported as `INTERFACE_MISSING`, distinct from behavioral assertion failures.
- The external fixture uses real temporary JARs and Maven-style path-separated classpath exports for two ordered modules, plus exact selected-source basis fields.
- Added same-source provenance guards: a build-file digest mismatch and a failed export status must each block before an environment is returned.

## Changed files

- `src/test/java/org/sourceanalysis/app/analysis/code/JavaCompilationInputReaderTest.java`
- `src/test/java/org/sourceanalysis/app/adapter/cli/TechnicalCompilationInputConfigurationTest.java`

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| `mvn -Dmaven.repo.local=/private/tmp/source-analysis-technical-m2 -o -t .mvn/toolchains.local.xml -DskipITs -Dtest=JavaReadinessPreparationTargetPlatformTest#resolvedMavenModelWithoutExplicitTargetPlatformNeverReportsReady test` | baseline passed | Existing withdrawn Maven readiness test is green; it is not evidence for the new external-input contract. |
| `mvn -Dmaven.repo.local=/private/tmp/source-analysis-technical-m2 -o -t .mvn/toolchains.local.xml -DskipITs -Dtest=JavaCompilationInputReaderTest,TechnicalCompilationInputConfigurationTest test` | expected RED | Test sources compile; 7 tests run, 7 failures, 0 errors. Five reader tests fail explicitly with `INTERFACE_MISSING` because `JavaCompilationInputReader` is absent. The external config test fails explicitly with `INTERFACE_MISSING` because `technicalJavaConfig()` has no `compilationInput` seam. The retired-mode test is a behavioral RED: current code accepts `AUTO_MAVEN`, contrary to the new contract. |

## Decisions

- Keep the input contract narrow: R0 source identity, module/source roots, actual classpath export paths/order, target JDK/platform, and export provenance only; no Maven model/resolver metadata.
- Use real temporary JAR/classpath files and no customer source or Maven lifecycle.

## Blockers

- Production `JavaCompilationInputReader` and external `TechnicalJavaConfig` seam are not yet present; the focused RED exposes this explicitly. The current runtime still accepts `AUTO_MAVEN`, so that assertion fails for the intended behavioral reason rather than being masked by an interface failure.

## Handoff

- The two new test classes were run with the isolated offline Maven cache; test-source compile errors were corrected without touching production, and the final RED was reported to the production owner.

## Resume checks

- Recheck `git status --short` and preserve all pre-existing edits before any follow-up test adjustment.
- Do not run the captured customer Maven/JDT/model or a full suite.

## Plan closeout destinations

- Durable decisions: owning technical-analysis dependency/CLI design.
- Remaining issues: external handoff implementation progress.
- Verification and output references: parent-task final handoff.
