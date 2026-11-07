# Progress: ontology-use-p09-storage-red-tests

- Status: COMPLETE
- Agent role: P09 canonical-storage RED tests and finite fixtures
- Model: gpt-5.6-luna / xhigh Fast
- Started: 2026-10-18
- Last updated: 2026-10-18
- Scope: Add focused P09 typed canonical-storage tests and finite test fixtures only; no production, schema, prompt, or old-policy edits.
- Owning plan: `docs/plans/evidence-ontology-use-first-implementation.md` P09
- Approved inputs: User P00–P13/Fast/source-sending/engineeringcorrections approval, source-scoped instructions, P09 response-contract §11, P09 design handoff, existing T10 canonical-store fixtures, root coordination inbox.
- Current branch/worktree: Shared dirty worktree; unrelated changes preserved.

## Completed

- Read the current coordination inbox, source-scoped `AGENTS.md`, P09 design handoff, response-contract §11, formal README §5.1.2, existing T10 test and current storage/runtime seams.
- Confirmed P09 typed storage APIs are not present in production; tests must be RED against the intended §11 seam and must not add production aliases or a fake store.

## Current state

- P09 RED test and test-only storage bridge are added.
- P08 direct test now includes the fractional-count RED and only test-fixture mechanical fixes released by root.
- No test methods, builds, provider calls, customer execution, model calls, source capture, or external side effects have run in this task.
- Generative product-content inventory: none.
- Non-routine capability inventory: none; repository-local test/progress edits only.

## Changed files

- `progress/ontology-use-p09-storage-red-tests.md` — this handoff.
- `src/test/java/org/sourceanalysis/app/analysis/interpretation/ontology/OntologyUsePersistenceP09Test.java` — P09 typed checkpoint/catalog RED tests and real scripted execution fixture.
- `src/test/java/org/sourceanalysis/app/artifact/OntologyP09StorageFixture.java` — test-only bridge to existing T10 filesystem fixtures plus v2 policy entries.
- `src/test/java/org/sourceanalysis/app/analysis/interpretation/ontology/OntologyUseExecutionP08Test.java` — fractional count rejection RED and released journal/selection fixture corrections.

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| Read-only source/contract inspection | Complete | P09 §11 and existing T10 fixture seam reviewed. |
| P09 new-test javac compile-only, first pass | RED with mechanical diagnostics | 27 diagnostics; approved missing P09 classes/methods plus mechanical test errors, no test execution. |
| P09 new-test javac compile-only, second pass | RED with approved API diagnostics | 21 diagnostics; all remaining errors are absent P09 classes/methods, no mechanical diagnostics or test execution. |
| P08 direct + P09 new-test javac compile-only, final pass | P08 source compiles; P09 remains API RED | P08 has no diagnostics; P09 has the same 21 expected missing §11 API diagnostics; no test execution. |

## Decisions

- Reuse `OntologyT10CanonicalStoreContractTest` package-private fixture helpers and the actual filesystem canonical store.
- Keep old `publishSingles`/`reopenSingles` coverage untouched; new tests target typed `publishUses`/`reopenUses` and typed catalog publication separately.
- Assert actual response, validation diagnostics, dynamic schema, source-map, manifest, selection, failure denominator, and strict identity/tamper rejection; do not force boolean validity or invent references.
- The first compile pass exposed only test-side mechanical issues in addition to the expected absent P09 API; those issues are being corrected before the final RED receipt.
- P08 fractional count coverage uses the actual P08 result-set JSON and official `fromJson` seam; no production change was made.

## Blockers

- Verification is waiting for an explicit root inbox heavy-verification lease.
- P08 direct regressions are waiting for the root to finish the baseline behavior test and release the edit/verification lease.

## Exact next action

- Root/Terra implements the §11 typed storage seam; after the implementation lease, run the directly related tests and preserve the P08 baseline/validator coordination lease.

## Resume checks

- Read `.workspace/ontology-use-implementation-20261018/development/p08-regressions-p09-storage-tests/root-inbox.md` before every edit, verification, and final handoff.
- Do not run Maven, tests, builds, JShell, provider/model/customer/source-capture commands, or full suites without the explicit coordination lease.

## Plan closeout destinations

- Durable decisions: P09 response contract §11 and formal README §5.1.2.
- Remaining issues: P09 production implementation and root-owned verification.
- Verification and output references: this progress file, the existing P08 compile receipt, and the final compile-only receipt in the task handoff.
