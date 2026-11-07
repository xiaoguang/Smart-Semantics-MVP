# Progress: T4 native correction budget API

- Status: FROZEN — parent serial verification pending
- Agent role: Test author for the adopted narrow native correction goal
- Model: Luna
- Started: 2026-10-29
- Last updated: 2026-10-29
- Scope: T4 fixture work is frozen. Author tests and durable contract for one native REFERENCE record correction goal using the real neutral v16 R3 runtime harness. No production changes, builds/tests run, model calls beyond the harness source code, or customer/raw-source inspection.
- Owning plan: `docs/plans/evidence-ontology-fresh-recognition-thin-implementation-20261029.md`
- Approved inputs: `reports/t4-budget-minimal-binding.md`, `receipts/existing-target-history-audit.json`, source contracts and implementation files; parent follow-up authorizing one test-only field-path correction.
- Current branch/worktree: Shared source-code workspace.

## Completed

- Confirmed the audit records 323 historical physical starts against a 495 global cap, leaving 172 before new starts. The four historical targeted BUILDs have authentic start/outcome/raw artifacts and per-slot target metadata, but no `ontology-refinement-budgets` root or attempt/origin files. The audit explicitly says this is not proof those BUILD starts belong to any newly defined correction goal.
- Confirmed `OntologyRecordCorrectionPolicy` v3 is a protected generated-BUILD policy. Its target identity is source-basis/task/category/key-or-path/preimage based, but the v3 receipt and `beginForScopedGeneratedOriginal` require a saved BUILD original. That path does not authenticate a saved native REFERENCE result.
- Confirmed the existing scoped use path is frozen as `model-job-execution-config-v16`, prepared by `OntologyConfiguredRuntime`, and carries the manifest, selected scope, protocol, prerequisite runs, and global budget. Its `OntologyUseExecutionContext` has no authenticated native correction target.
- Confirmed `OntologyTaskExecutor.executeUses(..., ReadingBudgetBinding)` only reserves global/logical starts. `PrivateModelJobResultStore.reserveOntologyReadingRecordStart(...)` already offers a three-attempt stable-identity ledger, but callers must authenticate target identity and history before calling it.
- Corrected the fixed PAGE test to source its expected entry IDs from the real recipe's `technicalCandidate.leftEntryId` and `technicalCandidate.rightEntryId`, as the fixture's prepared pair contract requires. It asserts the actual `ontology-use-task-receipt-v1` entry/use list but no longer expects the separate `verifyReferenceAuthority` helper to reject receipt mutation; that helper does not own task-receipt verification.

## Current state

