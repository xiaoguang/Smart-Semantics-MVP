# Progress: Technical frontend/Step03 direct tests

- Status: IN_PROGRESS
- Agent role: Luna/xhigh test author
- Model: GPT-6 Luna / xhigh
- Started: 2026-09-27
- Last updated: 2026-09-27
- Scope: Record the completed Step03 exact-snapshot negative and add one module-6 direct test proving configuration-file path/hash and `BASE_URL_UNRESOLVED` survive publication/reopen against a real prepared R0; config files remain distinct from parser-scanned FILE rows.
- Owning plan: `docs/plans/technical-analysis-cli-and-vue-cleanup-design.md`
- Approved inputs: prepared-source v3 R0 from `VerifiedSourceFileActivationRangeR0Fixture`, a separate technical Step02 publication, and a test-owned fake JDT session; no customer source, Node execution, or model.
- Current branch/worktree: Shared `codex/technical-analysis-cli-vue-deps` source-code checkout.

## Completed

## Current state

The selector now builds R0 with `VerifiedSourceFileActivationRangeR0Fixture`, which publishes the prepared-source v3 contract and the required `source-preparation-result.json` payload. It creates a separate technical-policy Step02 store over the same run store, runs an empty Spring MVC discovery through `ApplicationDiscoveryExecutor.executeTechnical`, and fresh-reopens that R1 publication before passing only R0's `source-inventory.jsonl` reference as Step03's claimed snapshot.

The previous selector setup was invalid: `ProgramGraphsPublicFixture` produced a legacy v2 R0, so the technical R1 branch rejected it before reaching Step03. After replacing that source with prepared v3 R0, the base technical policy file also failed to load because it is not the completed test policy set. The selector now uses the existing complete `ProgramGraphsPublicFixture.policiesForRuntimeTest` registry for the technical store. Both setup failures were corrected before the final run.

The final run successfully reopened prepared R0, published and reopened the empty technical R1 Step02 receipt, then failed only at the expected Step03 rejection assertion: the current publisher accepts `source-inventory.jsonl` as the claimed snapshot reference.

The module-6 config provenance test is added to `TechnicalArtifactQueryAgentTest`, reusing its canonical module-6 store/policy setup and `VerifiedSourceFileActivationRangeR0Fixture` for a real prepared R0. `SelectedSourceBasisProjector.fromPrepared` receives a fresh `SourcePreparationReader` result; `vue.config.js` identity comes from the independently reopened `VerifiedSourceTextSet`. The index contract requires a distinct `CONFIGURATION_FILE` row and a file diagnostic with the same R0 path/hash, not a synthetic scanned `FILE`. The test does not evaluate the saved JavaScript configuration or launch Node. Its named run produced a compile-time RED because `FrontendConfigurationFileRecord` is not yet defined; no test body ran.

The queued-profile identity test is now added separately as `TechnicalAnalysisSourceAdmissionTest#queuedCollectRunWithChangedConfigurationFileSelectionIsRejectedBeforeTools`. It changes only the selected `configurationFiles` set after queueing, while checking that both selected config files are verified text rows with matching hashes in the same prepared R0 inventory. The named run passed this fixture setup and produced the intended behavior RED at the profile-identity assertion: adding `public/index.html` left `technicalProfileRef` unchanged. The later explicit `--run` assertions are present but not reached; therefore tool non-start, QUEUED preservation, and no configuration evaluation are not yet verified by this run.

The Node selector, `TechnicalAnalysisSourceAdmissionTest#queuedCollectRunWithChangedEnabledNodeExecutableBytesIsRejectedBeforeTools`, holds the R0/configuration/JDT bytes and executable path fixed while changing only the test-owned Node executable bytes. Its first run exposed an assertion-direction mistake: the byte change correctly left `technicalProfileRef` equal, but the test had expected it to change; the preceding `toolchainRef` equality assertion passed, showing the missing identity. That run is not counted as a valid RED. The test now expects `toolchainRef` to change and `technicalProfileRef` to remain equal; it awaits a coordinated rerun. Helper/lockfile hashing will be tested separately through a test-owned pure identity seam and temporary copies; no YAML helper-path override or repository helper mutation is introduced.

## Changed files

- `src/test/java/org/sourceanalysis/app/analysis/code/publish/JavaCodeIndexPublicationSpecifierTest.java`
- `docs/analysis-steps/03-program-graphs.md`
- `progress/technical-step03-snapshot-descriptor-test.md`

The new module-6 selector and its owning contract update are in progress:

- `src/test/java/org/sourceanalysis/app/runtime/TechnicalArtifactQueryAgentTest.java`
- `docs/modules/technical-analysis/frontend-http-discovery.md`

