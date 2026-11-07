# Progress: Ontology current-control and projection factory tests

- Status: IN_PROGRESS
- Agent role: Luna test author
- Model: Luna
- Started: 2026-11-02
- Last updated: 2026-11-02
- Scope: Test-only coverage for terminal current-correction control receipt binding and model-evidence projection at the real scoped request factory and v30 publication reader. No production/configuration edits; no Java compile or execution.
- Owning plan: docs/plans/evidence-ontology-current-thin-production-implementation.md, CLI summary and first-layer model-evidence projection checklist items.
- Approved inputs: Parent task contract; docs/modules/evidence-ontology/production-closeout-design.md §§5–6; real private-store, scoped factory, and P03 test fixtures.
- Current branch/worktree: Shared parent worktree; preserve unrelated changes.

## Completed

- Added two short CLI control-store tests to `SourceAnalysisCliCommandResultTest`, using the real `PrivateModelJobResultStore.writeTerminalFailure` contract and reflective runtime seam.
- Confirmed the projection receipt contract and scoped LOCAL/COMPUTATION factory method signatures from current code and the owning design.
- Added `OntologyRequestFactoryEvidenceProjectionTest` with focused cases for null/identity behavior, the registered projection rule, unknown-rule rejection, and real scoped LOCAL/COMPUTATION preparation.
- The factory test checks Provider input against the pure task projection, private per-task receipt and canonical digest, unchanged non-gap input and request schema/prompt/output limit, and the new fingerprint under the explicit rule.
- Existing REFERENCE/BUSINESS_BINDING prerequisite preparation is available through `OntologyUseRequestFactoryTest.prepareOneOfEachKind` (line 2094), backed by recursive `prepareTask` helpers (lines 2141 and 2149); no expanded fixture was added.
- Reworked the four-kind factory selector to use existing P03 source-selection and validated binding prerequisite fixtures for R/B; LOCAL/COMPUTATION still use the actual prepared P03 requests. Scoped LOCAL fixture snapshots now use P06's actual `minimumValidReferences` and neutral fixture diagnostics. The earlier `p03Scoped` recursive helper failed at R with `SOURCE_OBSERVATION_NOT_AVAILABLE: K1`; the replacement fixture path has not yet been rerun.
- Updated the standard mixed C/R/B and computation scoped selectors to require frozen v30 plus the exact projection rule, and to reopen the saved publication through `OntologyConfiguredRuntime.scopedProjectionVerifier`. The affected-task follow-up still asserts v16; its baseline publication is v30.
- Updated the mixed selector's LOCAL prerequisite and C/R/B publication reopens, plus the computation selector's primary and diagnostic reopens, to use the real private-store/frozen-rule verifier. The mixed selector's refinement-base consumer, manual v5 `publishScopedRefined` publisher, and derived v5 reader now carry the real store/journal verifier; the manual publisher has no projection rule because it republishes an already projected base. The `assertConfiguredNonemptyScopedRefinementFromV4` helper also authenticates its reopened base through the supplied fixture's verifier. The computation refinement handoff comparison passes the actual Configuration into the private runtime overload. Existing fresh LOCAL/Catalog reader probes also use this verifier.
- Follow-up selector audit found additional success-path v30 reopens hidden after the first successful v5 view. The shared nonempty refinement helper's fresh v5 Reader, mixed selector's fresh mixed-v5 Reader, and C selector's zero-task, nonempty, invalid-JSON, and invalid-schema v5 Readers now receive the same real store/journal verifier. The two later C base computation Readers also authenticate with their actual base run stores. The mixed forged-prior Reader remains callback-free inside its intentional rejection assertion.
- Added focused v30 frozen-routing tests for top-level rule metadata, closed scope/identity/execution-binding shapes, canonical execution-binding digest, and legacy v12 projection absence. The v30 fixture and all mutations are now serialized with `CanonicalJsonCodec.encodeCanonical` before hashing and saving, so the scanner tests canonical wire order rather than a hand-built noncanonical JSON string.
- Parent compile identified a missing `UseTaskManifest` import in the v30 routing fixture; added only that import. This is a compile correction, not mechanism RED; parent owns the rerun.
- Updated all five stale standard scoped start expectations: catalog and mismatched LOCAL (previous lines 4589/4783), LOCAL and REFERENCE (4937/5059), and BUSINESS_BINDING (5913) now require v30 plus the exact `modelEvidenceProjection.ruleVersion`. Their source-backed checkpoint reads now receive the actual store/journal projection verifier. No exact root `fieldNames(frozen)` assertion existed in these selectors; request-scope closed-field assertions remain unchanged. The remaining v12 occurrences are real `ontology-refinement` freezes (previous lines 7029/9407 and computation refinement lines 12490/12512/12850); left them unchanged.
- Minimal high-value follow-up selectors: the two new `OntologyFrozenSourceRoutingTest` methods (closed v30 metadata and shape/digest rejection); `OntologyUseConfiguredRuntimeTest#scopedDefaultSingleExecutesLocalStep06V4AndFreshReaderReopens` (real v30 LOCAL publish and fresh Reader); and `OntologyUseConfiguredRuntimeTest#scopedDefaultCatalogExecutesActualMixedDependencyStage` (v30 C/R/B prerequisites and publication). After Terra resolves the independent mixed task-result `CONFIGURATION_INVALID`, also rerun `#scopedComputationExecutesWithoutStep06AndPublishesFiveFileStep07V4` to protect v30 C publication with the retained v12 refinement branch.
- The parent reported a separate mixed `ONTOLOGY_TASK_RESULT` query `CONFIGURATION_INVALID`; that execution path is assigned to Terra and this test change does not mask it.
- Parent owns all compilation and RED/GREEN execution; no Java compile or test command was run for this task.

