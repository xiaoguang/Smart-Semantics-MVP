# Progress: ontology-use boundary regression tests

- Status: COMPLETE (oracle correction; root full40 verification pending)
- Agent role: Fast TEST author only
- Model: gpt-5.6-luna / xhigh
- Started: 2026-10-18
- Last updated: 2026-10-18
- Scope: Correct the two masked regression oracles and one impossible statement-reference assertion in the three existing ontology-use test classes only; no production, documentation, lifecycle build, broad test execution, source scan, network, model, subagent, or commit work.
- Owning plan: `docs/plans/evidence-ontology-use-first-implementation.md`, corrected P02/P04 boundary regressions
- Approved inputs: `AGENTS.md`, `progress/TEMPLATE.md`, `progress/ontology-use-p02-p04-corrected-review.md`, `docs/modules/evidence-ontology/source-first-input-contract.md` §§8.7, `docs/modules/evidence-ontology/source-first-response-contract.md` §§10.3/10.8/10.9, the three existing ontology-use test classes, and small neutral-shape rows from ignored `capacity-native-five` receipts.
- Current branch/worktree: Shared dirty worktree; all pre-existing changes are preserved.

## Completed

- Read the source-scoped instructions and progress template.
- Read the corrected review handoff and the owning input/response contract sections.
- Inspected the actual material-preparation, XML-closure, XML-write, source-support, prerequisite, and response-validation paths before test edits.
- Confirmed no generative model or other content generation is planned: none.

## Current state

- The three existing target methods were corrected in place. No test method was added or removed, and current true guards remain untouched.
- The XML oracle inspects every `stmt-unmatched` body, separately requires that the original `<select>` remains present somewhere, and adds one saved-only nonexistent `DECLARED` reference whose raw status remains private without producing a missing-dependency gap.
- The prior-catalog oracle keeps the valid full-prior/report-only response assertion and moves the invalid-catalog expectation to `OntologySchemaFactory.forUseTask` itself.
- The shared-mapper oracle will assert two statement references with two rows each, entry ownership, and four entry-owned binding keys; it will not require one XML unit per column.
- All three corrected classes compile with OpenJDK 17.0.19. Only the two explicitly authorized selectors were executed; the mapper-binding selector was compile-checked but not run.
- The ignored native five-entry artifacts were used only to confirm the opaque `method:<sha>` plus actual name/simple declaring-type wire shape and the current mismatch receipt. No committed test will read `.workspace`.

## Changed files

- `src/test/java/org/sourceanalysis/app/analysis/interpretation/ontology/OntologyUseMaterialPreparationTest.java`
- `src/test/java/org/sourceanalysis/app/analysis/interpretation/ontology/OntologyXmlWriteBindingTest.java`
- `src/test/java/org/sourceanalysis/app/analysis/interpretation/ontology/OntologyUseContractTest.java`
- `progress/ontology-use-boundary-regression-tests.md`

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| Scoped source/contract/fixture inspection | PASS | Actual §8.7/§10.3 wire rules and current consumer paths identified. |
| Prior author compile | PASS (exit 0) | Historical receipt from the earlier six-test authoring pass; it does not verify these oracle corrections. |
| Corrected Java 17 three-source `javac` compile | PASS (exit 0) | `.workspace/ontology-use-implementation-20261018/verification/boundary-oracle-corrected-javac.log`; OpenJDK 17.0.19, three named classes only. |
| Exact two-selector Surefire execution | PASS AS EXPECTED RED (exit 1) | Two tests ran and both failed for the intended production defects. Exact log: `.workspace/ontology-use-implementation-20261018/verification/boundary-oracle-corrected-surefire.log`; JUnit XML: the two `boundary-oracle-corrected-Ontology*Test.xml` files. |
| Network/model/source scan/subagent/commit | NOT RUN | None used. |

## Decisions

- Correct only the three masked/impossible assertions named by the user; do not add product fields, compatibility shapes, or production behavior.
- A saved-only dependency is checked across all private source-unit bodies; a first-body-only assertion is insufficient.
- The invalid prior entity must fail while building the task-specific schema, not because a deliberately incomplete response omits `entityChecks.E2`.
- A shared mapper statement owns both column proofs for each entry; do not turn columns into separate source units.
- Assert `originalInventory.targetSourceRefs`, not the unrelated `addedSources.targetRefs` shape.
- Assert write evidence through its exact source reference plus context location; do not require a particular quote length.
- Keep unknown or conflicted ownership explicit and do not infer an owner from order, suffix, simple type names, or opaque key syntax.

## Blockers

- The reserved OpenJDK 17 compile passes. One malformed PATH invocation was rejected before Maven. The final exact two-selector run is 2 tests / 2 failures / 0 errors / 0 skipped: XML failure reports the unrelated saved dependency as an extra `stmt-unmatched` body; catalog failure reports that `forUseTask` did not reject the excluded prior entity reintroduced into operational catalogs. No production fix was made.

## Exact next action

- Return the corrected-test handoff and receipt paths; root owns any later full40 run and production remediation.

### Authorized selectors

- `OntologyUseMaterialPreparationTest#keepsUnmatchedSavedXmlDependencyPrivateWithoutAddingAnUnrelatedPieceOrGap`
- `OntologyUseContractTest#excludesAnInvalidPriorEntityFromOperationalCatalogsButKeepsItsCorrectionTarget`

## Resume checks

- Confirm only the three authorized test classes and this progress file changed for this work unit.
- Root should preserve the reserved verification lane; no additional verification was run in this turn.
- Preserve any actual root receipt; do not reinterpret focused test results as native five-entry semantic acceptance.

## Plan closeout destinations

- Durable decisions: this handoff and the owning source-first contracts.
- Remaining issues: root-owned full40 verification and any Terra production fixes exposed by these two expected REDs.
- Verification and output references: the two authorized selectors, the three changed test classes, and `.workspace/ontology-use-implementation-20261018/verification/boundary-oracle-corrected-*`.

