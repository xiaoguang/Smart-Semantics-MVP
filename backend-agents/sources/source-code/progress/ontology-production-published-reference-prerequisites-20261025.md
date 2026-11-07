# Progress: cross-run published R prerequisite carrier

- Status: TESTS_WRITTEN_NOT_RUN — parent verification pending
- Agent role: designated Luna/xhigh/fast tests lane; parent owns serial compilation and verification
- Model: gpt-5.6-luna / xhigh / fast
- Started: 2026-10-25
- Scope: one new published-R prerequisite test class and this handoff only; no production, existing-helper, build, test-runner, model, agent, API, or customer-data work
- Owning plan: `.workspace/ontology-production-remediation-20261025`
- Contract input: `briefs/published-reference-prerequisite-tests.md`; source-first response contract §16, especially the published-R bridge at §16 cross-run handoff
- Generative content: none

## Written selectors

- `OntologyPublishedReferencePrerequisitesTest#publishedReferenceCarrierMatchesPrivateBindingAndKeepsOldSnapshotWire`
- `OntologyPublishedReferencePrerequisitesTest#publishedReferenceCarrierRejectsDuplicateMismatchMissingAndWrongSchemaProofs`
- `OntologyPublishedReferencePrerequisitesTest#foreignPublishedSourceMapMayReachFactoryButCannotBindSameManifest`

The new API is located reflectively with the exact requested shape:
`OntologyUsePrerequisites.withPublishedReferenceEndpointProofs(List<Snapshot>, List<OntologyUsePublishedOutcome>)`.
The current source has no such method, so the first parent check is expected to
be an API RED rather than a compile-time test dependency.

## Actual fixture and helper closure

- `OntologyScopedBindingRequestTest.sourceFixture()` and its
  `sourceFixture(ReferenceCase,ObjectNode)` overload are invoked reflectively.
- `OntologyScopedReferenceValidationTest.sourceResponse(PreparedOntologyUseRequest)`
  supplies the actual typed R-v2 response before the partial-sibling mutation.
- `OntologyScopedBindingRequestTest.bindingTask(ReferenceCase)`,
  `bindingSnapshots(ReferenceFixture,UseTaskManifest.Task)`, and the five-argument
  `prepareBinding(ReferenceCase,Task,OntologyUsePrerequisites,OntologyUseKind,String)`
  are invoked reflectively.
- The R outcome is the actual neutral `OntologyUseJobOutcome`; its public value is
  created only with `OntologyUsePublishedOutcome.from(actualROutcome)`. No public
  value is converted back into a fabricated private prepared snapshot.
- The positive uses an actual invalid-sibling R response: one real relation remains
  in `validReferences`, so B must retain that real relation without requiring
  `contractComplete=true`. The B comparison uses the same actual Factory scope
  parameters for private and published carriers.
- Foreign source-map testing uses a defensive map from the typed published outcome
  and `OntologyUsePublishedOutcome.reopen`; the carrier may hold it, but the actual
  B Factory must reject its sourceKey against the same manifest. No file-reader
  authenticity is claimed; that belongs to the later runtime/fresh-reader seam.

## Covered boundaries

- Published and private carriers produce identical B task material, model input,
  source map, schema, organization receipt, fingerprint, and five-field snapshot
  wire; the public outcome does not expose `preparedSnapshot` or `sourceMap` in its
  JSON row.
- Duplicate published task refs, a valid-but-mismatched registered R record,
  diagnostics drift, missing response, and an R-v1 response schema are rejected.
- A foreign `sourceKey` is not silently turned into an empty binding catalogue;
  the actual Factory rejects it with `REFERENCE_ENDPOINT_PROOF_INVALID`.

## Verification and file identity

- No Maven, javac, test runner, build, model, agent, API, source capture, or
  customer-data operation was run in this lane.
- Test source SHA-256: `9df2c5337b3cad25fefa154993ccdd0c5bce129abcf751bf320ca7153cc40668`
- The progress handoff intentionally has no self-referential SHA; its path is
  included below for the parent receipt.

## Parent handoff

Compile the new class with its existing neutral fixture closure, then run only the
three selectors above. The expected first RED is reflective absence of the new
published-carrier API. Do not edit `OntologyUsePrerequisites`, the Factory, or any
existing helper as part of this test lane.
