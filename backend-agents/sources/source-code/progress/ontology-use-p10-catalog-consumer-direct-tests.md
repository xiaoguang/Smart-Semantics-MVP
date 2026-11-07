# P10 catalog-consumer direct tests

Status: test authoring complete; P10 remains a clean API RED and P09 storage
behavior is classified separately.

## Scope

- Added `OntologyCatalogConsumerP10Test` with 19 finite direct cases over the
  actual P09 scripted-provider scenario.
- Covered candidate union and zero-admission graphs, defensive view/rendering,
  ten-category/source retention, L-only entity ownership, CURRENT/SOURCE
  separation, program metric identity, definition-pair provenance, review
  hash/closure checks, nested proposal pointers, report-only/rejected revision
  behavior, reviewed publication isolation, and fresh v2 artifact reopen.
- Added only a package-visible test bridge in `OntologyUsePersistenceP09Test`;
  it reuses the existing actual scenario and provider rather than copying or
  manufacturing a second P08/P09 fixture.
- Corrected the artifact-reader package, nested `StoredScenario` qualification,
  raw-catalog versus Markdown/HTML view assertions, kind-specific source-map
  owner slots, actual correction-proposal selection, and the five-field
  definition-pair shape.
- Added positive direct cases for accepted concrete L closure, unconditional /
  conditional / contradictory actual correspondences, non-entity replacement
  and withdrawal, fresh view reopening, and an actual P06-typed incoming edge
  whose relative pointer is derived from the validated response. The alternate
  incoming-edge provider adds only a schema-valid local identity and a real
  `reference.targetIdentity` edge; it does not mutate validation catalogs.
- Added the P09 stage-local `ArtifactControls` countercase requested by root;
  it reuses the same R0, Step05, manifest and outcomes while changing only
  ontology output prompt/schema/toolchain digests.

## Verification state

- P09 bridge compile: passed in the isolated classpath.
- Direct isolated P09 behavior: 4 tests, 1 passed, 3 failed with the existing
  checkpoint-control RED. The added stage-local-controls test is separately
  recorded as RED; the two original reopen/catalog tests retain their original
  failures. No production files were compiled or changed.
- Exact isolated P10 API compile: failed with exactly eight intended missing
  API diagnostics: `OntologyUseCatalogView`, the publisher review overload,
  the two-store `OntologyArtifactReader` constructor, and the two
  `consolidateUses` call sites. No mechanical fixture/package error remains.
- Receipt: `.workspace/ontology-use-implementation-20261018/verification/p10-test-fidelity-and-api-red-v1-receipt.json`.
- `git diff --check` for the two scoped test files: passed. Maven, P10
  behavior, model/provider calls, customer/JDT execution, network, and
  all-tests: not run.
- Generative model use: none.

## Handoff constraints

P10 behavior cannot be claimed until production supplies the eight intended
APIs. The exact RED diagnostics and hashes are preserved in the verification
receipt; do not broaden this work into production implementation or a full
suite.
