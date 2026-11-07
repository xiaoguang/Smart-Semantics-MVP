# Progress: current record projection

- Status: COMPLETE
- Agent role: Finite deterministic native-to-current relation projection
- Model: inherited GPT-6 Sol
- Started: 2026-11-01
- Last updated: 2026-11-01
- Scope: Add only the package-private projection helper, its focused fixture tests and this handoff. No source/model access, actual data changes, old Importer changes or new authority claims.
- Owning plan: docs/plans/evidence-ontology-current-record-correction-subplan.md
- Approved inputs: Parent's bounded task; docs/modules/evidence-ontology/business-view-derivation.md current-record design; existing exact Importer ID and typed-reference rules.
- Current branch/worktree: codex/technical-analysis-cli-vue-deps; shared source-code directory. Unrelated changes preserved.

## Completed

- Read applicable instructions, approved current-record design and test-writing guidance.
- Ran repository git status before edits.
- Confirmed the old current-view ID hashes canonical `{checkpoint, kind, key}` and identified its finite typed-reference paths.
- Proposed a pure `project(retainedNative, currentOrigin, dependencyIds, acceptedEndpointBindings, savedOperationFacet)` API to parent.
- Parent accepted the API, exact one-pass current-ref mappings and string-only operation/relationFacet witnesses.
- Wrote the metadata-only focused fixtures before implementation and established the explicit missing-helper RED.
- Added the bounded helper and replaced temporary missing-class reflection with typed calls.
- Focused Java 17 GREEN passed 5/5 tests; released the serial test slot to the parent immediately.
- Added existing Publisher public-card equivalence and a focused two-stage fieldConnections regression.
- Established the fieldConnections RED (`expected object:accepted-a`, actual `current:a`), then implemented the exact historical second-stage remap and passed all 7/7 tests.
- Formatted only the two new Java files with installed google-java-format 1.36.1 and JDK 26 after supplying its installed CommonMark dependencies.
- Preserved the original RED/GREEN log copies under the owning plan's `.workspace/ontology-current-record-correction-subplan-implementation-20261101/current-record-projection/`; original `/private/tmp` logs remain untouched.

## Current state

The helper is implemented and directly verified. It returns a new complete private relation; the caller remains responsible for authenticating every witness, mapping, origin and public comparison. The existing Publisher's public projection matches the literal expected card while private evidence remains in the complete record. No generative product content was produced. The parent owns integration and broader current-record flow verification.

## Changed files

- progress/current-record-projection.md
- src/test/java/org/sourceanalysis/app/analysis/knowledge/OntologyCurrentRecordProjectionTest.java
- src/main/java/org/sourceanalysis/app/analysis/knowledge/OntologyCurrentRecordProjection.java

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| git status --short | Read | Existing unrelated changes preserved |
| Java 17 focused compile/DirectJUnit positive selector | Expected RED | Compile passed; 1/1 failed with explicit missing-helper assertion / ClassNotFoundException. `/private/tmp/current-record-projection-red/test.log` |
| Java 17 focused full class before implementation | Expected RED | All 5/5 failed for missing helper. `/private/tmp/current-record-projection-red/all-test.log` |
| Java 17 focused helper/test compile + DirectJUnit | GREEN | 5/5 passed, 0 skipped/aborted, 420 ms. `/private/tmp/current-record-projection-green/{compile,test}.log`; existing Jackson fields deprecation note only |
| Java 17 fieldConnections selector before fix | Expected RED | 1/1 failed on missing exact accepted remap. `/private/tmp/current-record-projection-field-red/test.log` |
| Java 17 focused helper/test compile + final DirectJUnit class | GREEN | 7/7 passed, 0 skipped/aborted, 652 ms. `/private/tmp/current-record-projection-final/{compile,test}.log`; existing Jackson fields deprecation note only |
| google-java-format 1.36.1 | Passed | JDK 26 and installed Guava/CommonMark dependencies; only the two new Java files formatted. Initial ad-hoc formatter classpath lacked CommonMark and was corrected locally. |
| git diff --no-index --check /dev/null <each owned file> | Passed | Both new Java files and this progress file have no whitespace errors. |

Durable local verification log copies: `.workspace/ontology-current-record-correction-subplan-implementation-20261101/current-record-projection/{red,green,field-red,final}/`. These preserve the important outputs above without deleting or replacing their original paths; no test class/output trees were copied.

## Decisions

- Retain all native payload, states, arrays, quote and sourceReview by deep copy.
- Set both key and id to the exact historical current-view identity; retain existing originalFrom/originalTo, otherwise preserve the native endpoints there.
- Rewrite only existing finite typed paths with exact supplied dependency mapping followed by exact accepted endpoint remaps. Unknown mappings and ambiguity reject; no business meaning, fuzzy matches, merge or arbitrary self-loop rejection.
- Saved operation/relationFacet are explicit caller-supplied existing witness values; the helper neither invents their values nor authenticates them.
- Initial dependency projection traverses connections, not fieldConnections. The later exact accepted endpoint phase traverses both, matching the historical Importer rules. Native references inside fieldConnections stay unchanged; only already-current references matching an accepted source are remapped.
- The authenticated real-gate receipt binds retained-native digest f9bebdc… and lists 26 native record keys: connections is present, fieldConnections is absent. This fixture regression covers the profile's general historical rule without claiming that field occurs in the selected real relation.

## Blockers

- None. Serial verification slot released after 7/7 GREEN. No source/model/395 execution or actual-data writes occurred.

## Exact next action

Parent integrates the package-private helper into its separately authenticated current-record flow and owns any integration verification. This helper task has no remaining implementation work.

## Resume checks

Read this file, git status and the owning plan before continuing; preserve old Importer bytes and actual artifacts.

## Plan closeout destinations

- Durable decisions: docs/modules/evidence-ontology/business-view-derivation.md (parent integration)
- Remaining issues: owning plan and parent delivery record
- Verification and output references: `.workspace/ontology-current-record-correction-subplan-implementation-20261101/current-record-projection/`

Keep this handoff while the owning plan is active.
