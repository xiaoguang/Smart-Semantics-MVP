# Progress: ontology refinement import and actual projection tests

- Status: TEST FREEZE HANDOFF — test-only RED continuation
- Agent role: Luna / xhigh, T01 import truth and T06 edge-test owner
- Scope: `OntologyRefinementImportTest.java`, `OntologyRefinementActualProjectionTest.java`, and no production code
- Plan: `ontology-two-layer-implementation-20261023`
- Coordination inbox: `development/t01-import-truth-t06-edge-tests/root-inbox.md`

## Completed

- Corrected the actual-receipt import assertions for the real failed composite:
  all 20 physical parts remain in `rawParts`; `part-06` alone is `FAILED` with
  no `rawResponseArtifact`; the other 19 parts retain the exact source artifact
  path, byte count, SHA-256, and verified on-disk bytes.
- Added the corresponding available-part retention assertion for the two-part
  missing-source composite: `part-01` remains intact and `part-02` remains
  `MISSING_SOURCE` without invented raw material.
- Preserved the existing ordinary positive import and tamper-rejection tests.
- Added one clipped run-4 projection regression using actual relation keys
  `l3`, `l12`, `l170`, `l186`, and `l271`. It supplies only explicit
  `DOCUMENT`/`DETAIL_LINE` mappings, preserves physical relation direction,
  maps visible graph endpoints to explicit document parents, retains line
  references/original row endpoints, and rejects hidden detail-line graph
  nodes or edges.

## Changed files

- `src/test/java/org/sourceanalysis/app/analysis/knowledge/OntologyRefinementImportTest.java`
- `src/test/java/org/sourceanalysis/app/analysis/knowledge/OntologyRefinementActualProjectionTest.java`
- `progress/ontology-refinement-import-t06-edge-tests.md`

## Verification

| Command | Result | Notes |
| --- | --- | --- |
| Coordination inbox read before edit | passed | Inbox reported `No updates yet.` |
| Source/fixture inspection | passed | Actual receipt confirmed 20 parts / one failed part and 2 parts / one missing part. |
| Maven/full suite | not run | Explicitly outside this continuation; root owns serial direct-test execution. |
| Production/model/customer execution | not run | No production/heavy-test/business-call scope. |

## Expected RED handoff

- `OntologyRefinementImportTest#unavailablePhysicalPartsRetainStatusWithoutInventingRawArtifacts`
  remains a compile-safe RED until the physical import owner preserves successful
  artifacts from a partially failed composite.
- `OntologyRefinementActualProjectionTest#preservesActualDirectionsAndMapsExplicitLineEndpointsWithoutHiddenGraphNodes`
  remains RED until projection handles a line on either relation endpoint and
  maps explicit line-to-line endpoints to their explicit document parents.
- Missing owner/projection APIs remain asserted through reflection; no test was
  weakened to accommodate their absence.

## Exact direct selectors for root

- `OntologyRefinementImportTest#clippedActualOrdinaryReceiptVerifiesFilesAndPreservesRawResponseBytes`
- `OntologyRefinementImportTest#changedNormalizedOrRawArtifactIsRejectedBeforeTypedImport`
- `OntologyRefinementImportTest#unavailablePhysicalPartsRetainStatusWithoutInventingRawArtifacts`
- `OntologyRefinementActualProjectionTest#nestsOnlyExplicitlyMappedRun4OrderAndReceiptLines`
- `OntologyRefinementActualProjectionTest#keepsActualRun4LineEndpointsAndUsesOwningDocumentsForGraphEdges`
- `OntologyRefinementActualProjectionTest#leavesUnmappedReturnCandidateAndMaterialExtensionVisibleWithoutGuessingParents`
- `OntologyRefinementActualProjectionTest#preservesActualDirectionsAndMapsExplicitLineEndpointsWithoutHiddenGraphNodes`

## Boundaries

- No `OntologyRefinementImport.java` or projection production implementation was
  added or changed.
- No live source, model, Maven, customer execution, external write, shared
  contract, frontend, or unrelated fixture was touched.
- Root should run only the two direct classes serially and own the subsequent
  production RED-to-GREEN continuation.
