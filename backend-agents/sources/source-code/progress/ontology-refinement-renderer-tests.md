# Ontology refinement renderer tests

- Scope: `src/test/java/org/sourceanalysis/app/analysis/knowledge/OntologyRefinementRendererTest.java`.
- Added two direct renderer behavior contracts using the frozen `refinement-v1` projection fixture and a copied minimal canonical-input binding helper.
- The private-payload contract inserts sentinels into effective-catalog `rawArtifacts` and object `sourceFacets`; its XSS probe is public object `meaning` so safe `</script>` escaping is tested for user-visible text while private metadata remains excluded. It preserves public attributes and relation detail fields and requires no script/link resource attributes.
- The graph contract requires an actual SVG node/edge surface, node/relation rendering hooks, Chinese ontology labels, relation field detail in the embedded browser dataset, and document detail lines.
- Added a third typed renderer contract that stores one business scope under `projectionData.businessScopes`, using the fixture's exact object and relation keys. It requires the browser dataset to expose the scope's `key`, `name`, `objectRefs`, and `recordKeys` while omitting private projection metadata and source paths.
- No production files, fixtures, worker-owned files, model calls, business calls, or external source access were used.
- No Maven, build, test, model call, provider call, or customer execution was run under the assigned test-only lease; root owns the planned RED and later focused verification.
