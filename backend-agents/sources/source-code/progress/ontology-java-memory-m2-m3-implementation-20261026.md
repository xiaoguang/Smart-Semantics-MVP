# M2/M3 Java memory-thin implementation — 2026-10-26

## Scope

Authorized production edits are limited to `OntologyRefinementOverlay` and
`OntologyCatalogPublisher#publishScopedRefinedInternal`. Runtime and tests are
unchanged. The matched preimages are retained at
`.workspace/ontology-production-remediation-20261025/before/java-memory-thin-resume-20261026/`.

## Observed RED before implementation

`verification/java-memory-m2-m3-copy-budget-red-20261026/receipt.json` records successful
main/test compilation, with the two direct counter assertions failing: M2 `apply(input, empty)`
observed seven input-root copies against the target of two, and M3's real R-v4/source/LOCAL-prior
publisher path observed seven input-root copies against the target of two. Publication reached the
later effective-counter assertion; its actual count was not observed.

## Implemented changes

- M2 takes one detached `input.toJson()` snapshot in each affected Overlay method. The baseline
  reads scope, checkpoint, and records from that snapshot; exact binding reads schema, scope, raw
  artifacts, and dispositions from its snapshot. Candidate and unadopted output copies remain.
- M3 takes one detached wire from each already-closed input object. After the full effective binding,
  it reopens one typed bound catalog, passes that same object through the Overlay binding check, and
  then obtains the writable publication tree from `bound.toJson()`.

## Preserved guards

The public Input/EffectiveCatalog defensive-copy APIs, source-basis copy, raw artifacts, record and
source-map comparisons, independent `OntologyArtifactReader` base opening, receipt reopening,
canonical/hash checks, raw-union validation, upstream construction, installation, and
`catalog = effective.deepCopy()` before raw removal remain in place. No v2-only trust object, cache,
schema, prompt, model, Runtime, or test change was introduced.

## Verification status

No Java, Maven, test, customer, model, or development runner command was run by this implementation
assignment. Root owns the post-edit direct GREEN check and any performance measurement.
