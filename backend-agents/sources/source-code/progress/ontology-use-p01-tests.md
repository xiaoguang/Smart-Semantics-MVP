# Progress: ontology-use-p01-tests

- Status: IN_PROGRESS
- Agent role: TEST AUTHOR ONLY
- Model: Luna / xhigh
- Started: 2026-10-18
- Last updated: 2026-10-18
- Scope: Approved formal ontology-use P01 RED tests for original directory index and frontend coverage retention.
- Owning plan: docs/plans/evidence-ontology-use-first-implementation.md
- Approved inputs: Existing canonical install/reopen fixtures and current EntryEvidenceReader/OntologyMaterialAdapter APIs.
- Current branch/worktree: Shared worktree with pre-existing root and module changes; preserve all unrelated changes.

## Completed

- Read the nearest `AGENTS.md` and confirmed the test-only, fixture-only, no-build/no-test boundary.
- Located the existing real canonical ontology adapter fixture and verified it contains backend entries plus unmatched and additional frontend coverage records.

## Current state

- P01 tests are authored as RED assertions against `OntologyEvidenceCorpus.provenance()`.
- Production code, existing unrelated tests, docs, and root progress remain read-only.

## Changed files

- `progress/ontology-use-p01-tests.md` (this handoff)
- `src/test/java/org/sourceanalysis/app/artifact/EntryEvidenceCanonicalStoreContractTest.java`

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| Maven/build/test commands | NOT RUN | Explicitly prohibited for this agent; root owns serial RED execution. |
| Scope/diff review | COMPLETE | Only the allowed canonical-store test and this progress file were authored by this agent. |

## Decisions

- Reuse `EntryEvidenceCanonicalStoreContractTest` rather than fabricate packets or add a second fixture.
- Assert exact parsed index equality, ordered complete JSONL coverage retention, backend entry preservation, and defensive provenance mutation using the existing `provenance()` getter.
- The first RED assertion is expected at `provenance.has("entryDirectory")`; the current adapter only publishes basis/upstream/controls/step05Reference.
- No model, sub-agent, network, customer/JDT/SQL/frontend scan, production edit, or contract weakening.

## Blockers

- None currently.

## Exact next action

- Hand root the two exact test selections and expected RED assertions; root owns serial RED execution and production GREEN.

## Resume checks

- Confirm only the allowed test file and this progress file changed.
- Do not run Maven, compile, or tests; hand root the exact class/method selections and expected assertion failures.

## Plan closeout destinations

- Durable decisions: Owning P01 design/contract and root progress.
- Remaining issues: Root production implementation and serial verification.
- Verification and output references: This handoff and the changed test file.
