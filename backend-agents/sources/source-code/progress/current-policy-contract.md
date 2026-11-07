# Progress: current policy contract

- Status: COMPLETE
- Agent role: focused policy-v5 structure decoder and direct tests
- Model: inherited GPT-6
- Started: 2026-11-01
- Last updated: 2026-11-01
- Scope: existing OntologyRecordCorrectionPolicy.java, new OntologyCurrentRecordCorrectionPolicyTest.java, this handoff only
- Owning plan: docs/plans/evidence-ontology-current-record-correction-subplan.md
- Approved inputs: current-record section of docs/modules/evidence-ontology/business-view-derivation.md; parent-assigned bounded implementation
- Current branch/worktree: shared source-code worktree; pre-existing unrelated root/frontend and untracked prototype changes preserved

## Completed

Read repository/source guidance, approved subplan, owning current-record design, existing v1-v4 policy parser and test conventions. Checked root git status before edits. Wrote 14 directly failing tests before implementation; after parent's real-material gate, added the separate immutable CurrentPolicy decoder and verified 14 new plus 12 explicitly selected legacy policy tests.

## Current state

The structure-only decoder is complete and directly verified. Original identity/receipt claims remain separate from canonical full-current record and addressed retained/view/witness claims. Permissions, current locks/slots/object-menu hashes, one explicit next recipe, and historical contract-family claims are closed and immutable. Old reopen paths remain unchanged and reject v5. The missing real next recipe remains unsigned; no business/model/source-analysis calls, authentication, quota reservation or dispatch were added.

Parent integrates Runtime/Loop/material/storage and owns durable design/subplan updates. This subtask does not claim the complete current-correction feature or real dispatch is delivered.

## Changed files

- progress/current-policy-contract.md
- src/test/java/org/sourceanalysis/app/analysis/knowledge/OntologyCurrentRecordCorrectionPolicyTest.java
- src/main/java/org/sourceanalysis/app/analysis/knowledge/OntologyRecordCorrectionPolicy.java

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| git status --short | inspected | pre-existing changes outside assigned source files retained |
| Java17 run-policy-tests.py red | intended RED | compile exit 0; 14 tests failed at missing reopenCurrent; no unrelated failure |
| Java17 run-policy-tests.py green-corrected | passed | compile exit 0; 14/14 current-policy tests passed |
| Java17 selected legacy policy compile/DirectJUnit | passed | 12/12 named Lifecycle policy selectors passed; no journal/heavy lifecycle cases |
| git diff --no-index --check before/current Policy.java | no whitespace diagnostics | exit 1 denotes the expected content difference |

Private verification files: `.workspace/ontology-current-record-correction-implementation-20261101/policy/` contains `red-compile.log`, `red-junit.log`, `red-result.json`, `green-corrected-compile.log`, `green-corrected-junit.log`, `green-corrected-result.json`, `legacy-compile.log`, `legacy-junit.log`, and the exact `legacy-result.json` selector list. Production parser before-image is `policy-before.java`. Reusable current class directory is `policy/green-corrected`.

The first GREEN attempt exposed two test assertion overload mistakes because Jackson ObjectNode is Iterable; assertions now inspect the scalar fields directly. No production fix was needed for that test-only issue; its initial diagnostic remains in `green-junit.log`.

## Decisions

Parser is structure-only; parsed objects confer no source authentication, dispatch permission, quota, or adoption authority. Existing reopen/reopenProtectedV3/reopenProtectedV4 keep their old version gates. Only directly relevant tests; heavy checks serial by parent grant. Generative business/model calls: none.

New API: `reopenCurrent(ObjectNode)` returns nested `CurrentPolicy`; nested immutable claims are `OriginAnchor`, `RecordReference`, `CurrentRecordBefore`, `ForwardWitness`, `CurrentTargetDefinition`, `CurrentBaseline`, `CurrentObjectCandidate`, `CurrentPermissions`, `PolicyReference`, and `CurrentHistoricalAttempt`. The one next recipe reuses immutable `RoundRecipe`. Full policy/record/recipe/receipt JSON access returns defensive copies; collection access is immutable.

Wire shape and the strict relations kind/id/key requirements were agreed with parent before tests. The v5-local sourceBasis is exactly `{sourceBasisKey}` and is not a replacement for any global/full source-basis contract; Runtime must reconstruct/compare the real basis. Historical family claims are v4/material-v3/response-v3 or v5/material-v4/response-v4. Reference files are exact safe single file names; publication references/pointers/digests are structurally validated, with actual bytes/schema/reference authority left to verified Context.

## Blockers

None for this structural subtask. Real dispatch remains gated by the separate exact recipe, authenticated Context and original budget.

## Exact next action

Parent: integrate the agreed typed CurrentPolicy into the authenticated current-target branch; update the owning current-record design with these exact structural contracts. Preserve old readers and original stable identity. Serial verification slot has been released.

## Resume checks

Check git status and parent coordination before touching production parser or starting compilation.

## Plan closeout destinations

- Durable decisions: owning business-view-derivation current-record section, maintained by parent
- Remaining issues: parent subplan/backlog
- Verification and output references: parent delivery record

Keep this handoff while the owning plan is active.
