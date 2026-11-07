# Ontology refinement presentation test API correction

- Scope: `src/test/java/org/sourceanalysis/app/analysis/knowledge/OntologyRefinementTypedPresentationTest.java`
- Corrected the Jackson `ArrayNode` helper call at the reported compile failure: `putObject()` → `addObject()`.
- Inspected the added helper code; no other `ArrayNode.putObject()` typo was present.
- No production files were changed.
- Verification was intentionally not run: this role is test-author-only and the root must rerun the immutable RED compile.
