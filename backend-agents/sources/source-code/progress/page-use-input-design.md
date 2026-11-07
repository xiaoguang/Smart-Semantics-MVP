# Progress: 页面用途本体输入合同设计

- Status: COMPLETE
- Agent role: source-first input contract owner
- Model: GPT-6 Sol
- Started: 2026-10-17
- Last updated: 2026-10-17
- Scope: documentation-only update of the existing source-first input contract
- Owning plan: docs/plans/evidence-ontology-source-first-remediation.md
- Approved inputs: user-approved page/use coverage design; shared decisions in progress/page-use-design-integration.md
- Current branch/worktree: codex/rag-frontend-phase-one; preserve unrelated and pre-existing changes

## Completed

Read scoped instructions, shared decisions, actual E116 saved evidence and the existing input contract. Updated the target contract in place with `readingItems`, source preflight, targeted missing-page recovery, the single-item example, pair mapping and new version identities.

## Current state

Design edit complete. Implementation and model/semantic verification remain under the owning plan.

## Changed files

This progress file and docs/modules/evidence-ontology/source-first-input-contract.md.

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| `git status --short` | Complete | Existing unrelated changes and untracked module preserved. |
| JSON/link/whitespace check | Passed | One JSON example parsed, all local Markdown links resolve, no trailing whitespace. |
| Targeted version grep | Passed | New target v2/v3/profile-v3/source-first-v2 references; historical failed versions identified as history. |

## Decisions

Design only. No code changes, parser rerun, model call, raw experiment rewrite or test suite. The saved E116 `candidateRequestUses` includes `PurchaseApplyModal.vue` with empty `pageContexts`, so the contract registers it and requires targeted same-snapshot source recovery or a pre-dispatch block.

## Blockers

The existing saved index does not prove it contains every semantic business branch; acceptance must continue to detect business omissions beyond structural item coverage.

## Exact next action

Coordinator integrates this input contract with the response/main/prompt designs and checks shared version/field consistency.

## Resume checks

Read shared decisions and compare input contract with current repository state.

## Plan closeout destinations

- Durable decisions: docs/modules/evidence-ontology/source-first-input-contract.md
- Remaining issues: shared backlog maintained by coordinator
- Verification and output references: this progress handoff
