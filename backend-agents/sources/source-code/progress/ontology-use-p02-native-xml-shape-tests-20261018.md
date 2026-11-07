# Progress: P02 native XML shape regression tests

- Status: COMPLETE
- Agent role: TEST AUTHOR ONLY
- Model: gpt-5.6-luna / xhigh
- Started: 2026-10-18
- Last updated: 2026-10-18
- Scope: Add two bounded native XML-shape regressions to `OntologyXmlWriteBindingTest.java`; no production, business, compilation, or test execution.
- Owning plan: P02 native XML write-proof fidelity correction
- Approved inputs: source-scoped `AGENTS.md`; coordination inbox and dispatch brief; `OntologyXmlWriteBindings.java`; existing `OntologyXmlWriteBindingTest.java`; native zero-binding diagnosis receipt; source-first input contract §8.7.
- Current branch/worktree: `codex/technical-analysis-cli-vue-deps`; shared dirty worktree preserved.

## Completed

- Read the coordination inbox, source-scoped instructions, extractor, focused test, diagnosis receipt, and owning contract.
- Confirmed the existing test covers the older standalone-`VALUES` dynamic INSERT shape and the existing static/mismatch boundaries.
- Added the native dynamic-INSERT positive and five malformed-layout negatives through the existing neutral `prepareUses` fixture.
- Added the guarded UPDATE trailing-whitespace positive and four rejection cases, including static UPDATE trailing comma.
- Updated source-first input contract §8.7 with the finite native layout boundaries.

## Current state

- Write-only RED handoff is complete; root owns focused compilation, test execution, and any Terra production correction.

## Changed files

- `src/test/java/org/sourceanalysis/app/analysis/interpretation/ontology/OntologyXmlWriteBindingTest.java`
- `docs/modules/evidence-ontology/source-first-input-contract.md`
- `progress/ontology-use-p02-native-xml-shape-tests-20261018.md`

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| Read-only instruction, inbox, extractor, fixture, and receipt inspection | PASS | Native shapes and exact test seam identified. |
| Compilation, test execution, build, source replay | NOT RUN | Explicitly forbidden in this handoff; root owns verification. |

## Decisions

- Reuse the neutral `prepareUses` fixture and existing declaration-only method inventory.
- Keep evidence assertions on exact persistence source-unit bodies, including CRLF preservation; do not add a parser, SQL evaluator, or OGNL evaluation.
- Keep the existing static/mismatch tests unchanged and add only the new native-shape coverage.

## Blockers

- No implementation or verification blocker in this test-author scope.

## Exact next action

- Root should run the directly relevant focused test/compile and record the expected behavior result; this agent must not run it.

## Resume checks

- Inbox was reread before the edit and before read-only checks; reread again before final handoff.
- Do not claim RED/GREEN because compilation and tests are deferred to root.

## Plan closeout destinations

- Durable decisions: §8.7 of `docs/modules/evidence-ontology/source-first-input-contract.md`.
- Remaining issues: root/Terra focused RED and finite production correction.
- Verification and output references: this progress file and root-owned verification receipt.
