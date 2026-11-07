# Progress: source-first-remediation-test-red

- Status: COMPLETE
- Agent role: test author
- Model: Luna / xhigh
- Started: 2026-10-17
- Last updated: 2026-10-17
- Scope: RED tests for the private R0–R2 source-first remediation adapter only
- Owning plan: approved source-first remediation R0–R2
- Approved inputs: frozen E116 prepared source outcome and technical evidence; exact source-first input/response contracts; supplement §6/§10/§13; immutable 2026-10-16 private helpers
- Current branch/worktree: shared workspace; no implementation target exists yet

## Completed

- Read the scoped backend and source-code instructions.
- Read `source-first-input-contract.md`, `source-first-response-contract.md`, and supplement sections 6, 10, and 13.
- Read the private `prepare.py`, `schema_adapter.py`, and `check_result.py` helpers without modifying or invoking them.
- Frozen the private API under test:
  - `project_input(packet, evidence, source_map, frozen_root) -> (input_v2, receipt)`
  - `make_schema(saved_schema, packet_v2, prior_results=None) -> schema_v3`
  - `validate_result(packet_v2, result, schema_v3, prior_results=None) -> {valid: bool, errors: list}`
  - `build_request(packet, schema, instructions) -> {requestText, requestBytes, requestCharacters, schemaCompactBytes, totalInputBytes, ready, missingReadingItemRefs}`
  - `prepare(entry_id, output_dir)` writes exactly the six private immutable artifacts named by the task.
- Added the scoped unittest RED suite at `.workspace/source-first-remediation-20261017/test_adapter.py`.

## Current state

The tests load the target module at runtime so absent module/API failures are
assertions rather than import errors.  They use the saved E116 prepared
snapshot as input, build response fixtures only after obtaining the v3 Schema,
and keep fixture business answers out of prepared input.

The test contract treats `readingItems` as ten exact keys and
`readingItemResults` as nine exact keys.  Pair prior results are frozen as a
`{"LEFT": full_v3_result, "RIGHT": full_v3_result}` mapping; the pair request
must retain both complete results and typed current/prior namespaces.  Request
metrics are UTF-8 bytes: `totalInputBytes = requestBytes +
schemaCompactBytes`.

## Changed files

- `.workspace/source-first-remediation-20261017/test_adapter.py`
- `progress/source-first-remediation-test-red.md`
- `.workspace/source-first-remediation-20261017/red-tests.log` (requested test output)

No adapter implementation, old experiment, formal production file, fixture
answer, source snapshot, or generated artifact was changed.

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| `python3 -m unittest discover -s .workspace/source-first-remediation-20261017 -p test_adapter.py -v > .workspace/source-first-remediation-20261017/red-tests.log 2>&1` | RED (exit 1) | `Ran 26 tests`; all 26 failed with assertion `RED: missing private adapter module: .workspace/source-first-remediation-20261017/adapter.py` from `load_adapter`, not import errors. |

## Decisions

- No model call, network access, scanner, build, full test suite, customer
  command, or old helper invocation is permitted in this task.
- No AJV or new dependency is used.  Schema shape and the adapter's own
  deterministic result checker are the test boundary.
- The suite deliberately checks the saved `PurchaseApplyModal.vue` candidate
  whose source page context list is empty, the two saved PurchaseOrder source
  selector observations, and the exact `this.model.id` FALSE/TRUE branches.
- A valid minimal response is synthesized from the installed/saved Schema
  shape only after `make_schema`; prepared input is never populated from the
  saved failed response.

## Blockers

The private implementation target `.workspace/source-first-remediation-20261017/adapter.py`
is intentionally absent for RED.  The requested command failed as expected
with 26 assertion failures naming the missing adapter path; no GREEN claim is
allowed.  The first attempted run was corrected before the final RED run: its
fixture-root lookup used the wrong parent and collected zero tests; the final
run used the fixed immutable E116 path and reached the intended adapter RED.

## Exact next action

The requested unittest discovery command has run once after the fixture-root
correction.  Preserve the 26-test RED output and stop; do not implement,
weaken, or rerun broader verification.

## Resume checks

- Confirm only the scoped test/progress files plus the requested red log
  changed.
- Confirm `adapter.py` remains unimplemented and no legacy probe file changed.
- Report RED only; do not implement, weaken, or rerun broader verification.

## Plan closeout destinations

- Durable decisions: owning source-first remediation plan/design.
- Remaining issues: private adapter implementation task.
- Verification and output references: `.workspace/source-first-remediation-20261017/red-tests.log`.
