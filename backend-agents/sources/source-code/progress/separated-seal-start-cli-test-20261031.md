# Progress: separated-seal-start-cli-test-20261031

- Status: COMPLETE, all three selectors await parent-run isolated checks
- Scope: configured CLI SEAL start/execute preflight boundary and DERIVE start declaration; no production edits or real model calls
- Owning plan: `docs/plans/evidence-ontology-current-business-view-thin-plan.md`
- Design: `docs/modules/evidence-ontology/business-view-derivation.md` §11

## Completed

- Added selector `queuesSeparatedSealDeclarationWithoutPreparingOrCertifyingItsUpstream` to `OntologyUseConfiguredRuntimeTest`.
- Added selectors `rejectsV4SealCheckpointDuringExecuteBeforeLegacyRefinementPreparation` and `queuesDerivedBusinessViewDeclarationWithoutAuthenticatingItsCheckpoint`.
- Extracted the small configured scoped-CATALOG source setup into `configuredScopedCatalogSource` so the start/execute cases share the same real source-request/publication shape.
- The SEAL execute rejection case asserts FAILED lifecycle with no output, no Provider activity, and no v11 catalog schema publication. This lifecycle assertion is the observable marker that execute reached the new separated executor and rejected the declared v4 reference.
- The DERIVE start case uses the source fixture's v4 checkpoint only as a declaration, expects a queued v19/PENDING_AUTHENTICATION config, preserves source request fields except the new frozen configuration reference, and keeps the configured prepared-source archive empty during start.
- Root confirmed that wrong-version source authentication is expected inside the RUNNING executor callback, so FAILED (rather than QUEUED) distinguishes it from the old plan parser rejecting before execution.
- Reuses the configured CLI fixture to create a saved scoped `CATALOG` COMPUTATION request and its Step07/module6 checkpoint reference. The test uses that v4 reference only as an unverified plan declaration.
- The SEAL plan's recipe/archive declarations point to absent files. The test temporarily hides the fixture's prepared-source archive while issuing the real configured `start` command, then restores it.
- The intended checks are a queued v19 frozen plan/hash, preservation of all source request inputs except the new frozen-configuration reference, and no legacy source read or Provider work. No checkpoint, review, or correspondence declaration is treated as authenticated.

## Verification

- Inspected the configured fixture, persisted request/output readers, v10 plan parser shape, lifecycle transition, and the old prepared-source path.
- Reviewed the inserted selectors, shared fixture, and fixture/API names statically.
- `git diff --no-index --check /dev/null <test-file>` emitted no whitespace diagnostics (exit 1 denotes the expected untracked-file diff). No compilation or test was run; parent owns the exact isolated selectors.
- The three declaration-hash fixture values use the existing UTF-8 byte-array helper signature. No compilation or test was run after this correction.

## Exact selector

`org.sourceanalysis.app.artifact.OntologyUseConfiguredRuntimeTest#queuesSeparatedSealDeclarationWithoutPreparingOrCertifyingItsUpstream`

`org.sourceanalysis.app.artifact.OntologyUseConfiguredRuntimeTest#rejectsV4SealCheckpointDuringExecuteBeforeLegacyRefinementPreparation`

`org.sourceanalysis.app.artifact.OntologyUseConfiguredRuntimeTest#queuesDerivedBusinessViewDeclarationWithoutAuthenticatingItsCheckpoint`
