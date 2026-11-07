# Native prepared reference request reconstruction

## Contract

`OntologyUseJobOutcome.preparedSnapshot(prepared)` persists the existing
`ontology-use-prepared-v1` shape: task reference, kind, fingerprint, bounded
request fields, source map, measurements, and execution identity. For a native
REFERENCE v3 request, `sourceMap.preparationReceipt` is the exact organization
receipt already attached to the assembled `PreparedUse`; reconstruction must
preserve it from the saved snapshot.

The entry point is
`OntologyRequestFactory.reopenCapturedReferenceRequest(UseTaskManifest,
ObjectNode)`. It accepts only a saved R3 snapshot whose manifest resolves the
same REFERENCE task. It restores the exact request bytes, schema, source map,
preparation receipt, measurements, execution identity, and stored fingerprint
after strict shape, base64, and task-binding checks. It does not introduce a
snapshot version or manufacture missing receipt data.

## Status

The entry point is implemented for R3 REFERENCE snapshots. It preserves the
original canonical request bytes and stored fingerprint, and restores the
receipt from `sourceMap.preparationReceipt`. It checks the manifest's visible
task fields, R3 input and schema identities, canonical JSON and base64, and
the existing prepared-snapshot structure. The focused test prepares its neutral
GENERAL_LINK request with a locally constructed, structurally valid execution
identity: provider binding key, quota scope, four runtime identity fields,
launcher SHA-256, and service tier. An earlier run using the older
`OntologyUseTestFixture.executionIdentity()` stopped at the existing persisted
snapshot identity validator because that helper lacks the required provider
binding and quota fields. That was a fixture mismatch, not evidence that
reconstruction should relax validation. The negative test now first reopens
its unchanged valid snapshot before applying each malformed mutation.

The clean integration run `t4-snapshot-source-check5.log` passes both focused
tests after exact compilation. The Factory restores the transport bytes and
receipt; this finite GREEN does not establish the still-pending formal
adoption Publisher/Reader wrapper.

Reconstruction only recreates a prepared value. It does not establish Reader
authority, validate physical source material, or independently authenticate
the stored fingerprint. Core/runtime verification remains responsible for
checking authority and the actual public checkpoint, private started/outcome,
raw response, and frozen references. A stored fingerprint is not proof that
the original inputs were independently recomputed.
