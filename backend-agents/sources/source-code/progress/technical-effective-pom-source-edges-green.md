# Progress: effective Maven source-module-edge handoff GREEN

- Status: COMPLETE
- Agent role: Narrow external compilation-input production implementation, Terra / xhigh
- Model: GPT-5.6 Terra / xhigh
- Started: 2026-09-28
- Last updated: 2026-09-28
- Scope: Prove selected-module `SOURCE_MODULE` edges against named Maven effective-POM direct dependencies without Maven execution, resolution, or graph construction.
- Owning plan: [technical analysis CLI, dependency preparation, and Vue cleanup](../docs/plans/technical-analysis-cli-and-vue-cleanup-design.md)
- Approved inputs: Scoped source instructions, existing effective-POM reader, and Luna's direct `JavaCompilationInputReaderTest` RED fixtures.
- Current branch/worktree: `codex/technical-analysis-cli-vue-deps`, formal source-code checkout

## Completed

- Read the current reader, direct RED/positive fixtures, `SourceModuleDependency`, the environment composer, and the durable dependency-preparation contract.
- Confirmed the direct test contract uses only `SOURCE_MODULE` edges and a named effective-POM direct dependency from `fixture:web-with-common:1` to `fixture:common:1`.
- Retained the named effective-POM facts only through reader validation: every selected module has concrete unique G:A:V coordinates, and the declared `SOURCE_MODULE` targets must equal its direct selected-module dependencies.
- Kept non-selected direct dependencies as binary classpath evidence. The reader does not construct a Maven graph or inspect transitive dependencies.
- Updated the durable handoff contract to distinguish the supported direct-coordinate comparison from reactor or dependency-resolution support.

## Current state

- JSON source-module edges are now admitted only when their target set exactly matches direct, normal-JAR default/`compile`/`provided` dependencies between uniquely identified selected modules in the named effective POMs.

## Changed files

- `progress/technical-effective-pom-source-edges-green.md`
- `src/main/java/org/sourceanalysis/app/analysis/code/JavaCompilationInputReader.java`
- `docs/modules/technical-analysis/dependency-preparation.md`

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| Luna's `JavaCompilationInputReaderTest` direct RED | expected RED | A JSON source edge without the matching effective-POM direct dependency, and the inverse mismatch, are not yet rejected; the valid matching fixture is saved but not yet run. |
| `mvn -Dmaven.repo.local=/private/tmp/source-analysis-technical-m2 -o -t .mvn/toolchains.local.xml -DskipITs -Dtest=JavaCompilationInputReaderTest,TechnicalAnalysisSourceAdmissionTest#collectCodeConfigurationForwardsExternalCompilationTargetIntoReadiness+classpathOnlyExternalCompilationInputSavesBlockedR1BeforeFailingRun test` | pass | Fresh Surefire reports: `JavaCompilationInputReaderTest` 11 tests, 0 failures/errors/skips; `TechnicalAnalysisSourceAdmissionTest` 2 tests, 0 failures/errors/skips. |
| Scoped whitespace checks | pass | No whitespace errors in the reader, durable document, or this progress record. |

## Decisions

- Compare only exact G:A:V coordinates already present in named effective POMs. Do not resolve a reactor, dependency management, parent POM, BOM, profile, or transitives.
- Treat non-selected binary dependencies as classpath-only input, not source edges.
- For a selected module coordinate, only an omitted/`compile`/`provided`, non-optional, classifier-free `jar` direct dependency is supported as a `SOURCE_MODULE` edge. A repeated selected coordinate, direct dependency, or JSON edge is blocked as ambiguous.

## Blockers

- Customer effective-POM output remains required before this proves a fixed customer source; fixture success is not customer admission.

## Exact next action

- Hand the bounded source-edge proof back to the parent. Do not add a handoff-producing CLI or Skill without a user-confirmed design.

## Resume checks

- Preserve all pre-existing shared worktree changes and do not modify Luna-owned direct test source.
- Do not run Maven, JDT, dependency resolution, downloads, or customer tools from Java.

## Plan closeout destinations

- Durable decisions: `docs/modules/technical-analysis/dependency-preparation.md`.
- Remaining issues: customer effective-POM handoff, transitive/reactor dependency proof, and a user-approved portable handoff-producing CLI/Skill design remain outside this fixture-only proof.
- Verification and output references: this handoff and targeted Surefire reports.
