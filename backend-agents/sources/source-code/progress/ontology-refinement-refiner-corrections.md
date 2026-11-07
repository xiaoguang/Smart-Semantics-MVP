# Progress: ontology-refinement-refiner-corrections

- Status: IMPLEMENTED — root serial verification pending
- Updated: 2026-10-23
- Scope: `OntologyBusinessRefiner.java` and the T05 local-isolation/reuse note only
- Authority: `docs/plans/evidence-ontology-two-layer-implementation.md` T05 and root coordination inbox (no updates at edit time)

## Implemented

- A strict-JSON object that fails only its response Schema is retained unchanged in the local `ReadingResult`, with `ONTOLOGY_REFINEMENT_RESPONSE_SCHEMA_INVALID` and `structureValid=false`. It remains unadmitted; malformed JSON and non-object/transport failures still have no response object.
- New completed outcomes are returned by reopening the canonical private outcome immediately after write. This makes the initial and reused results wire-identical across Jackson numeric node representations, without changing raw capture bytes or invoking the Provider again.
- Preserved the finite `ontology-refinement` pool and budget (400 starts, maximum 6 concurrent), exact request fingerprints/configuration, and the no-retry treatment of unknown STARTED/raw-only jobs.

## Verification and handoff

- No Maven, compilation, tests, build, customer command, Provider call, or Git operation was run; that work is leased to root.
- Root next runs only `OntologyBusinessRefinerTest` (all five existing direct behavior tests). Expected direct coverage: parsed schema-invalid object retention plus first/reused canonical outcome equality; the other three tests guard raw capture, sibling isolation, and shared budget/concurrency.
