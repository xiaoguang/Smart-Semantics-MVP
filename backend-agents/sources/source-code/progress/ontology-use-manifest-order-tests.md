# Progress: ontology-use-manifest-order-tests

- Status: COMPLETE
- Agent role: Assigned Luna test author, bounded P09 correction
- Model: gpt-5.6-luna / xhigh
- Started: 2026-10-19
- Last updated: 2026-10-19
- Scope: Add directly failing P09 object-decoded manifest array-order tests and, if feasible through the existing storage seam, one checkpoint-reader consumer negative. No production, schema, documentation, provider, customer, compile, or test execution changes.
- Owning plan: `docs/plans/evidence-ontology-use-first-implementation.md` P09
- Approved inputs: Current root coordination inbox and dispatch brief; immutable p03Scoped fixture; existing P09 canonical-storage fixture and publication seams.
- Current branch/worktree: Shared dirty worktree; unrelated changes preserved.

## Completed

- Read the root-maintained inbox before work; it currently has no updates.
- Read the repository, backend-agent, and source-code scoped instructions.
- Confirmed `UseTaskManifest.reopen(ObjectNode)` normalizes task/ref/expansion order before checking the supplied integrity fingerprint, while the raw-byte overload rejects non-canonical transport.
- Confirmed p03Scoped has multiple task records, multi-ref `useRefs` and dependency arrays, and expansion `taskRefs`; it has one corpus entry and therefore no multi-entry `entryIds` array or multi-row old expansion list.
- Confirmed the existing filesystem publication seam can install a new-run canonical envelope without reflection or a fake store, allowing a direct `OntologyCheckpointReader.reopenUses` negative.

## Current state

- Progress handoff created before test edits; test authoring is complete.
- Added `objectReopenRejectsReversedTaskWireOrderWithOriginalCountsAndIntegrity`.
- Added `objectReopenRejectsReversedSupportedTaskRefArraysWithOriginalCountsAndIntegrity`; it exercises p03Scoped `useRefs` and `dependencyTaskRefs` and leaves unsupported multi-entry `entryIds` unmanufactured.
- Added `objectReopenRejectsReversedExpansionTaskRefsWithOriginalCountsAndIntegrity`; it exercises the p03Scoped singleton expansion row's multi-ref `taskRefs`.
- Added `checkpointReaderRejectsReversedManifestTasksInNewCanonicalEnvelope`, which installs a fresh canonical v2 module envelope and calls the real `OntologyCheckpointReader.reopenUses`.
- The P09 storage helper now preserves the passed p03Scoped fixture materials and rebases only the copied source-map root key.
- No compile, test, build, provider, model, customer, source-capture, or heavy command has run; RED/GREEN remains unexecuted by this lease.
- Generative product-content inventory: none.

## Changed files

- `progress/ontology-use-manifest-order-tests.md` — this handoff.
- `src/test/java/org/sourceanalysis/app/analysis/interpretation/ontology/OntologyUseManifestReadContractTest.java` — object-decoded order RED tests and helper permutations.
- `src/test/java/org/sourceanalysis/app/analysis/interpretation/ontology/OntologyUsePersistenceP09Test.java` — bounded new-envelope checkpoint-reader RED test and p03Scoped storage setup.

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| Read-only source/instruction/inbox inspection | Complete | Object reader, checkpoint reader, P09 fixture, and p03Scoped shapes traced. |
| Read-only method/reference review | Complete | Owned methods, imports, fixture routing, and no production edits inspected. |
| Compile/tests/heavy verification | Not run by assigned lease | Root owns serial verification. |

## Decisions

- Test the object-decoded consumer path directly and keep original counts/integrity unchanged; do not alter provider bytes or add a fake fingerprint.
- Skip unsupported p03Scoped wire shapes rather than manufacturing multi-entry or multi-row expansion data.
- Use the existing `OntologyP09StorageFixture`/filesystem store for the optional consumer test with a fresh run address and a canonical standalone envelope.

## Blockers

- Verification is root-owned and explicitly prohibited in this assignment; root must compile the frozen v4 state and run its leased checks.

## Exact next action

- Root to compile the frozen v4 state and confirm the expected RED results; no GREEN claim is made here.

## Resume checks

- Read `.workspace/ontology-use-implementation-20261018/development/p09-manifest-array-order-tests/root-inbox.md` before every edit, verification, and final handoff.
- Do not run Maven, tests, builds, provider/model/customer/source-capture commands, or full suites.

## Plan closeout destinations

- Durable decisions: P09 manifest wire-order acceptance correction.
- Remaining issues: Root implementation and frozen-v4 RED verification.
- Verification and output references: this progress file and root’s compile/test receipt.