- The existing refinement-plan context cannot be reused as-is: plans v1-v7 execute catalog refinement through `OntologyRefinementExecutionContext`/`PersistedOntologyRunExecutor`, while native R/B tasks flow through the v16 use context and `OntologyTaskExecutor`.
- Adopted first slice: one complete native REFERENCE record; no missing-answer B or whole-LOCAL locator variants. The native record and any history must reauthenticate from actual module publication/private captures before slot seeding.
- Adopted formal route: closed `ontology-native-record-correction-goal-v1` at `start --target ontology-catalog --native-correction-goal`, limited to scoped REFERENCE and one affected task. Only the new `model-job-execution-config-v17` branch carries it; strict v16/ordinary calls stay unchanged.
- Do not seed the four BUILDs from their count alone. Seed a target only if each saved target identity and all private receipts authenticate to that exact native record; otherwise keep it unresolved/blocked.
- Parent requested the test-only entry-ID path fix while serial selectors are running; no production file was changed.
- Parent's precise javac found two test helper calls hashing `String` where the existing digest helper accepts `byte[]`; both actual job-key derivations now use `taskRef.getBytes(StandardCharsets.UTF_8)`, matching the runtime algorithm. This was a compile correction, not a behavior RED; no test/build was started by this agent.
- Parent's first runtime selector run reached only a fixture assumption: the real R3 relation pointer is nested under `/linkResults/.../bindings/.../relation`, while `OntologyRecordRef.category` is independently `relations`. The helper now validates a canonical typed relation ref, exact membership in `programResolution.relations`, an object at the actual pointer, and matching registration in the saved `validReferenceCatalog`; it no longer assumes category text is the response JSON pointer prefix. No production raw shape was changed.
- New parent follow-up: current reviewed ENDPOINTS replacement fixture's target `product-edge-1` carries generated known direction pairs and connection rows to its old endpoints. Make only that target neutral (`null` direction pairs under this v2 schema; empty `connections`) and preserve the sibling's known data. Add a rejected variant made from the same actual fixture builder with the old known pairs/connections intact.
- Completed the focused T4 fixture change: the default positive fixture asserts nullable direction fields are null and target connections are empty, while sibling `product-edge-2` retains known direction pairs and connection rows. Added one negative selector with the same actual fixture construction and old target direction/connection fields intact; it recomputes the prepared read, effective catalog, proposal, before-image, inputs, and acceptance wire from that response, then expects endpoint-only replacement to throw.
- Parent selected the first native correction slice: only one complete saved native R record; no missing-answer B or whole-LOCAL variants. The CLI flag is `--native-correction-goal`, the new goal type is `OntologyNativeReferenceRecordCorrectionGoal`, and only a new v17 frozen branch may carry it; ordinary v16 stays strict.
- Frozen proposed goal wire fields: root `{schemaVersion, sourceBasisSha256, scopeReceiptSha256, useManifestSha256, originalCheckpoint, originalRecord, historicalAttempts}`; `originalRecord` is `{taskRef, category, path, responseFingerprint, inputFingerprint, canonicalPreimageSha256, rawSha256}`; each `historicalAttempts` row is `{priorRunId, taskKey, inputFingerprint, startedSha256, outcomeSha256, rawSha256, frozenPlanSha256, targetSlot}`. Source values come from the real saved R3 publication, captured request/response, and original v16 frozen context.
- Parent accepted the narrow store anchor seam: immutable anchor key is only `(sourceBasisSha256, originalTaskRef, category, path)`; bind the original source receipt SHA and stable identity as pinned values. A same-goal new execution may reopen the same pin; changed receipt/preimage/stable identity must fail. Then the existing three-slot reading-record ledger consumes the stable identity across runs and input fingerprints.
- Exact selector/API contract is frozen in `docs/modules/evidence-ontology/t4-native-correction-budget-api.md`. The actual-R runtime selectors use the existing `executePartialV16ReferenceChain(..., true)` helper; a goal's original record and digests are derived from that real R3 result row, private captures, ModulePublicationReference, v16 source/scope/manifest identity, not authored fixture values.
- Existing `OntologyRecordCorrectionLoop` confirms `rawSha256` means SHA-256 of `StructuredModelRawCapture.capturedUtf8()` bytes. This is distinct from both the canonical response fingerprint and the canonical hash of the private raw-capture wrapper.
- Parent's separate read-only history-linkage audit reports two actual Native targets with matching old-BUILD slot/facet and response fingerprint. It establishes a possible authenticated seed path but does not serve as a test fixture or formal goal verification.

## Changed files

- `docs/modules/evidence-ontology/t4-native-correction-budget-api.md`
- `docs/modules/evidence-ontology/business-view-derivation.md` (focused-test and verification status)
- `progress/t4-native-correction-budget-api-20261029.md`
- `src/test/java/org/sourceanalysis/app/analysis/interpretation/ontology/OntologyScopedReferenceValidationTest.java` (correct entry-ID field path; keep task-receipt assertion within the correct gate)
- `src/test/java/org/sourceanalysis/app/analysis/knowledge/OntologyFreshCandidateViewTest.java` (only T4 neutral native replacement fixture and its endpoint-only rejection selector)
- `src/test/java/org/sourceanalysis/app/artifact/OntologyUseConfiguredRuntimeTest.java` (two formal CLI tests using actual R3 publication/capture)
- `src/test/java/org/sourceanalysis/app/runtime/modeljob/PrivateOntologyReadingBudgetTest.java` (native anchor pin and three-slot behavior)

