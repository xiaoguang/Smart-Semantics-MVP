# Business ontology experiment consumers — current handoff

## Authorized ownership and boundaries

This work implements the accepted `docs/modules/evidence-ontology/business-ontology-view-experiment-design.md` as isolated experiment consumers. Owned files are Z's `graph/`, `build-business-graph.mjs`, `business-graph.test.mjs`, `BusinessViewNormalize.java`, `BusinessViewNormalizeTest.java`, `BusinessViewPublish.java`, `BusinessViewPublishTest.java`, and this progress file. Z is `.workspace/ontology-business-view-experiment-20261021/run-1/` under this module.

No production/legacy/older experiment files, root-owned Pipeline/Checks/Run/Batch classes, provider, model, package platform, or full repository test suite was invoked or changed. Initial worktree status was inspected and unrelated changes preserved. Local G6 and its license are copied from the prior cross-group experiment's graph vendor. Generative business content: none. Explicit synthetic fixtures remain separate from actual results.

## Deterministic response normalization

`BusinessViewNormalize.normalize(JsonNode raw, JsonNode input)` returns `draft`, `recordMap`, `contextObjects`, `issues`, and `citationResolutions`. It deep-copies raw and never changes raw or input.

Addresses are program-owned category/position keys (`o`, `p`, `l`, `a`, `r`, `q`, `m`, `dim`, `e`, `proc`). The back-map preserves original category/index/key/path and property owner. Only declared reference fields are rewritten through allowed target categories. Multiple candidates and missing references retain the original string with an explicit issue; names, roles, formulas, conditions and other semantic text do not participate in matching. Explicit object `existingRef` can bind a provided dN to that output object; otherwise an actually referenced provided `OBJECT_TYPE` is returned intact as context.

Citations try exact source/quote first, then only a unique same-source contiguous newline representation. A unique exact occurrence in another provided source is a location proposal with `semanticReviewRequired=true`; it never establishes business entailment. Raw/resolved citation values and exact offsets are ledgered. Ambiguity, missing quotations and unknown source keys remain explicit. No fuzzy matcher, token parser or semantic normalizer exists.

## Candidate publisher contract

`BusinessViewPublish.buildFrom(JsonNode plan, List<ObjectNode> envelopes)` is the fixture seam; each envelope contains `scopeKey`, actual `raw`, complete actual `input`, `buildTask`, optional bound review, and provenance. `readRun(Path moduleRoot, Path runDirectory)` reads actual files; its CLI writes a digest-named immutable `output-<sha>/business-ontology.json` and atomically updates the current `business-ontology.json` mirror. Originals are never changed.

- `active-scope-plan.json` takes precedence over original `scope-plan.json`. Original reading candidates, active parent candidates, active task candidates and actual result scopes are counted separately; none is called a business-domain count.
- Build selection order is explicit `selections`, then existing r3/r2/r1, source-v3, scope-v2, packed-v1, and original responses. Active-plan selection is v3, v2, active, then original. Actual request input is mandatory and reversibly unpacked. Selection digests are checked. Missing/malformed reads produce coverage, never fabricated records.
- Review bindings accept their task from an explicit field or their owning filename, verify draft/SHA, and unpack actual review input before determining raw versus normalized address basis. Historical or unbound reviews cannot reject a newer draft. An unreadable review does not erase a readable build.
- Exact existing OBJECT_TYPE dN identity is a shared candidate mapping. The unchanged representative comes first from a matching direct anchor (ANCHOR_SELF or unsplit), then a matching cross-object anchor, then other output/context; actual request scope metadata takes precedence over the plan and completeness only breaks ties within the same priority. Names and wording do not select a representative; scope-specific properties and full business facets retain their source provenance. Ordinary wording differences do not create new identities. Explicit SPLIT/boundary-conflict declarations retain independent candidates. Empty existingRef objects remain scope-unique. Names never cause merging.
- `existingContext` and context-object display projections retain only key/kind/name/definition/aliases/owners plus actual-request pointer/provenance. Full facts, members, readingRecords and source bodies stay in actual-request. Packed requests give their actual `/input` pointer and a separately labeled logical unpacked pointer.
- Source-quality failures withdraw only the affected support and mark the record `EVIDENCE_PENDING`; withdrawn support is retained in `quarantinedSupports`. Existing definition context stays readable. A bad quotation cannot delete an object and its independent relationships.
- Unknown/wrong-category record references and invalid endpoints isolate the affected record; only actual typed dependents cascade into `quarantined`. Explicit review rejection isolates that record. Held and contradictory accepted/held or accepted/rejected decisions remain warned candidates.
- Business links have `candidateRelation:true`; `acceptedReview:false` and formal admission zero are explicit. `review.acceptedByModel` records a model disposition without declaring semantic acceptance.
- Actual request/response/source-map paths are relative to Z for the graph. A separate `moduleRelativeUrls` object provides M-relative locations. Global source keys preserve their request-local original key and actual input pointer.

## Static graph consumer

