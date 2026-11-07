# Progress: Current correction plan runtime syntax

- Status: COMPLETE
- Agent role: Closed plan-v17 parser and dispatch predicates
- Model: inherited from parent
- Started: 2026-11-01
- Last updated: 2026-11-02
- Scope: OntologyConfiguredRuntime private SeparatedBusinessPlan detect/parse/predicates, one focused test, this progress and the parent-approved narrow owner syntax paragraph. No execution, freeze/version gate, Provider or real preparation changes.
- Owning plan: docs/plans/evidence-ontology-current-record-correction-subplan.md
- Approved inputs: Parent-confirmed v17 keys and owner current-record design; existing v16 grammar and SeparatedFileDeclaration.
- Current branch/worktree: codex/technical-analysis-cli-vue-deps; unrelated work preserved.

## Completed

- Read existing private plan parser/predicates and approved owner/subplan.
- Parent confirmed exact root/branch/candidate keys, existing `{file,sha256}` declaration, empty-but-explicit historicalPolicies, duplicate-file rejection and strict AnalysisRunId.
- Added the parent-approved exact grammar and authority boundary immediately after the existing owner migration bullets.
- Wrote six focused cases first; observed the intended 6/6 missing-v17 RED before production edits.
- Added only private SeparatedBusinessPlan detect/parse/helper/predicate changes. Historical v15/v16 routing is preserved; declaration files are not opened.
- Compiled the assigned Runtime and focused test with Java17 and observed 6/6 GREEN. Formatted only the new test, never the whole Runtime.
- Released the serial slot and Runtime source ownership to Root for the following execution integration.
- Added the parent-requested independent expectedAuthor declaration. The seventh regression first proved missing expectedAuthor was accepted; the final parser rejects missing/empty/blank/non-text values, and all seven cases pass.

## Current state

The seven-case syntax/predicate unit is complete, including required independent expectedAuthor. Later acceptance matching must use it exactly. This is an operator declaration, not account identity authentication. Root owns subsequent execution integration and freeze/version gates. The verification slot and Runtime ownership are released.

## Changed files

- progress/current-correction-plan-runtime.md
- src/main/java/org/sourceanalysis/app/adapter/cli/OntologyConfiguredRuntime.java (private SeparatedBusinessPlan only)
- src/test/java/org/sourceanalysis/app/adapter/cli/OntologyCurrentCorrectionPlanRuntimeTest.java
- docs/modules/evidence-ontology/business-view-derivation.md (one parent-approved closed syntax paragraph only)

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| git status --short --untracked-files=no | Read | Existing changes preserved |
| Java17 focused test compile + DirectJUnit before implementation | Intended RED | 6 failed: v17 detect/parse missing and no currentRecordCorrection predicate |
| google-java-format 1.36.1 on new test only | Pass | Runtime not reformatted |
| Java17 single-file Runtime compile | Pass | Existing deprecated API note only |
| Java17 focused test compile + DirectJUnit after implementation | Pass | 6/6 tests, 0 skipped, 0 failed |
| Java17 expectedAuthor regression before parser change | Intended RED | 7 found, 4 passed/3 failed; new case proves a missing independent author was accepted, two positive controls reject the then-unknown field |
| Java17 Runtime + focused test compile and DirectJUnit with expectedAuthor | Pass | 7/7 tests, 0 skipped, 0 failed; only existing Runtime deprecated API note |

## Decisions

- v17 keeps v16 root fields and adds exactly one currentRecordCorrections item with mutually exclusive newRequest/adoptSavedPatch.
- File declarations remain existing absolute canonical `{file,sha256}` references. Parsing does not read declared files or grant source/dispatch/adoption authority.
- Empty historicalPolicies is syntactically valid; actual policy history must close at later authenticated boundaries.
- v17 inputCheckpoint is baseViewCheckpoint; currentRecordCorrection true, compactReadiness/scopedReference false. Old v16 routing remains exact.
- adoptSavedPatch requires independent nonblank textual expectedAuthor; parsing neither reads an author from acceptance nor authenticates an account identity.

## Blockers

- None.

## Exact next action

Root continues the separate current-correction execution unit. This child has no remaining source changes; final classpath/logs are under current-correction-plan-runtime/expected-author-green.

## Resume checks

Read this progress, Git state, and Root's latest Runtime ownership message before edits.

## Plan closeout destinations

- Durable decisions: docs/modules/evidence-ontology/business-view-derivation.md current-record plan-v17 syntax paragraph
- Remaining issues: parent owning plan/backlog
- Verification and output references: .workspace/ontology-current-record-correction-subplan-implementation-20261101/current-correction-plan-runtime/

Keep this handoff while the owning plan remains active.
