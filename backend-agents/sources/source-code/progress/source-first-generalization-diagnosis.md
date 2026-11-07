# Progress: 页面业务本体泛化根因复查

- Status: COMPLETE_READ_ONLY_DIAGNOSIS
- Agent role: root-cause coordinator
- Model: GPT-6 Sol / xhigh; no new business-generation call
- Started: 2026-10-17
- Last updated: 2026-10-17
- Scope: compare actual page evidence, successful V8 type/relation mechanism and failed source-first E116; documentation only
- Owning plan: docs/plans/evidence-ontology-source-first-remediation.md, failed R3 gate diagnosis
- Approved inputs: user explicitly requested root cause analysis from pages and earlier successful experiment; immutable local artifacts only
- Current branch/worktree: codex/technical-analysis-cli-vue-deps; preserve all pre-existing changes

## Completed

Checked Git; read current raw answer, parsed answer, page source units, prompts and candidate checks; read V8 original navigation, candidate catalog, prompt, runner, postprocessor and evaluation. Independent audits separately traced page evidence and V8/current differences. Raw answer equals parsed JSON: no later normalization or catalog merger introduced the generic entities.

## Current state

Confirmed static business distinctions are present but collapsed at the model candidate/definition layer. V8's externally registered per-use endpoints and coverage check were replaced by self-reported generic candidates. Technical uses remain flat and do not equal V8 business current/source uses. A separate upstream gap omits PurchaseApply creation-page source; order page still explicitly references that business type. Scope/context burden remains an unisolated contributor, not a proven cause.

## Changed files

This progress; docs/modules/evidence-ontology/source-first-generalization-root-cause-20261017.md; diagnosis links in the original probe report, module README and backlog. No program, prompt, schema, raw evidence or model result changes.

## Verification

Verified raw response equals parsed result; page/type and relation source records; V8 11 uses/22 endpoints and concrete definitions; current checker only iterates output candidates. No repository tests, parser, source capture, live model or production run.

## Decisions

Treat generic substitution as a defect for these evidenced business types; a generic parent may coexist but cannot replace concrete definitions. Preserve static semantics separately from unconfirmed runtime/API mapping. Any follow-up must restore page-use-to-definition accountability without hardcoding procurement names or requiring every technical position to be answered. This is a proposed repair direction, not an implemented fix or a new model-round authorization.

## Blockers

No controlled new model run isolates navigation, coverage, prompt, scope and payload effects; cannot assign model internal cause or guarantee a repair from this comparison alone.

## Exact next action

Deliver evidence-grounded root cause and distinguish main regression, independent upstream gap and unproven context hypothesis. Keep failed R3 gate and8open backlog items.

## Resume checks

Reopen durable diagnosis and unchanged old/new manifests before any future design change. No automatic retry or reuse of V8 semantics as trusted input.

## Plan closeout destinations

- Durable decisions: docs/modules/evidence-ontology/source-first-generalization-root-cause-20261017.md
- Remaining issues: docs/supplements/evidence-to-ontology-improvement-backlog.md
- Verification and output references: original V8 and source-first probe artifacts linked by diagnosis
