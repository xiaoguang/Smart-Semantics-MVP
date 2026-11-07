# Progress: finite P10 source/range/conflict protection (AUD-06)

- Status: FINITE_CONSUMER_REPAIR_VERIFIED
- Scope: finite P10 consumer repair and owning design; publication, canonical tests and customer tools remain out of scope
- Owning design: `docs/plans/evidence-ontology-audit-remediation-design.md`, AUD-06
- Inputs: frozen current P09/P10 neutral fixture records and its source-map binding; no business raw, network or model call
- Verification: root已执行 `verification/p10-transitive-conflict-corrected-red` 的真实行为失败、`p10-transitive-conflict-green` 四项通过及 `p10-conflict-graph-corrected-green` 图分支一项通过；独立 `development/p10-transitive-conflict-sol-review-01` 无Critical/Important。全部回执位于本轮workspace，业务调用0。

## Production repair

- The existing P10 consumer builds hypothetical components only from accepted, nonquarantined unconditional SAME rows. An accepted, nonquarantined DIFFERENT within a component isolates every unconditional SAME correspondence in that component, with a stable conflict entry and real correspondence refs; representatives are then recomputed from remaining SAME rows. DIFFERENT and original accepted entities remain intact, and independent and conditional rows retain their existing roles.
- Direct-pair conflicts use the same component check, retaining the existing conflict code and pair key for a two-definition component. Graph construction also explicitly excludes quarantined SAME correspondence refs.
- Current design owner is `docs/modules/evidence-ontology/source-first-response-contract.md` section 12.3; the proposed `catalog-consumption.md` path does not exist. The finite seam does not establish a new published model outcome or fresh-reader coverage.
- Direct selectors for root: `OntologyCatalogConsumerP10Test#finiteP10RepresentativeResolutionIsolatesTransitiveConflictAndKeepsIndependentSame` and `OntologyCatalogConsumerP10Test#actualSameNameCorrespondenceNeedsAcceptedUnconditionalSameAndKeepsConditionalAndConflictVisible`.

## Test handoff facts

- The fixed successful P09 selection has one source-map-bound type-correspondence pair, so it does not honestly provide three compatible published pair responses. The test therefore uses the permitted finite algorithm seam: actual P10 LOCAL entity refs and the actual source-map-bound A/B pair, plus explicit neutral rendered-overlay rows D2-D5. It is not full source publication verification.
- The actual pair selector is `actualSourceMapTypeCorrespondence(P10Case)`. It requires a real `pairOutcome.sourceMap.useFirstDefinitionPairs` entry and the matching real `validation.validReferenceCatalog` ref at `/typeCorrespondences/<key>`.
- The accepted originals are selected by `actualCurrentEntityRefs(P10Case)` from successful first-round `entities` records whose role is `CURRENT` and modeling kind is `BUSINESS_ENTITY`. The test binds five complete `taskRef + category + path` identities and observes that they share the neutral fixture business label.
- The exact private P10 seam under test is `OntologyUseCatalogConsumer.resolveRepresentatives(Overlay)`. The test uses only real private `Ref` and `Overlay` instances and the owning fields `acceptedRawRefs`, `correspondences`, `quarantined` and `representatives`.

## Required selector and helper contract

- Test selector: `org.sourceanalysis.app.analysis.interpretation.ontology.OntologyCatalogConsumerP10Test#finiteP10RepresentativeResolutionIsolatesTransitiveConflictAndKeepsIndependentSame`
- Fixture/source helpers: `actualSourceMapTypeCorrespondence`, `actualCurrentEntityRefs`, `actualEntity`
- Exact seam helpers: `newPrivateP10Overlay`, `newPrivateP10Ref`, `overlayCorrespondences`, `overlayCorrespondence`, `invokeResolveRepresentatives`
- Explicit overlay rows:
  - real D1 response ref: unconditional SAME(A,B), where A/B are the source-map-bound definitions;
  - neutral D2: unconditional SAME(B,C);
  - neutral D3: DIFFERENT(A,C);
  - neutral D4: unconditional SAME(D,E);
  - neutral D5: CONDITIONAL_SAME(A,C).
- Required result: A, B and C remain three distinct representatives; D and E share one representative; the conflicting unconditional SAME rows D1/D2 are quarantined; the DIFFERENT constraint D3, independent SAME D4 and conditional SAME D5 are not treated as unconditional merge edges; all five original definitions remain represented.

## Graph-filter regression

- Updated only `OntologyCatalogConsumerP10Test.java`. The existing finite transitive selector now reflects the actual private `CatalogInputs.create(first, manifest, pairOutcomes, catalog)` and `graph(ObjectNode, CatalogInputs, Overlay, Set)` seams.
- The graph assertion restores the actual source-map-bound D1 row's rendered `UNCONDITIONAL_SAME_ACCEPTED` state while retaining its exact quarantined ref, then requires all five actual accepted entity nodes and exactly the independent D/E `SAME_BUSINESS_TYPE` edge.
- This remains finite P09/P10 fixture seam coverage; it makes no full source-publication claim and does not modify frozen responses or scope.

## Original expected RED before repair

- `Overlay.create` calls `applyCorrespondences` and then `resolveRepresentatives`.
- 实施前 `resolveRepresentatives` 只按unconditional SAME归一，不核跨传递分组的DIFFERENT。
- `applyCorrespondences` 原先只核同一直接pair，不能单独处理A-B、B-C与A-C DIFFERENT；现在后续实际resolver已补传递冲突保护。
- 原反例已在line473复现A/B误为同代表；不把最初并行Publisher API尚缺时的编译失败算行为RED。

## Boundaries

- This is a finite algorithm guard, not a claim about source scanning, model response generation, Publisher output, fresh Reader reopening, or whole-repository correctness.
- The prior production repair and its existing finite assertions remain unchanged. This follow-up changes only the P10 test and this progress record; historical artifacts, formal evidence, Publisher and canonical tests remain untouched.

## Verification

- root定向Java17编译与Jupiter结果：四项直接控制及后继图分支一项通过，无跳过/容器失败；初次图断言误用ObjectMapper方法名的编译失败已由Luna机械修正，原日志保留。未跑全仓套件、客户代码、JDT或业务模型。有限source/scope单元的其余独立来源锚与任务处置仍开放。
