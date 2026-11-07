# Source-first response-v4 private reopen tests

Status: authored, not run, 2026-10-17.

## Scope

This Luna/xhigh R2 follow-up adds six direct JUnit5 tests for the existing
`OntologyResponse.parse` / `OntologyResponse.reopen` seam. The test source is
[OntologyResponseV4ReopenTest.java](../response-v4/private-reopen-tests/org/sourceanalysis/app/analysis/interpretation/ontology/OntologyResponseV4ReopenTest.java).
The lock is [reopen-test-lock.json](../response-v4/private-reopen-tests/reopen-test-lock.json).

The tests consume only the frozen neutral files under
`.workspace/source-first-remediation-20261017/response-v4/reopen-fixtures/`:
the v4 schema and response plus the v1 schema and empty response. Malformed
duplicate-key and duplicate-inline-definition variants are built in memory;
the fixture files are never edited.

## Covered behavior

1. A valid v4 response remains the exact parsed raw value, with nine ontology
   arrays, no manufactured `objectTypes`, and the complete inline definition.
2. Canonical v4 bytes survive an actual `@TempDir` disk write/read and reopen
   against the frozen v4 schema without fake raw fields or loss of the inline
   definition JSON-pointer value.
3. Exact duplicate and equivalently escaped duplicate `taskRef` keys are
   rejected by the mature strict JSON codec before schema conversion.
4. Two candidates with different `candidateRef` values but the same nested
   `definition.localId` are rejected.
5. Ordinary whitespace is accepted by `parse`; the explicitly compared
   noncanonical bytes are rejected by `reopen`.
6. The frozen v1 empty response still parses and reopens with its original
   task reference and ten ontology categories.

These are raw/canonical parser and nested-entity uniqueness checks only. They
do not establish outcome, catalog, source-map, admission, profile/hash/source,
projection, effective-graph, or semantic-business behavior; those remain
R6/C23 obligations.

## Inputs and source state

The lock records hashes for the six test/fixture inputs, the actual
`OntologyResponse`, `CanonicalJsonCodec`, and `ImmutableBytes` sources, the
existing contract-test helper, the v4 design sections 8.4/13/14, and the
49-jar provider test classpath manifest. No production implementation or
formal source migration was changed. The active changing adapter
implementation was not read, edited, or run; all other production, docs,
fixtures, schemas, raw inputs, and progress files were left read-only.

Generation: none. No model, network, scan, JDT, build, dependency, provider,
analysis, or test execution was performed.

## Handoff

Method count: 6 `@Test` methods.

Created paths:

- `response-v4/private-reopen-tests/org/sourceanalysis/app/analysis/interpretation/ontology/OntologyResponseV4ReopenTest.java`
- `response-v4/private-reopen-tests/reopen-test-lock.json`
- `progress/source-first-remediation-response-v4-reopen-tests.md`

Run status: `NOT_RUN`; root owns serial compilation/execution after pair
verification.
