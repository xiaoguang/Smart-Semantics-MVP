# Progress: source-first-input-design

- Status: COMPLETE
- Agent role: evidence input contract design
- Model: GPT-6.1 Sol
- Started: 2026-10-16
- Last updated: 2026-10-16
- Scope: source-first model reading packet design only; no production code, tests, model calls, or source analysis
- Owning plan: docs/plans/evidence-ontology-source-first-remediation.md
- Approved inputs: frozen E114/E116/E194/E225/E316 acceptance artifacts and existing module documentation/code, read-only
- Current branch/worktree: shared checkout; preserve unrelated changes

## Completed

- Read scoped repository instructions, owning plan, context-pruning audit and existing acceptance evidence.

## Current state

- Baseline fidelity now uses current post-Hydrator frozen sent material; new dependency recovery is a separately measured variant. Private omission receipt is grouped by existing index category, with only material exceptions mapped individually.

## Changed files

- progress/source-first-input-design.md
- docs/modules/evidence-ontology/source-first-input-contract.md

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| `git status --short` | PASS | Existing shared changes observed before edit; no overlapping file edited. |
| Read-only saved E116 JSON inspection | PASS | Matched R283/R284/R285/R1/R5/R25/R312, C2/C14 and U1147; shared frontend request remains CANDIDATE/UNRESOLVED_REQUEST. |
| Local Markdown link check | PASS | 21 local links resolve; no missing target. |
| Embedded JSON parse and ref check | PASS | Minimal example parses; all body/material/use refs close; B108 text matches frozen E116 exactly at 230 UTF-8 bytes. |
| Revised embedded JSON and link check | PASS | Reparsed example, checked refs and exact B108 text; 21 local links resolve after baseline/audit changes. |
| Production analyzers/tests/model | NOT RUN | Design-only scope explicitly forbids these. |

## Decisions

- First version freezes selected source text and uses; only model-visible mechanical directories/tasks change.
- Keep complete internal indexes private and recoverable.
- Separate reversible information encoding, changed model response obligations and future technical-body omission; never merge their byte savings or acceptance claims.
- The input has no separate unknowns catalog; unresolved connections retain resolution/candidateUseRefs and a technicalGaps row. Business unknowns remain model output.
- Use deduplication requires the full conservative key: entry, source-unit, given page/request/statement identity, exact type/condition/ordered arguments, static scope, and resolution/candidate state. Missing evidence prevents collapse.
- Additions beyond the frozen sent baseline are listed in private recoveryAdditions with source, dependency, bytes and gap change; they cannot offset a lost baseline item or be called a same-source single-variable comparison.

## Blockers

- Implementation, real Provider compatibility, semantic acceptance and actual pair capacity remain plan R2–R8 work; not blockers for this document.

## Exact next action

- Parent integrates the refined input contract with response/plan design; implementation remains separately authorized.

## Resume checks

- Re-read this progress file and verify only assigned paths changed.

## Plan closeout destinations

- Durable decisions: docs/modules/evidence-ontology/source-first-input-contract.md
- Remaining issues: owning plan R0–R8
- Verification and output references: design document and bounded read-only checks
