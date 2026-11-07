# Progress: fresh-r3-native-persistence-tests-20261029

- Status: IN_PROGRESS
- Agent role: Luna test author
- Model: Luna / xhigh (delegated test-author role)
- Started: 2026-10-29
- Last updated: 2026-10-29
- Scope: Add bounded native R3 regression tests for configured persistence/source reopen, source-map alias authority, bare-R3 compatibility, and exact fixed PAGE GENERAL_LINK authority reissue. Tests and docs only; no production edits, builds, tests, model calls, customer source/raw reads, or fabricated business outcomes.
- Owning plan: `docs/plans/evidence-ontology-fresh-recognition-thin-implementation-20261029.md`
- Approved inputs: Parent-authorized test-only work; approved current normative contract `docs/modules/evidence-ontology/reference-prior-corroboration.md`; neutral existing complete runtime fixture and scripted transport.
- Current branch/worktree: `codex/technical-analysis-cli-vue-deps` / shared source-code workspace.

## Completed

- Read root/scoped repository instructions, the owning plan and normative R3 contract, the native persistence review, and the assigned remediation reports.
- Confirmed the existing workspace has broad unrelated and in-progress changes; preserve them and edit only the current focused test and owning normative/progress documents.

## Current state

- Earlier unit added native R3 configured-runtime publish, fresh Reader, and map/resolution tamper selectors in `OntologyUseConfiguredRuntimeTest`, plus its neutral scripted R3 response support. Parent owns serial verification of those selectors and production wiring.
- Current unit adds `r3AuthorityReissuesSameSideAliasesAndCorroborationFromActualPrerequisites` in `OntologyScopedReferenceValidationTest`.
- The source-map regression uses the real neutral `multipleConcreteDefinitionsCase`, actual REFERENCE request/schema/validation/resolver, and its real prerequisite snapshots. It swaps two issued aliases from one LOCAL side and updates the entity and side projection catalogs while preserving alias keys and side task identity. It checks that raw/schema remain unchanged but resolver endpoint identity changes, and delegates acceptance/rejection to the planned authority reissue seam.
- This unit intentionally does not modify or extend the frozen Runtime canonical-reinstall fixture. Integrated Reader rejection of a fully coherent alias-map reinstall remains unproven; the existing Runtime map/resolution tamper covers a different mutation.
- Current follow-up adds a bare R3 control over the actual quote-mismatch LOCAL fixture: the authority gate must accept directory reissue without synthesizing corroboration, and the existing R3 validator assertions keep the invalid prior relation excluded.
- Current follow-up also adds fixed PAGE GENERAL_LINK coverage from `fixedPageGeneralLinkCase`: the literal corroboration protocol must reissue the frozen pair's exact side aliases from manifest tasks and authenticated LOCAL prerequisites. Test scope is alias membership only; PAGE material selection/physical-source proof remains with its existing producer/runtime gates.
- The bare-R3 control is added inside existing selector `OntologyScopedBindingRequestTest.oldReferenceV2AndBareV3CannotUpgradeAQuoteMismatchPrior`; it additionally asserts the resolver emits no corroboration proof.
- New selector `OntologyScopedReferenceValidationTest.corroboratingR3AuthorityReissuesFixedPagePairAndRejectsIncompleteIdentity` checks a real fixed pair, manifest task uses/entries/dependencies and PAGE roles; altered pair key, side use/task identity, a manifest with a missing PAGE root role, and missing prerequisite cases must reject.
- Corrected expected PAGE pair entry IDs to read the actual `technicalCandidate.leftEntryId` and `technicalCandidate.rightEntryId`; the earlier fixture material root `entryId` paths were empty. The test now asserts the actual `ontology-use-task-receipt-v1` schema and task entry/use lists. It no longer routes a receipt mutation through `verifyReferenceAuthority`, which only reissues endpoint/corroboration authority and does not own task-receipt verification. No fixture or production code changed.

## Changed files

- `src/test/java/org/sourceanalysis/app/artifact/OntologyUseConfiguredRuntimeTest.java` (earlier unit)
- `src/test/java/org/sourceanalysis/app/analysis/interpretation/ontology/ConfiguredCliFakeCodex.java` (earlier unit)
- `src/test/java/org/sourceanalysis/app/analysis/interpretation/ontology/OntologyScopedReferenceValidationTest.java` (current unit and expected-field-path correction)
- `src/test/java/org/sourceanalysis/app/analysis/interpretation/ontology/OntologyScopedBindingRequestTest.java` (bare-R3 compatibility assertion in the existing old-invalid control)
- `docs/modules/evidence-ontology/reference-prior-corroboration.md`
- `progress/fresh-r3-native-persistence-tests-20261029.md`

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| `git status --short` (workspace/source module) | Read only | Confirmed broad unrelated/in-progress changes; no cleanup performed. |
| Build or targeted tests | Not run by this agent | Parent owns serial verification; no build/test commands were run here. |

## Decisions

- Keep runtime persistence coverage in the existing configured runtime test and authority coverage in the existing reference validation test; do not alter Runtime fixtures while parent verification is running.
- Authority seam is `OntologyUseRequestAssembler.verifyReferenceAuthority(UseTaskManifest, String, ObjectNode, OntologyUsePrerequisites)`: R3 without a corroboration marker reissues only aliases; a bound new-protocol map reissues and compares qualification; both paths use actual prerequisites and must not self-authorize from saved map content.
- Frozen literal new-protocol dispatch must require its qualification marker at the outer authenticated caller. This helper lacks protocol context and cannot itself distinguish a marker removed from a new frozen-protocol publication; do not test or claim that responsibility through the bare helper.
- Preserve v12/R2 controls. Parent owns all serialized compile/test verification; this agent will not run commands that build, test, invoke a model, or scan customer sources.

## Blockers

- Parent owns serial compilation/selector execution. No build or tests were run by this agent.
- No test result is claimed by this agent. Parent must compile/run only the current selector after implementation and inspect the existing Runtime selectors separately.

## Exact next action

- Freeze test/doc edits and send the exact selectors plus helper/caller responsibility boundary to parent; address no production/runtime changes or verification output.

## Resume checks

- Re-read this file and confirm the same targeted files/status before edits.

## Plan closeout destinations

- Durable decisions: `docs/modules/evidence-ontology/reference-prior-corroboration.md`
- Remaining issues: owning plan and source-module backlog as directed by parent
- Verification and output references: source-module `progress/` until owning plan closeout