## Frozen test selectors and owner API

- `OntologyUseConfiguredRuntimeTest.nativeReferenceCorrectionGoalUsesRealPublishedR3TargetAndFormalV17Route`: use actual R3 checkpoint/captured result and assert scoped one-task CLI start accepts `--native-correction-goal`, freezes v17 while retaining the old full scope/prerequisite/cohort, and dispatches one scripted correction read.
- `OntologyUseConfiguredRuntimeTest.nativeReferenceCorrectionGoalRejectsRebasedTargetAndOriginalRRunPresentedAsHistory`: actual R3 record preimage drift and original-R3-as-history controls fail before any additional Provider call.
- `PrivateOntologyReadingBudgetTest.nativeRecordAnchorPinsFirstReceiptAndStableIdAcrossFreshRunStoreInstances`: calls the narrow `PrivateModelJobResultStore.bindOntologyNativeRecordCorrectionAnchor(binding, sourceBasisSha256, originalTaskRef, category, path, originalSourceReceiptSha256, stableIdentity)` seam, then the existing three-slot record reservation across run IDs/input fingerprints. Same invariant anchor with changed receipt/stable ID is rejected.
- No authentic old BUILD receipt targeting this neutral chain's R3 record exists. The focused selectors do not claim a positive historical seed count; they verify zero seeding of the initial native R attempt. A valid one-count BUILD seed requires an actual saved BUILD run and frozen target slot bound to this exact R3 record.

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| `git status --short` | Read only before edits | Workspace contains broad unrelated/in-progress changes; preserved. |
| Source/report reads | Read only | Exact audit, plan/parser, context/executor, and store reservation contracts inspected. |
| Fixture/helper inspection | Read only | Confirmed response/proposal/acceptance are derived from the generated target response; the v2 schema requires nullable pair fields to use JSON null for this neutral fixture. |
| Build/tests | Not run | Parent owns serial verification. |

## Decisions

- A missing ledger is not evidence that the historical targeted BUILDs never happened; the separate authentic artifacts and target metadata must be validated.
- The old `ontology-record-correction-policy-v3` is not a native-R policy despite its reusable target identity shape: its protected path authenticates a generated BUILD original.
- Stable identity and the existing per-record reservation API are reusable mechanisms, not a complete native correction flow. A new closed correction-goal binding and a versioned native execution branch are required before `OntologyTaskExecutor` can consume it.
- The test correction uses actual `technicalCandidate.leftEntryId/rightEntryId`; it does not alter the source-map authority contract or mutate fixture production data.
- The neutral replacement fixture changes only actual generated target `product-edge-1`; sibling `product-edge-2` retains its original known pairs and connections. The negative derives all dependent inputs and acceptance from the same actual-response fixture builder with target known fields retained.
- The current v2 BUILD response schema defines direction fields as nullable closed `{fromRef,toRef}` pairs. This fixture's schema-legal neutral value is JSON `null`; the newer `{state: UNKNOWN, value: null, reason: ...}` representation is not admitted by this exact schema.

## Blockers

- The old four BUILD-to-native-record mappings must be authenticated by the owner before any of those starts are seeded into a native target ledger.
- The read-only linkage audit is not itself authentication; runtime must reopen each actual native and BUILD publication/capture. The neutral test chain has no positive saved BUILD history case.
- Verification is intentionally pending with the parent.

## Exact next action

- Parent runs the two actual-R CLI selectors and store anchor/slot selector serially. No production code or build was run in this test-author unit.

## Resume checks

- Re-read this progress note and check workspace status before additional changes.

## Plan closeout destinations

- Durable decisions: `docs/modules/evidence-ontology/t4-native-correction-budget-api.md`
- Remaining issues: owning plan and parent follow-up.
- Verification and output references: parent-owned serial selector output.
