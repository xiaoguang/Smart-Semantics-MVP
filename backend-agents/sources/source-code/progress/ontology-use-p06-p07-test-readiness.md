# Progress: P06/P07 test readiness and narrow consumer checks

- Status: BLOCKED — conflicting final inbox scope
- Agent role: Fast Luna; focused regression-test lane
- Model: gpt-5.6-luna / xhigh
- Started: 2026-10-18
- Last updated: 2026-10-18
- Scope: two P06 consumer regression tests and mechanical P07 test-compilation repairs
- Owning plan: docs/plans/evidence-ontology-use-first-implementation.md (P06/P07)
- Approved inputs: response contract §10.10/§10.11, existing P06 prepared COMPUTATION fixture, existing P07 finite fixture
- Current branch/worktree: shared worktree; unrelated changes preserved

## Completed

- Read the source-scoped instructions, current coordination inbox, and the existing P06/P07 handoffs.
- Added a schema-preflighted P06 COMPUTATION regression for a direct `branchRefs[]` `OntologyRecordRef` changed from an actual finite branch child to a same-category nonexistent path. It asserts only the owning `algorithmCoverage` record is isolated while an actual sibling call and query remain available.
- Added a schema-preflighted P06 COMPUTATION snapshot-consumer regression. It requires snapshot diagnostics to carry `algorithmCoverage`, `callPairs`, and `isolatedRecords` exactly equal to the report projection and rejects raw response, source-body, and prerequisite-response duplication.
- Repaired only mechanical P07/Jackson typing hazards: the AssertJ `JsonNode.isObject()` boolean assertion, the `resolvedRef(OntologyRecordRef)` fluent chain, and the `formBinding` fluent chain.

## Current state

- No production, fixture, shared-contract, schema, or business-call changes were made.
- The snapshot-consumer assertion is intentionally expected to expose the current production gap: the present snapshot diagnostics contain the issue list but not the three program-owned fields.
- The direct-reference test uses the existing finite P06 COMPUTATION request and performs schema preflight before typed validation.

## Changed files

- `src/test/java/org/sourceanalysis/app/analysis/interpretation/ontology/OntologyUseRecordValidationP06Test.java`
- `src/test/java/org/sourceanalysis/app/analysis/interpretation/ontology/OntologyUseP07Fixture.java`
- `src/test/java/org/sourceanalysis/app/analysis/interpretation/ontology/OntologyUseRecordValidationP07Test.java`
- `progress/ontology-use-p06-p07-test-readiness.md`

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| Source/inbox/progress inspection | PASS (read-only) | Current inbox was empty except the P07 Jackson-chain note. |
| Maven, compilation, tests, build, business calls | NOT RUN | Explicitly prohibited for this lane; root owns serial compile and behavior RED. |
| Static scoped review | PASS (read-only) | Exactly two new P06 tests; no production or fixture edits; P07 changes are mechanical typing fixes only. |

## Decisions

- Used the actual finite COMPUTATION response’s `algorithmCoverage.branchRefs[]` as the direct typed-reference seam because the current closed contract exposes Argument records without an Argument-level `callRef` field.
- Kept expected quantity, role, formula, stage, schema, and semantic restrictions unchanged.
- Did not claim schema or behavior success; root must compile and run the narrow P06/P07 lane.
- Generative content: none.

## Blockers

- Root verification is pending. The snapshot diagnostics test should remain RED until production includes the program-owned fields in the snapshot diagnostics.
- The final coordination inbox additionally requests one more P06 §10.2 evidence-cardinality test, which conflicts with the user instruction to add only two focused P06 consumer regression tests. No third test was added; user/root scope resolution is required before extending this lane.

## Exact next action

Root should resolve the third-test scope conflict, then compile and run only the authorized focused P06/P07 tests and record whether the direct-reference isolation and snapshot-consumer expectations behave as intended.

## Resume checks

- Re-read the coordination inbox before any further edit, verification, or handoff.
- Preserve the current tests and do not weaken the expected references or diagnostics equality to force a pass.

## Plan closeout destinations

- Durable decisions: P06/P07 plan verification record if root requests consolidation.
- Remaining issues: root’s compile result and the expected snapshot-diagnostics production gap.
- Verification and output references: this handoff plus root’s serial verification receipt.
