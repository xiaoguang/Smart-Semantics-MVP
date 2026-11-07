# Progress: ontology-use-p08-api-red-and-validator-test-followup

- Status: IN_PROGRESS — STAGED_P08_API_RED_READY
- Agent role: Luna/xhigh fast, test owner
- Model: gpt-5.6-luna / xhigh / fast
- Started: 2026-10-18
- Last updated: 2026-10-18, after the first leased P06/P07 verification and archival-C selector correction
- Scope: Directly changed P06/P07/P08 tests and finite fixtures only; no production, schema, prompt, shared-contract, or unrelated test changes
- Owning plan: `ontology-use-implementation-20261018`, P08 clean API RED plus P06/P07 validator followup
- Approved inputs: Root coordination inbox, dispatch brief, current P08 API-red receipt, prior P06/P07 stabilization progress and direct validator receipts
- Current branch/worktree: Shared source-code worktree; unrelated root/Terra changes preserved

## Completed

- Read `AGENTS.md`, the root inbox, dispatch brief, current P08/P06/P07 receipts, and the prior P06/P08 stabilization handoff.
- Confirmed the initial lease permits only P08 test-only Java 17 compilation; no main compile, runtime, P06/P07 tests, JShell, Node, source capture, customer build, or live Provider call is authorized yet.
- Confirmed the existing P08 receipt is `P08_TEST_API_COMPILE_ONLY`, production main was not compiled, and the test source was stable.
- Created the required progress file before source edits.
- Changed exactly 26 `OntologyTaskPlannerTest.profile()` calls in `OntologyUseExecutionP08Test.java` to the existing `OntologyUseTaskPlannerTest.profile()` helper. No old helper calls remain; the edited test hash is `5571b9f775fa6695e15534d4c7d1e277cc81a7d7`.
- Ran the single granted P08 test-only Java 17 compile with argv assembled by Python from the exact verification classpath. The source SHA-256 was `1732a7d8bd727be1c88952729cd301bf6faa7caa73d7113f3625880363e14be6`; exit code was 1 with exactly 70 diagnostics.
- Classified the compile as `API_RED_ONLY`: zero mechanical errors remain; all 70 diagnostics are the expected missing P08 API (`OntologyUseRoundResultSet`, `OntologyUseJobOutcome`, `executeUses`, `PreparedOntologyUseRequest.executionIdentity()`, the seven-argument provider binding constructor, and the six-argument prepared-request constructor). No test behavior ran and no production alias/stub was added.
- Received `ROOT_P06_P07_VERIFY_LEASE`; P08 API-red work is closed and no further P08 javac is authorized.
- Corrected `businessBindingPrepared()` to select the BUSINESS_BINDING task whose declared dependency list contains the actual archived computation task from `archivedComputationFixture()`. This preserves the actual archival C dependency and the existing recursive P06 snapshot construction; no synthetic calls, transforms, flags, or alternate preparation path were added. Current fixture Git hash is `f0f4a3b5b6c8ad7ac03c88a3c09fd54d22c4370b`.
- The first leased helper compiled main/test sources successfully and ran 56 tests: P06 16 tests with 1 intended production RED, P07 10 fixture-selection failures, T06 16 passed, and T07 14 passed. The fixture failure showed the generic first computation was not archival C; the selector is now narrowed by `backendScopes[].entryId == entry-current`.

## Current state

- P08 now has 26 `OntologyUseTaskPlannerTest.profile()` calls and zero `OntologyTaskPlannerTest.profile()` calls.
- The remaining P08 compile failures are expected missing approved APIs: use outcome/result set, execution, execution identity getter, seven-argument binding, and six-argument prepared request.
- P08 handoff marker is `STAGED_P08_API_RED_READY`; root may start Terra P08 production work.
- P06/P07 verification lease is active for the named direct classes; root owns any production failure response.
- Current P06/P07 source verification hashes from the first lease are preserved in `verification/p06-p07-current-green-v1-receipt.json`; production hashes were unchanged and `sourceChangedDuringVerification` was empty.
- P06/P07 stabilization remains gated on the root-issued `ROOT_P06_P07_VERIFY_LEASE`; no validator verification has been run in this task.
- Production-content generation: none. Model/source/customer calls: none.

## Changed files

- `progress/ontology-use-p08-api-red-and-validator-test-followup.md` — this handoff

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| Existing `verification/p08-api-red-v1-receipt.json` compile | RED, stable | 96 errors: 26 mechanical profile-helper references and 70 intended new-API errors; production main not compiled |
| Existing P06/P07 direct receipts | Historical RED/readiness only | P06 condition gate RED; P07 fixture/behavior REDs remain unresolved; no current lease |
| Static P08 helper count | PASS | old helper count 0; new helper count 26 |
| Exact P08 test-only javac after correction | API_RED_ONLY | exit 1; 70 expected new-API diagnostics; source SHA-256 `1732a7d8bd727be1c88952729cd301bf6faa7caa73d7113f3625880363e14be6`; no behavior run |
| Leased helper `p06-p07-current-green-v1` | RED, classified | main/test compile PASS; P06 16/15 pass with one production RED; P07 10/10 fixture selection failures; T06 16/16 and T07 14/14 pass; production hashes stable |

## Decisions

- Correct only the 26 P08 test helper references before the granted P08 test-only compile.
- Preserve the intended API RED and do not add production aliases, test stubs, or future types.
- Reuse the existing archived computation fixture and actual typed source-role/value enums if later P06/P07 fixture correction is required; do not invent snapshot booleans, missing calls, or transforms.

## Blockers

- P06/P07 verification is blocked until the root inbox grants `ROOT_P06_P07_VERIFY_LEASE`.
- P08 production implementation is root/Terra-owned and must not be modified here.

## Exact next action

- Rerun only the affected `OntologyUseRecordValidationP07Test` through the authorized helper; if its fixture now reaches behavior, preserve any production RED and do not weaken assertions. Then update the exact receipt/source hashes and stop unless the inbox grants further named verification.

## Resume checks

- Before every edit, verification command, and final handoff, reread the root inbox.
- Use only the explicit Java 17 executable and exact `verification/test-classpath.txt`; pass argv without nested shell quoting and never run JShell or all-Maven-jars compilation.
- Wait for `ROOT_P06_P07_VERIFY_LEASE` before the four direct P06/P07 validator tests.

## Plan closeout destinations

- Durable decisions: root coordination handoff and the active ontology-use plan records.
- Remaining issues: this progress file until P08 and the leased P06/P07 handoff are complete.
- Verification and output references: targeted receipts under `.workspace/ontology-use-implementation-20261018/verification/`.
