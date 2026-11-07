# Progress: ontology-use-p08-execution-tests

- Status: COMPLETE
- Agent role: P08 test author; WRITE ONLY
- Started: 2026-10-18
- Scope: directly related P08 execution tests and the smallest test-only helper
- Owning plan: `docs/plans/evidence-ontology-use-first-implementation.md` P08–P11
- Approved inputs: root coordination inbox, P08 execution-test seam, frozen local P06/P07 fixtures
- Production-content generation: none
- Model/source/customer calls: none
- Verification restriction: do not run javac, Maven, Node, tests, builds, or captured-repository commands

## Boundaries

- Production Java, formal docs, shared contracts, P06/P07 fixtures, and root progress remain untouched.
- Existing placeholder `OntologyUseTestFixture.executionIdentity()` is covered as a zero-call rejection; tests that dispatch use a separate exact program-side descriptor and actual provider runtime identity.
- Assertions distinguish same-run terminal retention from cross-run reuse. Partial `SUCCEEDED` results with `contractComplete=false` are not cross-run cache hits.
- Dependency scheduling passes typed outcomes produced by the executor. Tests do not reopen each internal operation or invent authenticity flags/snapshots.

## Intended RED coverage

1. Route and identity preflight rejects phase/kind mismatch, duplicates, identity drift, and the placeholder before STARTED/provider; getter identity is defensive and successful metadata names the selected binding and phase.
2. Raw capture is persisted before validation; P06 schema-valid partial reports retain the full response and real subset snapshot for a dependent request.
3. Malformed, missing, truncated, and response-budget raw outcomes remain local failures with no snapshot or retry; independent siblings continue.
4. Same-run typed reopen, exact complete cross-run reuse, drift refusal/new dispatch, uncertain STARTED, old-v1 rejection, and strict typed JSON reopening are covered.
5. Manifest closure scheduling executes shared computation once for multiple business bindings, uses real snapshots, preserves stable non-LOCAL order, isolates invalid dependencies, and stops new starts on shared authentication/configuration/source failures.

## Current state

- Scoped files and existing seams were inspected read-only.
- Added `src/test/java/org/sourceanalysis/app/analysis/interpretation/ontology/OntologyUseExecutionP08Test.java`.
- The test class covers the fixed P08 RED order: route/kind/duplicate/identity preflight, defensive execution identity, selected binding and phase metadata, raw-first capture, P06 partial snapshots, malformed/missing/truncated/budget failures, same-run retention, exact complete cross-run reuse, identity and prerequisite drift, uncertain STARTED, old-v1 rejection, strict digest/catalog reopening, manifest closure scheduling, shared computation reuse, dependent blocking, and shared authentication stop.
- The scheduler provider derives only response shape from the actual request; prerequisite inputs are supplied by the typed LOCAL executor result set rather than caller-created snapshots.
- No production, formal-document, P06/P07 fixture, shared-contract, or root-owned file was changed.
- Root owns compilation and heavy verification; this lane reports static review and intended RED evidence only.

## Inbox conflict

- The coordination inbox later authorized P07 and one P06 test-oracle edit. That conflicts with the user’s scoped assignment to leave P06/P07 fixtures/tests untouched. Those edits were not made; root should coordinate them in the appropriate lane.

## Next action

Final handoff: root should compile/run only this new directly related test class after Terra supplies the fixed production seam. No Maven/javac/Node/test/build command was run in this lane.
