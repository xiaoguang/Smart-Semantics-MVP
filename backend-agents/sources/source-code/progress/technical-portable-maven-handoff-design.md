# Progress: portable Maven output handoff design

- Status: COMPLETE (documentation work unit only; implementation plan remains open)
- Agent role: design and documentation
- Started: 2026-09-28
- Last updated: 2026-09-28
- Scope: update the existing technical-analysis design and remaining implementation list; no production code, customer tools or business models
- Owning plan: 外部 Maven 交接、Vue 到 SQL 关联与技术 CLI 实施计划
- Approved inputs: current implementation, existing official Maven output contracts and the user's approved Agent/Maven/Java division
- Current branch/worktree: codex/technical-analysis-cli-vue-deps; formal source-code checkout with pre-existing changes preserved

## Completed

- Read the current reader/runtime and found that v1 still requires caller-authored semantic JSON, then compares it to effective POM.
- Confirmed the user-approved target: Agent supplies artifact locations and explicit user choices; Java derives the supported environment from actual Maven outputs and R0.
- Recorded protected more-findings.md SHA-256: 59b8381e7e81e3105ed6c6a8d93ce1dbea0247735bf1e6227d8f842b0d1d7f8e.

## Current state

- Owning design, CLI contract and remaining implementation sequence are synchronized. v2 direct-output consumption is explicitly pending; v1 tests are not presented as v2 acceptance.
- Read-only independent review found one command ambiguity: per-module build-classpath needed -N to match effective-pom and prevent recursive output collision. Corrected both command examples.
- Existing Skill/example changes are explicitly deferred to the consumer work unit; scoped AGENTS forbids following its retired hand-fill instruction in the interim. No Skill implementation was claimed.

## Changed files

- AGENTS.md; README.md; docs/DESIGN.md.
- docs/modules/technical-analysis/{README,dependency-preparation,cli-and-runtime,java-readiness}.md.
- docs/analysis-steps/02-application-discovery.md.
- docs/modules/java-code-engines/{contracts-and-configuration,jdt-engine}.md.
- docs/plans/technical-analysis-cli-and-vue-cleanup-design.md.
- tools/repository-run/README.md and this progress record.

## Verification

- Local-link/heading check: 12 documents, 124 links, no errors.
- Scoped git diff --check: passed.
- more-findings.md SHA-256 unchanged from baseline.
- Independent document review completed; no remaining division/version contradiction reported.
- No production code/tests/configuration/Skill runtime changed; no build, customer tool or business model has run in this documentation work unit. Existing dirty worktree changes remain untouched.

## Decisions

- Maven owns evaluation and dependency retrieval; Java must not launch Maven or re-evaluate POM inheritance/Profile/BOM.
- No fourth technical command, Agent-specific runtime, approval service or self-built resolver.
- Existing v1 code/tests are current facts, not evidence that the approved direct-artifact path is implemented.

## Blockers

- None for documenting the approved design. Fixed-source JDT acceptance remains an implementation task.

## Exact next action

- Deliver the design links. The next implementation work is plan §5.1 B–D (v2 consumer/config/identity and portable Skill), followed by the authorized fixed-source Maven/JDT acceptance and R2/R3; do not describe the whole plan as completed.

## Resume checks

- Preserve all pre-existing code, tests, runtime outputs and unrelated docs/research changes.

## Plan closeout destinations

- Durable decisions: docs/modules/technical-analysis/dependency-preparation.md and cli-and-runtime.md.
- Remaining issues: docs/plans/technical-analysis-cli-and-vue-cleanup-design.md.
- Verification: this handoff until the owning plan closes.
