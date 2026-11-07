# Source-first remediation: schema tag fixture correction

- Status: COMPLETE
- Agent role: test author
- Model: Luna / xhigh
- Started: 2026-10-17
- Last updated: 2026-10-17
- Scope: Correct the private schema-compatibility fixture expectation only.
- Owning plan: source-first remediation
- Approved inputs: frozen private adapter test fixture, existing six-test contract/archive, and the user-approved explicit scalar-type correction.
- Current branch/worktree: shared dirty workspace; unrelated changes are preserved.

## Completed

- Read the source-scoped instructions and confirmed no adapter, production, frozen-input, prompt, model, network, or broader-test work is in scope.
- Confirmed `original_branches` must remain unchanged for the AJV `oneOf`/`anyOf` behavior checks.

## Current state

The one failing direct test compared generated branches with the captured original branches, while the separate type contract requires each `properties.kind` enum node to declare `type: string`. The test now compares against a deep copy with only those four scalar type fields added; the captured original remains the AJV `oneOf` source. The isolated run is green.

The v4 contract and provider-fixture locks parse as JSON. The archived/current v3 and provider-final locks compare byte-for-byte unchanged. The code diff is exactly three additions replacing one equality assertion.

## Changed files

- `progress/source-first-remediation-schema-tag-fixture.md`
- `.workspace/source-first-remediation-20261017/test_adapter_schema_compatibility.py` (single equality-fixture edit complete)
- `schema-tag-fixture-green.log` (requested isolated test output)
- `.workspace/source-first-remediation-20261017/test-contract-lock-v4.json`
- `.workspace/source-first-remediation-20261017/schema-provider-final-test-lock-v4.json`

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| `python3 -m unittest discover -s .workspace/source-first-remediation-20261017 -p test_adapter_schema_compatibility.py -v > schema-tag-fixture-green.log 2>&1` | PASS | `Ran 6 tests`; `OK`; 6 passed, 0 failures, 0 errors. |
| `jq empty .workspace/source-first-remediation-20261017/test-contract-lock-v4.json .workspace/source-first-remediation-20261017/schema-provider-final-test-lock-v4.json` | PASS | Both v4 locks parse; old lock/archive comparisons are unchanged. |

## Decisions

- Keep the captured `original_branches` unchanged.
- Add no supported values, no exclusivity weakening, and no adapter/production changes.
- Preserve all assertions and valid/invalid operand cases.
- No generative-model invocation is planned (`none`).

## Blockers

None.

## Exact next action

Stop after handing off the isolated six-test green result; no further test or implementation work is authorized in this task.

## Resume checks

- Verify the test diff contains only the expected deep-copy/type-field comparison change.
- Verify the original branch fixture is not mutated and old locks remain unchanged.
- Verify the requested log reports six passing tests and zero failures/errors.
- Verify no full 47-test command, adapter edit, or production edit was run.

## Plan closeout destinations

- Durable decisions: owning source-first remediation plan.
- Remaining issues: none in this fixture correction.
- Verification and output references: `schema-tag-fixture-green.log`, `test-contract-lock-v4.json`, and `schema-provider-final-test-lock-v4.json`.
