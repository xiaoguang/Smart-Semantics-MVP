# Progress: ontology-use-p03-p10-observed-production-corrections

- Status: IMPLEMENTATION_COMPLETE_PENDING_ROOT_VERIFICATION
- Agent role: Terra/xhigh Fast production-only correction lane
- Model: gpt-5.6-terra / xhigh / Fast
- Started: 2026-10-18
- Last updated: 2026-10-18
- Scope: Apply only the observed P03 shared-literal per-entry partition, the observed P10 v2 catalog reader nested-metadata decoding correction, and the root-released three CLI reader constructor calls; update the owning durable input/response facts.
- Owning plan: `docs/plans/evidence-ontology-use-first-implementation.md` (P03 and P10)
- Approved inputs: `AGENTS.md`; current root inbox; P03 native graph receipt; P10 failure summary; current source-first input/response contracts; current planner, reader, checkpoint reader, and publication-support sources.
- Current branch/worktree: Shared dirty worktree; unrelated changes are preserved.

## Completed

- Read the required source instructions, current root coordination inbox, task brief, prior P03/P10 handoffs, the observed receipts, and the applicable formal contracts.
- Confirmed the P03 actual failure occurs before planning because one deduplicated literal carries references from multiple entries.
- Confirmed the P10 actual failure is `metadataValue(ModulePublicationReference.class)` attempting to instantiate sealed `ModulePublicationAddress` from the nested metadata envelope.

## Current state

- Root's named P03 run recorded the intended 16-pass/1-production-RED result at the literal one-entry guard (`verification/p03-shared-literal-native-red-v3-receipt.json`) and released the planner lease.
- Root's configured CLI run recorded the missing two-store reader wiring at only `run`, `inspect`, and `artifact` (`verification/p11-actual-configured-cli-red-v1-receipt.json`) and released those three calls.
- This lane partitions every validated literal by exact unit entry, retains only that entry's use and selection ownership, uses stable entry-aware literal ordering, decodes only the nested concrete module-reference metadata shape, and passes the existing evidence-step store to the three released CLI reader constructors.
- No test, build, customer, network, model, or verification command has been run by this lane.

## Changed files

- `src/main/java/org/sourceanalysis/app/analysis/interpretation/ontology/OntologyUseTaskPlanner.java`
- `src/main/java/org/sourceanalysis/app/runtime/OntologyArtifactReader.java`
- `src/main/java/org/sourceanalysis/app/adapter/cli/OntologyConfiguredRuntime.java`
- `docs/modules/evidence-ontology/source-first-input-contract.md`
- `docs/modules/evidence-ontology/source-first-response-contract.md`
- `progress/ontology-use-p03-p10-observed-production-corrections.md`

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| Instruction, receipt, contract, and current-source inspection | PASS | Both assigned failures have bounded production causes. |
| Root P03 focused behavioral RED | OBSERVED BY ROOT | 16 pass / 1 true planner RED; lease released. |
| Root configured CLI behavioral RED | OBSERVED BY ROOT | Missing two-store construction at only the three released sites. |
| Build/test/javac/Maven/customer tool/network/model | NOT RUN | Explicitly reserved to root. |

## Decisions

- Partition one literal row only after validating every referenced body, unit, use, and selection; entry-local facts retain only their own references.
- Decode the P10 stored module reference through a finite concrete `AnalysisStepModuleAddress` shape with exact fields, not generic Jackson polymorphism or the flat runtime wire codec.
- Pass the already-open evidence-step store to the three released CLI reader constructions; no CLI behavior, argument, public API, or store lifecycle changed.
- Generative work: none.

## Blockers

- Root retains all build and behavioral verification; this lane must not claim RED or GREEN.

## Exact next action

- Root should compile and run the released P03 planner, P10 reader, and configured CLI checks serially; this lane must not claim GREEN until root records them.

## Resume checks

- Re-read the root inbox before every edit, verification attempt, and final handoff.
- Preserve all unrelated worktree changes; do not alter P03/P10 tests, CLI wiring, GENERAL_LINK behavior, canonical artifacts, or v1 reading.

## Plan closeout destinations

- Durable decisions: source-first input/response contracts.
- Remaining issues: root-owned named production verification and the separately scoped GENERAL_LINK review.
- Verification and output references: `verification/p11-native-two-entry-graph-command.json` and `verification/p10-consumer-current-v2-failure-summary.json`.
