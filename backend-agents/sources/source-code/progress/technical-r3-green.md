# Progress: technical R3 cross-run reading-material green

- Status: COMPLETE
- Agent role: production implementation
- Model: gpt-5.6-terra / xhigh
- Started: 2026-09-27
- Last updated: 2026-09-27
- Scope: Wire `assemble-materials --persistence-run <R2>` through the existing Agent/store, verify exact R0/R1/R2/R3 ancestry across source-preparation and technical policy stores, and publish/reopen technical Step05 v2 without JDT, Node, or SQL reparse. Preserve historical Step05 v1 readers. The completed strict slice fresh-reopens module 6 against the complete R0 basis and restores full source units from that same R0 text by saved UTF-16 range; the completed query slice admits only exact FINISHED R1/R2/R3 lineage to configured `inspect`/`artifact`.
- Owning plan: docs/plans/technical-analysis-cli-and-vue-cleanup-design.md, C7
- Approved inputs: Luna's behavioral RED `TechnicalAnalysisSourceAdmissionTest#assembleMaterialsPublishesR3FromExactR0R1R2WithoutTools`, which reached the Agent then returned `TECHNICAL_EXECUTION_NOT_CONNECTED`; no customer Maven/JDT/Node/model execution.
- Current branch/worktree: `codex/technical-analysis-cli-vue-deps` / formal source-code checkout

## Completed

- Read current R2 handoff, source-scoped instructions, C7/Step05 contracts, the supplied R3 selector, and the existing Step05 v1 data/publish seams.
- Confirmed the supplied R3 fixture intentionally has a disabled empty frontend index. It can prove route/provenance and zero-tool behavior only; it cannot prove frontend source-unit consumption.

## Current state

- `assemble-materials` now forms R3 from an exact finished R2, reopens R0 through the source-preparation store and R1/R2 through the technical store, invokes the existing material builder, publishes technical Step05 v2, and strictly fresh-reopens it. The verified path starts neither JDT nor Node and does not reparse SQL.
- The strict reader receives the full `SelectedSourceBasis`, fresh-reopens the HEADER's R1 module-6 receipt with that basis, R1 owner and controls, then validates every selected request/link and complete UTF-16 source unit against the reopened index. The R3 projector reads only the same R0 path/SHA/range and verifies the saved unit contains its wrapper call range.
- The newly introduced weak public `reopenTechnical(... VerifiedSourceInventoryReference, ...)` overload had no callers and could read technical v2 without fresh module-6/basis verification. It was removed after an exact call-site audit. Historical non-strict `reopen(AnalysisStepPublicationReference)` remains for v1 compatibility only; technical v2 has one public strict reopen path.
- The production model/Builder/Markdown patch supplies `FrontendSourceUnits`, a backward-compatible frontend extension to request/set/packet data, unique entry-link use selection, retained complete units, and `SELECTED`/`UNSELECTED`/`UNRESOLVED` request coverage. It does not parse Vue, start Node, or evaluate configuration files.
- The completed-query route now preserves FAILED/BLOCKED R1 observation unchanged and validates a separate FINISHED R1/R2/R3 lineage before inspection or artifact read: exact reopened R0 basis, saved request/output owner and operation, technical policy, cross-run upstreams, and installed retained publications. `CODE_READING_MATERIALS_V2` names only `code-reading-material-set-v2`; the v1 key remains unchanged.

## Changed files

