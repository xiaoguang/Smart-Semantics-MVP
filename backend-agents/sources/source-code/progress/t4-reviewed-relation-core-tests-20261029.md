# Progress: T4 reviewed relation replacement core tests

- Status: READY_FOR_PARENT_VERIFICATION
- Agent role: Test author
- Model: GPT-6
- Started: 2026-10-29
- Last updated: 2026-10-29
- Scope: Add bounded neutral tests for reviewed relation replacement, correct the GENERAL_LINK R-v3 responder fixtures for core and configured-runtime tests, and add a focused source-map/manifest canonical-roundtrip regression. No production edits, build/test execution, live model calls, or raw/business reads.
- Owning plan: `.workspace/fresh-recognition-thin-remediation-20261029/reports/t4-canonical-relation-replacement-api.md`
- Approved inputs: Parent T4 task and existing neutral `OntologyFreshCandidateViewTest` and R-v3 validation fixtures.
- Current branch/worktree: Shared in-place checkout; preserve all unrelated and pre-existing changes.

## Completed

- Read the T4 API proposal and inspected the existing canonical Fresh projection, BUILD overlay, and R-v3 validator fixtures.
- Confirmed with root the exact opaque core boundary and test input factory before writing tests.
- Selected the existing neutral fixed-page GENERAL_LINK fixture and its original frozen Java/XML source documents. The R response will use that fixture's actual L snapshots, task refs, and response fingerprints.
- Added a positive core test for one accepted native R-v3 endpoint replacement across the effective relation, overview graph, normalized relation row, actual scope array, and unchanged sibling.
- Added bounded negative checks for a rejected decision, target preimage drift, and unsupported native `CONNECTIONS` authorization.
- Added a report documenting the exact core API, accepted wire fields, fixture provenance, selectors, and formal integration boundary.
- Added `OntologySourceSupportTest#verifiesIssuedEvidenceUnitsAfterCanonicalManifestAndSourceMapRoundtrip`. It proves the in-memory physical-source check first, reopens the actual task manifest and map through canonical persistence, inspects integral offset node types/value preservation, and requires the same byte verification to succeed after reopen.
- Recorded the cross-persistence numeric comparison contract in the R-v3 response owner document; it requires canonical/numeric semantic equality without stringification or narrowing casts.

## Current state

- Confirmed core seam: `OntologyReviewedRelationReplacement.verify(VerifiedReplacementInputs, ObjectNode)` returns an opaque `VerifiedReplacement`; `OntologyFreshCandidateView.projectWithReviewedRelations(OntologyRefinementInput, OntologyRefinementInput.EffectiveCatalog, List<VerifiedReplacement>)` applies a replacement before all Fresh consumers.
- Confirmed proposal factory: `forNativeReference(manifest, preparedR, rawR, prerequisites, sourceBasis, sourceTexts)` must internally parse, validate, resolve typed endpoints, and verify physical units. It does not accept a caller-supplied report or verification flag.
- Confirmed trusted Inputs factory: `VerifiedReplacementInputs.fromActual(input, effective, buildPrepared, buildReading, proposal)` binds the exact baseline and actual BUILD read.
- Core acceptance carries only the target preimage/identity, proposal raw/path/fingerprint, decision and recorded author/reason, allowed facets, and a real evidence witness. Publication re-open and historical budget authentication remain responsibilities of the formal outer wrapper.
- The actual fixed-page fixture has no labeled LOCAL process/action scope; the tests will compare the real scope arrays for exact preservation and the report will state that labeled-scope behavior is not exercised.
- Parent supplied `t3-native-r3-check2.log` with fresh-reader errors at `OntologySourceSupport.verifyIssuedEvidenceUnits` line 273. Source inspection shows a reissued private unit map is compared with `JsonNode.equals`; the new test captures `LongNode`→`IntNode` changes while asserting exact canonical JSON equality. The regression has not been run; root owns serialized verification.
- Parent's `t4-core-red.log` showed both Fresh selectors failed before behavior: the fixture passed the actual GENERAL_LINK request to the SOURCE_SELECTION `sourceResponseV3` builder, whose fixed-comparisons map is empty. This is a fixture setup error, not a product RED. The correction now retains the same actual GENERAL_LINK request, LOCAL snapshots, basis, and frozen source texts, starting from its existing neutral no-link response and converting one fixed-alias relation and quoted evidence to the R-v3 direction/unit form. The test report records that this is neutral fixture data, not a business relationship claim.
- Parent's `t3-native-r3-check3.log` shows the SourceSupport roundtrip regression passed. The two configured-runtime selectors initially failed because the test fixture assumed a SOURCE_SELECTION task while the actual v16 partial reference set contains GENERAL_LINK; this is a fixture assumption error, not missing source code. The tests now choose an actually selected GENERAL_LINK task, and a test-only env flag enables one neutral binding for that exact task and its issued fixed pair/unit. Default and v12 NO_LINK behavior remains unchanged. Both selectors assert a nonempty recomputed relation resolution.
- The T4 acceptance fixture now writes `canonicalResponseSha256` for canonical JSON object hashes and preserves the complete response object in the T4-only BUILD `ReadingResult`. Fixture metadata explicitly says no Provider transport bytes are represented; captured transport-byte authentication remains an outer-wrapper responsibility.
- No production, build, or test command was run by this author.

## Changed files

