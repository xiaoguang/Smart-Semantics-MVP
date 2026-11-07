# Progress: Ontology refinement partial canonical base

- Status: IMPLEMENTATION_COMPLETE_PENDING_ROOT_VERIFICATION
- Agent role: T01 partial-canonical boundary correction
- Model: Terra/xhigh, normal
- Date: 2026-10-23
- Owning plan: `docs/plans/evidence-ontology-two-layer-implementation.md` (T01)
- Scope: the canonical refinement input, artifact reader, the exact metadata helper, and the current layered-architecture fact.

## Approved boundary

- The frozen Step06 `UseTaskManifest` is the authority for every selected `taskRef`.
- A selected task may have no canonical outcome. The input retains the complete selected scope and contains only actual selected first/joint outcome rows; it does not synthesize an answer, status, or record.
- Existing selected rows remain source/status/admission preserving. A duplicate logical outcome remains invalid.
- A real Step07 `catalogCheckpoint` is closed metadata: exact fields, a concrete `AnalysisStepModuleAddress`, valid typed identifier values, and exact round-trip equality with its metadata node.

## Implemented boundary

- Move the existing finite strict `ModulePublicationReference` metadata decoder to `OntologyPublicationSupport` and keep the reader as its delegating consumer.
- Replace the input's abstract-address Jackson decode with that strict decoder plus exact metadata-node round-trip comparison.
- Change reader scope validation from “every selected task has an outcome” to “every selected task is registered in the frozen manifest,” while retaining only actual selected outcome rows.

## Non-goals and verification lease

- No model call, customer execution, actual-store diagnostic, test, build, or commit is authorized for this task.
- Root owns the serial `Input11`, `CanonicalBase3`, and `Store3` verification. Its expected follow-on failure, if any, is the separate refined-publication seam; it is not an old canonical-base failure.
- No claim is made here that an actual 99-row base, a 390-row private import, or a fresh process reopen has passed. Root will observe those separately.
