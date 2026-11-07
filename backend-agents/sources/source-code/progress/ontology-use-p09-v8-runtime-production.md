# P09 v8 configured-runtime production handoff

- Status: assigned compile corrections verified; configured-runtime behavior diagnostics remain
- Date: 2026-10-18
- Owning plan: `docs/plans/evidence-ontology-use-first-implementation.md`, P09 v8 configured runtime
- Scope: private `model-job-execution-config-v8` preparation/reopen/dispatch and the three root-reported compile corrections in the P09 runtime-owned source only.
- Generative work: none. This production lane ran no Provider, model, network, customer execution, JDT, capture, source scan, test, compile, or build. Root-owned `p09-v8-current-runtime-v3-receipt.json` subsequently recorded MAIN and TEST compilation PASS.

## Current source facts

- New starts prepare P02/P03 material from the reopened frozen corpus and write private v8 configuration. Public config-v5, request-v7, output-v11, old task references, and the legacy v6 branch remain separate.
- v8 persists the complete `UseTaskManifest`, expanded closure, frozen prompt/schema/tool identities, frontend locator state, distinct output controls, and the five-field provider execution binding. Reopen dispatches by saved schema version without upgrading a v6 run.
- `PersistedOntologyRunExecutor` accepts one internal immutable `OntologyUseExecutionContext`. Its v8 path publishes LOCAL outcomes to Step06, rehydrates them for Step07 with the frozen first-run binding, then executes the selected R/C/B closure. Per-LOCAL preparation blocks remain denominated and are not discarded.
- This continuation made only these three compile-boundary corrections: `providerExecutionIdentity()` is a public defensive-copy getter for the configured-runtime internal composition; the Step06 old-single and Step07 old-pair selections are explicit sorted list copies before `OntologyUseSelection`.
- `p09-stage-controls-green-v1-receipt.json` records the separately assigned storage/stage-controls 4/4 GREEN result. It is not configured-runtime GREEN.

## Verification and handoff

- Root's `p09-v8-current-runtime-v3-receipt.json` verifies the three reported compiler defects are fixed: both MAIN and TEST compilation pass against the stable P09 storage binaries.
- This is not a configured-runtime behavior GREEN: direct checks are 5/8. One test compares semantically equivalent profile JSON through `IntNode`/`LongNode` object equality; two companion starts exit 2 without exposing their captured error. Root is transferring those test-side diagnostics to P11/Luna; do not change production for these unclassified results.
- P10 owns `OntologyCatalogPublisher`, codec, reader, assembler, consolidator, renderer, view, and helpers. This lane did not edit or wire them.
- P11/root must revisit the three `OntologyConfiguredRuntime` CLI construction sites after P10 supplies `OntologyArtifactReader(modules, steps)`; this lane intentionally keeps the current one-argument reader construction.

## Remaining concerns, bounded to §11.4

- No additional production concern was found in the bounded §11.4 source inspection. Its controls remain behavior-unproven until the direct checks cover pre-Node frontend locator/tool identity (including saved declared symlink identity and realpath/file-digest drift), exact v6/v8 dispatch with unknown-v7 rejection, first-run binding rehydration, the full private use manifest, distinct own output controls, and raw-capture/source/provider checks.
- `OntologyArtifactReader` v2 raw consumption is P10/P11 work and remains unwired here; no public Agent or user configuration surface changed.
