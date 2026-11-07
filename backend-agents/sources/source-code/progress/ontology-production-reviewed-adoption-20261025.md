# Progress: finite reviewed-supplement adoption and typed reference protection

- Status: IN_PROGRESS
- Agent role: bounded reviewed-adoption test and implementation coordinator
- Model: GPT-6.1 Sol; tests Luna/xhigh, implementation Terra/xhigh, all fast
- Started: 2026-10-25
- Last updated: 2026-10-25
- Scope: `OntologyReviewedSupplement`, `OntologyRefinementOverlay`, their direct synthetic tests and reviewed-supplement contract; later `PersistedOntologyRunExecutor.appendActualRawArtifacts` only after a separate direct RED
- Owning plan: `.workspace/ontology-production-remediation-20261025/briefs/adoption-production-handoff.md` and `docs/plans/evidence-ontology-audit-remediation-design.md` AUD-04/AUD-15/AUD-14
- Approved inputs: named code, synthetic fixture, existing direct tests and design; zero customer raw, business call or whole-repo scan
- Current branch/worktree: shared repository checkout; preserve all concurrent edits

## Completed

- Read the handoff, approved design, relevant production paths and direct fixture; ran repository status before edits.
- Confirmed ordinary BUILD `responseRecords` already converts response `links` into effective `relations`. The reviewed `applyReviewedAdoption` path still sends raw `targetKind=links` to `applyAdd`, which writes a top-level `links` array that typed `EffectiveCatalog.reopen` rejects.
- Confirmed existing review verification binds original reading response address and preimage, and the fixture can construct a source-authenticated synthetic reviewed decision. The first slice will test formal verified adoption with the actual current link shape, endpoint isolation and independent sibling retention; it will not re-test or change ordinary BUILD.
- Saved named source/test/contract before-images in `.workspace/ontology-production-remediation-20261025/development/reviewed-adoption-preimage/`.
- Luna/xhigh fast added two direct formal-adoption selectors. A narrow second Luna call fixed the synthetic reading so object and link siblings each point to an actual same-category original response record and exact `reviewBefore`; both calls made zero business calls and changed only the direct test file.

## Current state

