# Progress: technical-evidence-output-explanation

- Status: COMPLETE
- Agent role: documentation and saved-output audit
- Model: GPT-6
- Started: 2026-09-28
- Last updated: 2026-09-28
- Scope: Record the small JDT binding follow-up and explain actual R3 output and remaining JDT failures.
- Owning plan: docs/plans/technical-analysis-cli-and-vue-cleanup-design.md
- Approved inputs: Saved fixed-source R1/R2/R3; current code; no tool or business-model rerun.
- Current branch/worktree: codex/technical-analysis-cli-vue-deps; formal source-code directory

## Completed

- Measured saved Markdown: 199,007,072 bytes and 1,360,420 lines; structured R3 selection: 13,175,255 bytes and 438 records.
- Checked actual procurement request/source excerpt and renderer sections; shared bodies are recovered through upstream references.
- Added small backlog §21.1; refreshed §21 against the saved acceptance state.
- Added user-requested backlog §21.2 for Lombok-generated members, with observed classpath/helper facts, mature-tool integration first, and unverified causal scope explicit.
- Added user-requested backlog §21.3 distinguishing confirmed external calls, unresolved targets and query failures; normal external boundaries must not alone become entry gaps.
- Verified seven missing-entry packets share two failed definition queries; neither timeout nor server-error root cause is preserved distinctly.
- Confirmed 11 per-file first-error diagnostics, not an exhaustive error count; separated them from missing packets and inaccurate edges.

## Current state

- Documentation and saved-output audit complete. No production code, source input or generated result was changed.

## Changed files

- This progress file.
- docs/supplements/implementation-lessons-and-followups.md (small backlog item and its parent status).
- docs/supplements/technical-analysis-fixed-source-acceptance.md (measured output details and precise source line).

## Verification

| Check | Result |
| --- | --- |
| Saved Markdown and JSONL byte/line counts | Read directly with wc; no generation |
| PurchaseOrderModal request :20386 | Saved callRange is source line 421; source unit is lines 420–423 |
| Scoped git diff --check | Passed |
| more-findings.md SHA-256 before/after | Unchanged: 59b8381e7e81e3105ed6c6a8d93ce1dbea0247735bf1e6227d8f842b0d1d7f8e |

## Decisions

- Record binding use as a small follow-up, not a new navigation subsystem or a promised fix.
- Distinguish missing packets, inaccurate collected candidates, and reported analysis boundaries.

## Blockers

- No blocker for the documentation task; underlying JDT query causes remain unconfirmed.

## Exact next action

- Hand off backlog §21.3; method-binding, Lombok support and external-call classification remain deferred, with no production changes or reruns.

## Resume checks

- Re-read this file and the fixed-source acceptance record; do not rerun JDT to answer a saved-output question.

## Plan closeout destinations

- Durable decisions: technical-analysis module.
- Remaining issues: implementation-lessons-and-followups.md §21.1–21.3.
- Verification and output references: technical-analysis-fixed-source-acceptance.md.
