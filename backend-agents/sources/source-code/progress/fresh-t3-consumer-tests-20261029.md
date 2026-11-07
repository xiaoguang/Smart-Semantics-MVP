# Progress: T3 refinement consumer tests

- Status: RED TEST AUTHORING (root serial run pending)
- Agent role: Test author
- Model: GPT-6
- Started: 2026-10-29
- Last updated: 2026-10-29
- Scope: Correct the T2C pilot's two source-map taskRef assumptions from root's focused run; add three focused V3 overlay/fresh-view consumer tests. Tests only; no production edits or test/build execution.
- Owning plan: `docs/plans/evidence-ontology-fresh-recognition-thin-implementation-20261029.md` T3 and the remediation design section A; parent T2C scripted execution fixture correction.
- Approved inputs: Existing canonical LOCAL test fixture/menu, existing `OntologyRefinementMaterialV2Test` material fixture helpers, current exact task-result CLI contract, and root's test-run diagnostics.
- Current branch/worktree: Shared user-approved dirty checkout.

## Completed

- Corrected the T2C pilot to bind task identity through the published outcome/result row, compare the exact source-map payload and canonical hash, assert the existing eight-field task-result CLI envelope, and capture the complete published outcome JSON outside the checkpoint try-block for the later CLI equality assertion. Documented both test-only fixes in the T2C report.
- Added three direct V3 material/overlay/Fresh-view tests using the existing canonical LOCAL fixture and exact candidate menu. They cover issued candidate endpoints without baseline copies, a same-slot declared object, raw response/support retention, source-unit receipt separation from candidate/adoption state, Fresh detail-owner projection, unbound local/wrong-category endpoints, foreign task scope, source-facet fingerprint drift, and independent COMPUTATION candidate preservation.
- Added `.workspace/fresh-recognition-thin-remediation-20261029/reports/v3-overlay-consumer-tests.md` with exact selectors and remaining persistence/authentication gaps.
- Follow-up to the T3 v2 serialized run: clean v1 observations are asserted in ordinary valid references rather than the invalid-record eligibility table; the R3 SOURCE_SELECTION fixture now cites an issued physical unit whose `selectionRefs` include its exact selection key. V1/v2 success assertions report only validator diagnostics, and the wrong-unit case mutates comparison-level `sourceMatches`. The rich R2 fixture's failure diagnostic now exposes its saved link results, validation, and a compact candidate summary.
- Added two finite protocol-boundary RED selectors using actual Factory-generated packets: frozen v1/v2 protocol plus input-v3/input-v4 matching/crossing, and source-map-bound menu equality/omission/wrong-body/projection cases. Both test the planned Assembler APIs through reflection so the sources compile before Terra adds those entry points.
- Corrected the CLI responder to flatten issued reference units from input-v3's flat list or input-v4's body-scoped menus. Added one Publisher consumer RED in the existing P09 publication-integrity suite: a real Factory v2/input-v4 packet under frozen outer v1 must reject before physical source replay, without a provider response.
## Current state

- These fixture corrections and new RED selectors are unverified. Root/Terra must rerun the two corroboration selectors and the rich v8 selector serially before calling their positive controls green. The environment-gated D1 link-slot scaffold is not enabled by the existing rich-parent selector. The Publisher RED expects a planned reflection overload; configured run-bound Reader coverage remains the existing Native Adoption positive/tamper selectors, not a protocol-crossing negative; see the report.

## Changed files

- `src/test/java/org/sourceanalysis/app/artifact/OntologyUseConfiguredRuntimeTest.java` (source-proof fixture correction)
- `src/test/java/org/sourceanalysis/app/analysis/knowledge/OntologyFreshCandidateViewTest.java` (V3 consumer cases)
- `.workspace/fresh-recognition-thin-remediation-20261029/reports/affected-execution-tests.md` (correction note)
- `.workspace/fresh-recognition-thin-remediation-20261029/reports/v3-overlay-consumer-tests.md`
- This progress record.
- `.workspace/fresh-recognition-thin-remediation-20261029/reports/r3-prior-corroboration-v2-tests.md` (latest fixture boundaries and diagnostics)
- `src/test/java/org/sourceanalysis/app/analysis/interpretation/ontology/ConfiguredCliFakeCodex.java` (input-v3/v4 evidence-menu access)
- `src/test/java/org/sourceanalysis/app/analysis/interpretation/ontology/OntologyScopedBindingPublicationIntegrityTest.java` (Publisher crossed-protocol negative)

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| Focused code/contract reads | Read-only | Confirmed `OntologyUseMaterials.taskSourceProof` excludes taskRef and the existing `ontology-task-result-v1` test envelope. |
| Focused V3 consumer test authoring | Complete; not executed | Exact selectors are listed in `v3-overlay-consumer-tests.md`; root owns serialized RED/GREEN verification. |
| T3 corroboration/rich-parent fixture correction | Written; not executed | Exact changed files and remaining unverified results are listed in the D1/T3 seam report. |
| Parent-started compile | Stopped by root before valid completion | Root found the try-local outcome reference in the T2C fixture; the test now captures its JSON for the full query equality assertion. No rerun was performed here. |

## Decisions

- Bind task identity through `OntologyUsePublishedOutcome.taskRef()` and the result row's `outcome.taskRef`; bind source-map integrity through exact payload equality and canonical sourceMapSha256.
- Use the actual canonical LOCAL response/menu from this test class for V3 candidate identities; the positive case verifies the detail candidate is not copied into baseline root objects.
- Schema-invalid wrong-category replies are tested at the schema boundary; schema-valid but unbound local references are tested at overlay/consumer behavior.
- Exclude old root identity/schema-version mismatch diagnostics from endpoint-auth rejection assertions, so version dispatch failures cannot masquerade as the requested behavior.

## Blockers

- The latest serialized v1/v2/rich-parent results are still unresolved; see `.workspace/fresh-recognition-thin-remediation-20261029/reports/r3-prior-corroboration-v2-tests.md`. Exact Publisher/fresh-reader unit-witness authorization and persistence/replay parity remain outside this test phase and are listed in the active plan.

## Exact next action

- Root runs the exact selectors serially, then wires Publisher and fresh-reader validation separately.

## Resume checks

- No production/resource edits, tests/builds, model/live calls, customer/raw reads, or subagents.

## Plan closeout destinations

- Durable decisions: T3 object-key and source-unit evidence contracts in the active plan/design.
- Remaining issues: Publisher/fresh-reader evidence-unit authentication and adoption authorization remain separately gated.
- Verification and output references: reports in `.workspace/fresh-recognition-thin-remediation-20261029/reports/` and root's focused RED run.
