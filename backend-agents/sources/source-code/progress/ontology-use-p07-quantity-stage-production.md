# Progress: P07 finite quantity, formula, stage, and state-effect production

- Status: IMPLEMENTED — awaiting root-owned focused compilation and direct-test verification.
- Agent role: P07 production implementation.
- Model: Terra/xhigh Fast (assigned role).
- Started: 2026-10-18.
- Last updated: 2026-10-18.
- Scope: `OntologyResultValidator`, `OntologyUseValidationReport`, and only an essential finite ontology helper for P07; no tests, schemas, contracts, or public seams.
- Owning plan: `docs/plans/evidence-ontology-use-first-implementation.md` (P07).
- Approved inputs: frozen P07 fixture/tests, `source-first-response-contract.md` §10.10–§10.11, and the root coordination inbox.
- Current branch/worktree: shared dirty worktree; unrelated existing changes are preserved.

## Completed

- Read the source-scoped instructions, current P07 test handoff, P06 implementation handoff, response contract §10.10–§10.11, P07 fixture, and all ten direct P07 cases.
- Confirmed the root inbox currently says `No updates yet.` The initial read/design-only gate therefore remains in effect.
- Recorded the root-reported stable P06 condition-evidence RED: the focused lane compiled, then ran 15 tests with 14 passes and one intended failure because a schema-valid `Condition` with empty evidence was retained. P06 direct-reference, snapshot, and root-level `SUPPORTED` evidence gates passed.
- Received `PRODUCTION_EDIT_GRANTED` after Luna's heavy-verification lease was revoked. Root supplied six stable P07 behavior RED units for role/family, quantity kind, compatibility, formula arity, derived metrics, and full-algorithm coverage; remaining test-fixture compilation repairs remain Luna write-only scope.
- Implemented the P06 owned-subobject evidence gate and P07 finite validation/metric projection without changing the v1 overload, Schema, fixture, tests, prompts, or public runtime seams.
- No production code, test, schema, formal contract, model prompt, or external state has been changed. No model, network, customer execution, build, or test was invoked.

## Current state

- The existing P06 report currently exposes empty `derivedOntology`; P07 needs a program-owned metrics projection without embedding the original response, source, or prerequisite snapshots.
- The intended finite checks are limited to actual formal record references, known enum/value states, formula arity/order, true prerequisite diagnostics, stage ownership/context, and registered dependency edges. They must not infer business semantics, Chinese labels, data flow, CFG, or execution.
- The P06 gate now recursively inspects each formal record's owned subobjects, stopping at another registered formal record; it requires evidence for exact closed-shape `Condition` objects and nested `state: SUPPORTED` assertions while isolating only the owning record once.
- P07 now validates fixed five-family comparison order, known family/role pairs, known quantity-kind mismatch, all eight compatibility aspects and conditions, formula arity, actual prior formulas, confirmed call-pair proof, stage binding/context/overwrite ownership, summary stage ownership, and full-algorithm coverage. It derives only `ANALYSIS_PROPOSAL` SUBTRACT/DIVIDE candidates from valid comparison premises.
- Root owns serial compilation and the sole heavy-verification lease. Known P07 mechanical test-compilation issues are not behavior RED evidence.

## Changed files

- `progress/ontology-use-p07-quantity-stage-production.md` — this required production-lane handoff only.
- `src/main/java/org/sourceanalysis/app/analysis/interpretation/ontology/OntologyResultValidator.java` — P06 owned-subobject evidence gate plus P07 finite record checks and program metric derivation.
- `src/main/java/org/sourceanalysis/app/analysis/interpretation/ontology/OntologyUseValidationReport.java` — deterministic `derivedOntology.metrics` inclusion in the report and snapshot diagnostics.

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| No build or test command | NOT RUN | Root revoked this lane's heavy-verification lease and owns the next focused compile/test receipt. |
| Read-only P07 contract/test/source inspection | COMPLETE | Implemented only the released finite behaviors; no semantic acceptance claim. |

## Decisions

- `derivedOntology.metrics` is program-owned and includes only fixed comparison/owner refs, family, proposal nature, operator, ordered measures, copied boundaries, and `CANDIDATE_UNREVIEWED`; it contains no source response, prerequisite, name, zero/100 clamp, or runtime instance.
- Keep the legacy v1 validator/report strict and unchanged.
- Treat schema, fixture, and compilation integration failures as non-behavioral unless root explicitly identifies a stable P07 behavior RED.

## Blockers

- Root-owned focused compilation and direct tests have not yet run against this implementation. P07's remaining test fixture repairs are still Luna-owned and do not alter production semantics.

## Exact next action

- Root should compile the two changed production files, then run the focused P06/P07 lane and publish the receipt. If it identifies a production failure, re-read the inbox and repair only that named released behavior.

## 2026-10-18 direct RED correction awaiting root receipt

- `fixedOwnerRef` now uses only the prepared task's `contextKey.kindVariant` and fixed `entityCatalog.entity-1/entity-2` slots: SOURCE/CURRENT for SOURCE_SELECTION and LEFT/RIGHT for GENERAL_LINK. A single de-duplicated catalog ref remains the fixed owner for both applicable slots.
- Existing Transform formulas now have a bounded BINDING path: the actual two ordered Transform operands must structurally equal the two ordered current Measure `sourceBinding.value` values. The existing typed MEASURE-reference path remains unchanged; unknown or nonmatching bindings do not admit a metric.
- No build, test, model, customer, source-capture, schema, or prompt action was run by this lane. Root owns the next compile/direct-test receipt.

## Resume checks

- Re-read the root inbox before every edit, verification command, and final handoff.
- Re-check the shared worktree status; preserve unrelated concurrent changes.
- Run no build/test command unless root explicitly releases this role's verification lease.

## Plan closeout destinations

- Durable decisions: current-fact implementation notes in the formal response contract only after root checks.
- Remaining issues: the active P07 plan/backlog as directed by root.
- Verification and output references: root-owned focused P06/P07 receipt.

Keep this handoff while the plan is active. At whole-plan closeout, consolidate the
information above into its durable destinations and remove the temporary task file; do not archive a second copy of the progress record.
