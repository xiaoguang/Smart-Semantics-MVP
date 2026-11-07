# Progress: Current selected canonical outcome reader

- Status: COMPLETE
- Agent role: Narrow native outcome reader implementation
- Model: inherited GPT-6 Sol
- Started: 2026-11-01
- Last updated: 2026-11-02
- Scope: Only OntologySelectedCanonicalOutcomeReader.java, its focused test and this handoff. v4 LOCAL Step06/12 inline source map; v4 Step07/6 separate pair/map only.
- Owning plan: docs/plans/evidence-ontology-current-record-correction-subplan.md
- Approved inputs: Parent API approval; real-gate.json; native-upstream-shapes.json.
- Current branch/worktree: codex/technical-analysis-cli-vue-deps; pre-existing work preserved.

## Completed

- Read native schemas, store visitor verification and published outcome reopening contracts.
- Confirmed API and limits with parent: 8 MiB per selected row, 64 MiB total; explicit rejection without truncation.
- First real-store fixture compiled and failed for the intended missing-reader assertion (one test).
- Implemented and verified the LOCAL inline-map vertical slice before the separate pair/map branch.
- LOCAL GREEN passed, then separate PAIR/map positive failed at the LOCAL-only address gate; implemented the v4 pair/map branch and observed GREEN.
- Added directly related scope/source/header/task-uniqueness/digest/drift/row-limit/defensive-return checks; final focused 9/9 pass after formatting.
- Formatted only the owned Java source and test with google-java-format 1.36.1 using an explicit JDK 26 tool JVM; production/test compilation remains Java 17.
- Saved source/test hashes and complete verification references in `selected-outcome-reader/delivery.json`.
- Corrected the real native map-header regression after reviewer evidence: pair result context has `executionComplete`; pair SOURCE_MAP context does not. The initial fixture had copied the field incorrectly. Real-shape RED reproduced both pair-positive failures; minimal header/cross-header checks now pass 10/10 focused tests.
- Independently inspected all native LOCAL/PAIR/map rows for the real failure-shape regression, preserved full physical SHA values and recorded native-v4-outcome-union-observation.json. Added two direct cases; RED was 11 pass/1 fail at the real locate303 gate before implementation.
- The minimal repair accepts paired null map/hash placeholders only for unselected rows, keeps outcomeSha256 mandatory and every selected required map non-null, and cross-compares full-stage per-task declared map hashes/null masks across pair/result payloads without recomputing unselected subvalues. Final focused 12/12 GREEN; serial slot and new classpath returned to Root.

## Current state

The native-failure repair is complete with 12/12 focused cases. Read-only inspection confirmed one v1 schema and taskRef identity throughout: LOCAL has 93 SUCCEEDED/object-map rows; PAIR has 224 SUCCEEDED/object-map, 76 BLOCKED_BY_DEPENDENCY/null-map and two PROVIDER_FAILED/object-map outcomes. Pair result rows do not contain inline sourceMap; the separate map payload retains all 302 task rows, including 76 explicit null placeholders. Full task sets, per-task declared map hash/null masks and header counts agree, and all three full physical file hashes remain unchanged. Root owns the real gate; this child did not execute it or call a model.

## Changed files

- progress/current-selected-outcome-reader.md
- src/main/java/org/sourceanalysis/app/analysis/knowledge/OntologySelectedCanonicalOutcomeReader.java
- src/test/java/org/sourceanalysis/app/analysis/knowledge/OntologySelectedCanonicalOutcomeReaderTest.java

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| git status --short --untracked-files=no | Read | Existing changes preserved |
| Java17 focused test compile + DirectJUnit RED | Intended failure | Missing selected reader; fixture install succeeded; 1/1 failed |
| Java17 LOCAL focused GREEN | Passed | 1/1 |
| Java17 PAIR focused RED | Intended failure | 1 passed/1 failed at LOCAL-only address gate |
| Java17 PAIR focused GREEN | Passed | 2/2 |
| Java17 direct and post-format final focused checks | Passed | 9/9 in each run; no compile warnings |
| Java17 native map-header regression RED | Intended failure | 8 passed/2 failed at incorrect map required-fields gate |
| Java17 native map-header focused GREEN | Passed | 10/10 after minimal fix and formatter; no compile warnings |
| Java17 native failure-shape regression RED | Intended failure | 11 passed/1 failed at locate303 on the real nullable-map shape; original 10 retained |
| Java17 native failure-shape focused GREEN | Passed | 12/12 after the bounded repair; no compile warnings, existing SLF4J no-provider notice only |
| git diff --check for owned files | Passed | No whitespace errors |

## Decisions

- Two store visits per selected payload: complete verify + stream/index, then complete verify + stream/capture. Report all four I/O passes through verifiedBytes and streamedBytes.
- Header/sourceKey/scopeReceipt/member and selected-row identity/hash checks remain strict. Caller independently binds sourceBasis; this reader does not claim source semantic validation.
- Preserve saved contract-invalid responses and their statuses.
- Parent owns durable design synchronization in this same work unit; this agent does not edit owners or plans.
- Parent clarified that only selected tasks recompute outcome/map subvalue hashes. All payload physical SHA/EOF, all row task uniqueness, header/member/version/type checks remain verified; this reader does not claim unselected subvalue hashes or semantics.
- Native v4 nullable-map producer witnesses: OntologyCheckpointPublisher.useResultRecords lines374–378 and OntologyCatalogPublisher lines1059–1065; legacy OntologyCheckpointReader lines415–430 preserves the same nullable map/hash pairing. Null maps are placeholder rows, not omitted stage members. OntologyUsePublishedOutcome.validate lines247–256 distinguishes null-preparation from prepared provider failures; no alternate outcome wire version exists in the checked publication.
- Implemented repair keeps outcomeSha256 mandatory, permits null sourceMapSha256 only on unselected rows, checks each inline/map null/hash pairing, and cross-compares all pair/map declared hashes without recomputing unselected subvalue hashes or reopening their semantics. All null placeholder rows still participate in task uniqueness, exact header membership/count and full EOF checks.
- `descriptors()` returns the complete authenticated receipt inventory; read counts cover only selected payloads. `selectedRowCount` counts physical captured rows, including a separate map row.
- 64 MiB total cap is implemented but no >64 MiB fixture was constructed; the 8 MiB selected-row rejection was exercised. Parent requested no further large negative fixture.

## Blockers

- None for the repaired header/failure distinctions. Real files were inspected one JSONL row at a time, with only scalar/type/member metadata retained; this Agent ran no real-data Java gate.
- Root must independently close sourceBasis/run/scope and cross-selection LOCAL prerequisite membership before authorizing downstream consumption.

## Exact next action

Root resumes its real gate using native-failure-union-green/classpath.txt, prepending any newer Root-owned factory classes. This child has no remaining source edits or heavy work. The Reader still does not authenticate the caller's source basis or authorize dispatch.

## Resume checks

Read this progress file, git status and the parent's API decisions.

## Plan closeout destinations

- Durable decisions: parent-owned business-view-derivation.md
- Remaining issues: parent owning plan/backlog
- Verification and output references: .workspace/ontology-current-record-correction-subplan-implementation-20261101/selected-outcome-reader/

Keep this handoff while the owning plan remains active.
