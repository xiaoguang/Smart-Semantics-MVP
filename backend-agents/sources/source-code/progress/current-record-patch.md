# Progress: current-record PATCH projection

- Status: COMPLETE
- Agent role: bounded pure current PATCH projection and direct tests
- Model: inherited GPT-6
- Started: 2026-11-01
- Last updated: 2026-11-02
- Scope: new OntologyCurrentRecordPatch.java, new OntologyCurrentRecordPatchTest.java, this handoff only
- Owning plan: docs/plans/evidence-ontology-current-record-correction-subplan.md
- Approved inputs: parent's bounded projection assignment, agreed v5 policy and v4 material/response contract
- Current branch/worktree: shared dirty worktree; new assigned paths absent before edits; unrelated changes retained

## Completed

Checked assigned paths before edits and read the actual old v8 protected-patch projection, source resolver, connection normalizer and current-v4 material factory. Wrote six focused cases against the complete current material fixture and observed all six fail at the missing projector class. Added the bounded pure projector only after that RED.

## Current state

Parent's independent review identified one bounded gap: endpoint changes could invalidate retained direct connection slots when directions are absent/null, because only replacements were checked. Three focused tests reproduced it (two expected-rejection failures, one unrelated-role control passed). The minimal correction inspects before.connections by originalIndex, exempts explicitly replaced/deleted slots, and rejects a retained slot only when its original holderRef/targetRef matched the old direct endpoint pair and conflicts with the new pair. Noneditable fieldConnections receive the same original-direct check. Other roles/multihop slots stay exact; no sibling is rewritten or deleted automatically. All nine direct tests (original six plus new three) passed. Serial slot released to parent.

## Changed files

- progress/current-record-patch.md
- src/main/java/org/sourceanalysis/app/analysis/knowledge/OntologyCurrentRecordPatch.java
- src/test/java/org/sourceanalysis/app/analysis/knowledge/OntologyCurrentRecordPatchTest.java

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| git status --short -- assigned paths | inspected | no assigned files pre-existed |
| Java17 run-patch-tests.py red | intended RED | compile exit 0; six tests fail at absent OntologyCurrentRecordPatch class |
| Java17 run-patch-tests.py green | passed | compile exit 0; six tests passed, no skips/failures |
| Java17 run-patch-tests.py retained-red, selected three cases | intended RED | compile exit 0; stale direct sibling and fieldConnections failures reproduced, unrelated-role control passed |
| Java17 run-patch-tests.py retained-green, all direct cases | passed | compile exit 0; nine tests passed, no skips/failures; includes deletion-index displacement and unrelated-role controls |
| assigned Java whitespace check | clean | no trailing whitespace; exact source SHA receipt saved |

Private logs/receipts/runner are retained in `.workspace/ontology-current-record-correction-implementation-20261101/patch/`: `red-{compile,junit}.log`, `red-result.json`, `green-{compile,junit}.log`, `green-result.json`, and `source-verification.json`. Reusable classes are in `patch/green`; full classpath is `patch/green-classpath.txt`. Schema validation emits the existing SLF4J no-provider warning; all assertions pass.

Latest corrected classes are in `patch/retained-green`; use `patch/retained-green-classpath.txt`. Review-correction evidence is `retained-{red,green}-{compile,junit}.log`, corresponding result JSON files, `retained-connection-before.java`, `retained-connection.diff`, and `retained-source-verification.json`. This correction does not change schema, source verification, data authority or global connection semantics.

## Decisions

`project(CurrentPolicy,ObjectNode,VerifiedSourceTextSet)` produces defensive `Result(after,sourceReceipts,changedFields)` claims only. It reuses v4 actual schema/source preflight and existing source resolver/connection normalizer/lock comparison. Full currentEditBefore is the only content baseline. Preserve original support/sourceReview/status/current endpoints and untouched siblings unless an explicitly allowed endpoint field changes coherently. Source receipts remain separate; no source-review upgrade, authority, reservation, dispatch or adoption. Business/model calls: none.

## Blockers

None for this pure projection unit or the bounded retained-direct correction. Parent owns integrated source/current/history authority and adoption checks.

## Exact next action

Parent: use the retained-green projector classes for integrated review/reopen checks and update the owning current-record design with the retained original-direct consistency rule. No broader dataflow or role inference is added; no further scope planned here.

## Resume checks

Check parent slot ownership and current production source before any compile/implementation.

## Plan closeout destinations

- Durable decisions: owning current-record design, maintained by parent
- Remaining issues: parent subplan/backlog
- Verification and output references: parent delivery record

Keep this handoff while the owning plan remains active.
