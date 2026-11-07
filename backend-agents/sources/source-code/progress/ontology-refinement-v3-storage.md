# Progress: ontology-refinement-v3-storage

- Status: IN_PROGRESS
- Agent role: T07 canonical v3 publisher and strict reader/storage implementation
- Model: Terra/xhigh, normal speed
- Started: 2026-10-23
- Last updated: 2026-10-23
- Scope: `OntologyCatalogPublisher`, `OntologyArtifactReader`, `AtomicCanonicalPublicationEngine`, optional `BusinessOutputArtifactKey`, v3 policy, storage-maturity README section, and this handoff only.
- Owning plan: `docs/plans/evidence-ontology-two-layer-implementation.md` (T07)
- Approved inputs: Existing frozen v2 canonical publication, typed `OntologyRefinementInput` and the root-provided T07 RED test; no model or external operation.
- Current branch/worktree: Shared dirty worktree; preserve all unrelated changes.

## Completed

- Read the assigned plan, scoped instructions, coordination inbox, current T07 types, RED-test contract, and shared dirty worktree state.
- Added the isolated v3 publisher inventory and strict reader dispatch while retaining the v2 publication and reopening paths.
- Added the v3 policy registry without modifying the existing v2 policy file.
- Documented the in-progress storage maturity boundary; no CLI, renderer, test, compilation, model, or external action was run.
- Tightened fresh v3 reopening to compare the persisted v2 coverage sourceBasis and selected scope before restoring the effective catalog.
- Fixed the root-reported compile error in `OntologyArtifactReader`: its v3 decision hash now uses the reader's existing `CanonicalJsonCodec`, rather than calling the package-private `OntologyPublicationSupport.json()` across packages. Reviewed the owned v3 reader/publisher path for the same inaccessible helper call; none remains.

## Current state

- The root coordination inbox has no overrides. The root-reported compile fix is applied; T07 code is ready for root-owned storage3/direct-test verification. Do not mark the task complete until that verification passes.

## Changed files

- `src/main/java/org/sourceanalysis/app/analysis/knowledge/OntologyCatalogPublisher.java`
- `src/main/java/org/sourceanalysis/app/runtime/OntologyArtifactReader.java`
- `src/main/java/org/sourceanalysis/app/artifact/AtomicCanonicalPublicationEngine.java`
- `tools/repository-run/ontology-artifact-policy-set-v3.json`
- `docs/modules/evidence-ontology/README.md` (storage maturity only)
- `progress/ontology-refinement-v3-storage.md`

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| Maven, compile, and tests | Not run | Root owns direct and heavy verification; T07 RED-test receipt remains root-maintained. |
| Static whitespace / policy checks | Passed | No whitespace diagnostics; `ontology-artifact-policy-set-v3.json` parses; all policy prefixes are at most 48 characters. |

## Decisions

- Preserve the strict v2 read/write path and dispatch v3 independently from its five-file inventory.
- Persist raw refinement results once in the v3 log and reconstruct the effective catalog at reopen, subject to the test and existing typed-wire capabilities.
- Bind v3 catalog, coverage, admission, log, and source map to the actual v2 base checkpoint plus the complete sourceBasis and scope; reject drift rather than upgrading or repairing it.
- Keep formal semantic admission withheld. A supplied historical audit remains supplied material, not a model-produced or globally accepted semantic conclusion.

## Blockers

- None known.

## Exact next action

- Root: run the assigned storage3/direct verification from the current shared state, record the result in the root receipt, then integrate T08 only after the v3 contract passes.

## Resume checks

- Re-read the root coordination inbox before every edit, verification, and final handoff.

## Plan closeout destinations

- Durable decisions: T07 implementation and storage maturity documentation.
- Remaining issues: Root-run direct tests and integration.
- Verification and output references: Root-maintained T07 result receipt.
