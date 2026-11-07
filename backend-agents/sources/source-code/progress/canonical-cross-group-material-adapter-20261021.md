# Progress: cross-group material adapter

- Status: COMPLETE
- Agent role: bounded experiment material adapter
- Model: current Codex session; product model calls: 0
- Started: 2026-10-21
- Last updated: 2026-10-21
- Scope: new experiment CrossGroupEvidence.java, CrossGroupEvidenceTest.java, material-adapter.md only
- Owning plan: docs/modules/evidence-ontology/canonical-cross-group-experiment-design.md
- Approved inputs: read-only canonical consolidation run-1 and saved requests; no model calls
- Current branch/worktree: shared existing checkout; pre-existing changes preserved

## Completed

- Read scoped instructions and accepted experiment design.
- Established RED with a real unsupported preparation behavior, then passed 15 initial fixture assertions.
- Prepared all five actual groups once; input/source measurements recorded in material-adapter.md.
- Preserved old citation defects as private warnings without guessing a key namespace, while retaining strict required fact-source validation.
- Added tests for old bare-key collision and preservation of true uniqueness/limitations, and full fact source reference coverage.
- Checked git status before edits; repository has unrelated pre-existing changes.

## Current state

- Added missing original quantity-member grain/timeScope/binding/question/formula/unit and actual scope fields, with field-owned source hydration. Direct quantity RED/GREEN passed; no frozen pilot input or response changed.
- Preserved separate sourceFacet descriptions/scopes for merged representatives with empty top-level definition; added its direct counterexample without repeating the real five-group batch.
- Adapter implementation and durable contract are complete. Final direct verification passed: 27 synthetic assertions plus all five actual pilot groups. Parent integration is ready; no commands remain running.

## Changed files

- This progress file.
- New run CrossGroupEvidence.java and CrossGroupEvidenceTest.java.
- New run material-adapter.md and direct verification receipts.

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| git status --short | PASS | Pre-existing changes recorded without edits. |
| Java 17 javac CrossGroupEvidence.java CrossGroupEvidenceTest.java | PASS | Only these two owned files compiled with read-only old Jackson classpath. |
| CrossGroupEvidenceTest | PASS | synthetic adapter checks=27 |
| CrossGroupEvidenceTest X | PASS | P1/P2/A1/N1/N2 prepared; actual persistence/reference/calculation strings verified. |
| Quantity member RED/GREEN | PASS | Original grain/timeScope omission fails first; updated fixture passes 27 assertions. |
| Product model calls / full suites / customer builds | NOT RUN | Outside this adapter's authorized verification. |

## Decisions

- Only saved sourceBlocks are material; exact source key and SHA required.
- No production, old experiment, model, network or full-suite action.

## Blockers

- None.

## Exact next action

- Parent runs the shared experiment runner using Prepared; adapter owns no pending command.

## Resume checks

- Read this file; check git status and owned new files.

## Plan closeout destinations

- Durable decisions: new experiment material-adapter.md
- Remaining issues: parent experiment report/backlog
- Verification and output references: adapter tests and experiment receipts
