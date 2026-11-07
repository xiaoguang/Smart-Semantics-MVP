# Progress: Fresh detail and ontology-runtime contract tests

- Status: IN PROGRESS (two P2 regression tests added; root owns serialized RED/behavior review)
- Agent role: Test author for delegated ontology remediation contracts
- Model: GPT-6
- Started: 2026-10-29
- Last updated: 2026-10-29
- Scope: Test-only delegated ontology work; current active change adds one real same-basis alternate-LOCAL prerequisite control and one guarded opaque refinement-job identity listing contract. No production edits or test execution.
- Owning plan: Original T1 requirements in `docs/plans/evidence-ontology-fresh-recognition-thin-implementation-20261029.md` section C; current T4 seam and boundaries in `.workspace/fresh-recognition-thin-remediation-20261029/reports/t4-reviewed-relation-core-tests.md`.
- Approved inputs: Existing neutral test fixtures and scoped T1 specification.
- Current branch/worktree: Existing in-place dirty checkout; preserve all unrelated changes.

## Completed

- Read source-code/AGENTS.md and progress/TEMPLATE.md.
- Captured initial git status; target checkout contains extensive unrelated pre-existing modifications.
- Read T1 plan section C and target test fixture setup; reused the existing neutral LOCAL fixture helpers.
- Added a positive producer-v9 detail projection counterexample and grouped negative parent-validation counterexamples.
- Added a compatibility assertion for the existing producer-v8 projection path.
- Created the selector handoff report at `.workspace/fresh-recognition-thin-remediation-20261029/reports/detail-tests.md`.
- Reviewed root's serialized RED log and removed only the two unsupported `localKey` properties from cloned LOCAL fixture entities; retained all test assertions.

## Current state

- New cases cover same-task typed parent display grouping; nested property/identity retention; preserved source record/raw/scope membership; edge remapping with original endpoints and lineRef; independent same-name records; and non-folding of PARTICIPANT, wrong-category, missing, self, cyclic, and cross-task parents.
- New behavior is invoked reflectively as `projectWithLocalDetailContent(input, effective)`; before that method exists, the helper falls back to the historical projector so RED fails on the missing detail display behavior without a compile error.
- Root's first selector run errored during LOCAL schema parsing because cloned fixture entities included forbidden `localKey` properties; the fields have been removed. This agent did not rerun tests.

## Current T4 canonical-origin follow-up

- The preceding BUILD fixture correction uses Overlay `metadata.responseLocalKeyOrigins`; the parent short run established the earlier zero-match was a raw-key namespace mismatch rather than Overlay rejection.
- Added a canonical-origin positive test that builds one actual old R2 response and one actual R3 proposal from the same neutral GENERAL_LINK fixture and exact LOCAL prerequisites. The old R2 response has a reverse-direction relation and a correctly directed parallel sibling; the R3 proposal has distinguishable same-binding and other-binding link assessments.
- The new acceptance target is `CANONICAL_RECORD` with exact task/category/path/old response fingerprint/stable effective key/full old Fresh row hash. It asserts the replacement updates both display and typed endpoint fields, authorized name/meaning/link-assessment facets, graph edge, and normalized row while preserving the canonical key, raw inputs, sibling relation, old protected fields, and source scopes.
- Added focused rejection cases for old response identity/path/preimage drift, an unissued endpoint alias, native `CONNECTIONS`, and keeping an old assessment that conflicts with the new endpoints. A rejected decision preserves the original row and graph.
- Updated `.workspace/fresh-recognition-thin-remediation-20261029/reports/t4-reviewed-relation-core-tests.md` with the frozen canonical factory, target identity, response identity split, selector names, and the core/publication coverage boundary.
- No production edits or build/test commands were made. Root should compile and run only the two new selectors before assigning implementation follow-up.
- Parent's first canonical-selector compile (`.workspace/fresh-recognition-thin-remediation-20261029/reports/t4-canonical-tests-javac.log`) reported one test-source error: chained `.path("direction")` returned `JsonNode` before `.put(...)`. Changed the neutral sibling assessment mutation to cast that known object node explicitly. This is only a compile-fixture correction; no behavior selector has run yet.

## Current T4 formal adoption seam review

