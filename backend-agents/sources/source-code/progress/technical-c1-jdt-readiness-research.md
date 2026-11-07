# Progress: Technical C1 JDT readiness research

- Status: COMPLETE
- Agent role: Independent JDT LS/Core research and design
- Model: GPT-6 Sol
- Started: 2026-09-26
- Last updated: 2026-09-26
- Scope: Official-source and current-code investigation; one supplement only, no production/test changes
- Owning plan: docs/plans/technical-analysis-cli-and-vue-cleanup-design.md, C1-J
- Approved inputs: repository source and design, public first-party Eclipse/LSP specifications and source
- Current branch/worktree: shared repository worktree; preserve pre-existing changes

## Completed

- Read repository, backend, and source-scoped AGENTS.md plus research skill; inspected worktree status and existing C1-J design.
- Verified LSP 3.17 push/pull protocol, JDT LS notification and debounce implementation, JDT Core parser/problem API, JDT LS runtime configuration, and Eclipse project/classpath APIs against primary sources.
- Located current LS diagnostic discard and one-file probe, single-project projection, and Core helper v2 tool-VM bootclasspath in source.
- Wrote the bounded research supplement with precise official and repository citations, minimal C1-J adjustment, test cases, and unproven boundaries.

## Current state

- Research handoff ready. Whole C1 technical-analysis plan remains active and implementation is outside this subtask.

## Changed files

- progress/technical-c1-jdt-readiness-research.md
- docs/supplements/jdt-readiness-research.md

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| `git status --short` | inspected | Existing broad dirty worktree preserved. |
| Focused source/document line inspection | passed | Current v2 helper and LS/client behavior cited in supplement. |
| `git diff --no-index --check /dev/null <new-file>` for both new files | no whitespace findings | Exit 1 is the expected diff-present status; no diagnostic text. |
| Maven, customer source, JDT integration tests | not run | Documentation-only research; no heavy or customer execution. |

## Decisions

- Keep prototype observations distinct from production implementation claims.
- No LS push-diagnostic final barrier established; Core `getProblems()` may be a compiler-error subset.
- A synchronous Core parse is a per-file check completion witness, not an LS or whole-project completion witness. Exact LS VM/compilation model and project markers need independent verification.

## Blockers

- Production C1-J remains unverified: no exact LS runtime artifact identity or completed project-level diagnostic protocol demonstrated by this research.

## Exact next action

- Coordinator to review the supplement and assign the finite C1-J implementation/prototype work; this agent makes no further edits.

## Resume checks

- Recheck current source and progress before continuing.

## Plan closeout destinations

- Durable decisions: docs/supplements/jdt-readiness-research.md
- Remaining issues: owning C1-J design and implementation handoff
- Verification and output references: this progress file and cited supplement
