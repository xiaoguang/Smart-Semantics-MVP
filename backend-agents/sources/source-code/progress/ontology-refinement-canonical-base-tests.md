# Ontology refinement canonical base tests

## Scope

This T01 unit verifies the typed runtime reader boundary. It builds the existing P09 storage
fixture through its test bridge, publishes an actual v2 first-round checkpoint plus use catalog,
and invokes the new `OntologyArtifactReader.readRefinementBase` seam reflectively. It does not
create synthetic canonical outcomes, regenerate old tasks, or call a model. The test class is
`src/test/java/org/sourceanalysis/app/artifact/OntologyRefinementCanonicalBaseTest.java`.

## Frozen behavior contract

- `readRefinementBase(ModulePublicationReference catalogCheckpoint, SelectedSourceBasis expectedBasis,
  OntologyRefinementInput.Scope scope, OntologyRefinementInput.Budget budget)` reopens the actual
  v2 catalog and its pinned first checkpoint through the existing path-free reader.
- The returned input retains one actual LOCAL and one actual REFERENCE/joint payload, even when
  the old catalog admission is withheld; old validation and admission remain evidence fields.
- The returned base checkpoint records the exact supplied catalog checkpoint metadata and the
  verified catalog source-map publication is retained as source evidence.
- A different source basis or a publication address from another registered producer is rejected
  before a refinement input is produced.
- A real task from the reopened manifest that has no formal checkpoint outcome may remain in the
  frozen scope without inventing a record; an unknown task reference is rejected.

The test reports a missing reader seam as an explicit `AssertionError` RED. The P09 helper is
loaded only through reflection because its scenario record is package-private; its actual store,
manifest, checkpoint, response, validation, and source-map artifacts are reused. No fixture data
was added. No build, test, or live model command was run while writing this unit.
