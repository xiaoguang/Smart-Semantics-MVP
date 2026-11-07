# Progress: object boundary reading budget and call-site preflight

- Status: COMPLETE
- Agent role: read-only budget and existing caller verification
- Model: inherited parent model
- Started: 2026-11-02
- Last updated: 2026-11-02
- Scope: G0 snapshots, caller contract and two experiment helpers compiled with Java17; no Java main/Provider/model execution or live budget mutation
- Owning plan: docs/plans/evidence-ontology-object-boundary-thin-experiment-validation.md
- Approved inputs: current formal v25, existing shared and stable budget ledgers, retained thin caller source/configuration
- Current branch/worktree: existing source-code worktree; unrelated changes preserved

## Completed

- Read the approved experiment design and validation plan.
- Checked working-tree status and the progress template.
- Located the live 495-start cohort: 334 native reservations, 37 retained external physical entries, conservative occupied count 371 and remaining count 124.
- Reused the exact 31-entry cohort input; it is not the global 339-entry inventory.
- Verified the existing codex-fast wrapper and the PROVIDED_MATERIALS factory branch; it does not apply the NORMAL_REFINEMENT default-speed override.
- Copied the existing direct ThinModelCall source unchanged, wrote BudgetBridge as experiment-only calls to public locked budget APIs, and compiled both against formal application classes and the existing 40 Maven runtime dependencies.
- Preserved the unsuccessful expanded-helper compile attempt separately; its unrelated FullPromptPresentation dependency is not added to this experiment.
- Compared all 1,035 original live budget files after compile: no changed, missing or added files.

## Current state

- The parent can dispatch the already authorized experiment using W/preflight/budget-config.json and W/preflight/runtime-classpath.txt.
- Scope keys in the config are procurement, finance and inventory. Stable target descriptors exclude task/run/version names and retain the source and selected-object scope.
- No reservation or business call was made by this agent.

## Changed files

- This progress file.
- W/BudgetBridge.java and unchanged-copy W/ThinModelCall.java, compiled only to W/classes.
- W/preflight JSON receipts, classpath files and historical-ledger snapshots. W is .workspace/ontology-object-boundary-reading-experiment-20261102.

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| Read experiment design/plan | PASS | Three initial scope tasks; maximum nine starts subject to historical stable quota and shared budget |
| git status --short | READ | Existing extensive changes preserved |
| Java17 javac, two isolated helpers only | PASS | Two default-package helper classes; no old application overlays |
| Original budget-file SHA comparison | PASS | 1,035 unchanged; zero new budget events |

## Decisions

- Do not execute the historical run-one.mjs or create a replacement Provider/runner.
- Separate receipt snapshots from the live ledger that future authorized execution must update.
- Keep the 37 external physical entries separately charged; three local recovery dispatches count even though they share request bytes and task names with prior failed dispatches.
- Use the public reserveNextOntologyReadingRecordStart/observe/finish APIs; do not fabricate imports or edit the live limits.

## Blockers

- No established blocker. Runtime binding, reservation and Provider execution remain the parent's responsibility and are not claimed by successful compilation.

## Exact next action

- Parent: inspect the preflight receipts, generate an event with the exact request-file SHA, reserve the next stable round, run ThinModelCall once, and observe/finish only from its real terminal evidence.

## Resume checks

- Recheck live-ledger digest and count immediately before any later parent-authorized call.

## Plan closeout destinations

- Durable decisions: experiment design and validation plan.
- Remaining issues: experiment backlog if an actual caller gap is found.
- Verification and output references: new experiment preflight JSON receipts.