- Same-P09-basis/checkpoint reviewed-link direct positive control is now accepted: root `verification/reviewed-canonical-same-basis-reopen-green` compiled and passed the new selector 1/1. A source-reviewed `links` ADD was verified against a synthetic trusted document derived from the P09 saved `bodyOrigins.range.text`/path and matched to the P03 neutral fixture, applied as an effective `relations` record, formally published as v3, then reopened through a new Reader/store handle. Preexisting objects/relation, both raw artifacts, source receipt, decision, mapping and complete canonical reading bytes survived. This does **not** independently reopen the Prepared SourceArchive or exercise formal CLI/new-process source gate or relation drawer. The first selector failure was an inaccurate `originalBodies` fixture premise (P09 outcome maps actually have empty `originalBodies` but registered body-origin range text); another was Jackson IntNode/LongNode direct node equality despite equal canonical bytes. Both were corrected test-only with Luna/fast, businessCalls 0. No production change was needed for this direct slice.
- AUD-14 has eight frozen direct raw-append selectors. Root's first five compiled after a test-only Java builder correction: three controls passed and terminal NOT_AVAILABLE/CAPTURE_TRUNCATED failures produced two genuine behavior REDs. Three further private-outcome/uncertain controls compiled: absent and contradictory private outcomes already rejected, while an unknown STARTED with COMPLETE raw was a genuine behavior RED. Terra/xhigh fast changed only `appendActualRawArtifacts` and its immediate helper, retaining noncomplete private raw only for ended, null-response, invalid-structure failures with matching receipt and private canonical outcome; COMPLETE siblings still publish actual bytes. Root's serial `verification/aud14-terminal-raw-green` explicitly compiled Executor and passed the full direct class 8/8 without skips/container failures. Sol/xhigh fast source-only review found no introduced Critical/Important and confirmed unrelated Executor branches were untouched. Subsequent configured real-entry protection used two neutral BUILD/material tasks under maxStarts2/concurrency1: complete empty legitimate response plus actually started-and-confirmed-ended short timeout with no raw. First run reached fresh Reader and failed only a test assertion using private `code` instead of public `issues.targetKey/reasonCode`; Luna corrected that one assertion. Root's `verification/aud14-configured-timeout-publication-corrected-regression` passed 1/1 through new-JVM HTML, preserving old business catalog and complete sibling raw while retaining timeout private outcome and public issue. It was direct GREEN integration protection, not a newly found behavior RED or a new-business-semantics proof. Business model calls remained zero.
- Root's serial `verification/reviewed-links-adoption-red` compiled both selectors: the bad endpoint isolation/independent sibling control passed, and the valid reviewed link passed verify but failed at `EffectiveCatalog.reopen` on unsupported top-level `links` (genuine AUD-04 behavior RED). Production hashes matched saved before-images before RED. Frozen RED tests are saved. Terra/xhigh fast made a narrow formal-adoption-only repair and current contract update; frozen test SHA remained exact. Root's `verification/reviewed-links-adoption-green` passed ReviewedSupplement 15/15 and Overlay 17/17 with both production classes compiled, no skips or container failure. Scoped Sol read-only review then found one Important introduced gap: a reviewed link after-image missing a `to` field is accepted because legacy `registeredScalar` treats absence as valid. Root's `verification/reviewed-links-required-endpoint-red` compiled and demonstrated exactly that behavior after a successful verify; the faulty relation was present in `relations`. Frozen test saved. Terra/xhigh fast added a reviewed-only mandatory from/to check and updated the current contract; frozen test unchanged. Root's `verification/reviewed-links-required-endpoint-green` passed ReviewedSupplement 16/16 and Overlay 17/17 with Overlay compilation, no skips or container failure. Sol re-review closed the prior Important and found no new C/I. This finite internal verify→apply link slice is accepted, without claiming Publisher/fresh Reader. Root's `verification/reviewed-properties-isolation-red` then compiled and reached verified typed apply, failing on unsupported top-level `properties`. Terra/xhigh fast added a reviewed-only representability guard after existing source-facet checks; root `verification/reviewed-properties-isolation-green` passed ReviewedSupplement 17/17 and Overlay 17/17 with production compilation, no skips/container failure. Scoped Sol property review found no C/I. Current typed owners/formulas, formal publish/fresh reopen, and AUD-14 terminal failure remain separate bounded slices.

## Changed files