The independent queued configuration-profile selector is in progress:

- `src/test/java/org/sourceanalysis/app/adapter/cli/TechnicalAnalysisSourceAdmissionTest.java`

The helper identity contract is updated in the owning module document:

- `docs/modules/technical-analysis/frontend-http-discovery.md`

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| `git diff --check` | PASS | No whitespace errors after replacing the legacy-v2 fixture. |
| `mvn -Dmaven.repo.local=/private/tmp/source-analysis-technical-m2 -o -t .mvn/toolchains.local.xml -DskipITs -Dtest=JavaCodeIndexPublicationSpecifierTest#rejectsTechnicalPublicationWhenSourceInventoryRefIsUsedAsSnapshotRef test` | SETUP ERROR (earlier attempts) | First, the legacy-v2 R0 failed Step02 with `APPLICATION_DISCOVERY_UPSTREAM_INVALID`; then the raw base technical policy set failed to load with `ARTIFACT_POLICY_REGISTRY_INVALID`. Neither was counted as RED. |
| Same targeted Maven selector | RED | 1 test, 1 assertion failure, 0 errors/skips. At line 321, AssertJ reported `Expecting code to raise a throwable`; Step01 and Step02 reopen checks had already succeeded. Maven total 22.181s; test 1.892s. |
| `mvn -Dmaven.repo.local=/private/tmp/source-analysis-technical-m2 -o -t .mvn/toolchains.local.xml -DskipITs -Dtest=TechnicalArtifactQueryAgentTest#frontendHttpIndexModuleSixPersistsConfigurationFileIdentityAndDiagnosticFromR0 test` | COMPILE-TIME RED | `FrontendConfigurationFileRecord` is missing at the import and two usages in `TechnicalArtifactQueryAgentTest`; no tests executed. Maven total 22.350s. |
| `mvn -Dmaven.repo.local=/private/tmp/source-analysis-technical-m2 -o -t .mvn/toolchains.local.xml -DskipITs -Dtest=TechnicalAnalysisSourceAdmissionTest#queuedCollectRunWithChangedConfigurationFileSelectionIsRejectedBeforeTools test` | RED | 1 test, 1 assertion failure, 0 errors/skips. Both selected configuration paths were verified as R0 text rows with exact hashes; at line 2069, `technicalProfileRef` remained equal after only the selection set changed. Later old-run/tool assertions were not reached. Maven total 27.480s; test 1.808s. |
| `mvn -Dmaven.repo.local=/private/tmp/source-analysis-technical-m2 -o -t .mvn/toolchains.local.xml -DskipITs -Dtest=TechnicalAnalysisSourceAdmissionTest#queuedCollectRunWithChangedEnabledNodeExecutableBytesIsRejectedBeforeTools test` | INVALID EXPECTATION (not counted) | 1 test, 1 assertion failure, 0 errors/skips. The Node byte change held `technicalProfileRef` equal as intended, but the draft incorrectly expected it to change; the prior `toolchainRef` assertion also passed, exposing the missing tool identity. Maven total 25.410s; test 1.672s. |

## Decisions

- Pass the prepared R0 `sourceInventoryRef` as both the claimed snapshot and `JavaCodeIndex.snapshotRef`; use the actual `verifiedSnapshotRef` for source preparation and Step02. Keep source Step01, distinct R1 destination, controls, and Step02 lineage valid.

## Blockers

- Step03 exact payload-descriptor validation is handed to root/Terra. The config-file selection RED is now GREEN under Terra. The Node executable identity test has corrected expectations and awaits a rerun; the previous result is not a valid RED. Helper/lockfile identity needs the internal pure function’s agreed typed API before its focused direct test; production changes remain outside this test task.

## Exact next action

Rerun only `TechnicalAnalysisSourceAdmissionTest#queuedCollectRunWithChangedEnabledNodeExecutableBytesIsRejectedBeforeTools` after Terra releases the Maven slot. A valid RED should show `toolchainRef` unchanged after the Node byte change. Then freeze the internal pure helper-identity API with root/Terra and add helper/lockfile tests using temporary copies; run only after coordination. The module-6 and config-file selection GREENs are complete.

## Resume checks

- Recheck shared `git status --short`; preserve root/Terra's current documentation edits.
- Confirm the source and discovery run IDs differ before invoking the publisher.

## Plan closeout destinations

- Durable decisions: `docs/analysis-steps/03-program-graphs.md`
- Remaining issues: root/Terra Step03 snapshot-descriptor validation.
- Verification and output references: this progress file.