- Read the protected-relation and canonical-relation implementation reports, configured plan parsing/preflight, Publisher/Reader dispatch, v16/v17 runtime path, and existing configured-runtime tests. No business response contents were read.
- Identified the real fixture chain: `OntologyUseConfiguredRuntimeTest.executePartialV16ReferenceChain(..., true)` yields a prepared-source-backed LOCAL checkpoint and real v9 R3 GENERAL_LINK checkpoint; `nativeReferenceCorrectionGoalUsesRealPublishedR3TargetAndFormalV17Route` already runs a second actual R3 task on the same chain. Its private helpers authenticate the result row, `OntologyUseJobOutcome.preparedSnapshot`, raw capture, source map, and native v17 start.
- The public baseline handoff is `OntologyCheckpointReader.reopenScopedCatalog(...)` followed by `OntologyRefinementInput.readScopedCatalog(...)`; the old effective view can be recomputed and projected from those verified records. The source-aware Reader uses `PreparedVerifiedSourceTextReader` and rechecks R3 units. Native snapshot/raw data are available through `PrivateModelJobResultStore`, but there is no public prepared-request reopener from the saved base64 snapshot.
- Wrote the seam report and short owner design draft. The configured runtime test file is now released for this test-only unit. The next selectors use the existing real v16/v17 LOCAL→R3 chain and a second actual NativeGoal R3 execution on the same scope/source, then exercise zero-model plan-v8 start/execute and the refined-v9 Reader boundary.
- Parent redirected active work to the real NativeGoal positive in `OntologyUseConfiguredRuntimeTest`: inspect persisted record-attempt origin and shared reading-budget APIs, then assert them against the completed run. No executor/store code will be edited.
- Parent confirmed the direct budget regression reached behavior RED (`usedAttempts`: expected 1, actual 0), then reported the implementation-backed NativeGoal positive GREEN (`t4-native-ledger-check1.log`, one test, 32.33 seconds). It confirmed the persisted origin, shared budget, fresh Reader, task-result query, and HTML query.
- Completed read-only fixture review for the two P2s: the existing full actual chain can create another actual `ontology-single` LOCAL publication with identical included entries/affected refs; the configured store exposes `ontologyRefinementRecordAttemptSnapshot`, origin, and `ReadingBudgetBinding` APIs. `PrivateModelJobResultStore.listJobDirectories()` is private and phase-local, so cross-run identity listing is a distinct narrow API.
- Added durable contracts in `docs/plans/evidence-ontology-native-reference-budget-v17-followup.md` and `docs/plans/evidence-ontology-refinement-job-identity-listing.md`. No test/build run by this agent.
- Added the exact-prerequisite P2 runtime control using a second actual same-scope L2 publication, and the missing cross-run refinement job identity-listing test using reflection to preserve a deliberate API RED. Added `.workspace/fresh-recognition-thin-remediation-20261029/reports/native-goal-p2-tests.md`; root has not run these selectors yet.

## Current T4 formal adoption tests

- Adding two configured-runtime selectors in `OntologyUseConfiguredRuntimeTest`: a same-source/scope actual-R3 native canonical adoption plan-v8 publication/Reader positive, and a registered-policy payload-tamper/fresh-Reader rejection.
- The proposal responder variant is test-only and changes only the second actual R3 relation name. The adoption package is derived from the actual base/proposal checkpoints, published rows, private captured response, program-resolution hash, exact scope receipt, and the old Fresh row; the plan contains no after-image.
- The test config gets the five explicit refined-v9 adoption schema policies in a separate copied registry, preserving the base and proposal publication's registry file.
- Root owns serial compile and RED verification. No build/test/model command was run by this agent; Source facet tests remain frozen.
- Formal test work is paused while correcting the SOURCE physical-source fixture; current RuntimeTest and fake-responder edits are saved and are not being changed during that fixture repair.

## Current native correction budget regression

