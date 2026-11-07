# Progress: Ontology closeout CLI regression tests

- Status: COMPLETE
- Agent role: Luna test design and writing
- Model: Luna / xhigh
- Started: 2026-11-02
- Last updated: 2026-11-02
- Scope: Direct regression tests for current-correction CLI v3 summary and early acceptance declaration checks. No production Java, POM, config, resource, historical document, or parent plan changes.
- Owning plan: docs/plans/evidence-ontology-current-thin-production-implementation.md
- Approved inputs: docs/modules/evidence-ontology/production-closeout-design.md §6 and current v29 source/test fixtures.
- Current branch/worktree: codex/technical-analysis-cli-vue-deps; shared worktree with pre-existing unrelated changes preserved.

## Completed

- Read repository scope, progress template, TDD guidance, production closeout design §6, the v29 runtime/formatter, and the existing saved-Candidate and request/run/output fixture patterns.
- Added direct v3 formatter regressions for old v1/v2 compatibility, pending new requests, zero-start accepted saved-patch adoption, queued unknown counts, controlled failure reason versus inherited `CONTRACT_INVALID`, missing terminal receipt, mode drift, supported outputs, and private-path canaries.
- Added a pure early-acceptance declaration precheck counterexample using the existing scripted saved-Candidate fixture; it checks planned-candidate, expected author/preimages, and metadata shape without passing Candidate to the new seam.
- Reported the impossible `NEW_REQUEST + APPLY` combination: the v17 new-request branch has no acceptance input and actual evaluation remains `PENDING_ACCEPTANCE`; `APPLY` is tested only for saved-patch adoption with zero starts.

## Current state

Test files are saved. The seven-argument formatter and five-argument precheck are invoked reflectively so the tests remain source-compilable while the production seams are absent. The CLI test had one incorrect `AnalysisRunRequestReference` package import, corrected from `artifact` to `runtime`. After the first JUnit attempt exposed invalid repeated-character identifiers, all seed-derived IDs and digest fields now use actual SHA-256 hex values via `seedHash(char)`. The owning agent took over the official RED run because this agent's attempted classpath reconstruction did not match the active target layout; do not treat the earlier compile as verification of the latest seed edits.

## Changed files

- progress/ontology-closeout-cli-tests-20261102.md
- src/test/java/org/sourceanalysis/app/adapter/cli/SourceAnalysisCliCommandResultTest.java
- src/test/java/org/sourceanalysis/app/analysis/knowledge/OntologyCurrentPatchAcceptanceTest.java

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| `git status --short` | Read-only check completed before edits | Worktree contains extensive pre-existing changes; target acceptance test and parent plan are already untracked. |
| `javac --release 17 -proc:none -implicit:none -sourcepath "" -cp target/classes:target/test-classes:<target/ontology-closeout-test-classpath.txt> -d <private-temp> OntologyBoundedCurrentRefinerTest.java OntologyCurrentPatchAcceptanceTest.java SourceAnalysisCliCommandResultTest.java` | Passed before seed correction | exit 0; output `/private/tmp/ontology-cli-tests-javac.rVFovs`. This does not verify the current seed edits. |
| Official targeted JUnit after seed correction | Handed to owning agent | This agent stopped on the owning agent's instruction before another Java run. The attempted classpath reconstruction failed before execution; see `.workspace/ontology-parent-closeout-implementation-20261102/cli-seed-compile.log`. |

## Decisions

- Owning agent runs the official targeted RED verification using the active target classpath; no further Java commands are started from this subtask.
- Reuse the existing acceptance fixture and never construct a hand-written Candidate or business answer.
- Preserve all existing files and only patch the exact requested test file(s) after the result seam is fixed.
- Test matrix uses only legal mode/state combinations: `NEW_REQUEST` with one start and `PENDING_ACCEPTANCE`; `ADOPT_SAVED_PATCH` with `APPLY` and zero starts.

## Blockers

- None for this subtask. RED/GREEN verification is handed to the owning agent.

## Exact next action

Owning agent runs the targeted RED pass using its verified active target classpath, then production implementation/review proceeds under the parent plan.

## Resume checks

- Re-read this progress file and run `git status --short` before further edits.
- Check the exact test files for concurrent changes before patching.

## Plan closeout destinations

- Durable decisions: docs/modules/evidence-ontology/production-closeout-design.md §6 (owned by the parent agent).
- Remaining issues: owning plan checklist (owned by the parent agent).
- Verification and output references: owning delivery/progress record (owned by the parent agent).
