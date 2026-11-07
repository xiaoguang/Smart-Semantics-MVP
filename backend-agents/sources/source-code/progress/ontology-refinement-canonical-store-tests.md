# Ontology refinement canonical store tests

## Scope

T07 test-only handoff for the refined publisher and canonical reader. This unit owns
`OntologyRefinementCanonicalStoreTest` and one synthetic effective-catalog fixture. It uses the
existing P09/T10 filesystem store bridges and does not alter production code, historical tests,
or customer artifacts.

## Frozen behavior contract

- The refined publisher is a narrow `publishRefined(runId, controls, input, effectiveCatalog)`
  overload on `OntologyCatalogPublisher`; the result is the existing `OntologyPublication`.
- The refined publication is producer/version `v3` and has exactly the five files
  `ontology-admission.json`, `ontology-catalog.json`, `ontology-coverage.json`,
  `ontology-refinement.jsonl`, and `ontology-source-map.jsonl`. The legacy pair-results file is
  not an alias for the refinement log.
- `OntologyArtifactReader.readRefinementBase(catalogCheckpoint, sourceBasis, scope, budget)` first
  reopens the actual P09 catalog publication. The T07 test then adds only a marked synthetic
  private raw artifact to that typed input before publishing. The effective-catalog wire is bound
  from the input's actual raw artifact array, so its task reference remains the real P09 value;
  it does not copy the static task reference from the synthetic catalog fixture.
- The storage contract keeps the existing input raw artifact unchanged and permits one distinct
  model supplement (`refinement-local-1`, `NEW_MODEL_CAPTURE:object-document`, and
  `SYNTHETIC_NEW_MODEL_RAW`). Both must appear in the refinement log and in a fresh three-store
  reader. A changed byte value under the existing task-reference/diagnostic identity is rejected;
  input/effective raw arrays are not required to be exactly equal when a new model answer is
  present.
- `OntologyArtifactReader.reopenRefined(reference)` reopens the same effective catalog from the
  installed v3 publication through the required public three-argument reader construction:
  `(outputModules, evidenceSteps, refinementBaseModules)`. The test keeps graph identity, source
  facets, and the synthetic private raw artifact byte string visible after reopening. The existing
  two-argument reader remains the base-reading path.
- The reader rejects an address belonging to a different producer, and the publisher rejects an
  input whose source basis drifts from the effective catalog. Existing v1/v2 reader behavior is
  covered by the focused historical tests.

The test invokes the new `EffectiveCatalog` and publisher seams reflectively so an absent approved
API is reported as an explicit contract RED rather than a Java compile failure. The real P09 base
publication is obtained through the existing canonical-base test bridge; the fixture is marked
synthetic and contains no customer raw material, model output, live calls, or source scan.

## Current state

The focused T07 test now covers the existing-input plus new-model raw-artifact path and the
same-identity changed-byte rejection. Its publisher fixture opens one filesystem handle, reads the
old v2 base through `OntologyP09StorageFixture.policies()`, and writes v3 through the separate
refinement registry. The current production publisher still has the exact-array check at its raw
artifact binding line; the new supplement test is intentionally pending the production owner's
union-with-replacement-rejection implementation. Root owns serial compilation and execution; no
build or test command is run by this task.

## Changed files

- `src/test/java/org/sourceanalysis/app/artifact/OntologyRefinementCanonicalStoreTest.java`
- `src/test/resources/refinement-v1/refined-effective-catalog.json`
- `progress/ontology-refinement-canonical-store-tests.md`

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| Tests/builds | NOT RUN | Explicitly outside this task's verification lease; do not treat the authored tests as passed |

## Decisions

- Clone the existing artifact-policy fixture and add only the five v3 refinement policy entries;
  historical policy entries remain unchanged. Base input and evidence stores use the historical
  P09 registry; output stores use the separate v3 registry on the same persisted handle/root.
- Pass those old input stores and the new output store separately to the existing publisher
  constructor. Fresh v3 reopen must use the public three-argument reader and explicitly receive
  the old base module store, so canonical registry identity checks remain strict.
- Reopen the real P09 catalog and pinned source basis before adding the marked synthetic private raw
  value. Do not fabricate or copy a customer source response to make the canonical store test pass.
- Bind the effective catalog's old raw entry from `OntologyRefinementInput.toJson()` and add only a
  distinct synthetic model raw entry. Preserve the old entry byte-for-byte; same-identity byte
  replacement is a rejection case, while a distinct supplement is retained.
- Keep the contract assertions reflective until the production owner supplies the finite nested
  `EffectiveCatalog` value and the reader method.

## Blockers

None for test authoring. Verification is intentionally not run. The new supplement behavior is
expected to remain RED against the current exact-array publisher check until the approved T07
production owner implements union of distinct raw identities with rejection of changed existing
raw bytes.

## Exact next action

Hand the focused test and exact seam to root. Per coordination, root may run only Store5 after this
freeze; production implementation and any later verification remain with the designated owners.

## Resume checks

- Re-read root coordination state before any later edit or verification.
- Preserve unrelated worktree changes; do not modify production or historical test files.

## Plan closeout destinations

- Durable decisions: T07 section of `docs/plans/evidence-ontology-two-layer-implementation.md`.
- Remaining issues: root's T07 production and serial verification handoff.
- Verification and output references: root's T07 verification receipt.
