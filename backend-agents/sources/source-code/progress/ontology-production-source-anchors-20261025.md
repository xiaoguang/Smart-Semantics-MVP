# Progress: AUD08 canonical source anchors

- Status: FINITE_UNIT_ACCEPTED; remaining source/scope unit obligations open
- Owning design: docs/plans/evidence-ontology-audit-remediation-design.md, AUD08
- Scope: independently reconstructible canonical source maps from the existing v2 base, v3 Publisher and Reader
- Production: OntologyArtifactReader; OntologyCatalogPublisher
- Tests: OntologyRefinementCanonicalStoreTest and directly affected OntologyRefinementVerifiedBaselineReuseTest
- Models: Luna tests / Terra implementation / independent Sol review, all fast; new business calls0

## Current implementation and consumers

The existing verified v2 reopen derives a small immutable `ref -> canonical-value-SHA` map for `canonical-source-map` and actual `canonical-outcome:<taskRef>` rows. It uses the already materialized base wire and does not retain a second large source tree. The Reader-private binding owns this index and its existing source/scope/checkpoint/store identity.

Fresh and verified-binding Publisher paths compare independently known refs/values before installation. Required known refs cannot disappear; explicit legitimate extra private/review refs remain accepted. V3 Reader passes the binding from its existing base verification into the existing streaming source-map validation, retaining header/count/unique/self-SHA checks and independently comparing known values. No additional base reopen or whole JSONL list was added for this check.

## Actual verification

| Receipt | Actual result and boundary |
| --- | --- |
| aud08-canonical-source-anchors-corrected-red | Test compile0; fresh and binding Publisher both incorrectly accepted marked known values. Two genuine behavior REDs; earlier body-origin fixture mistake was not production RED |
| aud08-canonical-source-anchors-expected-scope-green | 5/5 PASS: both Publisher rejections before install; legitimate extra+all business/raw through fresh Reader; old v3 and same-basis reviewed relation positives |
| aud08-verified-binding-compatibility-corrected-green | 8/8 PASS: same-process reuse, wrong store/source/scope/checkpoint, independent fresh tamper rejection and old Publisher behavior preserved. Earlier root missing-package command did not reach a test |
| aud08-independent-fresh-reader-corrected-regression | 1/1 PASS: a new real generic-store v3 installation has valid files, receipt, counts and self-SHA, but one known canonical map differs from independently reopened v2; fresh Reader rejects. Original valid publication still reopens with full business/raw preserved |
| aud08-anchor-sol-review-01 | Independent read-only Sol review: no Critical/Important in finite production delta; no tests run by reviewer |

The Reader regression was added after the implementation; it is a post-fix regression, not another claimed RED. Its first run omitted the real Publisher-owned scope from expected catalog, so failed before the negative; Luna corrected the exact expected scope, retaining full canonical byte comparisons and all negative assertions. Full canonical comparisons preserve every field and array order while avoiding Jackson IntNode/LongNode representation artifacts.

## Remaining limits

This proves only independently reconstructible canonical roles. Full historical private-import/review provenance, every task disposition and all395 business semantic correctness remain separate obligations. An explicit extra ref being preserved does not prove its business meaning. No source reanalysis, model reading, database/customer build or full test suite occurred.

## Next action

Continue parent source/scope work after new staged catalog and disposition consumers are wired. Do not replay these completed finite checks without a new relevant source change. Exact requests, before-images, failures, successful results and review are retained under .workspace/ontology-production-remediation-20261025/.
