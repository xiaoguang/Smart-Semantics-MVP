# Progress: ontology-use-p03-implementation

- Status: IN_PROGRESS
- Agent role: production author
- Model: Fast Terra / xhigh
- Started: 2026-10-18
- Last updated: 2026-10-18
- Scope: P03 frozen use task graph only: existing `OntologyTaskPlanner.java`, new `UseTaskManifest.java`, optional package-private helper, and the one permitted stable-entry traversal adjustment in `OntologyUseMaterialPreparer.prepare`.
- Owning plan: `docs/plans/evidence-ontology-use-first-implementation.md` (P03)
- Approved inputs: `AGENTS.md`, `progress/TEMPLATE.md`, `docs/modules/evidence-ontology/source-first-input-contract.md` §8.5, `docs/modules/evidence-ontology/README.md` §3.1, P03 API RED log and direct test.
- Current branch/worktree: existing dirty worktree; unrelated changes are preserved.

## Completed

- Read the source-scoped instructions, template, P03 formal task-graph contract, README §3.1, P03 API RED handoff, direct seven-method test, P02 material shapes, and the old planner/manifest mechanics.
- Added the closed immutable `UseTaskManifest` with defensive task access, deterministic canonical persistence, strict reopen, integrity checks, dependency-cycle/dangling-reference rejection, and exact old-task expansion plus dependency closure.
- Added `OntologyTaskPlanner.planUses(corpus, materials, profile)` through the package-private P03 planner without changing the old `plan` or old manifest wire.
- Derived LOCAL roots, SOURCE_SELECTION REFERENCE positions, exact-literal BINDING nodes, GENERAL_LINK technical-pair positions, and complete physical-backend COMPUTATION sharing from P02 material only.
- Applied the one permitted `OntologyUseMaterialPreparer.prepare` change: stable ascending `entryId` traversal before every existing preparation action.

## Current state

- Production implementation is ready for root's direct compilation and seven selector tests.
- No model, network, source scan, build, test, or customer execution was invoked by this author.

## Changed files

- `progress/ontology-use-p03-implementation.md`
- `src/main/java/org/sourceanalysis/app/analysis/interpretation/ontology/OntologyTaskPlanner.java`
- `src/main/java/org/sourceanalysis/app/analysis/interpretation/ontology/OntologyUseTaskPlanner.java`
- `src/main/java/org/sourceanalysis/app/analysis/interpretation/ontology/UseTaskManifest.java`
- `src/main/java/org/sourceanalysis/app/analysis/interpretation/ontology/OntologyUseMaterialPreparer.java`

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| Not run by this author | NOT RUN | User reserved direct compilation and tests for root. |

## Decisions

- Retain the old planner/manifest wire unchanged and add the closed P03 use-manifest surface beside it.
- Preserve all pre-existing worktree changes outside the explicitly allowed files.
- C sharing uses complete backend source-unit physical identity, body content, necessary-link shape, and technical state. C recipes contain backend material only; their root associations remain explicit task metadata.
- SOURCE literals accept only raw no-escape quoted strings, booleans, null, and safe integers. P02-projected CURRENT literals retain unsupported, missing, conditional, conflicting, multi-owner, and unmatched situations as graph gaps.

## Blockers

- None known.

## Exact next action

- Root compiles the scoped graph plus old planner and adjusted preparer, then runs only the seven P03 selectors named in `progress/ontology-use-p03-tests.md` serially.

## Resume checks

- Inspect `git status --short`; confirm only the allowed P03 files were modified by this task.

## Plan closeout destinations

- Durable decisions: P03 implementation behavior remains in the approved ontology design and code contracts.
- Remaining issues: Root-owned direct compile/test outcome.
- Verification and output references: `verification/p03-api-red.log` and root’s later direct-test output.
