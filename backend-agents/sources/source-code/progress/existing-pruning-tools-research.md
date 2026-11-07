# Progress: existing pruning tools research

- Status: COMPLETE
- Agent role: primary-source tool research
- Model: GPT-6.1 Sol
- Started: 2026-10-16
- Last updated: 2026-10-16
- Scope: existing read-only tools for reducing business-irrelevant source evidence/context; research documents only
- Owning plan: evidence-to-ontology packet reduction review
- Approved inputs: saved repository code and contracts; public official documentation/source
- Current branch/worktree: shared ErpMock working tree; existing changes preserved

## Completed

- Read repository and source-scoped AGENTS guidance and the research skill.
- Confirmed current packet design, saved Java/frontend/MyBatis evidence and JDT/JSqlParser reuse boundaries.
- Checked Semgrep, OpenRewrite, CodeQL, SootUp, WALA, Joern, Vue/Babel and MyBatis/JSqlParser against official documentation or project source.
- Wrote the primary-sourced Chinese decision matrix and preservation examples.
- Extended the same note with Repomix, Aider repo-map, ast-grep structural search/outline and optional LLMLingua using official sources.
- Read the main task's private E116 measurements: 1,319,727→570,503 presented bytes with record/body/schema equality; constructor and utility-path candidate byte counts.

## Current state

Research update complete. No customer source, build, tests or model calls. The nested `linguan-prototype-v2` Git checkout has numerous pre-existing changes; this task changed only the two paths below.

## Changed files

- `progress/existing-pruning-tools-research.md`
- `docs/modules/evidence-ontology/research/existing-pruning-tools-20261016.md`

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| `git status --short` | Passed | Existing unrelated modifications/untracked work identified before edits |
| `git -C linguan-prototype-v2 status --short` | Passed | Nested checkout and pre-existing changes identified; own two files untracked |
| Static Markdown link target check | Passed | 37 links; no missing local target |
| Updated Markdown link target check | Passed | 47 links; no missing local target |
| Read-only measurement inspection | Passed | Main-task private JSON records confirm the cited E116 lossless-stage and candidate-family values; this subtask did not recompute them |

## Decisions

- Research separates boilerplate recognition, business relevance, and exact deduplication/metadata packing.
- No verified candidate is a drop-in semantic pruner for the existing packet contract; this is a scoped finding, not a universal nonexistence claim.
- Direct reuse of saved material and exact representation reduction comes first. Semgrep is a conditional read-only candidate marker; the rest require a specific evidence gap before evaluation.
- Repomix/Aider/ast-grep can directly aid navigation or structural candidate discovery; Repomix compression, Aider ranking and ast-grep outline omit bodies and are not complete evidence. LLMLingua is lossy token filtering and is unsuitable for formal source evidence.

## Blockers

- None.

## Exact next action

- Send the parent the updated context-tool decisions and primary links. No production change is authorized by this research.

## Resume checks

- Recheck Git status and official links; retain other agents' edits.

## Plan closeout destinations

- Durable decisions: `docs/modules/evidence-ontology/research/existing-pruning-tools-20261016.md`
- Remaining issues: same note
- Verification and output references: same note and this progress file
