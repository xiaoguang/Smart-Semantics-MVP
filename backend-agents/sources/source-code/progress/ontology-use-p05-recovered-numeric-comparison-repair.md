# Progress: ontology-use-p05-recovered-numeric-comparison-repair

- Status: IMPLEMENTED_AWAITING_ROOT_VERIFICATION
- Agent role: Fast Terra production implementation
- Model: gpt-5.6-terra / xhigh
- Started: 2026-10-18
- Last updated: 2026-10-18
- Scope: One bounded P05 computation-navigation repair: recognize a saved backend body with numeric-type evidence and a `.compareTo(...)` invocation as a lexical candidate. No test, build, model, source capture, analysis rerun, public-contract, or framework change.
- Owning plan: `docs/plans/evidence-ontology-use-first-implementation.md` (§8.8 input-contract obligation)
- Approved inputs: `AGENTS.md`; root coordination inbox; `docs/modules/evidence-ontology/source-first-input-contract.md` §8.8; prior P02/P05 fidelity handoff; root-provided direct RED facts.
- Current branch/worktree: shared dirty worktree preserved; no unrelated paths will be modified.

## Completed

- Read the source-scoped instructions, the root inbox, the prior native/P05 repair handoff, the P05 computation assembler, and the owning input-contract clause.
- Confirmed the existing candidate output already assigns `LEXICAL_CANDIDATE` and `NOT_VERIFIED`, and reverse-closes only saved `PERSISTENCE_BINDING`/`JAVA_CALL` links.
- Added one finite lexical root: a saved backend body must contain both existing numeric-type evidence and a `.compareTo(...)` invocation. It reuses the established candidate assembly, so it neither creates a call edge nor changes candidate state or coverage.
- Recorded the same current fact in the native-material verification document.

## Current state

- The bounded production repair and durable documentation are complete; verification remains assigned to root/Luna.

## Changed files

- `progress/ontology-use-p05-recovered-numeric-comparison-repair.md`
- `src/main/java/org/sourceanalysis/app/analysis/interpretation/ontology/OntologyUseRequestAssembler.java`
- `docs/modules/evidence-ontology/native-material-verification.md`

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| Not run | Per assigned scope | No test, compilation, build, replay, or analysis rerun is authorized for this unit. |

## Decisions

- No generative model or product-content generation is planned or invoked.
- The comparison remains a lexical navigation signal only; it does not establish an invocation, calculation completeness, or business meaning.

## Blockers

- None for the production change. Root/Luna own the separate direct and native regression verification.

## Exact next action

- Root/Luna run the assigned direct actual-S222/no-saved-caller comparison regression and record its receipt. Do not weaken exact material, owner, or range guards for unrelated fixture failures.

## Resume checks

- Re-read the root inbox before every edit, verification, and final handoff.
- Preserve the existing exact material/owner/range guards and candidate output shape.

## Plan closeout destinations

- Durable decisions: `docs/modules/evidence-ontology/native-material-verification.md` and input-contract §8.8.
- Remaining issues: root/Luna-owned serial verification, including the actual saved no-`JAVA_CALL` comparison case.
- Verification and output references: `W/verification/p05-native-recovered-algorithm-navigation-red.json` and root-owned post-repair receipts.