The final graph consumes the same actual `business-ontology.json`. Scopes and all business copy come from data. Main cards show a bounded source-provided definition summary and up to three property names. Complete definitions and property meanings remain in the record detail. DETAIL/TECHNICAL records and context-only records remain searchable and expand through a visible switch. Record kinds, formulas, operands, filters, grain, units, stages, conditions and impacts are not inferred by the page.

- Explicit `scope.objectRefs` is a hard canvas boundary; explicit `recordRefs` bounds links and attached narratives. Shared object identity does not import another range's actions. Unresolved references in isolated records cannot pull an unrelated global object into the scope.
- Objects can show participants and their action-specific roles, concrete preconditions/changes/results, rules/exceptions/stages, effects, quantities and their source/unit/grain/time/filter, metric formulas/operands/boundaries, dimensions, and actual optional process transitions. Independent actions are not speculatively connected.
- Evidence-pending cards are marked and use a dashed border; candidate relationships and formal admission zero are named explicitly. Complete shared facets, exact prior-context definitions, withdrawn support, source links and raw record details are progressively disclosed.
- Structurally isolated records and active nested properties are searchable in the full directory. Isolated relationships are never added to the main edges. Scope selection and support expansion do not delete them.
- The canvas uses local G6, bounded multiline labels, deterministic component packing, centering after zoom and explicit current/total counts. The QA-only window.__businessExplorer exposes groups, state, setScope, select, refresh, view and graph. Navigation groups only by parentScopeKey or the original scope key, unions the member object/record refs, and preserves all reading-task identities and actual source links in a disclosure. The default object view uses exact anchor existingRef plus only scoped one-hop business neighbors, initially capped at eight readable cards; x/N and “展开范围” expose the full selected range. The expand control never changes business JSON. Available local G6 loopDist/loopPlacement settings keep legitimate self-loops compact.
- `graph/fixture-preview/` is a clearly marked synthetic fixture only. `graph/regression-old-snapshot/` replays actual immutable output-1a3da8692a19597e with the corrected consumer for the reported scope regression. Current `graph/data.js` uses actual data.

## Direct verification and current artifact

Normalizer RED was the intended missing-normalizer assertion. Its direct executable passed 1,912 assertions over bounded fixtures and the three named actual responses, checking original strings/scalars and allowing changes only in declared addresses or ledgered citations.

Publisher direct tests passed 39 assertions after a context-first/direct-anchor-last fixture failed for the intended representative-priority behavior. Direct ANCHOR_SELF, unsplit anchor, anchor-cross fallback and explicit SPLIT are covered. They also cover same-ID sharing and complete facets, explicit SPLIT, independent same-name objects, typed dependency isolation, review rejection/contradiction, source-quality-only isolation, exact prior context, selection/repair/packed priority, active-plan counts, unreadable review isolation, and packed reviews with filename-owned bindings.

Graph direct tests passed 9/9 after observed RED cases for bounded cards and parent-ID/anchor projection. They cover source-owned cards, directions, scope-generated menus, property ownership, all record kinds, actual provenance/local vendor packaging, isolated-record access, shared-object narrative boundaries, and two disconnected scopes with an isolated unresolved-address collision. `node --check` passed for the browser scripts.

The reported historical snapshot now yields exactly these default nodes:

- Payment: o1 payment financial head, o3 supplier, o4 purchase receiving document, o5 funds account; only l3/l6 edges. DETAIL/TECH objects stay expandable.
- Unit: o7 unit definition and o8 product master, l9/l10. These nodes do not appear in payment.
- Return: o9/o11/o12, l12/l13.
- Person: o14/o15/o16, l15/l16/l17.

Initial local fixture was visually inspected in the in-app browser, including multiline cards, real arrows, roles, rules, effects, analytic grain/operands and optional process. On the current subagent surface CUA reports `browsers:[]`; therefore the final actual page screenshot must be taken by the root's live browser, and is not claimed here. The root has the regression URL and expected exact node IDs.

A read-only localhost server serves M at port 9844. Current graph URL: `http://127.0.0.1:9844/.workspace/ontology-business-view-experiment-20261021/run-1/graph/`. Source jumps remain within the common M root.

The pinned JSON used for the first complete 99-scope consumer check is SHA `5aeb05e953b127310f3503185d0d194cf0ad05b0d761e4325d038451fd02cc17`. It contains 85 objects, 236 candidate relationships, 711 properties, 470 structurally isolated records, 972 withdrawn supports, and 460 evidence-pending records. All 99 active task candidates / 56 parent reading candidates have actual output; the original plan remains 56 candidates. Formal admission is zero. The d568 representative is now the unchanged direct-anchor “付款财务主单” definition. Earlier immutable output-372ed4aa23cb64c3 remains available as a historical 84-task snapshot.

