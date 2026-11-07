# Progress: unit14 self-owner overlay regression tests

- Status: COMPLETE
- Agent role: assigned tests model; direct regression tests only
- Model: gpt-5.6-luna
- Started: 2026-10-27
- Last updated: 2026-10-27
- Scope: `src/test/java/org/sourceanalysis/app/analysis/knowledge/OntologyRefinementOverlayTest.java` and this progress note; no production, fixture, or resource edits
- Owning plan: unit14 of `ontology-production-remediation-20261025`
- Approved inputs: current `OntologyRefinementOverlay` implementation, existing synthetic refinement fixtures/helpers, and the bounded actual-shaped self-owner defect brief
- Current branch/worktree: shared worktree; unrelated changes preserved

## Completed

- Read the source-scoped instructions, current overlay implementation, relevant test controls, and BUILD schema fixture path.
- Confirmed the focused tests must use `OntologyRefinementOverlay.apply(input, baseline, readings)` and existing response-material helpers.
- Added `selfOwnedObjectsMaterializeBeforeTypedLinkAndSurviveResponseLocalRemapping`.
- Added `nonObjectSelfOwnerUnknownOwnerAndMissingEndpointStayIsolatedWithValidSiblings`.
- Kept the existing `generatedRelationCollisionDoesNotMakeItsAddressAValidOwner`, `duplicateGeneratedKeyWithinOneAnswerIsRejectedWithoutMergingRecords`, and `generatedKeyAmbiguousWithCandidateMenuIsRejectedRatherThanMerged` controls unchanged.

## Current state

- Two direct tests are complete. The positive test expects current RED because both self-owned generated objects are isolated before insertion and the link cannot resolve its endpoints. The negative test expects the valid siblings to remain RED under the same current insertion-order defect, while the non-object self-owner, mixed self-plus-missing unknown owner, mismatched owner, and missing endpoint remain isolated.

## Changed files

- This progress note
- `src/test/java/org/sourceanalysis/app/analysis/knowledge/OntologyRefinementOverlayTest.java`

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| Read-only source/test/fixture inspection | Passed | Current helpers and actual Overlay seam identified |
| Read-only diff/source inspection | Passed | Two focused methods, helper overload, and schema-template helper are present |
| Java, Maven, test, model, or development-runner execution | Intentionally not run | Parent owns serialized targeted verification |

## Decisions

- Keep the existing candidate-key ambiguity, duplicate generated-key, and generated typed-owner collision controls unchanged; add only the missing self-owner behavior contract.
- Assert candidate/adoption/formal states with boolean checks where needed to avoid Jackson `JsonNode`/AssertJ Iterable overload issues.
- Use only synthetic existing fixtures and no customer source/raw material.
- Use `object-item` as the unrelated existing record so the positive test proves the response-local namespace rewrite, including rewriting the self-owner and link endpoint.
- Include a `measures` record only in the negative BUILD response to prove self-ownership is object-specific; its shape comes from the request's generated BUILD schema.
- Keep `unknown-owner` mixed: it owns itself and the genuinely missing `missing-owner`, so an implementation that short-circuits on any self reference cannot pass the rejection contract.

## Blockers

- None for the scoped test authoring. Verification is intentionally deferred to the parent.

## Exact next action

- Parent should run the two method selectors below after the production repair, then inspect the expected RED-to-GREEN transition without broadening the suite.

## Resume checks

- Re-read this note and the assigned test file before any follow-up. Do not run Java, Maven, tests, model calls, or a development runner here.
- Method selectors: `OntologyRefinementOverlayTest#selfOwnedObjectsMaterializeBeforeTypedLinkAndSurviveResponseLocalRemapping`; `OntologyRefinementOverlayTest#nonObjectSelfOwnerUnknownOwnerAndMissingEndpointStayIsolatedWithValidSiblings`.

## Plan closeout destinations

- Durable decisions: unit14 self-owner dependency materialization contract.
- Remaining issues: parent production implementation and serial targeted verification.
- Verification and output references: this note and the direct overlay test class.
