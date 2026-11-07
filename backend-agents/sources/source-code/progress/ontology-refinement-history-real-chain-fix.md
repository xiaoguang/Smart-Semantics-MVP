# Progress: ontology refinement history real-chain fix

- Status: IN_PROGRESS
- Agent role: Terra/xhigh production continuation
- Scope: `OntologyRefinementHistory.java`, this progress handoff, and the active two-layer history contract only. No tests, runtime, Input, renderer, projection, source capture, Provider, or external execution changes.
- Owning plan: `docs/plans/evidence-ontology-two-layer-implementation.md`, T04 finite history replay.
- Approved inputs: frozen `history-manifest-v5.json`, existing actual refinement-input snapshot, existing prepared verified-source texts, and the root-owned History4 direct test/actual driver.
- Generative content/model calls: none.

## Completed

- Read the root coordination inbox, current production handoff, History4 test contract, and the actual v2 failure receipt.
- Confirmed the actual replay reaches all four frozen stages and fails only in per-member source-record reconstruction with `HISTORY_SOURCE_RECORD_AMBIGUOUS_OR_MISSING` after 686 verified source documents are opened.
- Retained the requested raw-artifact RED: the fourth History4 test observed the prior Base64 string instead of the original strict UTF-8 CRLF text.
- Implemented a once-per-load immutable source-record index from `input.records()` and a once-read input `sourceSelections` consistency check. The frozen input-index response path now selects a private candidate only by normalized path plus matching candidate/record SHA; a unique canonical record is used only where no private candidate exists. No name, recency, or source-kind preference is used.
- Preserved a source-facet member failure as a bounded issue with task/category/path/candidate fingerprints, while retaining its owning object and independent facets. Record/key SHA disagreement remains fatal.
- Made `ADD_RECORD` accept a missing or JSON-null `before` only when its target is absent, and retained strict rejection of a non-null prior image.
- Replaced raw-artifact Base64 storage with strict UTF-8 decode plus byte-for-byte round-trip verification.
- Applied the root-approved v5 explicit `DOCUMENT_DETAIL` decisions only after exact object identity/existingRef, verified witness, relation-card/connection-field checks; raw object fields stay intact. Raw scopes are retained under `metadata.historyReadingScopes`, while the finite projection exposes only `key`, `name`, `objectRefs`, and `recordKeys`.

## Current state

- History4 is green. The only remaining verification is the root-owned serialized actual v5 replay and its output diagnostics. The first launch compiled the private actual driver but waited behind the existing heavy-verification lease; it produced no output and no catalog before this task's 30-second command window ended.

## Changed files

- `src/main/java/org/sourceanalysis/app/analysis/knowledge/OntologyRefinementHistory.java`
- `docs/modules/evidence-ontology/README.md` (§5.1.4)
- `progress/ontology-refinement-history-real-chain-fix.md`

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| `serial_verify.py run_refinement_checks.py t04-history-raw-text-red …OntologyRefinementHistoryTest` | expected RED | 4 tests: 3 pass; the new raw test receives Base64 instead of strict UTF-8 text. Receipt: `verification/t04-history-raw-text-red/results.json`. |
| `serial_verify.py run_refinement_checks.py t04-history-real-chain-green-1 …OntologyRefinementHistoryTest` | GREEN | 4/4 pass. Receipt: `verification/t04-history-real-chain-green-1/results.json`. |
| serialized `ReadActualRefinementHistory` against `history-manifest-v5.json` | waiting for existing lease | Driver compiled under `verification/history-actual-v5/`; no replay output was started or written. |

## Decisions

- No global memory redesign: the repair is limited to a once-per-load immutable source-record/selection index.
- No implicit source preference and no hard-coded task IDs or paths.
- A `DOCUMENT_DETAIL` change must come solely from a frozen decision with exact preimage identities, witness-backed connection data, and (when named) verified relation-card endpoints; it cannot be inferred from object names or table-like content.

## Blockers

- The serialized actual replay must wait for the active root heavy-verification lease. This is coordination, not a production failure; no retry loop was started.

## Exact next action

- Re-read the inbox, acquire the existing serial guard once it is available, run the actual v5 frozen replay, and report its stage/object/facet/layout/scope diagnostics without modifying runtime or test code.

## Resume checks

- Re-read `.workspace/ontology-two-layer-implementation-20261023/development/t04-history-real-chain-fix/root-inbox.md` before each edit, verification, and final handoff.
- Check `git status --short` and preserve unrelated in-progress changes.

## Plan closeout destinations

- Durable decisions: `docs/modules/evidence-ontology/README.md` §5.1.4.
- Remaining issues: root plan handoff/verification receipts.
- Verification and output references: `verification/t04-history-raw-text-red/`, `verification/t04-history-real-chain-green-1/`, and pending `verification/history-actual-v5/`.
