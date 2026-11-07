# Progress: issued evidence source verification tests

- Status: COMPLETE
- Agent role: Test author
- Model: GPT-6
- Started: 2026-10-29
- Last updated: 2026-10-29
- Scope: Add direct R-v3 physical source verification counterexamples and correct the dedicated empty-binding test's fresh-reader fixture. Tests only; root owns serialized compile/test.
- Owning plan: `docs/plans/evidence-ontology-fresh-recognition-thin-implementation-20261029.md`, R3 source-verification follow-up.
- Approved inputs: Root's bounded test requests; `OntologySourceSupport`, `VerifiedSourceTextSet`/`VerifiedSourceTextDocument`, manifest task recipes, existing neutral reference fixture and configured catalog test.
- Current branch/worktree: Shared user-approved dirty checkout; unrelated work preserved.

## Completed

- Added `OntologySourceSupportTest` using reflection against `OntologySourceSupport.verifyIssuedEvidenceUnits(UseTaskManifest, String, ObjectNode, SelectedSourceBasis, VerifiedSourceTextSet)`.
- Added known-SHA and legacy missing-SHA positive paths; changed frozen span bytes reject even when the registration is SHA-free.
- Added a baseline acceptance call to the negative case, then rejects for alternate same-content path, basis drift, other manifest task, physical offset drift, coherent false SHA against actual fixture bytes, and cross-segment spans.
- Corrected the physical source fixture after the parent-observed run showed a Vue-only source set while the task contained Java/XML source units. The verified test set now adds original Java/XML literals from the neutral corpus entries, checking source-fact SHA and full-file range where declared; it never derives expected bytes from the task recipe.
- Replaced the dedicated BUSINESS_BINDING test's LOCAL-only fresh reader probe with a new test-only catalog probe. The fresh JVM reopens the actual catalog, verifies empty-B receipt and no raw response/schema/source map leakage, and checks the exact separate source-map payload SHA and receipt SHA against the same-process publication.
- Updated `.workspace/fresh-recognition-thin-remediation-20261029/reports/issued-evidence-source-verification-tests.md` with selectors and remaining boundaries.

## Changed files

- `src/test/java/org/sourceanalysis/app/analysis/interpretation/ontology/OntologySourceSupportTest.java`
- `src/test/java/org/sourceanalysis/app/artifact/OntologyUseConfiguredRuntimeTest.java`
- `src/test/java/org/sourceanalysis/app/artifact/OntologyScopedCatalogFreshReaderProbe.java`
- `.workspace/fresh-recognition-thin-remediation-20261029/reports/issued-evidence-source-verification-tests.md`
- `progress/issued-evidence-source-verification-tests-20261029.md`

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| Parent-observed test run | Fixture issues found | `t2-t3-runtime-physical-check.log`: source helper rejected because original fixture omitted Java/XML files; dedicated path invoked a LOCAL-only probe. |
| Build/test commands after correction | Not run | Root owns the next serialized compile/RED observation. |

## Decisions

- Test-only verified source documents are constructed from the neutral corpus's original literal Java/XML facts, not from the generated task recipe. The direct verifier test does not claim independent Reader provenance.
- Catalog fresh-reader verification compares source-map payload and limited preparation-receipt hashes to the same-process reopened publication. It also checks the public blocked outcome has no raw response, source map, or output schema.
- No production, schema, model, or source verifier wiring was changed. R/CATALOG v3 unit-map formal verifier wiring remains untested.

## Blockers

- No post-correction compile/test result is claimed. The updated tests are ready for root validation.

## Exact next action

- Root compiles and runs only the affected selectors, using the recorded diagnostic log as the prior fixture-failure baseline.

## Resume checks

- Do not run tests/builds or edit production in this task.
- Preserve the helper's physical-source trust boundary and the separate catalog source-map payload comparison.

## Plan closeout destinations

- Durable decisions: R3 physical source verification and empty-B catalog reopen contracts.
- Remaining issues: The independent Reader must authenticate source-set provenance/scope; formal R/CATALOG v3 unit-map verifier wiring is a separate follow-up.
- Verification and output references: `.workspace/fresh-recognition-thin-remediation-20261029/reports/issued-evidence-source-verification-tests.md` and `.workspace/fresh-recognition-thin-remediation-20261029/reports/t2-t3-runtime-physical-check.log`.
