# Progress: ontology-pending-reading-implementation

- Status: COMPLETE
- Agent role: Minimal Java implementation for pending nonfatal reading
- Model: Codex
- Started: 2026-10-19
- Last updated: 2026-10-19
- Scope: Only `OntologyUseRequestAssembler`, `OntologyUseWireContract`, the R/B use-first prompts, and this handoff; root later authorized the same-file frozen residual GENERAL_LINK R correction.
- Owning plan: P12 nonfatal-reading continuation
- Approved inputs: Frozen prerequisite snapshots, approved RED receipt, scoped continuation contract, and root coordination inbox.
- Current branch/worktree: Shared dirty worktree; preserve unrelated changes.

## Completed

- Read scoped instructions, continuation contract, input/response contract amendment, root inbox, the owned implementation, and the four new tests.
- Confirmed no test, build, model, source scan, customer execution, or external call is authorized for this task.
- Implemented R/B pending-reading assembly and Wire validation without changing formal valid-reference admission.
- Implemented the root-authorized frozen residual GENERAL_LINK R cross-product, retaining its original unresolved-use-pair gap and avoiding any B task path.
- Updated only the scoped R/B prompt guidance and completed a static source review.

## Current state

- Implementation handoff is ready for root-owned serial GREEN verification. No test, build, formatter, model call, source scan, or customer execution was run.

## Changed files

- `progress/ontology-pending-reading-implementation.md` — task handoff created.
- `src/main/java/org/sourceanalysis/app/analysis/interpretation/ontology/OntologyUseRequestAssembler.java` — pending R/B endpoint directory plus frozen residual GENERAL_LINK R handling.
- `src/main/java/org/sourceanalysis/app/analysis/interpretation/ontology/OntologyUseWireContract.java` — exact pending endpoint validation and Schema operational-reference admission.
- `src/main/resources/prompts/evidence-ontology/use-first-v1/reference.zh.txt` — pending-reading and cross-page technical-pair instruction.
- `src/main/resources/prompts/evidence-ontology/use-first-v1/business-binding.zh.txt` — pending-reading instruction without loosening formal admission.

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| No build or test command | Not run by instruction | Root owns serial verification. |
| Static source review | Completed | Checked endpoint registration, strict Wire admission, residual membership gate, and scoped prompts. |

## Decisions

- Pending records remain separate from `validReferenceCatalog` and prerequisite `validReferences`.
- LOCAL and COMPUTATION prepared-input behavior remains unchanged; only R/B can receive a nonempty pending directory.
- Pending diagnostic codes preferentially use an exact prior diagnostic target path, then task-level actual diagnostics; the prompt labels them as task diagnostics rather than asserted candidate causes.
- A residual GENERAL_LINK bypass is limited to an eligible REFERENCE recipe with exact frozen LOCAL membership; missing/invalid source gaps still stop preparation.

## Blockers

- None.

## Exact next action

- Root runs the owned direct tests and serial reality check; return any concrete failure to the root debugging workflow.

## Resume checks

- Read the root coordination inbox before every edit, verification, and final handoff.
- Check the shared worktree only for the owned paths.

## Plan closeout destinations

- Durable decisions: Existing nonfatal-reading continuation and input/response contracts.
- Remaining issues: Root-owned serial verification only.
- Verification and output references: `verification/pending-reading-red-v2-receipt.json` and root-run direct tests.
