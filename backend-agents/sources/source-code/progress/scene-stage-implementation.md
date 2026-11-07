# Progress: scene-stage-implementation

- Status: BLOCKED
- Agent role: production implementation
- Model: Terra / xhigh
- Started: 2026-10-17
- Last updated: 2026-10-17
- Scope: Private two-stage scene-bound ontology adapter only.
- Owning plan: `docs/modules/evidence-ontology/scene-bound-stage-contract-20261017.md`
- Approved inputs: Frozen neutral adapter tests, existing private owned-facts adapter, and approved stage contract/prompt documents. No generative model, network, source scan, package installation, customer build, or broad suite.
- Current branch/worktree: Existing dirty worktree preserved; only the two assigned paths will change.

## Completed

- Read the source-code module instructions, approved stage contract, experiment design, prompt contract, frozen test lock/fixture, and owned-facts adapter seam.
- Implemented all eight private adapter functions, including independent A validation, immutable entity binding freeze, B schema narrowing, program-owned derived old-wire validation view, and exact raw save/reopen.
- Ran the requested serial adapter test command twice. The second run passed 11 of 13 tests; all adapter-driven behavior tests passed.

## Current state

- Implementation is complete within scope. Verification is blocked by two frozen-test helper errors that occur before either adapter validator is invoked: the helper calls `case["v5"]._ajv_validate`, while the freshly loaded immutable V5 adapter exposes the function at `case["v5"].V4.BASE._ajv_validate` only. Correcting that needs a frozen-test change or an out-of-scope global import monkeypatch; neither was made.

## Changed files

- `progress/scene-stage-implementation.md`
- `.workspace/scene-bound-ontology-20261017/stage_adapter.py`

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| `python -m unittest discover -s .workspace/scene-bound-ontology-20261017 -p 'test_stage_adapter.py' -v` | BLOCKED | 11 passed; 2 helper `AttributeError` failures before adapter validation. |

## Decisions

- The adapter will use the existing owned-facts parser, schema validator, source-fact directory, and full semantic validator; it will not create a second semantic implementation.

## Blockers

- Frozen test helper compatibility defect described above. No production or old-adapter defect was observed in the 11 passing tests.

## Exact next action

- Root should decide whether to authorize a correction to the frozen test helper. Do not use a global import hook merely to satisfy the helper.

## Resume checks

- Re-read this file, verify the two permitted paths and frozen test lock, and run only the scoped test command.

## Plan closeout destinations

- Durable decisions: Approved stage contract.
- Remaining issues: Root owns semantic/manual review and any contract ambiguity.
- Verification and output references: Scoped unittest result in this handoff; the frozen test helper defect remains explicit.
