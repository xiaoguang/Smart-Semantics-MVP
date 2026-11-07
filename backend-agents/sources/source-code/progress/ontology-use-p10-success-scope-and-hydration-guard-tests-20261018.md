# Progress: P10 finite success scope and hydration-owner guard tests

- Status: COMPLETE
- Agent role: Luna/xhigh Fast, test-only
- Model: gpt-5.6-luna / xhigh Fast
- Started: 2026-10-18
- Last updated: 2026-10-18 (static handoff complete)
- Scope: Correct the finite P10 success helper's real selection and add the smallest
  directed hydration/material-preparation orphan-owner regression. No production,
  build, test execution, live model, network, customer, or JDT work.
- Owning plan: `docs/plans/evidence-ontology-use-first-implementation.md` (P10/P13 test handoff)
- Approved inputs: current root coordination inbox, `p10-corrected-fixture-and-proposal-red-v3`,
  P09/P10 test sources, and `p13-native-all-preparation-command.json` with its prepare log.
- Current branch/worktree: shared dirty worktree; unrelated changes preserved.

## Completed

- Confirmed the P10 corrected fixture reaches `GENERAL_LINK_PAIR_AMBIGUOUS` before the
  consumer assertions for all 21 consumer cases, while the P09 fault scenario remains 4/4.
- Confirmed the native P13 preparation receipt reaches the actual NPE in
  `OntologyEvidenceHydrator.methods` at `receivers.contains(candidateOwner)` when a saved
  candidate has no catalog type owner.
- Changed only test/progress scope: the default P09 fault path still uses every old pair;
  the finite success path now selects all existing singleton refs plus the actual
  `entry-peer/entry-third` unique-backend parent, derived from manifest `rootRole` counts.
- Added one direct hydration countercase by copying the existing fixture catalog and appending
  an orphan method candidate without adding a type, parser, constructor framework, or new fixture
  family. It requires original `COUNT_BODY` retention, no orphan call/materialization, and no
  invented call target.

## Current state

- The intended test REDs were not executed in this lane. Root owns compile and behavioral
  verification, including the General production correction and native preparation rerun.
- P10 does not claim positive program-metric coverage when the frozen fixture has no quantity
  output; the existing test guard remains unchanged.

## Changed files

- `src/test/java/org/sourceanalysis/app/analysis/interpretation/ontology/OntologyUsePersistenceP09Test.java`
- `src/test/java/org/sourceanalysis/app/analysis/interpretation/ontology/OntologyDirectedHydrationTest.java`
- `progress/ontology-use-p10-success-scope-and-hydration-guard-tests-20261018.md`

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| Source-scoped instructions and root inbox read | PASS | Current inbox was read before edits; its P03/P05 correction note is outside this assigned P09/P10/hydration scope. |
| Receipt/source inspection | PASS | P10: 21 failures at `GENERAL_LINK_PAIR_AMBIGUOUS`; P09 default: 4 passes; P13: prepare NPE at `OntologyEvidenceHydrator.java:174`. |
| Static whitespace/status/hash review | PASS | `git diff --check` and targeted trailing-whitespace scan passed; no build, compile, or test was run. |
| Build, test, Maven, JDT, live/model, network, customer execution | NOT RUN | Explicitly forbidden or root-owned. |

## Decisions

- Preserve `actualScenario`'s all-old-pair closure whenever `failFirstLocal` keeps the default
  P09 fault case. Only the success helper narrows its user selection.
- Derive the finite pair by actual frozen manifest local-task role counts and require the existing
  neutral fixture identity `entry-peer/entry-third`; do not mutate the manifest or discard failed
  outcomes.
- The orphan candidate has no owner and is not valid positive evidence. The regression checks
  that it cannot create a call link while the valid original method remains materialized.
- Generative model use: none. Non-routine capability inventory: none; repository-local test and
  progress edits only.

## Blockers

- Root must run the directly related isolated checks and record the expected pre-fix REDs; no
  production null guard or General-link fix is authorized in this lane.

## Exact next action

- Hand off these test changes to root for the serial bounded verification and Terra's smallest
  null-owner guard after the hydration RED is recorded.

## Handoff hashes

- `OntologyUsePersistenceP09Test.java`: `643aae271872778951b14eccfca400b40cec177a7bbf47c7a6a1b2aa92c09575`
- `OntologyDirectedHydrationTest.java`: `a3088722e5ff9253d900c9bd5be9f3c6994aa3fa92fd955f261e32e07891e296`

## Resume checks

- Re-read `.workspace/ontology-use-implementation-20261018/development/p10-success-scope-and-hydration-guard-tests/root-inbox.md` before every edit, verification command, and final handoff.
- Re-check targeted Git status and ensure no P03/P05/P10 production files changed.

## Plan closeout destinations

- Durable decisions: this progress handoff and the named P10/P13 verification receipts.
- Remaining issues: root-owned General-link production RED and Terra-owned null-owner guard.
- Verification and output references: `.workspace/ontology-use-implementation-20261018/verification/p10-corrected-fixture-and-proposal-red-v3-receipt.json` and `p13-native-all-preparation-command.json`.
