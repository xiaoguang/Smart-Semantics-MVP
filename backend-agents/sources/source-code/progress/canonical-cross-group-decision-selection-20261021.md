# Progress: cross-group original decision selection

- Status: COMPLETE
- Agent role: bounded experiment decision selector
- Model: current Codex session; new product model calls: 0
- Started: 2026-10-21
- Last updated: 2026-10-21
- Scope: new run CrossGroupSelect.java, CrossGroupSelectTest.java and material-adapter.md supplement
- Owning plan: docs/modules/evidence-ontology/canonical-cross-group-experiment-design.md
- Approved inputs: immutable P1 correction-3 response and its actual request; scripted direct counterexamples
- Current branch/worktree: shared existing checkout; unrelated changes preserved

## Completed

- Rechecked git status and current material-adapter handoff.
- Confirmed real P1 has one legal full-candidate SAME group plus illegal member/name dispositions.
- Real failing selection RED preserved; implementation passes 21 direct real/scripted assertions.
- Derived-decision-selection and selection-receipt preserve exact original JSON group, source path/SHA/pointer and all isolation diagnostics.
- Conservative valid-candidate DIFFERENT constraints block same groups even when evidence is invalid; unresolved candidates are program-only statuses.

## Current state

- Selector complete. Real P1 exact group selected, 20 unrelated records isolated, complete root check passes.
- No command is running for selection. Parent may review and accept the independent original record.

## Changed files

- This progress file; two new experiment Java selector files and durable material-adapter supplement.

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| git status --short | PASS | Prior changes preserved. |
| Java 17 compile selector files | PASS | Uses existing root checker class and frozen runtime classpath. |
| CrossGroupSelectTest Y save | PASS | Real P1 selectedGroups=1, isolated=20, complete=true; 21 checks. |

## Decisions

- Copy original records exactly; never rewrite semantic answers.
- Even invalid-evidence DIFFERENT candidate pairs conservatively block affected SAME groups.
- Candidates without legal original disposition remain mechanical UNRESOLVED in receipt only.
- No new model call or extra correction beyond the frozen three-round limit.

## Blockers

- None.

## Exact next action

- Root independently reviews selected P1 semantics before acceptance; no new model call.

## Resume checks

- Read this file; verify actual response/request paths and unchanged source bytes.

## Plan closeout destinations

- Durable decisions: new run material-adapter.md
- Remaining issues: root experiment backlog
- Verification/output references: selection receipt and direct test output
