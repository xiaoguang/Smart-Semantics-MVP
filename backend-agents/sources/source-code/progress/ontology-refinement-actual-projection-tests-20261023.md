# Progress: actual run-4 T06 projection tests

- Status: BEHAVIOR RED — awaiting root-owned production boundary fix
- Scope: Add only the direct actual-projection tests, bounded fixtures, and this handoff. No production or existing-fixture edits.
- Plan owner: `docs/plans/evidence-ontology-two-layer-implementation.md` (T06)
- Fixture provenance: a small `SOURCE_DERIVED_REAL_SNIPPET` from run-4 objects, relation cards, and frozen witness metadata; it is not a formal producer output.
- Background fixture provenance: exact clipped `o382` and `l308` records from
  `.workspace/ontology-business-relation-explanation-experiment-20261021/run-4/final-output/business-ontology.json`
  (`sha256:d7a8dc2bb516dcea5e3c3ddabcbea9bad42297a1e6cc5369ce2a35c36005f27b`),
  explicitly labeled as not full semantic proof.

## Contract covered

- Only explicit `kind=DOCUMENT`, `detailLineRefs`, `kind=DETAIL_LINE`, and `documentRef` fields in the test input create document/detail layout.
- The mapped order (`o146`/`o161`) and receipt (`o188`/`o209`) preserve actual keys, existing refs, facets, relation endpoints, source quotes, and VERIFIED decision metadata.
- Line-to-product and line-to-warehouse edges render from the owning document while retaining `originalFrom` and `lineRef`; no synthetic `PRODUCT` or `WAREHOUSE` role is required from run-4 links.
- The unmapped return pair (`o224`/`o232`) stays a visible candidate/object with its actual source relations; no parent is guessed from `viewRole` or display name.
- `o20` (`商品扩展记录`, `viewRole=DETAIL`) stays an ordinary object because no explicit document-line mapping is supplied.
- The exact actual background object (`o382`) and relation (`l308`) remain in
  `result.objects` and `result.relations` for traceability, while both are
  excluded from the business graph by their explicit `mechanismBackground=true`
  metadata. Existing product/document/warehouse edges remain visible.

## Files

- `src/test/java/org/sourceanalysis/app/analysis/knowledge/OntologyRefinementActualProjectionTest.java`
- `src/test/resources/refinement-v1/actual-run4-projection.json`
- `src/test/resources/refinement-v1/actual-run4-background-boundary.json`

## Verification

Authorized immutable-snapshot command:

```text
python3 .workspace/ontology-two-layer-implementation-20261023/verification/serial_verify.py \
  python3 .workspace/ontology-two-layer-implementation-20261023/verification/run_tests_on_snapshot.py \
  t06-background-red \
  .workspace/ontology-two-layer-implementation-20261023/verification/t06-svg-filter-fix-green-20261023/classpath.txt \
  org.sourceanalysis.app.analysis.knowledge.OntologyRefinementActualProjectionTest
```

Result: `testCompile 0`; 5 tests, 4 passed, 1 failed. The only failure is the
new background-boundary assertion: the current projection still exposes `o382`
as a graph node. This is the intended behavioral RED; no Maven, production
compilation, full suite, model, customer execution, or source refresh ran.

## Expected initial result

The current `OntologyReadingProjection` copies every non-`DETAIL_LINE` object
into `result.objects` and its graph, and projects active links whose endpoints
exist. Therefore the existing four tests pass and the fifth test fails until a
narrow production display boundary recognizes explicit `mechanismBackground`.
The full source records must remain available for trace inspection; the graph
exclusion must not delete or merge them.

## Compile correction

- Root's T06 compile receipt reported five `cannot find symbol: put` errors because `links.add(...)` returns an `ArrayNode`.
- Moved `lineRef` and `relatedSource` assignment onto each relation `ObjectNode` before `links.add(...)` in `OntologyRefinementActualProjectionTest`.
- The assertions and `actual-run4-projection.json` fixture were not changed.
- No javac, Maven, test, model, or business execution was run; root owns serial verification.
