# Progress: ontology-use-p09-schema-fidelity-fix

- Status: source correction complete; root-owned runtime verification pending.
- Date: 2026-10-18
- Scope: P09 producer-v2 schema-family fidelity only. No model, provider, customer, JDT, source-capture, build, or test execution occurred in this lane.

## Correction

- Preserved the strict producer-v1 publication and reopen branch with its existing three/five legacy schemas.
- Added explicit producer-v2 manifest, result, and coverage constants at `OntologyPublicationSupport`.
- Routed the v2 Step06 publisher, v2 Step06 reader, v2 JSONL header/rows, v2 coverage body, and v2 Step07 pair/coverage payloads to the `ontology-use-*` schema family.
- Made the canonical module engine accept all 16 valid `(artifactType, schemaVersion)` pairs, while requiring the old eight only for producer v1 and the new eight only for producer v2.
- Expanded the v2 policy set to the old eight plus the new eight, sorted by `(artifactType, schemaVersion)`. Each version keeps its established type-specific artifact-ID prefix.

## Stable policy inventory

`tools/repository-run/ontology-artifact-policy-set-v2.json`

- SHA-256: `aeacd86d2206657cfd707d5b778cb95842f9325533ca42c8277e2a5a31868f8b`
- Keys: `FLOW_INTERPRETATION_ONTOLOGY_COVERAGE` × `{ontology-coverage-v1, ontology-use-coverage-v1}`
- Keys: `FLOW_INTERPRETATION_ONTOLOGY_SINGLE_RESULTS` × `{ontology-round-result-v1, ontology-use-round-result-v1}`
- Keys: `FLOW_INTERPRETATION_ONTOLOGY_TASK_MANIFEST` × `{ontology-task-manifest-v1, ontology-use-task-manifest-v1}`
- Keys: `REPOSITORY_KNOWLEDGE_ONTOLOGY_ADMISSION` × `{ontology-admission-v1, ontology-use-admission-v1}`
- Keys: `REPOSITORY_KNOWLEDGE_ONTOLOGY_CATALOG` × `{ontology-catalog-v1, ontology-use-catalog-v1}`
- Keys: `REPOSITORY_KNOWLEDGE_ONTOLOGY_COVERAGE` × `{ontology-coverage-v1, ontology-use-coverage-v1}`
- Keys: `REPOSITORY_KNOWLEDGE_ONTOLOGY_PAIR_RESULTS` × `{ontology-round-result-v1, ontology-use-round-result-v1}`
- Keys: `REPOSITORY_KNOWLEDGE_ONTOLOGY_SOURCE_MAP` × `{ontology-source-map-v1, ontology-use-source-map-v1}`

## Read-only checks

- The policy file is valid JSON, contains exactly 16 unique sorted keys, and has no version-specific `-use-` artifact-ID prefix.
- The legacy v1 policy file has no diff.
- Source inspection confirms v1 uses the old schemas and v2 uses the new schemas at each publisher/reader/gate seam.
- No build or test was run: the root/Luna verification lease remains in force.

## Remaining boundary

This does not wire the raw v2 `OntologyArtifactReader` consumer, private configuration v8, or P10 graphs/admission. §11 records P09 as partially implemented and not GREEN.