For that historical artifact, direct consumer checks verified all 49 scope canvas boundaries in both default and expanded modes, and all 147 unique source-file targets exist. The current 99-scope actual JSON also passed a separate parent-group projection check: 56 menus and all 112 default/expanded group views obey member object/record boundaries; all summary rows fit 32 display-width units and at most four rows. Initial exact-anchor view is 商品, showing 8/10 objects. This is consumer/reference verification, not whole-repository semantic acceptance. Root model/review work continues independently, so rerunning the publisher may create a newer immutable derive version.

## Rebuild commands

From M, after compiling the two new Java classes/tests against Z/classes plus the existing frozen runtime classpath:

```sh
bash .workspace/ontology-business-view-experiment-20261021/run-1/run.sh BusinessViewPublishTest
bash .workspace/ontology-business-view-experiment-20261021/run-1/run.sh BusinessViewPublish "$PWD" "$PWD/.workspace/ontology-business-view-experiment-20261021/run-1"
node .workspace/ontology-business-view-experiment-20261021/run-1/build-business-graph.mjs .workspace/ontology-business-view-experiment-20261021/run-1/business-ontology.json .workspace/ontology-business-view-experiment-20261021/run-1/graph
node --test .workspace/ontology-business-view-experiment-20261021/run-1/business-graph.test.mjs
```

The builder also understands publisher `publication.runPath` when rendering an immutable snapshot, so source paths remain relative to the actual owning run instead of the snapshot subdirectory. Compiler deprecated-Jackson-API notes are present; Java 17 compilation succeeds. No full suite or live model is part of this consumer verification.

## Alignment material and application boundary

Alignment preparation restores complete saved source bodies only through exact actual-request provenance. Unavailable or non-contiguous archived support is retained with its object/path/raw quotation and provenance in pending-supports; an independently readable object and its valid source bodies remain in the model request. Available bodies are not truncated when an old quote fails. Requests bind the exact publication byte SHA and each selected original object SHA; preview keys are never applied to another publication. BusinessViewApplyAlignment.apply(root, ontologyPath, actualCallDirectories) is a separate zero-provider derived-view operation, with exact pair/object coverage, explicit decisions, continuous quotes, different nonempty existing IDs kept separate, and unresolved decisions pending.

Alignment material preparation passed 24 direct checks, including an observed RED for isolated historical facet citations. The fixed 5aeb snapshot prepares all six candidate pairs in one 345071-character request with 46 complete source bodies and 30 separately retained pending supports; this is a zero-model diagnostic, not final alignment input. Apply passed 16 direct assertions after observed RED cases for missing application, duplicate pair keys and an explicit DIFFERENT_TYPE constraint contradicted by transitive SAME_TYPE decisions. Different nonempty existing IDs, contradictory negative constraints, bad quotes, stale publication/object bindings and incomplete exact coverage stay pending. Original object snapshots and all facets remain in the derived output; only declared object references and scope memberships are changed. CLI writes an explicitly new output directory and never edits raw requests/responses or the source ontology.

The main canvas purpose is generic Chinese navigation; internal task purpose/instructions stay in the reading-task/source disclosure. Catalog type counts explicitly include isolated records. Long navigation names retain their complete tooltip rather than synthesizing a new business label.

The root-owned frozen composite alignment input is SHA `f151026f1534a298c19f6c1a2aa298a6ec8561b12a4a0e9ad3e6890b0317fa6c`, with 85 objects and 230 links. Its actual prepared alignment is applied only to that exact input. The adopted derived candidate `aligned-output-reviewed/business-ontology.json` and current ontology are SHA `2b7e0c2c06988ab182e6414f5ca80d02cf3752afd489c0d1f927c4f454c0680d`; two explicit aliases are applied and four decisions remain pending, with all original object snapshots/facets retained. Formal admission remains zero. `BusinessViewApplyAlignment <experimentRoot> <ontologyJson> <newOutputDirectory> <actualCallDirectory...>` reads only actual-request.json/response.json and writes business-ontology.json plus alignment-receipt.json into that new directory. Its public apply method returns ontology, objectMap, exact verified decisions, pending details and receipt.


## Record projection Agent review

The bounded read-only Agent review covers seven actual selections, five top-level copies and 21 explicit top-level dispositions. Complete raw envelopes outside the selected pointers remain exact (155 non-target top-level business records), and 20 request/response SHA values remain unchanged. All 57 supplied audit/replacement quotes are continuous; 17 overridden record/property provenance entries bind to actual repair request/response/pointers. All seven actual correction/review budgets are at most R3.

Two Important defects were reported and root-fixed: remaining selection-owned scope gaps now survive into the final derived issues with exact scope/source bindings; report replay inventory now fingerprints actual JS/HTML/CSS/G6 and compiled classes. Both have direct GREEN verification. No unresolved Important remains within this bounded review. `/Users/yexiaoguang/Documents/ErpMock/linguan-prototype-v2/backend-agents/sources/source-code/.workspace/ontology-business-view-experiment-20261021/run-1/record-projection-agent-review.json` and its Markdown peer pin source versions, actual artifacts, scope, limitations and original/final evidence. This is Agent review, not human semantic acceptance; root owns final browser and report regeneration. No Provider, production write, full suite or additional agent was used.
