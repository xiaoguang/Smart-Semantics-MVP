# Progress: ontology-use-p09-versioned-storage-contract-design

- Status: IN PROGRESS
- Agent role: P09 canonical-storage production lane
- Model: gpt-5.6-terra / xhigh Fast
- Started: 2026-10-18
- Last updated: 2026-10-18
- Scope: Field-level P09 canonical-storage production against the approved response contract; private v8 configuration/runtime wiring remains a later work unit.
- Owning plan: `docs/plans/evidence-ontology-use-first-implementation.md` P09
- Approved inputs: User P00–P13 approval, source-scoped instructions, current P08 APIs, P08–P11 read-only audit, root coordination inbox.
- Current branch/worktree: Shared dirty worktree; unrelated changes preserved.

## Completed

- Read the root inbox, source-scoped instructions, formal README and contract, plan, P08 production handoff, and the P08–P11 seam audit.
- Inspected current P08 typed results and current v1 publisher, reader, canonical engine, artifact reader, configured runtime, and execution seams.
- Wrote response contract §11 with exact v2 three/five-file matrix, JSONL/standalone fields, typed publication/reader/checkpoint APIs, v1/v2 gating, private v8 identity and dispatch, and finite verification targets.
- Updated formal README §5 to index the P09 boundary and separate the P08 private result-set version from the canonical JSONL version.

## Current state

- The design handoff remains the governing field-level contract. The finite v2 canonical-storage seam has been implemented: compact outcomes, exact LOCAL checkpoint publication/reopen, exact R/C/B catalog publication, source-map separation, `WITHHELD` admission, v2 engine inventory/version gates, and the typed `CanonicalBusinessProcessPublisher.publishUses` forwarder. Private v8 configuration/runtime wiring is intentionally not started in this work unit.
- No build, test, provider, product model, customer execution, source capture, or deployment has run.
- Generative product-content inventory: none. This work writes deterministic engineering design only.
- Non-routine capability inventory: none; repository-local documentation writes only.

## Changed files

- `progress/ontology-use-p09-versioned-storage-contract-design.md` — this handoff.
- `docs/modules/evidence-ontology/source-first-response-contract.md` — new §11.
- `docs/modules/evidence-ontology/README.md` — §5 table and §5.1.2.

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| Read-only source/contract inspection | Complete | Exact existing v1 publication and P08 typed runtime seams traced. |
| Targeted document readback and path/status check | Complete | §11 and README §5 refer to the same versions, inventories and implementation status; only assigned documentation/progress paths changed. |

## Decisions

- Keep request-v7, output-v11, and user configuration-v5 unchanged.
- Keep the old v1/v6 reader branch strict; add an independent typed use branch.
- Keep the implemented private `ontology-use-round-result-set-v1`; use `ontology-use-round-result-v1` only for canonical result JSONL.
- New start writes private v8; old saved v6 remains exact. Step07 expands first checkpoint old single IDs plus current old pair IDs, then filters L prerequisites from the verified first checkpoint.
- Canonical outcome excludes recursive prepared packet and prerequisite snapshots; it stores actual response, validation, dynamic Schema, source-map reference and metadata. Raw transport answer remains in the private journal.
- P10 owns semantic admission, proposal treatment and graphs. P09 publishes only WITHHELD candidates and distinct program metric IDs.

## Blockers

- None.

## Exact next action

- Root verification lease: compile and run only `OntologyUsePersistenceP09Test` plus any immediate compiler correction required by it. Do not run a build or broader suite in this lane.

## Production handoff (2026-10-18)

- Added immutable `OntologyUseSelection`, `OntologyUsePublicationContext`, `OntologyUseCatalogInput`, `OntologyUseCheckpoint`, and package-local-access `OntologyUsePublishedOutcome`.
- `OntologyUsePublishedOutcome.rehydrate` compares canonical JSON identities and revalidates an actual response using the current `OntologyResultValidator` before reconstructing the private P08 DTO. A failed prepared dispatch remains failed; no response or validation is fabricated.
- Added the v2-only `publishUses` / `reopenUses` path alongside strict v1 APIs. It stores no `preparedSnapshot` or prerequisite snapshot in the canonical envelopes.
- Added Step07 `publishUses`, nested actual proposal-pointer collection under `comparisons`/`linkResults`, P07 program-metric candidate projection, and strict `WITHHELD` admission.
- Added v2 engine file/schema gates and `ontology-artifact-policy-set-v2.json`; the v1 policy file was not changed.
- Deliberately not changed: private configuration v8, configured runtime/CLI dispatch, P08 execution files, test fixtures, public request/output contracts, P10 admission/graphs/views.

### Verification note for root

`OntologyP09StorageFixture.policies()` begins with the legacy T10 registry and appends policies whose `artifactType + schemaVersion` pairs duplicate legacy flow/result/coverage entries. The registry currently rejects duplicate keys. This appears to be a P09 RED-fixture/policy-matrix mismatch, not a reason to weaken the production contract or alter the v1 registry. Confirm the intended v2 policy registry composition before changing the registry parser.

## Resume checks

- Read `.workspace/ontology-use-implementation-20261018/development/p09-versioned-storage-contract-design/root-inbox.md` before every edit, verification, and final handoff.
- No builds, tests, production/test edits, model calls, or customer execution.

## Plan closeout destinations

- Durable decisions: Response contract §11 and formal README §5.
- Remaining issues: P09 tests and implementation under root scheduling; P10 catalog/admission/graphs.
- Verification and output references: This progress file and final P09 design handoff.
