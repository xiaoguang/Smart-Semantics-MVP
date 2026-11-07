# Progress: Java 内存薄整改 M5 测试的 M6 计数扩展

- Status: TEST_WRITTEN_UNRUN
- Date: 2026-10-26
- Agent role: tests (gpt-5.6-luna), normal speed only (`service_tier=default`, `fast_mode=false`)
- Scope: approved M6 assertion extension of the existing M5 regression; no production change, model call, runner, Maven, Java execution, or heavy verification
- Plan: `docs/plans/evidence-ontology-java-memory-thin-remediation.md` §M6

## Changed files

- `src/test/java/org/sourceanalysis/app/analysis/interpretation/ontology/OntologyScopedRefinementPriorBridgeTest.java`
- `progress/ontology-java-memory-m5-tests-20261026.md`

## Regression contract

Selector:

`org.sourceanalysis.app.analysis.interpretation.ontology.OntologyScopedRefinementPriorBridgeTest#scopedReferenceExecutorCountsOnlyVerifiedReaderAndPublisherReopens`

The test uses the existing actual source-selection R fixture and its persisted v4 publication. It queues a real base run, records the actual R checkpoint as a finished run output, creates the complete v2 input with `OntologyRefinementInput.readScopedCatalog(verified, scope, budget)`, and executes the real `PersistedOntologyRunExecutor` through `LocalRepositoryAnalysisAgent` with zero refinement reads.

The `CanonicalModuleArtifactStore` wrapper counts only `reopen(reference)` calls for that exact R checkpoint, and the counter starts immediately before executor execution. The M6 expected fixed count is 2:

- independent Executor strict reader: 1
- independent Publisher strict reader: 1

The root observed the TRUE RED before the production edits: `verification/java-memory-m5-executor-reopen-red-20261026/direct-tests.log` records source-count 6 against expected 4, with main/test compilation 0 and the actual Executor-to-Publisher path succeeding. M6 narrows the production path to one private strict C/Catalog Reader for the complete input and verified receipt, plus one independent Publisher authentication; it removes the receipt-only reopen and the old expected-input reconstruction. The assertion is before any fresh refined-reader operation and does not count unrelated publication or fixture reads.

The input assertions retain the verified local-prior task refs, the complete R stage outcome count, and the full canonical record count. No forged checkpoint or wall-time assertion is used.

## Compile/test dependencies for the parent

The direct test selector depends on the normal test classpath and these existing fixture/helper classes:

- `OntologyScopedReferencePersistenceTest`
- `OntologyP09StorageFixture`
- `OntologyT09T11Fixture`
- `OntologyUseTaskPlannerTest`
- `PersistedOntologyRunExecutor`, `OntologyRefinementExecutionContext`, and `LocalRepositoryAnalysisAgent`
- `RunStoreBootstrap` and the canonical artifact contracts

The parent should compile and run only the named selector for RED2 before the Terra production implementation of the two narrow M6 methods. This assignment intentionally leaves verification unrun; no Maven, Java, direct runner, or development runner was invoked.
