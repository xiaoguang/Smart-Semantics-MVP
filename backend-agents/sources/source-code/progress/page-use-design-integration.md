# Progress: 页面用途覆盖与具体本体详细设计整合

- Status: COMPLETE_DESIGN_ONLY
- Agent role: design integration coordinator
- Model: GPT-6 Sol / xhigh
- Started: 2026-10-17
- Last updated: 2026-10-17
- Scope: update accepted detailed design, exact input/output contracts, generic prompt text, acceptance and implementation tasks; documentation only
- Owning plan: docs/plans/evidence-ontology-source-first-remediation.md
- Approved inputs: user-approved three changes: page/use evidence grouping and pre-hydration; one-call per-item modeling; input-manifest coverage checks and concrete definition/relation mapping
- Current branch/worktree: codex/technical-analysis-cli-vue-deps; preserve all unrelated changes and immutable experiments

## Completed

Integrated the approved page/use grouping, pre-hydration, same-call item modeling and input-denominator acceptance into the existing detailed design. Exact input/output contracts, four generic target prompts, consumers, versions, implementation stages, corrections, acceptance and backlog now agree. Checked Git state and preserved unrelated work. This is the requested documentation deliverable, not implementation or a model retest.

## Current state

Documentation is complete. Main supplement owns shared decisions, prompt text and versions; input and response appendices own exact fields. Independent read-only review confirmed closure after fixing stale README target fields/versions and EO-C15's old ordering enum. No implementation-blocking contract conflict remains identified; semantic success is still unverified.

## Changed files

This progress and ten durable documents: source-first-supplement.md; source-first-input-contract.md; source-first-response-contract.md; README.md; acceptance.md; corrections.md; prompts.md; model-job-execution.md; evidence-ontology-source-first-remediation.md; evidence-to-ontology-improvement-backlog.md. Input/response owners maintained their separate progress files. No production/test source, prompt resource, frozen source, experiment request/response or Desktop HTML was edited for this deliverable.

## Shared design decisions

- New target: ontology-source-first-input-v2 / ontology-response-v3 / ontology-profile-v3 / prompt resource subdirectory source-first-v2. The failed private input-v1/response-v2 and actual production response-v1 remain unchanged and distinctly readable; no old answer is relabeled or exact-reused.
- Input adds readingItems, enumerated from saved page/request/context/selector-call/entry identities, not model-generated entity names or arbitrary Java locations. Each item owns readingItemRef, entryRef, kind, label, parentReadingItemRef, useRefs, contextLinkRefs, recordedConditions, preparationStatus, missingReasons. kinds PAGE_OPERATION / SOURCE_SELECTION / REQUEST_BRANCH / BACKEND_OPERATION. Conditions only saved expression+branch+useRef, never synthesized branch semantics. Required source missing blocks dispatch, uncertainty of a cross-layer link alone does not invalidate a direct local static type.
- Output adds readingItemResults exactly once per input item, with readingItemRef, disposition, currentCandidateRefs, sourceCandidateRefs, otherCandidateRefs, relationRefs, factRefs, reason, gaps. Dispositions MODELED_SPECIFIC / GENERIC_SUPPORTED / UNRESOLVED / EXCLUDED. Distinguish assessed coverage from specific modeling success; generic/unknown cannot count as concrete success.
- businessCandidates adds nonempty readingItemRefs. Existing observationRole stays CURRENT/SOURCE/OTHER/UNKNOWN; separate occurrence candidates when the same type appears in different roles, map to the same real definition when supported. Do not force one entity per page or branch.
- Retain all ten ontology categories and all existing quantity/condition/stage/quote constraints. Permit GENERAL for genuinely shared parent definitions in objectTypes; GENERAL never satisfies a concrete current/source mapping labeled MODELED_SPECIFIC. Program checks structure and input coverage; a false ENTITY label or fake exclusion still needs semantic rejection, not word-name filtering.
- Pair uses both full current-contract first results, remaps reading-item refs as well as material/use refs, keeps both sides distinct, and preserves explicit amendments; no v2 failed answer as v3 prior.
- Existing source projection/hydration/index and validator/storage interfaces reused; no new analyzer, business classifier, runtime JS interpreter, public Agent method, extra model stage or user configuration framework.

## Verification

- Documentation-only checks passed on ten durable documents: 226 local links, 11 Markdown anchors, balanced fences and trailing whitespace; all three fenced JSON examples parse.
- Exact example contracts checked: readingItems has ten keys; two example readingItemResults each have nine keys and allowed dispositions.
- Four complete target prompt blocks are present, contain reading-item obligations and contain no procurement fixture names/fields. Four historical v1 snapshot blocks still match actual unchanged resources byte-for-byte in UTF-8.
- Targeted git diff --check passed. Active version references were reviewed; historical v1/v2 identities and original results remain distinct from the new v3 target.
- Failed private probe request/response SHA-256 values still match the frozen evidence. Old capacity figures are explicitly historical; new readingItems/additional-page capacity must be measured during implementation.
- Independent reviewer verified the corrected README input/preflight/version rules, v3 SEQUENCE/guard contract, bounded full-page recovery, source-authored labels, pair mappings, complete priors and exact input coverage. Review was read-only.
- No repository tests, builds, source-analysis runs or model calls were performed. These checks establish document consistency, not ontology correctness.

## Blockers

None. Existing index does not prove every semantic branch; design must disclose this and must not promise automatic business correctness from coverage alone.

## Exact next action

Deliver the linked detailed design. Future implementation follows remediation R0—R8 with the documented thin experiment and semantic gates; the eight open backlog items remain open until actual implementation and acceptance. Do not infer implementation authorization or success from this documentation completion.

## Plan closeout destinations

- Durable decisions: docs/modules/evidence-ontology/source-first-supplement.md and input/response contracts
- Remaining issues: docs/supplements/evidence-to-ontology-improvement-backlog.md
- Verification and output references: final design consistency checks in this handoff; no new experiment
