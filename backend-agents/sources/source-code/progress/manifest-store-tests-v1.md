# Progress: manifest-store-tests-v1

- Status: IN_PROGRESS
- Agent role: Luna/xhigh/Fast targeted canonical-store test author
- Model: gpt-5.6-luna / xhigh
- Started: 2026-10-19
- Last updated: 2026-10-19
- Scope: Direct artifact-store invariant and bounded-memory tests for the exact v2 use-manifest standalone payload branch. No production, resource, shared-contract, model, network, customer, compile, or test execution changes.
- Owning plan: `.workspace/ontology-use-implementation-20261018/development/manifest-store-tests-v1/`
- Approved inputs: Scoped `AGENTS.md`, root coordination inbox, source-first native-capacity addendum §7.1, existing T10/P09 policy and module fixtures, and current public store contracts.
- Current branch/worktree: Existing shared dirty worktree; unrelated changes are preserved.

## Completed

- Read the scoped instructions and coordination inbox; inbox currently has no updates.
- Confirmed the real module-store public seam, v2 exact three-payload requirement, P09 policy registry/control fixture, and fresh-handle reopen path.
- Confirmed no generative model or external source capability is planned or used.

## Current state

- Test implementation is under `src/test/java/org/sourceanalysis/app/artifact` only, with the smallest fixture bridge needed to obtain the actual planned `UseTaskManifest` from the existing frozen Step05 fixture.
- Added `OntologyUseManifestCanonicalStoreContractTest` with fresh-handle public-store install/reopen, independent old standalone byte/ID comparison, task-order retention, first/middle root-ID positioning, an unsorted last-position negative, Unicode/control/min/max integer wire values, and strict transport/identity/schema classifications.
- Per the root refinement, skipped the optional low-heap child because it would require a sizeable new process/input harness; the actual native v3 staged-reopen OOM remains the performance RED.
- No compile, test, build, model, provider, source, or customer execution has been performed; root owns serial verification.

## Changed files

- `progress/manifest-store-tests-v1.md` — this handoff.
- `src/test/java/org/sourceanalysis/app/artifact/OntologyUseManifestCanonicalStoreContractTest.java` — targeted public-store invariants.
- `src/test/java/org/sourceanalysis/app/artifact/OntologyP09StorageFixture.java` — exposes the actual planned v2 use manifest from the existing frozen Step05 fixture.

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| Read-only source/instruction/inbox inspection | Complete | Existing public store, P09 registry/module fixture, T10 canonical helpers, and use-manifest planner path traced. |
| Read-only post-edit review | Complete | Test paths, public seams, negative classifications, and low-heap scope reviewed; no execution performed. |

Exact selectors for root’s serial lease:

- `OntologyUseManifestCanonicalStoreContractTest#installsAndFreshReopensActualUseManifestWithIndependentCanonicalBytesAndId`
- `OntologyUseManifestCanonicalStoreContractTest#keepsIndependentArtifactIdCalculationForFirstAndMiddleRootPositions`
- `OntologyUseManifestCanonicalStoreContractTest#preservesExistingStrictNegativeClassificationsForUseManifestTransportAndIdentity`
| Compile/tests/build/model/customer execution | Not run | Explicitly prohibited by the assigned lease; root owns serial verification. |

## Decisions

- Use the real P09 policy registry, controls, frozen Step05 publication, and module inventory; do not invent a second store or generic fixture.
- Compare payload bytes and artifact IDs to an independent old standalone framing calculation, while retaining task order and exact existing codec behavior.
- Keep malformed transport, identity, schema, and non-use-schema checks at their existing error classifications; do not add semantic validation or weaken assertions.
- Add the 25 MB low-heap child only if preparation can remain in the ordinary parent process and the child performs only real store install/reopen work.

## Blockers

- None known. Root verification is intentionally pending; the inbox reports the native v4 run separately.

## Exact next action

- Add the bounded test and update this handoff before final review; then re-read the inbox before final handoff without executing verification.

## Resume checks

- Read `.workspace/ontology-use-implementation-20261018/development/manifest-store-tests-v1/root-inbox.md` before every edit, verification action, and final handoff.
- Do not run Maven, tests, builds, provider/model/customer/source-capture commands, or full suites.

## Plan closeout destinations

- Durable decisions: Source-first native-capacity addendum §7.1 and existing artifact contracts.
- Remaining issues: Root-owned targeted invariant checks, native v3 publish, and fresh-process reader acceptance.
- Verification and output references: Root’s serial verification receipts under the assigned workspace.