- Extended the real `nativeReferenceCorrectionGoalUsesRealPublishedR3TargetAndFormalV17Route` selector with exact stable-record identity, persisted round-1 origin, native anchor, and shared reading-budget accounting assertions. The identity comes from the parsed actual goal and fixture manifest source key; the origin is read from the actual completed run's private store.
- Added source-aware Reader reopen plus task-result and HTML artifact query checks for the correction run, preserving the existing provider-count assertion.
- Source inspection confirms `executeScopedReference` uses the ordinary three-argument executor overload, while the correction-target overload is used in the computation path. The expected RED is missing slot/origin/anchor; the shared budget alone may still increment through the ordinary path.
- Added `.workspace/fresh-recognition-thin-remediation-20261029/reports/native-reference-budget-ledger-test.md` and the durable route invariant in `docs/plans/evidence-ontology-native-reference-budget-v17-followup.md`.
- Test/build not run; root owns the serialized compile and RED run. No production files changed.

## T4 canonical SOURCE facet regression

- Root's first compile found only test-helper/type errors in the new SOURCE fixture (`firstField`, JSON Pointer token escaping, and AssertJ treating a `JsonNode` as `Iterable`); no behavior selectors ran. The fix is limited to the FreshTest helper code, with no schema or production changes.
- Root's red2 run showed `multipleConcreteDefinitionsCase()` had no selected physical-source basis. Root's red3 run then showed the first repair had no `SOURCE_SELECTION` task: the test called `OntologyScopedRelationRequestTest.prepareSourceAligned(...)`, which regenerated materials through the separate source-aligned route. Reworked the helper to attach exact-source support and a matching source key to the existing P03 entries, then regenerate materials through `OntologyUseTaskPlannerTest.materials(corpus)` and the use manifest through `planForTests(fixture)`. That path retains P03's saved selection facts and avoids the separate source-aligned projection setup. Physical-text checks still use the exact full `src/ui/NeutralPage.js` reconstructed from saved spans plus the original Java/XML literals.
- Root's next compile found one stale local name (`sourceAlignedCorpus`) in the prerequisite preparation call; it now uses `sourceSupportedCorpus`. Root reports the subsequent Surefire output came from stale classes after javac failed, so it is not a behavior result. The corrected test source still needs a clean compile and selector run.
- Corrected the pending P2 runtime fixture to compare the second LOCAL run's `selectedScope` and `expandedTaskRefs` with the first LOCAL run; the unrelated REFERENCE run retains its own scope baseline. Root owns the serialized runtime selector; this agent did not run it.
- The `OntologyFreshCandidateViewTest` selectors construct old R2 SOURCE_SELECTION and new R3 SOURCE_SELECTION answers from the rebuilt neutral LOCAL prerequisites, validate both through their real schemas/validator, verify the R3 physical source units, then apply a named canonical-relation acceptance that copies `reference` and `handoff` from one exact R3 binding.
- Added `acceptedNativeSourceFacetsReplaceOneCanonicalRelationAcrossFreshViews` and `canonicalSourceReplacementRejectsStaleOrUnsupportedNativeFacets`: one actual R2 SOURCE target is replaced from a different validated R3 binding; the named decision must import its exact typed endpoints, `reference`, and `handoff` while preserving the old raw, sibling, record key, graph, normalized view, and scopes. The negative checks stale facets and rejects native `CONNECTIONS`. The corrected fixture is uncompiled and unrun; do not report a SOURCE-facet behavior result until Root's next serialized run.
- Durable fixture/API boundary is in `.workspace/fresh-recognition-thin-remediation-20261029/reports/t4-native-source-facets-tests.md`. The core test does not claim publication or fresh Reader authentication.

## Changed files

