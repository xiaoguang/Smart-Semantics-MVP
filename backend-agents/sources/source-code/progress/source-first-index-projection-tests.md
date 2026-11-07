# Progress: source-first-index-projection-tests

- Status: COMPLETE
- Agent role: Luna/xhigh test author
- Model: gpt-5.6-luna/xhigh
- Started: 2026-10-17
- Last updated: 2026-10-17
- Scope: Direct RED tests for the response-v5 source-first index projection seam.
- Owning plan: User-authorized source-first index-projection correction.
- Approved inputs: Frozen response-v5/prepared-v5-a1/E116/logical-reading-packet.json; source-first-index-projection-correction.md; row_transport.py; adapter.py grouped-row encoder.
- Current branch/worktree: shared workspace; unrelated changes preserved.

## Completed

- Read the root, backend, and source-scoped AGENTS instructions.
- Read the authoritative projection correction and inspected the frozen row codecs.
- Confirmed response-v5/index_projection.py and the new direct test/lock files are absent.
- Confirmed the frozen E116 fixture contains 100 empty-subject navigation gaps.

## Current state

- The owned test, test lock, and this progress file are complete.
- The absent implementation uses a documented deep-copy identity baseline inside the tests; final RED reports contract assertions rather than import, syntax, or fixture errors.
- No production/private implementation, source scan, network, business call, dependency install, model call, or full suite was used.

## Changed files

- `.workspace/source-first-remediation-20261017/response-v5/test_index_projection.py`
- `.workspace/source-first-remediation-20261017/response-v5/index-projection-test-lock.json`
- `.workspace/source-first-remediation-20261017/progress/source-first-index-projection-tests.md`

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| `python3 -m unittest -v test_index_projection.py` from `response-v5` | RED | Final run: exit 1, 7 tests, 7 failures, 0 errors. The lock records the bounded log and hashes. |
| `jq -e . index-projection-test-lock.json` | PASS | Owned lock is valid JSON. |

## Decisions

- No generative model or product-content generation: none planned.
- Tests use only finite neutral packets and the frozen E116 packet.
- Tests load `adapter._encode_lossless_grouped_rows` and `row_transport._decode_table` as existing codec helpers; they do not import historical unittest cases.
- If `index_projection.py` is absent, tests use only a documented deep-copy identity baseline. If it exists, the tests require its real callable `project_packet`.

## Blockers

- The production seam `response-v5/index_projection.py` is absent. This is the intended implementation handoff, not a test-authoring failure.

## Exact next action

Implement the thin production seam under its separately assigned scope, then rerun only this direct module; the actual E116 receipt must supply measured input/output bytes and shrink the model view.

## Resume checks

- Verify the implementation seam remains unmodified and the three owned paths are the only intended changes.
- Re-run only the direct module if the user explicitly requests a rerun after a test-authoring correction.

## Plan closeout destinations

- Durable decisions: projection correction design and implementation-owned records.
- Remaining issues: implementation findings reported by the RED suite.
- Verification and output references: this progress file and `response-v5/index-projection-test-lock.json`.
