# Progress: ontology-use-p08-observed-fixture-repair-and-verify

- Status: IN_PROGRESS
- Agent role: Luna/xhigh fast, test owner
- Model: gpt-5.6-luna / xhigh / fast
- Started: 2026-10-19
- Last updated: 2026-10-19, after eighth isolated P08 run
- Scope: Existing P08 observed fixtures plus the two named P03/P05 mechanical assertions; no production, schema, prompt, network, live model, customer, JDT, Maven, or full-suite work
- Owning plan: `ontology-use-implementation-20261018`, P08 observed fixture repair and serial direct verification
- Approved inputs: `p08-observed-fixture-repair-and-verify/root-inbox.md`, P08/P03/P05 RED receipts, and `p03-p05-p08-current-stable-sources.json`
- Current branch/worktree: Shared dirty worktree; unrelated changes preserved

## Completed

- Read the source-scoped `AGENTS.md`, coordination inbox, dispatch brief, and exact P08/P03/P05 receipts.
- Confirmed the three P08 failures are fixture-data assumptions before the production boundary; confirmed one P03/P05 production RED remains intentionally outside this test-only lease.

## Current state

- Repaired the missing-source fixture with a complete P03 neutral backend and matching frozen Java/XML source support.
- Updated capacity selection to measure actual eligible reference/business-binding requests and routing selection to distinguish dispatch-blocking gaps from benign gaps.
- Updated the P03 exact-page assertion and P05 unresolved-pair assertion to use current frozen identities/codes.
- First isolated P08 run compiled and exercised all 13 tests: 12 passed; only routing selection remained blocked by an unrecognized non-benign gap.
- Second isolated P08 run remained source-clean with 11/13 passed; capacity had no oversized request in the actual projection-pair fixture and routing selected the wrong reference variant.
- Third isolated P08 run remained source-clean with 11/13 passed; the scoped fixture had no independent C, so capacity was returned to the original projection fixture; routing still reports a blocked exact GENERAL_LINK R.
- The fifth through seventh runs isolated routing to a real local-snapshot evidence problem: the selected page-local responses used the full projected body even though the frozen source map retains disjoint segments. The eighth run repaired those responses from actual retained segment text; all local prerequisites are now valid and the selected valid R is directly preparable.
- The eighth isolated P08 run compiled and exercised all 13 tests: 12 passed, with one remaining RED at `ONTOLOGY_USE_EXECUTION_IDENTITY_INVALID` during pair execution before any provider call. This is the first run that reaches the production route/identity boundary with a truthful routing fixture.
- The named P03 planner verification compiled and passed 19/19.
- The named P05 request-factory verification compiled and passed 24/25; the only RED is the pre-existing affected-local case, which still stops at `PAGE_OPERATION_SOURCE_LOCATOR_MISMATCH: U2` before the intended local-source gap boundary.

## Changed files

- `progress/ontology-use-p08-observed-fixture-repair-and-verify.md`
- `src/test/java/org/sourceanalysis/app/analysis/interpretation/ontology/OntologyUseExecutionP08Test.java`
- `src/test/java/org/sourceanalysis/app/analysis/interpretation/ontology/OntologyUseTaskPlannerTest.java`
- `src/test/java/org/sourceanalysis/app/analysis/interpretation/ontology/OntologyUseRequestFactoryTest.java`

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| Existing P08 receipt | RED, stable | 13 tests; 10 passed, 3 fixture failures; no source drift |
| Existing P03/P05 receipt | RED, stable | 41/44 passed; 2 stale assertions and 1 intentional production RED |
| First isolated P08 run | RED, stable | 13 tests; 12 passed; missing-source and capacity fixtures passed; routing valid-reference selector was too broad |
| Second isolated P08 run | RED, stable | 13 tests; 11 passed; capacity fixture lacked an eligible oversized R/B; routing selected a non-executable reference variant |
| Third isolated P08 run | RED, stable | 13 tests; 11 passed; scoped capacity fixture lacked independent C; routing exact GENERAL_LINK R remained blocked |
| Eighth isolated P08 run | RED, source-clean | 13 tests; 12 passed; routing reaches `ONTOLOGY_USE_EXECUTION_IDENTITY_INVALID` after valid local preparation; no provider call for the blocked task |
| Named P03 planner run | GREEN, source-clean | 19 tests; 19 passed |
| Named P05 request-factory run | RED, source-clean | 25 tests; 24 passed; one intentional production RED at `PAGE_OPERATION_SOURCE_LOCATOR_MISMATCH: U2` |

## Decisions

- Use the existing P03 `scopedSharedBackendFixture` entry as the backend source of truth; derive its Java/XML paths and text into the same frozen support map rather than inventing a body or clearing a gap.
- Let capacity choose the largest measured eligible R/B request and keep the independent computation selected; do not pad or mutate prepared requests.
- Assert routing through the actual prepared execution identity and actual blocked outcome, not a global task-list ordinal.
- Bind only routing-fixture local evidence to an actual retained projection segment (or the complete unprojected backend body), preserving the prepared source reference; do not synthesize a quote or alter source material.

## Blockers

- P08 routing still reproduces a production execution-identity RED after fixture repair; root owns the production decision/fix.

## Exact next action

- Hand off the isolated receipts and current source state to root; production fixes remain out of this lease.

## Resume checks

- Re-read the required root inbox before every edit, verification run, and final handoff.
- Use only the explicit Java 17 isolated helper and current stable extras; do not run Maven, full suite, IDE target writes, or customer/model/network/JDT paths.

## Plan closeout destinations

- Durable decisions: root coordination handoff and active ontology-use plan record.
- Remaining issues: this progress file until the lease handoff is complete.
- Verification and output references: targeted receipts under `.workspace/ontology-use-implementation-20261018/verification/`.
