# Progress: ontology-use-p05-implementation

- Status: IN_PROGRESS
- Agent role: Production implementation
- Model: Terra/xhigh (requested)
- Started: 2026-10-18
- Last updated: 2026-10-18
- Scope: P05 use-first deterministic request assembly only: the existing request factory, two P05 DTOs, optional package-private assembler, six frozen prompt resources, and this handoff.
- Owning plan: docs/plans/evidence-ontology-use-first-implementation.md
- Approved inputs: frozen P02 materials, P03 use-task manifest, P04 response/schema APIs, formal use-first input/response contracts, and the direct P05 test contract.
- Current branch/worktree: dirty shared worktree; all pre-existing changes are preserved.

## Completed

- Read the source-scoped instructions, formal P05 contract, prompt source, progress template, P03/P04 seams, current factory, and direct test contract.
- Recorded the pre-existing dirty worktree without modifying unrelated paths.
- Added the isolated `prepareUse` factory overload, P05 packet/result DTOs, and a package-private assembler. The legacy v1 factory path is unchanged.
- Added all six verbatim use-first prompt resources from `prompts.md` and made the single permitted P03 material-fingerprint helper visibility change.
- Implemented fail-closed basis, original-entry identity, selected-source-set, required-gap, exact prerequisite, typed CURRENT-entity, dynamic-schema, measurement, and pre-dispatch capacity gates.

## Current state

- Implementation is ready for the root/Luna serial direct-test verification. No build, compilation, test, source scan, runtime, provider, network, model, or customer execution was run in this turn.

## Changed files

- progress/ontology-use-p05-implementation.md
- src/main/java/org/sourceanalysis/app/analysis/interpretation/ontology/OntologyRequestFactory.java
- src/main/java/org/sourceanalysis/app/analysis/interpretation/ontology/PreparedUse.java
- src/main/java/org/sourceanalysis/app/analysis/interpretation/ontology/PreparedOntologyUseRequest.java
- src/main/java/org/sourceanalysis/app/analysis/interpretation/ontology/OntologyUseRequestAssembler.java
- src/main/java/org/sourceanalysis/app/analysis/interpretation/ontology/OntologyUseTaskPlanner.java (package-private visibility only for `materialFingerprint`)
- src/main/resources/prompts/evidence-ontology/use-first-v1/common.zh.txt
- src/main/resources/prompts/evidence-ontology/use-first-v1/local.zh.txt
- src/main/resources/prompts/evidence-ontology/use-first-v1/reference.zh.txt
- src/main/resources/prompts/evidence-ontology/use-first-v1/computation.zh.txt
- src/main/resources/prompts/evidence-ontology/use-first-v1/business-binding.zh.txt
- src/main/resources/prompts/evidence-ontology/use-first-v1/output-contract.zh.txt

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| Not run | Per request | No tests, builds, scans, customer execution, network, models, or commits are authorized. |

## Decisions

- No generative model or product-content generation is planned or invoked.
- Preserve the existing legacy request-factory overloads unchanged.
- Use the actual P03 recipe source set directly; the assembler does not rescan, rerun P02/P03, create another selector, invoke a provider, or install a runtime framework.
- The response schema comes from the same final prepared input passed to `StructuredModelRequest`; execution identity is fingerprint-only and never becomes model material.

## Blockers

- The known fixture Java errors and the separate P03 scope correction remain owned by serial verification/fix work. This change does not alter P03 graph behavior beyond the approved helper visibility.

## Exact next action

- Root/Luna should serially compile and run only the eleven direct P05 selectors after their fixture/P03 correction; record any result separately from this implementation handoff.

## Resume checks

- Recheck the P05 diff, the concurrent P03/P04 files, and the six packaged resources before serial verification.

## Plan closeout destinations

- Durable decisions: docs/plans/evidence-ontology-use-first-implementation.md
- Remaining issues: P03 selector correction and fixture compilation are external to this P05 implementation scope.
- Verification and output references: direct P05 test contract and the serial root/Luna verification handoff.