- `progress/ontology-production-reviewed-adoption-20261025.md` (this handoff)
- `.workspace/ontology-production-remediation-20261025/development/reviewed-adoption-preimage/` (named before-images)
- `.workspace/ontology-production-remediation-20261025/reviewed-links-tests-brief.md` and `reviewed-links-fixture-repair-brief.md` (bounded test briefs)
- `src/test/java/org/sourceanalysis/app/analysis/knowledge/OntologyReviewedSupplementTest.java` (two direct behavior selectors and fixture helper)
- `.workspace/ontology-production-remediation-20261025/development/reviewed-links-red-tests-preimage/` (frozen RED test)
- `.workspace/ontology-production-remediation-20261025/reviewed-links-implementation-brief.md` (bounded Terra brief)
- `src/main/java/org/sourceanalysis/app/analysis/knowledge/OntologyReviewedSupplement.java` (accepted-only canonical mapping lineage)
- `src/main/java/org/sourceanalysis/app/analysis/knowledge/OntologyRefinementOverlay.java` (reviewed-only link canonical target)
- `docs/modules/evidence-ontology/reviewed-supplement-contract.md` (current limited contract)
- `.workspace/ontology-production-remediation-20261025/development/reviewed-properties-preimage/` and `reviewed-properties-red-tests-preimage/` (property slice before-images)
- `.workspace/ontology-production-remediation-20261025/reviewed-properties-tests-brief.md` and `reviewed-properties-implementation-brief.md` (bounded property slice briefs)
- `src/test/java/org/sourceanalysis/app/runtime/PersistedOntologyRunExecutorRawArtifactsTest.java` (eight frozen direct AUD-14 selectors)
- `src/main/java/org/sourceanalysis/app/runtime/PersistedOntologyRunExecutor.java` (AUD-14 named method and immediate helper only)
- `docs/modules/evidence-ontology/corrections.md` (AUD-14 finite current contract)
- `src/test/java/org/sourceanalysis/app/artifact/OntologyRefinementConfiguredRuntimeTest.java` (two-task configured AUD-14 positive control, then exact public issue field correction)
- `.workspace/ontology-production-remediation-20261025/development/aud14-implementation-before/` (named before-images)

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| `git status --short` | completed | shared checkout contains existing/untracked work; no unrelated edits by this unit |
| source-only review of `OntologyReviewedSupplement` and `OntologyRefinementOverlay` | completed | BUILD link normalization exists; reviewed ADD link mapping does not |
| `run_development.py reviewed-links-tests-20261025-a tests <brief>` | completed | Luna/xhigh fast, test-only, businessCalls 0; two selectors added, no tests run |
| `run_development.py reviewed-links-fixture-repair-20261025-a tests <brief>` | completed | Luna/xhigh fast, only object/link original-reading provenance fixed, businessCalls 0; no tests run |
| `shasum -a 256` named production vs before-images | completed | exact hash pairs: ReviewedSupplement `0cb14df6...`, Overlay `2298de95...` |
| root-owned `verification/reviewed-links-adoption-red` | genuine behavior RED | tests compile; positive link verified then typed reopen failed on unsupported `links` root, bad endpoint/sibling control passed, no skips/container failures |
| `run_development.py reviewed-links-implementation-20261025-a implementation <brief>` | completed, GREEN pending | Terra/xhigh fast, businessCalls 0; only two production classes and current contract edited, no local test/build/business call |
| `shasum -a 256` frozen RED test vs current | completed | exact pair `e96ecea2...` after Terra |
| root-owned `verification/reviewed-links-adoption-green` | PASS | ReviewedSupplement 15/15 and Overlay 17/17; two production classes compiled; no skips/container failure |
| `run_development.py reviewed-links-review-20261025-a review <brief>` | completed with one Important | Sol/xhigh fast source-only review identified missing mandatory `to` in newly canonicalized reviewed relation; no other introduced C/I, businessCalls 0 |
| `run_development.py reviewed-links-missing-endpoint-tests-20261025-a tests <brief>` | completed | Luna/xhigh fast added one missing-`to` direct selector, businessCalls 0, no local test/build |
| root-owned `verification/reviewed-links-required-endpoint-red` | genuine behavior RED | compiled; verified source package reached typed apply, incorrect missing-`to` relation found where null expected |
| `run_development.py reviewed-links-required-endpoint-implementation-20261025-a implementation <brief>` | completed, GREEN pending | Terra/xhigh fast, Overlay reviewed-only endpoint gate and contract paragraph, businessCalls 0; RED test hash exact `6d1e5aa3...` |
| root-owned `verification/reviewed-links-required-endpoint-green` | PASS | ReviewedSupplement 16/16, Overlay 17/17, Overlay production compiled, no skips/container failure |
| `run_development.py reviewed-links-required-endpoint-review-20261025-a review <brief>` | PASS | Sol/xhigh fast source-only re-review closed prior Important, no introduced C/I, businessCalls 0 |
| `run_development.py reviewed-properties-tests-20261025-a tests <brief>` | completed | Luna/xhigh fast source-first standalone-property selector, businessCalls 0, no local test/build |
| root-owned `verification/reviewed-properties-isolation-red` | genuine behavior RED | compiled; verified property plus independent object reached typed apply, unsupported root properties caused package reopen failure |
| `run_development.py reviewed-properties-implementation-20261025-a implementation <brief>` | completed, GREEN pending | Terra/xhigh fast reviewed-only effective-root representability check, businessCalls 0; frozen test hash exact `f0e84504...` |
| root-owned `verification/reviewed-properties-isolation-green` | PASS | ReviewedSupplement 17/17, Overlay 17/17, Overlay compiled; no skips/container failure |
| `run_development.py reviewed-properties-review-20261025-a review <brief>` | PASS | Sol/xhigh fast scoped source-only review, no introduced C/I, businessCalls 0 |
| `run_development.py reviewed-typed-references-tests-20261025-a tests <brief>` | completed | Luna/xhigh fast added three current-shape AUD-15 direct selectors in ReviewedSupplementTest only; source-reviewed ADD, correct owners and formula operand wire, positive later measure and bare-key ambiguity; businessCalls 0; no local test/build |
| root-owned `verification/reviewed-typed-references-red` | genuine behavior RED | three selectors compile and verify; all three apply paths wrongly adopt invalid owner, missing measure operand, or ambiguous bare key; valid later measure and independent siblings are positive controls; no skips/container failure |
| `run_development.py reviewed-typed-references-implementation-20261025-a implementation <brief>` | completed | Terra/xhigh fast, businessCalls 0; only Overlay and current contract/design facts changed, no local test/build; RED test SHA-256 preserved `6c262b42...` |
| root-owned `verification/reviewed-typed-references-green` | PASS | Overlay compiled; ReviewedSupplement 20/20 and Overlay 17/17, no skips/container failures; three new owner/formula/ambiguity controls passed |
| `run_development.py reviewed-typed-references-review-20261025-a review <brief>` | one Important | Sol/xhigh fast source-only review found current owners with legacy ownerRef on measures/actions/links and current metric with stray appliesTo can slip through; no Critical, businessCalls 0 |
| `run_development.py reviewed-typed-shape-review-tests-20261025-a tests <brief>` | completed | Luna/xhigh fast added two narrow reviewed-ADD mixed-shape selectors only; businessCalls 0, no local test/build |
| root-owned `verification/reviewed-typed-shape-red` | genuine behavior RED | two selectors compile and verify; apply incorrectly adopts current measure owners+legacy ownerRef and current metric formula+legacy appliesTo, independent object survives; no container failure |
| `run_development.py reviewed-typed-shape-review-implementation-20261025-a implementation <brief>` | completed | Terra/xhigh fast limited the mixed-shape guard in reviewed ADD and updated one contract sentence, businessCalls 0; frozen RED test SHA-256 `c8d0f4d8...` unchanged |
| root-owned `verification/reviewed-typed-shape-green` | PASS | Overlay compiled; ReviewedSupplement 22/22 plus Overlay 17/17; two mixed-shape and prior 37 controls passed, no skips/container failures |
| `run_development.py reviewed-typed-shape-review-rereview-20261025-a review <brief>` | PASS | Sol/xhigh fast found prior Important closed and no introduced Critical/Important in the narrow fix; businessCalls 0; no local verification |
| `run_development.py reviewed-canonical-publish-tests-20261025-a tests <brief>` and three bounded fixture corrections | completed | Luna/xhigh fast; new same-P09 reviewed-link publication selector only; each businessCalls 0, no local compile/build |
| root-owned `verification/reviewed-canonical-v3-and-old-v3-controls` | fixture failure, not behavior RED | both compiled; old v3 positive 1/1, new selector stopped on incorrect assumption that P09 `originalBodies` contained the saved Java body |
| bounded reflection of compiled P09 fixture | completed | outcome `originalBodies=[]`, registered B6 `bodyOrigins.range.text`/path/full range and matching S6 locator; no provider/business call |
| root-owned `verification/reviewed-canonical-p09-range-text-green` | fixture assertion failure after successful production path | verify→apply→v3 publish→fresh Reader reached; direct Jackson IntNode/LongNode reading equality failed despite identical canonical UTF-8 bytes |
| root-owned `verification/reviewed-canonical-same-basis-reopen-green` | PASS | new selector 1/1 with explicit test compilation; same P09 basis/checkpoint, relation, unrelated records, both raw and lineage retained after new-handle Reader reopen; synthetic trusted source, no independent source archive reopen |
| root-owned `verification/aud14-terminal-raw-corrected-red` | genuine behavior RED | five selectors compile; three controls pass, ended NOT_AVAILABLE and CAPTURE_TRUNCATED each fail from whole-catalog `RAW_CAPTURE_INCOMPLETE` |
| root-owned `verification/aud14-uncertain-and-private-outcome-red` | genuine behavior RED | three further selectors compile; missing/contradictory private outcome controls pass, unknown STARTED with COMPLETE raw is incorrectly appended |
| `run_development.py aud14-terminal-raw-implementation-20261025-a implementation <brief>` | completed | Terra/xhigh fast, businessCalls 0; named Executor method/helper plus current contract, frozen eight-test SHA-256 `ecd693dc3a4f...` unchanged; no local test/build |
| root-owned `verification/aud14-terminal-raw-green` | PASS | Executor explicitly compiled; complete raw-artifacts direct class 8/8, zero failures/skips/container failures, businessCalls 0 |
| `run_development.py aud14-terminal-raw-review-20261025-a review <brief>` | PASS | Sol/xhigh fast read-only scoped review found no introduced Critical/Important and no unrelated Executor branch change; no tests run, businessCalls 0 |
| root-owned `verification/aud14-configured-timeout-publication-regression` | fixture assertion failure after successful production path | test compiled; two tasks, private/raw state, new-handle Reader and old business/raw checks passed; public issue asserted private `code` field and stopped before HTML |
| `run_development.py aud14-configured-public-issue-correction-20261025-a tests <brief>` | completed | Luna/xhigh fast corrected only public issue assertion to same-row reading/failed task/REQUEST_TIMEOUT; no local compile/test, businessCalls 0 |
| root-owned `verification/aud14-configured-timeout-publication-corrected-regression` | PASS | real CLI start/execute, formal publish, new-handle Reader and fresh-JVM HTML; new selector 1/1, no failures/skips/container failures; finite synthetic contract control |