- `src/test/java/org/sourceanalysis/app/analysis/knowledge/OntologyFreshCandidateViewTest.java`
- `src/test/java/org/sourceanalysis/app/artifact/OntologyUseConfiguredRuntimeTest.java`
- `src/test/java/org/sourceanalysis/app/analysis/interpretation/ontology/ConfiguredCliFakeCodex.java`
- `src/test/java/org/sourceanalysis/app/analysis/interpretation/ontology/OntologySourceSupportTest.java`
- `docs/modules/evidence-ontology/source-first-response-contract.md`
- `progress/t4-reviewed-relation-core-tests-20261029.md`
- `.workspace/fresh-recognition-thin-remediation-20261029/reports/t4-reviewed-relation-core-tests.md`

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| Read-only API/fixture inspection | Complete | Identified existing Fresh, BUILD overlay, R-v3 validator, and physical source-unit verification fixtures. |
| Build/test commands | Not run | Parent owns serialized RED/GREEN verification. |
| Parent log review | Complete | The fresh-reader failure reaches `verifyIssuedEvidenceUnits` and reports `REFERENCE_V3_FROZEN_SOURCE_MISMATCH`; the new regression targets that persisted boundary. |

## Decisions

- Keep the old `project(...)` and existing producer-v8 behavior unchanged.
- Do not create test fixtures that self-mark arbitrary JSON as verified or claim Publisher/Reader source authentication.
- Do not claim labeled-scope coverage: the selected actual R fixture has no LOCAL process/action scope label; the new core test checks the actual scope array remains equal.
- Preserve exact source-unit integer values through canonical persistence; never weaken source checking through string values or narrowing casts.

## Blockers

- The new opt-in GENERAL_LINK fake response and nonempty-resolution selectors await root's targeted javac/test; they do not change the v12/default no-link path. T4 core selectors await root's rerun after canonical-response hash naming and actual BUILD reading response wiring. The source-support roundtrip selector passed in `t3-native-r3-check3.log`.
- Publication reopening, independent Reader verification, historical correction-budget authentication, and a non-empty labeled-scope fixture remain outside this core test unit.
- The SourceSupport roundtrip regression passed in the parent's `t3-native-r3-check3.log`; the persisted integer node-width issue was addressed by canonical-byte comparison, without stringification or narrowing.

## Ready for parent verification

The two configured-runtime fixture corrections and two T4 wire/reading-fixture corrections are frozen. The owner document now distinguishes canonical response identity from captured transport bytes. Root owns serialized compilation and the selectors below; this author ran no build or test commands.

The first parent javac pass found one local test-harness compile error: a scene-local `selectionKey` shadowed the method's existing variable. This follow-up only renames that local variable; no test or production behavior changes.

Parent's `t3-authority-t4-core-check2.log` passed the new authority selector. Both T4 selectors failed only because test reflection did not treat an `Integer` argument as compatible with the existing helper's primitive `int` parameter. The runtime selectors reached the new protocol and publication, but `response`/`programResolution` were null before later assertions. Follow-up changes add primitive boxing support, explicit neutral outcome/status diagnostics before dereferences, and a short test that parses the configured fake GENERAL_LINK response against the actual prepared v3 output schema.

Parent's `t3-t4-short-check.log` shows the authority selector still green; my new schema selector failed because the fake put `schemaVersion` in the response body although it is carried by the output schema `$id` and the body is closed. The T4 selector also exposed fixture task-scope drift: its candidate menu needs to be built from the same prerequisite task refs and actual records that scope the prepared read. I will correct only these two test-owned fixtures, without changing schema or scope checks.

Those fixture corrections are now frozen: the fake response body no longer adds `schemaVersion`, and the T4-only BUILD task scope is derived from every task ref actually present in its candidate/source menus. It does not hardcode task IDs or remove the scope validation. No tests/builds were run; the parent owns the short selector rerun.

Exact selectors:

- `OntologyUseConfiguredRuntimeTest#affectedV16ReferenceR3PublishesAndFreshReaderRecomputesProgramResolution`
- `OntologyUseConfiguredRuntimeTest#freshR3ReaderRejectsTamperedProgramResolutionAfterCanonicalReinstall`
- `OntologyScopedReferenceValidationTest#configuredNeutralGeneralLinkBindingMatchesActualReferenceV3OutputSchema`
- `OntologyFreshCandidateViewTest#acceptedNativeReferenceReplacesOneBuildRelationAcrossFreshViews`
- `OntologyFreshCandidateViewTest#reviewedNativeReferenceRejectsDecisionPreimageAndUnsupportedFacet`

The runtime/core compilation set must include the additional test harness source `src/test/java/org/sourceanalysis/app/analysis/interpretation/ontology/ConfiguredCliFakeCodex.java`.

## Resume checks

- Re-read the latest `t4-canonical-relation-replacement-api.md` and root response.
- Check current `OntologyFreshCandidateViewTest` and core classes for parallel implementation changes before edits.

## Plan closeout destinations

- Durable decisions: `.workspace/fresh-recognition-thin-remediation-20261029/reports/t4-canonical-relation-replacement-api.md`
- Remaining issues: Formal publication/Reader and correction-budget integration plus a non-empty labeled-scope replacement fixture remain separate coverage.
- Verification and output references: `.workspace/fresh-recognition-thin-remediation-20261029/reports/t4-reviewed-relation-core-tests.md`; parent-provided `t3-native-r3-check2.log`; parent-run serialized test log for `OntologySourceSupportTest#verifiesIssuedEvidenceUnitsAfterCanonicalManifestAndSourceMapRoundtrip`.
