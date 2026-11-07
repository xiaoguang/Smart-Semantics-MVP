# Progress: ontology-use-p04-fidelity-implementation

- Status: HANDOFF_READY
- Agent role: P04 production fidelity correction author
- Model: gpt-5.6-terra/xhigh
- Started: 2026-10-18
- Last updated: 2026-10-18
- Scope: Correct the five approved P04 ontology-use response fidelity findings in `OntologyUseWireContract.java`, `OntologyUsePrerequisites.java`, and `OntologyRecordRef.java` only if necessary; this handoff is the sole documentation write.
- Owning plan: `docs/plans/evidence-ontology-use-first-implementation.md`, P04 / approved P00–P13.
- Approved inputs: `AGENTS.md`, `progress/TEMPLATE.md`, `source-first-response-contract.md` §§10.2, 10.3, 10.8, 10.9, existing P04 implementation/test handoffs, `OntologyUseContractTest`, and the supplied P04 fidelity RED log/XML.
- Current branch/worktree: Shared dirty worktree. All pre-existing changes are preserved.

## Completed

- Read the mandated instructions, template, P04 handoffs, formal response contract sections, current test class, and supplied RED evidence.
- Confirmed the recorded focused run has 13 tests and five failures matching the approved corrections. No test, build, scan, customer execution, network, model, subagent, or commit was run in this task.
- Removed the flat `FieldPath` and `ValueBinding` alternatives; nested `ExecutionContext` is the sole closed leaf shape.
- Replaced broad task/category/path combinations with interned category definitions: current-task refs have finite typed path shapes, while cross-task refs are exact `validReferenceCatalog`, entity-catalog/fixed-entity, or validated-prior tuples.
- Added a finite full-record prerequisite directory covering every §10.3 category, including LOCAL/R-detail process steps and LOCAL/B measure stages and summaries. The valid operational directory remains separate.
- Made correction targets derive from the complete validated prior directory. Replacements now choose the actual LOCAL-owned, fixed-detail, or B-measure form and pin explicit original owners/slots; entities remain report-only.

## Current state

- The authorized production correction is implemented in the two required P04 classes. `OntologyRecordRef.java` was inspected but did not require a change. No generative model or drift-prone content generation is planned: none.

## Changed files

- `src/main/java/org/sourceanalysis/app/analysis/interpretation/ontology/OntologyUseWireContract.java`
- `src/main/java/org/sourceanalysis/app/analysis/interpretation/ontology/OntologyUsePrerequisites.java`
- `progress/ontology-use-p04-fidelity-implementation.md`

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| Read supplied P04 fidelity RED evidence | Completed | 13 tests; five known behavioral failures. |
| Source-only structural review | Completed | Verified finite correction/operational directories, owner-form selection, nested leaves, and child-path coverage. |
| Whitespace/diff review | Completed | No whitespace errors in the authorized edits. |
| Production build/compile/test | Not run by scope | Root owns Java 17 compilation and focused execution. |

## Decisions

- Preserve v1 and the existing response/reference system; corrections remain finite, input/snapshot-derived schema generation.
- The prerequisite reader enumerates registered location families only; it neither recursively discovers arbitrary objects nor admits invalid prior records as ordinary operands.
- Exact target paths bind correction parent context. Replacement owner fields are const-bound only when that DTO formally owns one; fixed R details retain no owner field.

## Blockers

- Root-owned Java 17 compilation and focused verification remain deliberately outside this task; no execution result is asserted here.

## Exact next action

- Root should compile the authorized production files with Java 17 and execute the existing 13-method focused class serially. Diagnose only concrete compiler/test evidence; this task makes no GREEN or semantic-success claim.

## Resume checks

- Re-read this handoff, inspect the three authorized production files and the supplied failure evidence, and preserve the shared dirty worktree.

## Plan closeout destinations

- Durable decisions: P04 response fidelity remains governed by the source-first response contract §§10.2, 10.3, 10.8, and 10.9.
- Remaining issues: Root-owned compile and focused behavior verification.
- Verification and output references: `.workspace/ontology-use-implementation-20261018/verification/p04-fidelity-behavior-red.log` and `.xml`.
