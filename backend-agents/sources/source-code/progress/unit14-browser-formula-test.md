# Unit 14 browser formula and connection-identifier tests

- Status: TESTS_WRITTEN_PENDING_PARENT_VERIFICATION
- Role: bounded Luna test writer; no production edits
- Scope: `OntologyRefinementRendererTest.java` only
- Contract: exercise `OntologyCatalogRenderer.htmlRefined` with synthetic metric and relation data; preserve private/raw/source-path exclusion while checking saved formula expression, operand order, field identifiers, direction labels, and context-specific renderer logic.
- Inputs: existing `refinement-v1` fixtures and renderer helpers; no customer outcomes, model calls, source reads, compilation, or test execution.
- Added selectors:
  - `refinedHtmlPreservesMetricFormulaExpressionAndOrderedOperandsWithoutPrivatePayload()`
  - `refinedHtmlPreservesConnectionFieldIdentifiersAndDirectionPresentation()`
- Intended real RED, based on current implementation inspection (not executed here):
  - `browserValue` recursively applies `BROWSER_RECORD_FIELDS`, which does not retain nested
    `formula.expression` or operand/connection-field `key` values.
  - `id` is explicitly admitted by `BROWSER_RECORD_FIELDS`; `PRIVATE_FIELD_ID` is therefore an
    ordinary public identifier in this fixture and is not a private-metadata sentinel. The test
    now keeps the actual private `recordKey`, `privateMetadata`, raw, and source-path canaries.
  - The current `showEdge` script has no fallback `关系记录方向` heading and no narrow
    field/connection-field identifier presentation branch.
  - `jsonForScript` already escapes raw `<`/`>`; the formula test requires that protection to
    remain while the parsed hostile expression is retained.
- Verification status: no compilation, tests, or runner were executed by this assignment; parent
  owns serial compilation, focused tests, and browser/CUA validation.
- Changed files: this progress handoff and
  `src/test/java/org/sourceanalysis/app/analysis/knowledge/OntologyRefinementRendererTest.java`.