- progress/technical-r3-green.md
- src/main/java/org/sourceanalysis/app/adapter/cli/TechnicalAnalysisConfiguredRuntime.java
- src/main/java/org/sourceanalysis/app/runtime/TechnicalArtifactQueryKey.java
- src/main/java/org/sourceanalysis/app/analysis/material/publish/CodeReadingMaterialPublisher.java
- src/main/java/org/sourceanalysis/app/analysis/material/publish/CodeReadingMaterialReader.java
- src/main/java/org/sourceanalysis/app/analysis/material/CodeReadingMaterialRequest.java
- src/main/java/org/sourceanalysis/app/analysis/material/CodeReadingMaterialSet.java
- src/main/java/org/sourceanalysis/app/analysis/material/DefaultCodeReadingMaterialBuilder.java
- src/main/java/org/sourceanalysis/app/analysis/material/CodeReadingMaterialMarkdown.java
- src/main/java/org/sourceanalysis/app/analysis/discovery/frontend/FrontendSourceUnits.java
- tools/repository-run/technical-analysis-artifact-policy-set-v1.json
- src/test/java/org/sourceanalysis/app/adapter/cli/TechnicalAnalysisSourceAdmissionTest.java (test-owned technical policy fixture only)
- docs/analysis-steps/05-business-flows.md
- docs/modules/technical-analysis/cli-and-runtime.md

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| `TechnicalAnalysisSourceAdmissionTest#assembleMaterialsPublishesR3FromExactR0R1R2WithoutTools` (Luna) | RED | 1 failure, 0 errors/skips; Agent reports `TECHNICAL_EXECUTION_NOT_CONNECTED` after real R0/R1/R2 setup. |
| `git diff --check` | PASS | No whitespace errors after the static route patch. |
| `jq empty tools/repository-run/technical-analysis-artifact-policy-set-v1.json` | PASS | The new technical Step05 policy JSON is valid. |
| `CodeReadingMaterialFrontendV2Test` (Luna) | RED | The selected Maven command reached test compilation only: 20 intended missing symbols for the frozen source-unit, selection, and coverage API; no test method ran. |
| `mvn -o -t .mvn/toolchains.local.xml -Dmaven.repo.local=/private/tmp/source-analysis-technical-m2 -Dtest=CodeReadingMaterialFrontendV2Test test` | BLOCKED AT TEST COMPILE | 36.984 s; production v2 symbols compile. Test fixture line 372 invokes private `ImmutableBytes(byte[])`; 0 tests ran. Test owner must replace it with `ImmutableBytes.copyOf(...)`. |
| `mvn -o -t .mvn/toolchains.local.xml -Dmaven.repo.local=/private/tmp/source-analysis-technical-m2 -Dtest=CodeReadingMaterialFrontendV2Test test` | PASS | 2 tests, 0 failures/errors/skips; BUILD SUCCESS in 23.209 s after the test-owned fixture correction. |
| `mvn -o -t .mvn/toolchains.local.xml -Dmaven.repo.local=/private/tmp/source-analysis-technical-m2 -Dtest=TechnicalAnalysisSourceAdmissionTest#assembleMaterialsPublishesR3FromExactR0R1R2WithoutTools test` | PASS | 1 test, 0 failures/errors/skips; BUILD SUCCESS in 6.862 s. Proves only R3 route/provenance plus disabled frontend and zero-tool behavior. |
| `mvn -o -t .mvn/toolchains.local.xml -Dmaven.repo.local=/private/tmp/source-analysis-technical-m2 -Dtest=CodeReadingMaterialPublicationTest#persistsAndReopensTechnicalV2FrontendSelectionAndCoverageThroughCanonicalStores test` | FIXTURE POLICY BLOCKER | Main/test compilation completed; the sole method ran and errored after 2.154 s with `ARTIFACT_POLICY_NOT_FOUND` when its existing canonical fixture resolved `CODE_READING_MATERIAL_SET/code-reading-material-set-v2`. The production technical policy was present; the test-only `ProgramGraphsPublicFixture` policy table needed the matching v2 entry. |
| `mvn -o -t .mvn/toolchains.local.xml -Dmaven.repo.local=/private/tmp/source-analysis-technical-m2 -Dtest=CodeReadingMaterialPublicationTest#persistsAndReopensTechnicalV2FrontendSelectionAndCoverageThroughCanonicalStores test` | PASS | 1 test, 0 failures/errors/skips; Surefire 2.218 s. The first post-policy run exposed generic Jackson's inability to hydrate `ModulePublicationReference.address` through its interface; the final rerun passed after the frontend receipt moved to the existing explicit canonical module-reference shape. |
| `mvn -o -t .mvn/toolchains.local.xml -Dmaven.repo.local=/private/tmp/source-analysis-technical-m2 -Dtest=CodeReadingMaterialPublicationTest#publishesAndReopensDisabledJavaMaterialUsingOnlyPersistedReferences+publishesAndReopensEnabledMaterialWithoutDuplicatingJavaOrXmlBodies test` | PASS | 2 tests, 0 failures/errors/skips; Surefire 3.536 s. Confirms the schema-selected v1 records and v1 typed reader still reopen the historical disabled and Java/XML material forms without frontend payload fields. |
| `mvn -o -t .mvn/toolchains.local.xml -Dmaven.repo.local=/private/tmp/source-analysis-technical-m2 -Dtest=TechnicalAnalysisSourceAdmissionTest#assembleMaterialsPublishesR3FromExactR0R1R2WithoutTools test` | PASS | 1 test, 0 failures/errors/skips. Root confirmed the final strict R3 rerun passed after the test-owned stale empty-coverage assertion was corrected. It exercises canonical install and fresh strict reopen with the exact R0/R1/R2/R3 fixture; it is not fixed-source Vue→SQL acceptance. |
| `git diff --check` | PASS | No whitespace errors after removal of the public weak technical-v2 reopen path and the durable-state updates. |
| `TechnicalAnalysisSourceAdmissionTest#assembleMaterialsPublishesR3FromExactR0R1R2WithoutTools` (Luna) | RED for completed-query slice | 1 test, 1 failure, 0 errors/skips; the strict R3 route passed, then configured `inspect` of FINISHED R1 returned `TECHNICAL_ARGUMENTS_INVALID`. This is the direct RED for the completed R1/R2/R3 query admission patch. |
| `mvn -o -t .mvn/toolchains.local.xml -Dmaven.repo.local=/private/tmp/source-analysis-technical-m2 -Dtest=TechnicalAnalysisSourceAdmissionTest#assembleMaterialsPublishesR3FromExactR0R1R2WithoutTools test` | PASS | 1 test, 0 failures/errors/skips; Surefire 5.547 s, Maven BUILD SUCCESS in 57.015 s. The same fixture verifies FINISHED R1/R2/R3 inspect plus R1 frontend, R2 persistence, and R3 v2-material artifact reads without tools or store mutation. |