## Changed files

- progress/ontology-current-control-and-factory-tests-20261102.md
- src/test/java/org/sourceanalysis/app/adapter/cli/SourceAnalysisCliCommandResultTest.java
- src/test/java/org/sourceanalysis/app/analysis/interpretation/ontology/OntologyRequestFactoryEvidenceProjectionTest.java
- src/test/java/org/sourceanalysis/app/analysis/interpretation/ontology/OntologyUseRequestFactoryTest.java
- src/test/java/org/sourceanalysis/app/analysis/interpretation/ontology/OntologyScopedBindingRequestTest.java
- src/test/java/org/sourceanalysis/app/analysis/knowledge/OntologyCheckpointReaderEvidenceBasisTest.java
- src/test/java/org/sourceanalysis/app/adapter/cli/OntologyFrozenSourceRoutingTest.java
- src/test/java/org/sourceanalysis/app/artifact/OntologyUseConfiguredRuntimeTest.java
- src/test/java/org/sourceanalysis/app/artifact/OntologyScopedLocalFreshReaderProbe.java
- src/test/java/org/sourceanalysis/app/artifact/OntologyScopedCatalogFreshReaderProbe.java

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| Java compile/test | Not run by explicit instruction | Parent runs direct RED/GREEN on the isolated official target. |

## Decisions

- Terminal failure records come from the actual private store at phase `ontology-current-correction-control`, job `control`; summaries for non-FAILED states must reject their presence.
- Rule v1 is selected only via explicit factory rule version; no-arg and null rule versions preserve legacy identity behavior. Unknown versions fail closed.
- Actual request checks use existing `OntologyUseTestFixture.p03Scoped()`/`OntologyUseTaskPlannerTest.planForTests`, comparing the model-visible request with the pure projection while requiring all non-gap input and schema/prompt values to remain unchanged.
- The design names private source-map fields `projectionReceipt` and its canonical digest; no receipt is placed in model-visible input or copied to a batch/global summary.

## Blockers

- None for test authoring. Verification and production implementation are owned by the parent.

## Exact next action

- Parent to rerun the corrected four-kind selector, the v30 routing selector, and the scoped mixed/computation readers in isolation; mixed task-result query failure remains with Terra.

## Resume checks

- Inspect only the owned test files before any follow-up.
- Do not compile or run Java; parent owns all Java verification.

## Plan closeout destinations

- Durable contracts: docs/modules/evidence-ontology/production-closeout-design.md (parent-owned).
- Remaining issues: docs/plans/evidence-ontology-current-thin-production-implementation.md (parent-owned).
- Verification and output references: parent implementation progress record.
