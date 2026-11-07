# Progress: ontology-use-native-metadata-identity-correction

- Status: Production correction handed to root; verification pending.
- Agent role: Terra production implementation, P05/P09 finite metadata correction.
- Date: 2026-10-19.
- Scope: Restore the exact manifest-v1 material identity cache and persist the existing short task receipt through the private source map. No generative model use is planned or invoked.
- Current behavior evidence: `.workspace/ontology-use-implementation-20261018/verification/current-metadata-compatibility-red-v1-receipt.json` recorded 577/577 main compilation, six passing and three intended metadata failures, while all four Provider-facing frozen hashes passed.

## Completed production changes

- Added the missing `java.util.Set` import required by `OntologyEvidenceCorpus.entryIds()` and wrote the root-ready marker before any other production change.
- `OntologyUseMaterials` now computes and retains the legacy material fingerprint once from its owned immutable JSON: complete input plus only the seven historical source-map fields. It preserves the old `has(field)` behavior, so absent fields remain omitted and present JSON null values remain explicit nulls.
- `OntologyUseTaskPlanner.materialFingerprint` now returns that cached legacy value. Full global source-map and organization-receipt digests remain outside manifest-v1 material identity.
- `OntologyUseRequestAssembler` computes the existing nine-field task receipt once, stores that exact object as private `sourceMap.preparationReceipt`, and returns it as the packet's private organization receipt. Model input, prompt resources, schemas, output versions, and outer snapshots are unchanged.
- Updated the current native-capacity addendum and source-first input contract with the exact legacy preimage, private receipt persistence, request-v2 complete-proof binding, and the root-pending status.

## Changed paths

- `src/main/java/org/sourceanalysis/app/analysis/interpretation/ontology/OntologyEvidenceCorpus.java`
- `src/main/java/org/sourceanalysis/app/analysis/interpretation/ontology/OntologyUseMaterials.java`
- `src/main/java/org/sourceanalysis/app/analysis/interpretation/ontology/OntologyUseTaskPlanner.java`
- `src/main/java/org/sourceanalysis/app/analysis/interpretation/ontology/OntologyUseRequestAssembler.java`
- `docs/modules/evidence-ontology/source-first-native-capacity-addendum.md`
- `docs/modules/evidence-ontology/source-first-input-contract.md`
- `.workspace/ontology-use-implementation-20261018/development/p05-native-metadata-identity-correction/import-ready.txt`
- `progress/ontology-use-native-metadata-identity-correction.md`

## Verification

No compilation, test, customer build/analyzer, Provider, network, or model invocation was run by this worker. Root owns the remaining verification lease.

## Next action

Root should run the fresh main compilation, exact named metadata and consumer tests, and native prepare verification. Confirm the two repaired metadata cases while preserving the four frozen Provider-facing hashes; do not treat the separately planned request-fingerprint test migration as a failure of this correction.