## Decisions

- R0 must reopen only through the source-preparation policy store; R1/R2/R3 through the technical policy store. New v2 checks must be additive and leave v1 same-run reader contracts intact.
- The frontend v2 builder consumes only saved units and saved unique entry links. A missing/non-unique link, unavailable source unit, or uncollected backend entry becomes `UNRESOLVED`; a byte-budget overflow becomes `UNSELECTED` with a capacity reason. It does not infer a relationship from a route string alone.
- `code-reading-material-set-v1` stays byte/reader compatible. The technical producer must instead emit a distinct v2 schema and policy, never a v2 producer label over the v1 schema.

## Blockers

- No active production-design blocker for this work unit. The frontend v2 Builder, v2 canonical payload/non-strict typed reopen, strict R0/R1/R2/R3/module-6/source-unit fixture path, and completed-run configured query path are GREEN. Fixed-source Vue→SQL acceptance, broader forged-lineage/query-budget coverage, and v2 business consumers remain separate work.

## Exact next action

- Await a new explicitly assigned RED; do not extend query behavior from this fixture alone.

## Resume checks

- Re-read this file, `git status --short`, supplied R3 selector, and v1 publisher/reader before edits or verification.

## Plan closeout destinations

- Durable decisions: docs/analysis-steps/05-business-flows.md (in-memory v2 selection status updated); docs/modules/technical-analysis/cli-and-runtime.md (R3 route/query status after persistence GREEN)
- Remaining issues: fixed-source Vue→SQL acceptance, broader forged-lineage/query-budget coverage, and v2 business-consumer/version migration
- Verification and output references: named R3 selector only
