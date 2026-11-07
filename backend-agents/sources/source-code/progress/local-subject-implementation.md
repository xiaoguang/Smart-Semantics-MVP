# Progress: local-subject-implementation

- Status: COMPLETE
- Agent role: production implementation
- Model: gpt-5.6-terra/xhigh
- Started: 2026-10-17
- Last updated: 2026-10-17
- Scope: Private E116 local-subject adapter and this handoff only.
- Owning plan: `docs/modules/evidence-ontology/local-subject-ontology-experiment-20261017.md`
- Approved inputs: Frozen `test_local_adapter.py`, source-owned neutral helper, and the approved local-subject design/prompt documents. No model, network, customer build, or orchestration execution.
- Current branch/worktree: Existing dirty worktree; unrelated changes preserved.

## Completed

- Read the source-scoped instructions, approved experiment design, prompt contract, test lock, and frozen test.
- Verified the current frozen test SHA-256 is `c6070397758c7d000dedfe40f35a27f57bb65f10cef5b023650d3dfc86192019`; its updated lock records the intended missing-target RED and neutral fixture sanity. An earlier locked test revision changed externally during this task and was superseded before final verification.
- Implemented the private Stage A observation wire, deterministic candidate ledger, Stage B wrapper/ledger checks, and exact raw save/reopen behavior.
- Reused the frozen source-owned preparation, strict parser, old response validation, and unchanged old projection.

## Current state

- The requested private adapter is complete and the frozen targeted suite is green.

## Changed files

- `progress/local-subject-implementation.md`
- `.workspace/local-subject-ontology-20261017/local_adapter.py`

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| `sha256sum .workspace/local-subject-ontology-20261017/test_local_adapter.py` | PASS | Matches current frozen test lock SHA-256. |
| `python3 -m unittest discover -s .workspace/local-subject-ontology-20261017 -p test_local_adapter.py -v` | PASS | Current frozen revision: 12 tests passed in 31.340s, serially. |

## Decisions

- Reuse the old prepared packet, schema validation, strict JSON parsing, and old projection without mutating the old response.
- Keep only the requested private experiment files in scope.
- Stage B hoists old `$defs` and embeds the old response grammar without nested `$id`, `$schema`, or `$defs`; old validation still receives the original old schema.

## Blockers

- None.

## Exact next action

- Root review and its separately scoped E116 run, if authorized.

## Resume checks

- Recheck the frozen targeted test hash and run only its specified serial unittest command.

## Plan closeout destinations

- Durable decisions: owned by the existing local-subject experiment design.
- Remaining issues: report to root if the frozen contract exposes one.
- Verification and output references: this handoff and the targeted test command.
