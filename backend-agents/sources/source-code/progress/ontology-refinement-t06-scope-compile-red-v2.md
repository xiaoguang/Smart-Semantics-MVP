# Progress: ontology refinement T06 persisted-scope compile RED v2

- Status: COMPLETE
- Agent role: Luna / xhigh normal test-only
- Started: 2026-10-23
- Last updated: 2026-10-23
- Scope: `src/test/java/org/sourceanalysis/app/analysis/knowledge/OntologyRefinementRendererTest.java` and this progress handoff only
- Owning plan: `docs/plans/evidence-ontology-two-layer-implementation.md` (T06)
- Approved inputs: existing frozen test fixtures and the root-provided green verification classpath; no production, fixture, business-model, network, or model calls

## Change

- Renamed the second local `scope` declaration in
  `refinedHtmlReadsBusinessScopesFromProjectionDataWithoutPrivateProjectionMetadata`
  to `savedScope`.
- Updated only its six assertion references. The input `scope`, all assertion
  values, and the test behavior remain unchanged.

## Verification

- Root coordination inbox read before the edit and verification; it reported
  `No updates yet.`
- An initial path-only invocation failed before compilation because the
  classpath was passed relative to the repository root instead of the
  workspace verification directory. It created only an empty runner scaffold;
  that self-created scaffold was removed before the valid retry.
- Authorized direct verification, using the existing serial verifier and
  snapshot runner with
  `.../verification/t06-edge-projection-fix-green-20261023/classpath.txt` and
  verifier name `t06-persisted-scope-red-v2`, completed with:

  ```text
  testCompile 0
  exit 1
  OntologyRefinementRendererTest 3 2 1
  expected: 1
   but was: 0
  ```

- The nonzero exit is the intended behavior RED: compilation passes, two tests
  pass, and the new scope test exposes the missing persisted-scope projection.
- No Maven or full-suite verification was run.

## Changed files

- `src/test/java/org/sourceanalysis/app/analysis/knowledge/OntologyRefinementRendererTest.java`
- `progress/ontology-refinement-t06-scope-compile-red-v2.md` — this handoff

## Handoff

- Root can consume this valid compile-and-behavior RED receipt. No production
  implementation, fixture, assertion expectation, or business-model call was
  changed.
