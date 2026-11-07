# Progress: exact V2 L/C reuse probe

- Status: COMPLETE
- Agent role: Private deterministic probe implementation
- Model: GPT-6 Sol / xhigh
- Started: 2026-10-20
- Last updated: 2026-10-20
- Scope: NEW/FullReuseProbe.java and isolated reuse-probe results; no tasks-directory writes or model dispatch
- Owning plan: Parent all-evidence V2 execution, separately assigned 19-existing-L/C probe
- Approved inputs: Actual full-scope tasks, FullMaterialExport, FullBasisCache, FullRequestAdapter, original V2 task requests
- Current branch/worktree: Shared existing worktree; unrelated changes preserved

## Completed

- Read current exporter, cache, request adapter and parent runner preparation route.
- Confirmed previous V2 scope has 17 L and 2 C task requests as the bounded probe target.
- Read Git status before changes.
- Implemented FullReuseProbe and ran the real 19-request zero-provider rebuild.
- Confirmed 19/19 complete canonical requests exactly equal, with source text/use/prompt/schema/facts/envelope all conserved.
- Confirmed 19/19 completed-result evidence gates, maximum correction round 3 and model-relevant locator/readingBlock equality.
- Bound prior delivery verification: source conservation, 34/34 actual prerequisites, all ten execution checks passed; no formal admission.
- Updated the execution review to close exact reuse for this verified 19-item scope.

## Current state

Complete. All 19 exact initial requests and completed-result reuse gates pass. Private map JSON differs in organization/private receipt; every model-relevant locator and readingBlock matches. No active selected-answer state was changed.

## Changed files

- progress/all-evidence-reuse-probe-20261020.md
- .workspace/ontology-use-implementation-20261018/all-evidence-v2-20261020/FullReuseProbe.java
- .workspace/ontology-use-implementation-20261018/all-evidence-v2-20261020/reuse-probe/ (new deterministic outputs only)
- .workspace/ontology-use-implementation-20261018/all-evidence-v2-20261020/execution-review.md (bounded exact reuse finding closed)

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| Narrow reads/jq | Complete | Actual L/C input fields and current preparation route confirmed |
| Java 17 javac FullReuseProbe | PASS | Isolated reuse-probe/classes; compilation logs preserved |
| java -Xmx384m FullReuseProbe full-root | PASS | 19 requests exact, 0 preparation failures, 0 Provider calls |
| java -Xmx256m FullReuseProbe full-root --source-map-analysis | PASS | All 19 map values conserved ignoring array ordering and root private receipt |
| java -Xmx256m FullReuseProbe full-root --reuse-gates | PASS | 19/19 eligible, 0 blockers, max correction round 3; v1 and v2 reports retained |

## Decisions

- No old answer is read to build a new request; comparison target is the immutable original V2 request.json.
- No FullRunner.prepare/run or Provider entry point is called.
- Raw JSON equality/canonical hash is the exact-request gate; equal business meaning is not substituted for exact identity.

## Blockers

None.

## Exact next action

Parent to use the saved bounded 19-item reuse evidence without editing active selected state externally; any actual result import remains owned by the parent runner.

## Resume checks

- Read this progress and current files.
- Preserve existing requests, candidates, model receipts and the parent's active execution state.

## Plan closeout destinations

- Durable decisions: reuse-probe/README.md and result JSON
- Remaining issues: Exact reuse blockers reported to parent
- Verification and output references: reuse-probe compilation/execution records
