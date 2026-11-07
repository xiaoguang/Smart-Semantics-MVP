# Ontology refinement physical-import boundary tests

## Scope

T01 owns only the test boundary for the proposed
`org.sourceanalysis.app.analysis.knowledge.OntologyRefinementImport.load`
owner. No production file, provider, model call, customer execution, or heavy
build was changed or run.

## Implemented test contract

- `OntologyRefinementImportTest` reflectively requires
  `load(OntologyRefinementInput, Path, String)` and returns a typed
  `OntologyRefinementInput`, so the absent owner remains a clean RED.
- The test streams the ignored actual ImportReceiptV2 and clips one ordinary
  item or one bounded composite at runtime. It retains the actual normalized
  payload, declared artifact paths, sizes, SHA-256 values, source descriptor,
  selected composite artifacts, and physical-part states.
- The ordinary case requires physical metadata verification and exact raw
  response bytes with diagnostic identity
  `PRIVATE_RAW_ARTIFACT:<raw-sha256>`.
- Mutated raw and normalized physical files retain the declared metadata and
  must be rejected before typed import.
- `MISSING_SOURCE` and `FAILED` parts retain their status and null physical
  artifacts; the test forbids invented raw text for them.

## Truth boundary

`src/test/resources/refinement-v1/private-import-actual-ordinary-fixture-README.md`
records that these are bounded runtime projections of the actual verification
receipt, not a copied or full 390-item acceptance fixture.

## Verification handoff

`git diff --check` produced no output. Maven/tests were intentionally not run by
T01 per the coordination brief; root owns the relevant test execution.
