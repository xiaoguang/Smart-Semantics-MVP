# Progress: formal current-record authentication wiring

- Status: COMPONENT_GREEN (actual preparation rerun owned by Root)
- Agent role: finite CLI declarations-to-existing-authentication helper
- Model: GPT-6
- Started: 2026-11-02
- Last updated: 2026-11-02
- Scope: new OntologyCurrentRecordAuthentication.java, its direct test, this progress file.
- Owning plan: docs/plans/evidence-ontology-current-record-correction-subplan.md
- Approved inputs: v5 current policy, exact two saved v4 historical policy bytes, same-source verified texts, routed store, existing journal and current/handoff references.
- Current branch/worktree: shared existing worktree; unrelated changes preserved.

## Completed

- Read existing GeneratedOriginReader, SelectedCanonicalOutcomeReader, bounded Original verifier and CurrentRecordTarget factories.
- Stream-inspected only path/shape metadata in actual old policy bytes: selected round 1/2 recipes each have 181 locator, reading-range and origin paths; their unique sets each contain the same 57 paths.
- Confirmed metadata-shaped v8 base references differ from string-shaped native prerequisite references; no workspace inventory is needed to derive either.
- Root approved one CLI helper with sourcePaths/authenticate APIs and five direct seam tests, without a fabricated successful Current cap.
- Established missing-helper RED, then passed the sourcePaths positive using the existing v4 microfixture with explicit real bodyOrigins.range.path placement.
- Added historical-file/path rejection tests and missing-authenticate RED; connected the existing bounded Reader/Loop/Target chain and passed all five direct tests.
- Reproduced Root's real preparation failure with a direct global-395/BUILD-eight selection RED, corrected the fixed frozen-task path, and passed all six direct tests.

## Current state

The real preparation failure was a helper selection error: it used the parent's full 395-task scope instead of the selected BUILD's recorded task scope. The direct counterexample first failed with expected eight/actual 395. The helper now reads selectedReadingEvidence.readingResult.metadata.frozenTask.scopeTaskRefs, requires it to be nonempty and fully contained in the original parent scope, then performs its existing LOCAL/REFERENCE selection against that BUILD scope. It does not require the entire parent scope to contain eight tasks. Old full parent/base/header/Loop checks remain unchanged. All six direct tests pass in 5955 ms; formatting preceded compilation. No actual-material authentication rerun, model or root-ledger write was performed here. The serial slot is released to Root.

## Changed files

- src/main/java/org/sourceanalysis/app/adapter/cli/OntologyCurrentRecordAuthentication.java
- src/test/java/org/sourceanalysis/app/adapter/cli/OntologyCurrentRecordAuthenticationTest.java
- progress/current-record-authentication.md

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| Scoped source/API and streamed old-policy metadata inspection | Complete | Closed paths/ref selection available from saved declarations |
| Missing helper, one positive test | Expected RED | Missing class; child/current-record-authentication/red |
| Minimal sourcePaths slice | PASS | 1/1, 2136 ms; child/current-record-authentication/paths-green |
| Existing path/file guards plus missing authenticate route | Expected RED | 3 pass / 2 fail at missing method; child/current-record-authentication/routing-red |
| Complete helper, direct test class only | PASS | 5/5, 4873 ms; child/current-record-authentication/routing-green |
| Existing Google Java Format, two owned Java files | PASS | Formatting only after GREEN; retained command/log |
| Extracted old global-scope selection, direct 395/eight case | Expected RED | expected 8 / actual 395; child/current-record-authentication/build-scope-red |
| Correct frozen BUILD path + direct helper class | PASS | 6/6, 5955 ms; child/current-record-authentication/build-scope-green |

## Decisions

- Return only the existing privately constructed VerifiedCurrentEditTarget after the existing Reader/Loop/Target chain succeeds.
- SavedPolicy is an untrusted filename/raw-bytes/parsed-policy carrier; each v5 historical declaration must match exact saved bytes and its own policy/cap.
- sourcePaths selects sorted distinct sourceLocators[*].path from the selected historical recipes and requires equality with readingBlocks[*].sourceRange.path and bodyOrigins[*].range.path for this finite saved shape. It does not infer fallback source paths or filter Java/XML extensions.
- Derive LOCAL task refs from canonical candidate facets. REFERENCE selection must use the selected BUILD frozen task scope intersected with base stageTaskRefs, not the parent global scope. The frozen scope must remain a subset of the exact parent scope. Native prerequisite supplies the LOCAL publication reference.
- Classify exactly nine fixed-shape projection inputs from v5 record references; the existing factory independently reads/verifies the eight explicit witnesses and selected handoff origin, then requires the exact full policy/source bindings.
- JSONL recordPath must start with /1/ and is converted to the established row 1 plus node-pointer representation. JSON pointers retain row -1. Only the three actual chain roles, two endpoint decisions, two object-definition rows, one operation row and one handoff currentOrigin are accepted; no business record IDs or array indices are hand-entered.
- Base catalogCheckpoint uses the existing public metadata decoder; the already validated native prerequisite checkpoint uses its distinct fixed string wire shape. References are not parsed by guessing a tree's shape.
- The helper compares exact selected document path membership before reading origin material. Actual source bytes/ranges, upstream outcomes, canonical menus, original private journals, old effective PATCH selection, native/current projection and final nine policy inputs remain certified by their existing owners.
- The new scope regression checks global scope 395 and recorded BUILD scope eight, exact selected members and preservation of the global array, plus rejection of missing BUILD scope or an out-of-parent task. It tests the private pure selector used by authenticate, not a forged successful Current cap. The Reader binds the selected saved reading task/kind; the existing Original verifier still independently binds the saved frozen task to the private original execution.
- No arbitrary-tree provenance inference, workspace inventory dependency, new budget proof, quota reservation, model call or v25 new-round support.
- Direct tests may stop a valid declaration at the real OriginReader using a rejecting Store. That is routing coverage, never a successful Current-cap authentication claim. Root owns the real complete positive.

## Blockers

- None for this component. Full successful authenticateCurrent/CompactReader/current-cap behavior has not been exercised by these five routing tests; Root owns that actual positive.

## Exact next action

Root recompiles the helper into its unified classes, then alone owns the next actual authentication/Runtime freeze preparation. Latest component classes and exact dependency CP are under child/current-record-authentication/build-scope-green/. No further source profiles or checks are planned here without a concrete real failure.

## Resume checks

- Confirm serial slot ownership before any test execution.
- Keep all source/policy/journal originals unchanged and use the routed Store's four existing read APIs.
- Preserve opaque constructors and requireCurrentPolicy/requireCurrentSources at final handoff.

## Plan closeout destinations

- Durable decisions: current-record owner design, maintained by Root.
- Remaining issues: owning subplan.
- Verification and output references: child current-record-authentication receipts.

Keep this handoff while the plan is active; remove it only through the owning plan closeout.
