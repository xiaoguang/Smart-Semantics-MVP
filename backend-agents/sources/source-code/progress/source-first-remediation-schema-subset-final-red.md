# Progress: source-first remediation schema subset final RED

- Status: COMPLETE
- Agent role: Luna/xhigh test author
- Model: Luna/xhigh
- Started: 2026-10-17
- Last updated: 2026-10-17
- Scope: Final Provider RED refinement for the frozen E116 Schema subset; no adapter or formal implementation changes.
- Owning plan: source-first remediation Provider Schema contract refinement
- Approved inputs: frozen E116-r1 packet/instructions/rejected Schema, current five-test Provider RED contract, archived v1 artifacts, and source-first-response-contract.md section 4.
- Current branch/worktree: shared source-code worktree; preserve unrelated existing progress changes.

## Completed

- Read the source-scoped AGENTS.md and the approved section 4 contract.
- Confirmed current and archived Provider test files are byte-identical before refinement.
- Confirmed the current generated Schema still has `properties.ontology.items` and `$defs.priorTaskScopedRef: {"not": {}}`.

## Current state

The final RED contract must retain the existing five tests, add exactly one bounded
Provider-subset test, and remove only the dead `ontology` fixture lookup line from
`test_adapter.py`. The archived v1 tests, log, lock, and v2 contract lock are
read-only comparison artifacts.

The archived Provider v1 test/log/lock and archived v2 contract lock remain
untouched. The fixture diff is exactly one deleted line: the overwritten
`schema_sample(schema, array_item_schema(schema, "ontology"), task_ref)` lookup.

The five existing schema tests remain present. The comparison helper now restores
the captured `ontology.items` and `priorTaskScopedRef: {"not": {}}` nodes before
scalar restoration, while the future-positive lexical copy removes that object
node and uses `{"type": "null"}`. One sixth test checks the named unsupported
keywords/object-only items, send readiness, AJV acceptance of the existing
one-item closed graph, and both root-array `maxItems: 0` constraints.

After the first six-failure run, the shared ignored `adapter.py` changed outside
this task (mtime 03:01:04) and now already contains the typed-ref, null-prior,
and `anyOf` repairs. It was not edited here. The final rerun therefore records
the actual state: five tests pass, the pre-existing operand `anyOf` test fails,
and the new Provider-subset test passes.

## Changed files

- `.workspace/source-first-remediation-20261017/test_adapter.py`: deleted only the overwritten `ontology` array-item fixture assignment.
- `.workspace/source-first-remediation-20261017/test_adapter_schema_compatibility.py`: added only the two allowed comparison-copy changes and one Provider-subset RED test.
- `.workspace/source-first-remediation-20261017/schema-provider-final-red-tests.log`: saved the requested targeted run.
- `.workspace/source-first-remediation-20261017/schema-provider-final-test-lock.json`: final Provider RED lock.
- `.workspace/source-first-remediation-20261017/test-contract-lock-v3.json`: final four-test-file contract lock with v2 lineage.

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| `diff -u schema-provider-contract-v1-archive/test_adapter.py test_adapter.py` | PASS | No difference before the requested one-line fixture deletion. |
| `diff -u schema-provider-contract-v1-archive/test_adapter.py test_adapter.py` | PASS | Current diff is exactly one deleted dead assignment. |
| `python3 -m unittest discover -s .workspace/source-first-remediation-20261017 -p test_adapter_schema_compatibility.py -v` | Actual final result | 6 discovered, 1 assertion failure, 0 errors, exit code 1; five existing tests and the new Provider-subset test pass. The remaining failure is the pre-existing operand `oneOf` versus `anyOf` repair. |

## Decisions

- The comparison helper restores the two newly allowed legacy nodes from the frozen rejected Schema before scalar-type restoration.
- The positive AJV case uses the existing one-item packet and `closed_graph_response` against a future-compatible comparison copy with object-only `items` removed and the prior placeholder changed to `type: null`.
- `build_request` remains a seven-key contract; no adapter diagnostic field or production change was added.
- No adapter/formal code, frozen input, prompt, old lock, model, subagent, network, or full-suite command was used. The later adapter drift was external to this task and preserved.

## Blockers

None.

## Exact next action

No further task-scoped action; the final locks contain the final test hashes and
the archived-v2 lineage.

## Resume checks

- Verify the fixture diff against `schema-provider-contract-v1-archive/test_adapter.py` is exactly one deleted line.
- Final run has six discovered tests, one assertion failure, zero errors; the actual outcome is recorded rather than the earlier six-failure baseline.
- Final locks record the four test-file hashes, final log hash, fixture-only v2-to-v3 change, and archived v2.

## Plan closeout destinations

- Durable decisions: owning Provider Schema contract/design records.
- Remaining issues: Terra adapter repair for the named Provider subset.
- Verification and output references: final log and v3 locks in the scoped workspace directory.
