# Frontend HTTP index canonical publication — GREEN

Status: GREEN — module-local publication seam complete; formal R1 execution wiring remains separate.

This work unit owns only module 6's canonical `frontend-http-index-v1` publication and strict typed reopen. It preserves the historical `jdt-artifact-policy-set-v1.json` and adds a separate complete technical policy set. Formal R1 execution wiring, Step05 consumption, and frontend analysis behavior are outside this change.

The direct RED contract was `TechnicalArtifactQueryAgentTest#frontendHttpIndexModuleSixPublicationReopensTypedRowsBoundToR0AndR1`: it originally failed at test compilation only because `FrontendHttpIndexModulePublisher` did not exist. The frozen selector is now GREEN.

## Implemented contract

- `FrontendHttpIndexModulePublisher` is the only new production seam. It accepts only the canonical module store, writes one `frontend-http-index-v1` JSONL payload, and fresh-reopens that exact typed index.
- The JSONL contains HEADER, FILE, SOURCE_UNIT, COMPONENT_USE, HTTP_REQUEST, ENTRY_LINK, and DIAGNOSTIC rows. SOURCE_UNIT is de-duplicated from `(sourcePath, sourceSha256, sourceUnitRange, sourceUnitKind)` and COMPONENT_USE is deterministically derived from the stored request instance and wrapper edge; neither row starts a second parser or frontend model.
- HEADER binds the complete projected R0 `SelectedSourceBasis`, the R1 module-6 address, and R1 controls. Reopen additionally checks the store reference/receipt, module version, descriptor, completion, exact upstream references, source-basis projection, controls, source identities, complete request/link closure, wrapper-range containment, and all derived rows.
- `tools/repository-run/technical-analysis-artifact-policy-set-v1.json` is a new complete technical policy example: it retains all 42 historical JDT-policy entries unchanged in content and adds only the three v1 environment/readiness/frontend policies. The historical `jdt-artifact-policy-set-v1.json` remains unchanged.

## Verification

| Command | Result |
| --- | --- |
| `mvn -Dmaven.repo.local=/private/tmp/source-analysis-technical-m2 -o -t .mvn/toolchains.local.xml -DskipITs -Dtest=TechnicalArtifactQueryAgentTest#frontendHttpIndexModuleSixPublicationReopensTypedRowsBoundToR0AndR1 test` | GREEN: 1 test, 0 failures, 0 errors, 0 skipped; Surefire 0.811 s, Maven 38.455 s. |
| `git diff --check -- <changed module-6 files>` | passed. |
| static policy comparison | passed: new policy has all 42 historical entries byte-equivalent as JSON objects plus exactly the three new keys; JSON syntax is valid. |

## Deliberate limits

- No formal R1 `collect-code` producer calls this publisher yet, so no command produces this module solely because the persistence seam is GREEN.
- No Step05 consumer/reopen integration, customer Maven, JDT, customer Node/npm execution, or frontend language expansion was added.
- The named selector is the only Maven test run in this work unit; no full suite was requested or run.