- progress/fresh-detail-tests-20261029.md (this task handoff)
- src/test/java/org/sourceanalysis/app/analysis/knowledge/OntologyFreshCandidateViewTest.java
- .workspace/fresh-recognition-thin-remediation-20261029/reports/detail-tests.md
- .workspace/fresh-recognition-thin-remediation-20261029/reports/t4-reviewed-relation-core-tests.md
- .workspace/fresh-recognition-thin-remediation-20261029/reports/t4-formal-adoption-seam.md
- docs/plans/evidence-ontology-native-canonical-adoption-v17-design-draft.md
- src/test/java/org/sourceanalysis/app/artifact/OntologyUseConfiguredRuntimeTest.java
- src/test/java/org/sourceanalysis/app/analysis/interpretation/ontology/ConfiguredCliFakeCodex.java
- .workspace/fresh-recognition-thin-remediation-20261029/reports/native-reference-budget-ledger-test.md
- docs/plans/evidence-ontology-native-reference-budget-v17-followup.md
- docs/plans/evidence-ontology-refinement-job-identity-listing.md
- src/test/java/org/sourceanalysis/app/runtime/modeljob/PrivateModelJobStageRecordStoreTest.java
- .workspace/fresh-recognition-thin-remediation-20261029/reports/native-goal-p2-tests.md
- .workspace/fresh-recognition-thin-remediation-20261029/reports/t4-native-source-facets-tests.md
- .workspace/fresh-recognition-thin-remediation-20261029/reports/t4-formal-adoption-tests.md

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| `git status --short` | Read only | Many unrelated existing modifications; preserved. |
| Test/build commands | Not run | Root serializes compile/test RED verification. |
| Latest SOURCE fixture repair | Compile fix only | Reconstructs exact P03 frontend bytes at its recorded path, rebuilds the corpus source key, uses the existing P03 material and planner helpers with physical source support attached, and reconstructs prerequisites. Fixed the sole reported stale local variable; awaiting a clean compile and selector run. |
| Root-reported selector run (`.workspace/fresh-recognition-thin-remediation-20261029/reports/t1-detail-red.log`) | Error before behavior | Two tests ran; positive fixture was rejected for unsupported `localKey` on entities/3 and /4. Fields removed; no rerun. |
| Parent-reported T4 run (`.workspace/fresh-recognition-thin-remediation-20261029/reports/t4-short-fixture-check3.log`) | Fixture lookup mismatch | Build response local key was searched as a final effective key; corrected through Overlay origin receipts in the prior follow-up. |
| Parent-reported canonical compile (`.workspace/fresh-recognition-thin-remediation-20261029/reports/t4-canonical-tests-javac.log`) | One Java type error | The fixture chained a mutator from `JsonNode`; cast the existing assessment direction object before setting its value. No behavior tests ran. |
| Read-only code/test inspection | Complete | Mapped configured R3 fixture, private outcome/raw recovery, Reader input/effective seam, current plan/config gates, and absent prepared-request rehydrator. No build/test/model command run. |
| P1 NativeGoal regression | Parent-reported GREEN | Root reports `t4-native-ledger-check1.log`: the actual runtime selector passed after target forwarding, including slot 1, actual origin, shared budget, fresh Reader, task-result, and HTML. |
| P2 tests | Added; awaiting serialized root run | One real L2 prerequisite substitution control and one missing store API identity-index test. No command run by this agent. |

## Decisions

- Keep all prior T1/T4 test changes intact. Current source edits add the real same-scope L2 runtime control and the private-store identity-listing contract; no production files changed.
- Keep the historical `project(...)` path covered and test the producer-v9 local-detail behavior through the explicit new seam.
- Do not run compilation or tests; root serializes RED verification.

## Blockers

- None.

## Exact next action

- Root compiles and runs the two `OntologyFreshCandidateViewTest` SOURCE selectors serially to determine whether the corrected physical-source fixture reaches the facet gate. The formal plan-v8 Runtime tests remain saved and frozen until that fixture check completes.

## Resume checks

- Recheck `git status --short` before editing and confirm only this task's file changes are attributable to this agent.

## Plan closeout destinations

- Durable decisions: T1 owning plan and associated remediation design.
- Remaining issues: Root owns P2 selector verification and store/runtime implementation; formal adoption route remains unimplemented.
- Verification and output references: `.workspace/fresh-recognition-thin-remediation-20261029/reports/native-reference-budget-ledger-test.md`, `.workspace/fresh-recognition-thin-remediation-20261029/reports/native-goal-p2-tests.md`, `.workspace/fresh-recognition-thin-remediation-20261029/reports/t4-formal-adoption-seam.md`, `.workspace/fresh-recognition-thin-remediation-20261029/reports/t4-native-source-facets-tests.md`, `.workspace/fresh-recognition-thin-remediation-20261029/reports/t4-formal-adoption-tests.md`, `docs/plans/evidence-ontology-native-reference-budget-v17-followup.md`, `docs/plans/evidence-ontology-refinement-job-identity-listing.md`, and `docs/plans/evidence-ontology-native-canonical-adoption-v17-design-draft.md`.
