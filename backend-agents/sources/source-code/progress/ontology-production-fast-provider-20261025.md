# Progress: finite fast Codex provided-materials Provider route

- Status: COMPLETE (finite Provider route only; Runtime v12 selection remains separately owned)
- Agent role: bounded Provider factory/command test and implementation coordinator
- Model: GPT-6.1 Sol; test writing Luna/xhigh and production implementation Terra/xhigh, all fast
- Started: 2026-10-25
- Last updated: 2026-10-25
- Scope: `CodexSubscriptionStructuredProvider` and `ProcessCodexSubscriptionCommand`, their direct fake-executable argv/capture tests, and one relevant current Provider contract paragraph
- Owning plan: `.workspace/ontology-production-remediation-20261025/briefs/fast-provider-handoff.md` under the approved production remediation plan
- Approved inputs: existing provider code and synthetic fake-executable tests; no customer raw, real Provider dispatch, or business calls
- Current branch/worktree: shared repository checkout; preserve root and other agents' concurrent changes

## Completed

- Read the finite handoff, the two factories/command seams, existing fake-executable provided/refinement tests, and repository status before edits.
- Confirmed current factories: provided-materials has no explicit tier, refinement forces `service_tier="default"` and `--disable fast_mode`; old constructors/factories must retain their exact behavior.

## Current state

- Two new direct tests use reflection for `forFastProvidedMaterials` and synthetic fake-process argv/capture. Static review caught contradictory whole-argv exclusions of required `--disable`/enabled `fast_mode`; a second Luna call removed them. Root's first direct run `verification/fast-provider-red` did not compile because two new JSON literals contained illegal Java `\}`; it is not behavioral RED. A third Luna call fixed those literals. Root's `verification/fast-provider-runtime-red` compiled and reached the missing-factory seam in both selectors, a genuine RED. Terra then added the bounded fast factory/mode and one execution-contract paragraph, leaving tests byte-identical to the RED snapshot. Root's full direct `verification/fast-provider-green` passed 5/5 across the two direct classes with explicit production compilation, no skips or container failure. Scoped Sol read-only review found no introduced Critical or Important issue. Root separately owns additional ProcessBoundary/auth checks. Runtime v12 executionBinding/factory selection belongs to the scope owner; this unit changes no Runtime, StructuredModelRequest, Schema, authentication, or historic frozen config.

## Changed files

- `progress/ontology-production-fast-provider-20261025.md` (this handoff)
- `.workspace/ontology-production-remediation-20261025/development/fast-provider-preimage/` (two production classes, two direct tests and contract before images)
- `.workspace/ontology-production-remediation-20261025/fast-provider-tests-brief.md` and `fast-provider-test-assertion-repair-brief.md` (bounded Luna briefs)
- `.workspace/ontology-production-remediation-20261025/fast-provider-json-literal-repair-brief.md` (narrow Luna Java string repair)
- `.workspace/ontology-production-remediation-20261025/development/fast-provider-red-tests-preimage/` (two direct test snapshots frozen before production)
- `.workspace/ontology-production-remediation-20261025/fast-provider-implementation-brief.md` (bounded Terra production brief)
- `src/main/java/org/sourceanalysis/app/adapter/provider/CodexSubscriptionStructuredProvider.java` (explicit fast factory)
- `src/main/java/org/sourceanalysis/app/adapter/provider/ProcessCodexSubscriptionCommand.java` (finite fast command mode)
- `docs/modules/model-job-execution.md` (current Provider speed contract paragraph)
- `src/test/java/org/sourceanalysis/app/adapter/provider/OntologyProvidedMaterialsProviderTest.java` (new fast provided-materials fake-process selector and old-route control)
- `src/test/java/org/sourceanalysis/app/adapter/provider/OntologyRefinementNormalSpeedProviderTest.java` (new fast refinement-shaped fake-process selector and preserved default control)

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| `git status --short` on named Provider/code/test/doc paths | completed | existing changes/untracked files in shared checkout preserved |
| `shasum -a 256` production classes vs saved before images | completed | Provider `5e491251...`, ProcessCommand `4e02bf26...`, exact pairs before RED |
| `run_development.py fast-provider-tests-20261025-a tests <brief>` | completed | Luna/xhigh fast, exit 0, business 0; two reflection selectors added, no test execution |
| `run_development.py fast-provider-test-assertion-repair-20261025-a tests <brief>` | completed | Luna/xhigh fast, exit 0, business 0; removed only two contradictory new-test exclusions, no test execution |
| root-owned first direct attempt (`verification/fast-provider-red`) | invalid as behavioral RED | test compilation stopped on illegal Java JSON literal `\}` in new refinement-shaped selector |
| `run_development.py fast-provider-json-literal-repair-20261025-a tests <brief>` | completed | Luna/xhigh fast, exit 0, business 0; exactly two expected-JSON literals fixed, static `\}` search empty, no test execution |
| root-owned functional direct check (`verification/fast-provider-runtime-red`) | completed genuine RED | both new selectors compiled and failed at missing `forFastProvidedMaterials` factory seam |
| `run_development.py fast-provider-implementation-20261025-a implementation <brief>` | completed | Terra/xhigh fast, exit 0, business 0; only two production classes and one execution-contract paragraph edited, no live call/test |
| `shasum -a 256` current tests vs frozen RED snapshots | completed | Provided `d347b6ae...`, NormalSpeed `44e4de28...`, exact pairs after Terra |
| root-owned `verification/fast-provider-green` | PASS | Provided 3/3, NormalSpeed 2/2, both production classes compiled; actual fake-executable fast argv/COMPLETE capture and old-route controls passed |
| root-owned `verification/fast-provider-boundary-green` | PASS | ProvidedMaterialsBoundary 4/4 and generic auth/output 2/2; no skips or container failure |
| `run_development.py fast-provider-review-20261025-a review <brief>` | PASS | Sol/xhigh fast scoped before/diff review; no introduced Critical or Important finding; no business call |

## Decisions

- Add an explicit finite fast provided-materials factory/mode for new use and refinement requests, while retaining existing default/normal factories byte-for-byte in their command arguments.
- Test with actual fake process argv, presented prompt, schema and raw capture; a successful fake JSON response is not a live/business model call.

## Blockers

- None for this finite Provider route.

## Exact next action

- Scope owner separately chooses the new factory in v12 Runtime; retain this finite route and root verification references for whole-plan closeout.

## Resume checks

- Recheck this progress, named file status, and root's scheduling message before any production edit.

## Plan closeout destinations

- Durable decisions: existing model-job execution contract and finite Provider factory comments.
- Remaining issues: scope-owner Runtime v12 binding/dispatch and real business validation are outside this Provider unit.
- Verification and output references: bounded runner receipts and root-owned direct RED/GREEN.

Keep this handoff while the plan is active. At whole-plan closeout, consolidate
the information above into its durable destinations and remove the temporary
task file; do not archive a second copy of the progress record.
