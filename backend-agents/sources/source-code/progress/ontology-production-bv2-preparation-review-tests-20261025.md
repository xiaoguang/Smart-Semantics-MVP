# Bv2 preparation review regressions — 2026-10-25

## Bounded scope

Added only the new test class:

`src/test/java/org/sourceanalysis/app/analysis/interpretation/ontology/OntologyScopedBindingPreparationReviewTest.java`

No production source, existing test, fixture, contract, golden, or generated
artifact was changed. No test, build, development runner, model, API, or
customer-data operation was run.

## Review selectors

- `sourceBindingRetainsPendingFixedObservationWhenChosenSceneHasNoRelations`
  uses the real neutral `multipleConcreteDefinitionsCase()` and private
  `sourceFixture(ReferenceCase,ObjectNode)`, `bindingSnapshots`, and targeted
  `prepareBinding(...)` helpers through bounded reflection. It removes the
  fixed observation from the owner LOCAL valid-reference list, adds an exact
  diagnostic, preserves real concrete definitions, makes the selected R scene
  legitimately have no valid source relations by setting its actual source
  matches to `NO`, and retains independent relations in another scene. It then
  validates R and creates the actual reference endpoint proof before checking
  B pending-candidate continuity, catalog separation, empty bindings, and
  typed schema addressability.
- `sourceBindingRejectsAnExistingUnrelatedPageOperationUse` first prepares the
  unchanged real B fixture, then derives an existing unrelated
  `PAGE_OPERATION` use from `OntologyUseMaterials.useInventoryRows()`. It
  rebuilds only the B manifest task identity with that extra use while keeping
  the recipe, dependency closure, and all other task material unchanged. The
  targeted real B preparation must reject the forged scope with
  `REFERENCE_ENDPOINT_PROOF_INVALID`.

## Required source anchors inspected

- `src/main/java/org/sourceanalysis/app/analysis/interpretation/ontology/OntologyUseRequestAssembler.java:669-761`
  (`assembleBindingV2`, including the `pendingReadingCandidates` trim).
- `src/main/java/org/sourceanalysis/app/analysis/interpretation/ontology/OntologyUseWireContract.java:3061-3150`
  (pending-candidate endpoint admission).
- `docs/modules/evidence-ontology/source-first-response-contract.md:854-880`
  (§16 pending continuation and R→B endpoint-proof contract).
- `src/test/java/org/sourceanalysis/app/analysis/interpretation/ontology/OntologyScopedBindingRequestTest.java:279-370`
  (private R/B fixture and preparation helpers used reflectively).
- `src/test/java/org/sourceanalysis/app/analysis/interpretation/ontology/OntologyScopedRelationRequestTest.java:291-350,681-685`
  (neutral R fixture, real snapshots, and `ReferenceCase`).

## Static handoff note

The new first regression is intentionally end-to-end. Current B wire admission
still computes `pendingEndpoints` for BUSINESS_BINDING from `entityCatalog`
only, so the parent’s serial RED run may stop before the assembler trim
assertions at the current wire error. That is an observed source-path
constraint, not a test result or a production change; preserve the exact RED
selector and failure message when the parent runs it.

## File identity

SHA-256 of the test class after this review:

`c089a1a22e1b59da8d1408c03534f278b08be5a2596280b1bd9b712554a100a3`
