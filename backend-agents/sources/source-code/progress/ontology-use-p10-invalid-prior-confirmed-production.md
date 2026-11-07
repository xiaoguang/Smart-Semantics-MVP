# Progress: ontology-use-p10-invalid-prior-confirmed-production

- Status: COMPLETE
- Agent role: Production developer
- Model: gpt-5.6-terra / xhigh / Fast
- Started: 2026-10-19
- Last updated: 2026-10-19
- Scope: Confirmed P10 consumer RED plus root-authorized finite P05 planner correction: retain a schema-bound `REPORT_ONLY` proposal for an actual invalid prior C record, and recognize the existing scoped invalid-SHA preparation gap without admitting the record or pairing an unverified page.
- Owning plan: `docs/plans/evidence-ontology-use-first-implementation.md` (P10), with the active response contract at `docs/modules/evidence-ontology/source-first-response-contract.md` §12.4.
- Approved inputs: `AGENTS.md`; root coordination inbox; the P11/P10 RED receipt; the direct consumer test; current consumer source; current response contract.
- Current branch/worktree: Shared dirty source-code worktree; unrelated edits are preserved.

## Completed

- Read the source-agent instructions, current coordination inbox, the supplied RED receipt, P10 direct test, and response-contract §12.4.
- Confirmed the current throw is `OntologyUseCatalogConsumer.proposals(...)` requiring `targetPriorRef` to be in the validity-only `records` map.
- Applied the P10 consumer correction: a typed `OntologyUsePrerequisites` snapshot proves a non-validity target is an actual prior record only for a schema-bound `REPORT_ONLY` proposal; candidate records, admission, dependencies, formula inputs, and graphs still use only the valid-record map.
- Bound the P10 exception to the actual manifest direct dependency edge: the proposal task must list the target task in `dependencyTaskRefs`, and the typed complete-record check must resolve the target in that direct prior response. A same-task, unrelated, wrong-category, or wrong-path target remains invalid.
- Recorded root's P05 extension: the first missing-page case already plans; the second, invalid-SHA case at `OntologyUseRequestFactoryTest` line 176 fails before the intended `INVALID_SOURCE_SHA` preparation gate.
- Applied the P05 correction: the existing locator gate also recognizes exactly `SOURCE_SHA_MISMATCH` with `INVALID_SOURCE_SHA`, while retaining the established locator, entry, use, selection/unit scope checks and leaving the page outside the verified pairing set.
- Updated the P10 response contract and P05 input-contract current-implementation facts. No generative model, network access, customer execution, build, or test was used.

## Current state

- The valid-record map must remain the only source for displayed candidate business records, admission, dependencies, formulas, and graphs.
- The requested target is a typed complete C-record location in the actual stored C response but is intentionally absent from `validReferenceCatalog`; its B correction is `REPORT_ONLY`.

## Changed files

- `src/main/java/org/sourceanalysis/app/analysis/knowledge/OntologyUseCatalogConsumer.java` — `3a1763df12be4a7a016470045bec54e24ad6d645462487d0cf6dc589ab7e898c`
- `src/main/java/org/sourceanalysis/app/analysis/interpretation/ontology/OntologyUseTaskPlanner.java` — `f16947d9c8a330cc5e2a8bfaf13ef709aac82a4f6efb173e2ca29501b2ccc355`
- `docs/modules/evidence-ontology/source-first-response-contract.md` — `66d7894865f4dac5ab8fde6c4983c7297d39f7c84b344068be7853305d7a3d7d`
- `docs/modules/evidence-ontology/source-first-input-contract.md` — `2a5fbc5051eb692f9c4b649858eee497aeb9661adc85c06180e74f550d88af48`
- `progress/ontology-use-p10-invalid-prior-confirmed-production.md` — current implementation handoff.

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| Supplied P11/P10 direct-test receipt | RED confirmed | The exact test compiles and fixtures/assertions pass until `proposals(...)` rejects the invalid target at line 1354. |
| Static source review | PASS | P10 retains the validity-only record map and requires manifest-direct plus typed-complete prior identity; P05 adds only the exact invalid-SHA pair before the existing scope and pairing gates. |
| Compile/test | NOT RUN | Root holds the heavy verification lease. |

## Decisions

- Reuse `OntologyUsePrerequisites` and its typed snapshot validation to prove a non-validity target is an exact registered record in the actual prior typed response; do not add directory scanning, parsers, reflection, or a second record index.
- Limit the relaxation to schema-bound `REPORT_ONLY` proposals. Accepted replacement/withdrawal paths continue to require the validity/admission record map.
- The P05 extension is limited to the existing `SOURCE_SHA_MISMATCH` plus `INVALID_SOURCE_SHA` gap/impact pair and retains locator, entry, use, selection/unit, and unverified-page checks.
- The manifest direct-dependency check is required even though the stored response schema already constrains correction branches; an earlier but unrelated outcome cannot satisfy the consumer boundary.

## Blockers

- Root verification remains required; this is not a production failure or an authorization blocker.

## Exact next action

- Root: compile and run `OntologyCatalogConsumerP10Test#invalidPriorCRecordIsReportOnlyWithoutDroppingRawDiagnosticsOrGoodRecords` and the named P05 invalid-SHA request/planner regression containing `OntologyUseRequestFactoryTest#rejectsAffectedLocalBeforeProviderWhenP02RequiresMissingPageOrInvalidPageSha`.

## Resume checks

- Read the root coordination inbox before every edit, verification, and final handoff.
- Do not run builds or tests; root owns that lease.
- Verify the four source/contract hashes listed above before consuming this handoff.

## Plan closeout destinations

- Durable decisions: `docs/modules/evidence-ontology/source-first-response-contract.md` §12.4 and `docs/modules/evidence-ontology/source-first-input-contract.md` §8.2.
- Remaining issues: root-owned focused compilation and named P10/P05 direct tests.
- Verification and output references: `.workspace/ontology-use-implementation-20261018/verification/p11-p10-invalid-prior-correction-red-final-20261019-receipt.json`.
