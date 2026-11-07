# Progress: scene-bound stage tests

- Status: COMPLETE
- Agent role: test author
- Model: gpt-5.6-luna / xhigh
- Started: 2026-10-17
- Last updated: 2026-10-17
- Scope: Author the bounded RED tests for the private two-stage scene-bound ontology adapter.
- Owning plan: scene-bound-ontology-experiment-20261017
- Approved inputs: scene-bound-stage-contract-20261017.md; scene-bound-ontology-experiment-20261017.md; source-owned-facts-baseline-20261017.md; neutral source-owned-facts fixture and old-owned adapter.
- Current branch/worktree: existing worktree; unrelated changes preserved.

## Completed

- Read the source-scoped module instructions and the authoritative stage contract, experiment design, and baseline.
- Confirmed the target `stage_adapter.py` is intentionally absent.
- Confirmed the neutral `_case(adapter)` helper and old-owned adapter are available for reuse.
- Added `.workspace/scene-bound-ontology-20261017/test_stage_adapter.py` with 13 focused RED tests.

## Current state

- The test module is written; `stage_adapter.py` remains intentionally absent.
- No implementation, model call, source capture, network access, customer build, or full suite is in scope.

## Changed files

- `progress/scene-stage-tests.md` (this handoff)
- `.workspace/scene-bound-ontology-20261017/test_stage_adapter.py`

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| Read module instructions and authoritative documents | PASS | Contract and fixture boundaries understood |
| Inspect neutral fixture and old-owned adapter | PASS | `_case(adapter)` and old schema/validator available |
| Author focused stage tests | PASS | 13 tests; importlib target seam; neutral-only fixtures |
| `PYTHONDONTWRITEBYTECODE=1 python -m unittest discover -s .workspace/scene-bound-ontology-20261017 -p 'test_stage_adapter.py' -v` | EXPECTED RED | 13 collected, 13 explicit failures because `stage_adapter.py` is absent |

## Decisions

- Tests load `stage_adapter.py` through `importlib` and assert the intended RED when it is absent or its declared functions are missing.
- Fixtures use neutral source bodies, generated neutral old-owned responses, and the actual old schema; no business answer or HTML is embedded.
- Only `test_stage_adapter.py` and this progress file may be changed for this task.
- The test set contains 13 focused tests and runs serially.

## Blockers

- The intended implementation target is absent; this is the expected RED handoff for Terra.

## Exact next action

- Hand off the frozen test contract to Terra; do not add `stage_adapter.py` in this task.

## Resume checks

- Recheck that `stage_adapter.py` remains absent before implementation.
- Recheck `git status --short` and verify no files outside the assigned test/progress paths changed by this task.

## Plan closeout destinations

- Durable decisions: scene-bound stage contract/design documents.
- Remaining issues: Terra implementation handoff and any RED diagnostics.
- Verification and output references: this progress file and the focused test command result.
