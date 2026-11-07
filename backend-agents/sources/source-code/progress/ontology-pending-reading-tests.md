# Progress: pending reading eligibility tests

- Status: TESTS_ADDED_UNVERIFIED
- Scope: tests only; no production, resource, schema, configuration, fixture, CLI, model, or source-tool changes.
- Coordination: root inbox `.workspace/ontology-use-implementation-20261018/development/pending-reading-tests-v1/root-inbox.md` was read before edits; it had no updates.
- Inputs: existing `OntologyUseTestFixture.p03()` material, existing planner/factory APIs, and existing neutral wire helpers only.

## Added tests

- `OntologyUseRequestFactoryTest.assemblesSourceSelectionWithPendingCurrentAndExactSourceObservationCandidates`
  - Removes one exact CURRENT `SUBTYPE` entity and one exact keyed source observation from their valid-reference lists while retaining complete responses and diagnostics.
  - Expects R fixed endpoints, `pendingReadingCandidates`, unchanged retained references, dynamic schema visibility, complete prerequisite payloads, and validator isolation/`WITHHELD` for a formal claim citing the pending entity.
- `OntologyUseRequestFactoryTest.assemblesBusinessBindingWithPendingFixedEntitiesAndCompleteRealRclPriors`
  - Expects B to retain exact pending fixed entity endpoints, the complete direct R/C/L prerequisite snapshots, diagnostics, and the unchanged formal valid-reference catalog.
- `OntologyUseContractTest.declaredFixedPendingCandidatesOpenOnlyReferenceEndpoints`
  - Accepts only declared, structurally real pending entity/source-observation refs used by the fixed SOURCE_SELECTION endpoints.
- `OntologyUseContractTest.rejectsFakeNonexistentUnrelatedAndGeneralPendingReadingCandidates`
  - Rejects fake, nonexistent, unrelated, and `GENERAL` pending records.

## Verification

- Tests/builds/CLI/model/source tools were not run per root coordination.
- Expected old implementation RED: R assembly still raises `CONCRETE_CURRENT_ENTITY_REQUIRED` or `SOURCE_OBSERVATION_NOT_AVAILABLE`; B assembly still raises the same endpoint/catalog errors; wire construction rejects pending endpoints through prerequisite operational admission.
- Root owns serial verification and any follow-up production implementation.
