# Progress: R schema typed-ref diagnostic candidate

- Status: COMPLETE
- Agent role: bounded diagnostic subagent
- Model: GPT-6
- Started: 2026-10-19
- Last updated: 2026-10-19
- Scope: Frozen K16 REFERENCE schema diagnostic candidate only; no production code or model calls.
- Owning plan: docs/plans/evidence-ontology-use-first-implementation.md
- Approved inputs: Existing r-schema-neutral-v1/schema.json and parent instruction to generate an equivalent candidate/proof.
- Current branch/worktree: codex/technical-analysis-cli-vue-deps, shared checkout

## Completed

- Read scoped AGENTS.md and confirmed the baseline schema is a compact 105430-byte JSON document.
- Generated diagnostic candidates and proofs under `.workspace/ontology-use-implementation-20261018/nonfatal-reading-continuation-20261019/r-schema-path-enum-candidate-v1/` and `r-schema-object-enum-candidate-v1/`.
- Confirmed all 29 correction branches preserve the exact finite `(taskRef, category, path)` set and all non-target branch schema; checked all `$ref` targets are reachable.
- After path-enum live rejection, generated a complete-object-enum candidate. Its 17 multi-target branches preserve each exact JSON object; single-target branches remain untouched.

## Current state

- Path-enum candidate reduces 152 target alternatives to 79 via 43 grouped replacements, but is 106294 bytes versus the 105430-byte baseline. The live provider still rejected it with max_output_tokens.
- Complete-object-enum candidate is 121691 bytes versus the same baseline. Repeated full taskRef strings dominate size; this is an exact-set structural diagnostic, not a byte-size fix.

## Changed files

- This progress file and both candidate folders' `generate.py`, `schema.json`, `expected.json`, and `proof.json` diagnostic artifacts.

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| `git status --short` | inspected | Pre-existing unrelated work preserved. |
| `python3 r-schema-path-enum-candidate-v1/generate.py` | passed | Exact per-branch triple sets; no missing refs; 29 branches, 152 to 79 alternatives. |
| `python3 r-schema-object-enum-candidate-v1/generate.py` | passed | Exact per-branch complete object sets; no missing refs; 17 multi-target branches use object enum. |

## Decisions

- Group only closed typedRecordRef alternatives whose complete schema differs solely by a fixed path string, within the same correction branch. Reuse identical merged definitions, then prune definitions that become unreachable.

## Blockers

- None.

## Exact next action

- Parent may run a bounded neutral transport comparison. Do not adopt this into production without a provider result and targeted contract review.

## Resume checks

- Recheck baseline and candidate SHA-256 before any transport comparison.

## Plan closeout destinations

- Durable decisions: docs/modules/evidence-ontology/ if adopted in production.
- Remaining issues: docs/supplements/evidence-to-ontology-improvement-backlog.md if unresolved.
- Verification and output references: local diagnostic candidate folder and owning delivery record.
