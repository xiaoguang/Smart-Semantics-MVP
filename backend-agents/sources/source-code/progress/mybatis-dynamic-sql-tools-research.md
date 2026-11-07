# Progress: MyBatis dynamic SQL tool research

- Status: COMPLETE
- Agent role: Research
- Model: GPT-6 Sol
- Started: 2026-09-29
- Last updated: 2026-09-29
- Scope: Primary-source tool research and read-only audit of the current persistence analyzer.
- Owning plan: User-requested bounded MyBatis dynamic SQL parser tool research; no implementation plan.
- Approved inputs: Current repository source/docs and public upstream documentation/source.
- Current branch/worktree: codex/technical-analysis-cli-vue-deps; dirty worktree preserved.

## Completed

- Read root and scoped instructions and the research skill.
- Checked `git status --short` before editing; the repository has unrelated changes.
- Located the current MyBatis/JSqlParser dependencies and audited SQL static-copy and AST projection paths.
- Verified MyBatis 3.5.19 and JSqlParser 5.3 primary source APIs; wrote a bounded cited research note.

## Current state

Research note saved. No customer source execution, tests, builds, database access or product-model call occurred.

## Changed files

- `progress/mybatis-dynamic-sql-tools-research.md`.
- `docs/supplements/mybatis-dynamic-sql-parser-tools-research.md`.

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| `git status --short` | Complete | Existing modified and untracked paths preserved. |
| `rg`/`sed` source audit | Complete | Static copy skips dynamic tags; visitor omits `ORDER BY`. |
| Official upstream docs/source review | Complete | MyBatis parameter-dependent `BoundSql`; JSqlParser 5.3 select ordering API. |

## Decisions

- Distinguish XML script processing, SQL AST parsing, and parameter-specific rendering.
- Treat arbitrary customer OGNL evaluation as an execution boundary, even without a database call.

## Blockers

- None. No implementation or customer-source behavior has been verified in this task.

## Exact next action

Return the research note to the coordinator; await a separately scoped implementation request if any.

## Resume checks

- Recheck `git status --short` and the cited upstream API/source pages.

## Plan closeout destinations

- Durable decisions: `docs/supplements/mybatis-dynamic-sql-parser-tools-research.md`.
- Remaining issues: Record in the supplement; no implementation proposed as approved.
- Verification and output references: This progress file and the cited supplement.
