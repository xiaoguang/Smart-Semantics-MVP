# Progress: P06 finite record validation production

- Status: IMPLEMENTED — awaiting root-owned serial compilation and direct-test verification.
- Owner: Fast Terra production lane.
- Started: 2026-10-18.
- Scope: the source-scoped typed overload and independent P06 report only. The v1 validator and its report remain unchanged.
- Governing contract: `docs/modules/evidence-ontology/source-first-response-contract.md` §10.10.
- Generative content: none. This work consumes frozen request/response bytes and creates no model, evidence, UI, or document content.

## Confirmed implementation boundary

- The new entry point is `OntologyResultValidator.validate(PreparedOntologyUseRequest, ImmutableBytes)` and returns a new `OntologyUseValidationReport`.
- Strict JSON and exact-schema failures must be captured as reports. A schema-valid response stays available in full even when individual records fail.
- Formal addresses come from `OntologyUsePrerequisites.completeRecordDirectory`, not pointer syntax. Prior references are valid only when their exact `OntologyRecordRef` is exposed in a prerequisite snapshot's `validReferences`; correction targets may address the actual original record without reactivating it.
- Source evidence resolves `sourceRef -> sourceUnits[].bodyRef -> bodyStore[].text`; matching normalizes CRLF only. Projection segment containment is checked before ambiguity/context selection.
- Child computation records remain isolated. The report preserves program `algorithmCoverage`, `callPairs`, and `isolatedRecords` for later P07/P08 consumers without promoting any item to semantic acceptance.

## Implemented production surface

- Added `OntologyResultValidator.validate(PreparedOntologyUseRequest, ImmutableBytes)` without changing the legacy v1 overload or report.
- Added `OntologyUseValidationReport`, which exposes structure/contract state, reusable issue DTOs, typed `validReferences`, optional parsed response/snapshot, and bounded program-owned JSON extensions.
- The validator resolves evidence through actual `sourceUnits` and `bodyStore`, normalizes CRLF only, applies retained projection spans before ambiguity/context selection, verifies exact formal record addresses and prerequisite validity, and keeps correction targets addressable without reactivating them.
- The finite computation path isolates formal child records, propagates only registered operational dependencies, emits `NO_CHILD_INDEX`/`PARTIAL_INDEX` coverage with `NOT_VERIFIED`, and emits only `CANDIDATE` call pairs absent exact saved physical mapper-statement proof.
- The finite reference path follows the private short-key-to-original XML binding map and accepts only registered INSERT bindings with statement-owned column/value evidence. It does not treat a WHERE, UPDATE, or mapper-wide text as INSERT proof.

## Explicit limitations preserved

- P06 never accepts a semantic business fact. It reports `CANDIDATE_UNREVIEWED` for structurally readable responses and `WITHHELD` admission; independent semantic review remains outside this validator.
- P07 quantity, comparability, formula, role and metric derivation rules are deliberately not implemented. `derivedOntology` is retained as an empty extension seam.
- Exact confirmed CallPair resolution requires separately saved physical-call and mapper-statement proof. P06 preserves eligible call navigation only as `CANDIDATE`.
- No Maven, Surefire, full suite, model, capture, source scan, or runtime execution has been run by this lane.

## Planned verification boundary

- Root owns serial compilation and direct-test execution. This lane will perform only source inspection and a bounded diff review unless root explicitly releases verification.

## 2026-10-18 direct RED correction awaiting root receipt

- Added the finite formal CallResult gap gate: a `calls` record whose `state` or `callKind` is `UNRESOLVED` now requires a nonblank `gaps` item.
- The gate invalidates only the owning Call record. Existing dependency propagation remains directional, so independent Query/Call records are retained and a well-formed unresolved Call remains reviewable rather than semantically promoted.
- No build, test, model, customer, source-capture, schema, or prompt action was run by this lane. Root owns the next compile/direct-test receipt.

