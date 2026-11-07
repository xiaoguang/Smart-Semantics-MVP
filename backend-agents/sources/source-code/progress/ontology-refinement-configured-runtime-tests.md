# T08 configured-runtime tests

Status: TEST_SOURCE_CORRECTED; ROOT VERIFICATION PENDING
Agent role: Luna/xhigh test author
Scope: fixture-environment and bounded material-gate test corrections only
Last updated: 2026-10-23

`OntologyRefinementConfiguredRuntimeTest` builds its base through the existing complete configured fixture, runs the real Step06 `ontology-single` and Step07 `ontology-catalog` routes, and binds the refinement plan's `baseCatalogCheckpoint` to the resulting persisted catalog checkpoint. The refinement plan is the closed `ontology-refinement-plan-v1` shape: schema version, plan ID, base checkpoint, actual manifest fingerprint and task references, bounded start/concurrency budget, nullable private-import and historical-replay receipts, and an explicit empty task list.

The focused checks cover the required runtime gate: refinement start keeps the public analysis request at v7 while freezing the private `model-job-execution-config-v9` refinement execution without another Provider start; missing, changed, and wrong-basis plans fail before Provider work; and an explicit zero-task reuse plan executes through a fresh JVM, preserves the real catalog checkpoint, exposes the existing HTML artifact, and addresses the v3 refinement catalog, coverage, source-map, admission, and new refinement-log inventory. The plan scope is derived from the actual published first/joint coverage `selectedScope.expandedTaskRefs` and fingerprints its canonical sorted task-reference array. The actual normal-speed Provider argument contract is covered by `OntologyRefinementNormalSpeedProviderTest`; this CLI fixture does not invent a source-program proof or a fake BUILD answer.

The fixture environment omissions are corrected in `OntologyRefinementConfiguredRuntimeTest`: `@TempDir` is canonicalized with `toRealPath()` before use, and the fresh-JVM helper applies its supplied environment to `ProcessBuilder` before start. After the real old single/catalog/coverage base checks complete, the fixture reopens the persisted single `AnalysisRunOutput`, loads both policy files through the exact private `OntologyConfiguredRuntime.loadRegistry(Path)` seam used by `repository-run-config-v5`, and uses `OntologyCheckpointReader.reopenUses(...)` to obtain the actual LOCAL task references from typed `publishedOutcomes()`. It unions those exact use-task IDs with catalog `selectedScope.expandedTaskRefs`, deduplicates/sorts them, and fingerprints the canonical array; it does not use legacy `oldTaskRefs.singleTaskRefs` or public configuration intent IDs. The fixture preserves the old temporary `output-policy-registry.json` bytes and v5 config, writes a separate temporary `output-policy-registry-v3.json` containing the finite old set plus the five v3 rules, and points only a copied v5 refinement config at that new output file. Source-preparation, evidence, and old-base policy paths remain unchanged; the provider capture count is still compared against the old-base count, including the explicit zero-task/no-new-provider assertion. No Maven build, test execution, live model call, or production edit was performed. The test result remains unverified; do not claim a pass. The root agent should run `newRuntime2` against the immutable old CLI as the next verification step.

Changed files: `src/test/java/org/sourceanalysis/app/artifact/OntologyRefinementConfiguredRuntimeTest.java`, `src/test/resources/refinement-v1/history-*`, and this progress handoff.

## 2026-10-23 bounded negative-gate correction

The material-gate test previously required both missing-recipe and drifted-material
cases to pass `start` and fail only at `execute-step`. The approved contract permits
the V9 preparation gate to reject either case during `start`, so both cases now accept
either a nonzero `start` (with its stderr attached to the assertion) or a zero `start`
followed by a nonzero `execute-step`. The missing-recipe and source-hash-drift fixture
inputs remain unchanged, and each case still asserts the provider capture count is
unchanged before the next case and after both cases. No production code or other test
was changed. Verification remains pending; do not claim a test pass.

The root coordination fixture correction is also applied in `materialTask`: its
independently selected basis is decoded through `OntologyRuntimeCodec`, and the
derived `OntologyPublicationSupport.sourceKeyFor` value is used for both the task's
`sourceMenu` and its `sourceMap`. The prior `configured-entry`/snapshot-ID mismatch
was not accepted by weakening production validation. `candidateMenu` remains empty.