## Decisions

- Keep original reviewed `targetKind=links`, `readingRecordPath=/response/links/0`, and `reviewBefore` intact; express effective typed target as `relations` with explicit mapping provenance.
- Verify supported current link shape and accurate endpoints before insertion, reject only invalid individual decisions, and retain unrelated reviewed additions. Do not treat an accepted raw package as proof all decisions are adoptable.

## Blockers

- None for the finite AUD-15 reviewed-ADD reference kernel, same-P09 v3 Publisher/new-handle Reader positive control, or AUD-14 direct and configured neutral two-task seam. Independent customer-source inventory and new-business semantic acceptance remain separate.

## Exact next action

- Hand the accepted AUD-14 direct and configured neutral two-task receipts to the overall plan owner. Continue the separately approved finite saved CallSite fact bridge; its new API, old-wire presence limits and direct tests are distinct from AUD-14.

## Resume checks

- Recheck named status and root scheduling before production edit; ensure tests reach `verify` and `apply`, not merely a bad fixture or compilation failure.

## Plan closeout destinations

- Durable decisions: `docs/modules/evidence-ontology/reviewed-supplement-contract.md` and approved AUD-04/AUD-15 design row.
- Remaining issues: actual customer-source/business semantic validation, accurate CallSite fact bridge and any broader typed batch reference handling remain separate; Runtime/codec outside this named method are owned elsewhere.
- Verification and output references: bounded Luna/Terra receipts and root-owned direct RED/GREEN.

Keep this handoff while the plan is active. At whole-plan closeout, consolidate
the information above into its durable destinations and remove the temporary
task file; do not archive a second copy of the progress record.
