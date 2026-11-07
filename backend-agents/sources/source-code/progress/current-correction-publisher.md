# Progress: Current correction publisher

- Status: COMPLETE
- Agent role: Current-record correction writer-v25
- Model: inherited from parent
- Started: 2026-11-02
- Last updated: 2026-11-02
- Owning plan: docs/plans/evidence-ontology-current-record-correction-subplan.md
- Scope: OntologyCatalogPublisher.java new publishCurrentRecordCorrection method, new adapter/cli/OntologyCurrentCorrectionPublisherTest and this progress. No Reader, Runtime, verifier-constructor, Import, semantic/renderer or existing resource edits.
- Worktree: codex/technical-analysis-cli-vue-deps; existing unrelated changes preserved.

## Completed

- Inspected existing publishProtectedByTarget, v24 business-view publisher, ConfiguredByTargetCorrectionVerifier and v25 five-file Atomic gate.
- Sent exact proposed five-artifact field sets to Root before tests or production changes.
- Coordinated receipt field naming with the Core owner; the configured verifier supplies wrapper, original output and upstream without publisher-derived business answers.
- Root confirmed all five artifact field sets. Runtime independently adds publicationRunId, parent refs, execution, sourceReferences and exact sourceScope/sourceBasis hashes to the Core receipt; candidate run identity is not the publication run.
- Core confirmed beforeFull/candidateAfterFull/effectiveAfterFull are always objects for every evaluable saved candidate; invalid raw answers cannot construct this wrapper.
- Wrote five focused tests first and observed five intended missing-overload RED failures. An initial missing test-launcher dependency was corrected separately and retained as a harness diagnostic.
- Added the v25 publisher and parent-requested shared public static currentRecordCorrectionDocuments projection (three ObjectNode bodies and two ArrayNode header/entry pairs). The projection is non-authorizing and owns its input copies.
- Exposed only the test Fixture and publish helper to the same package for Root's independent controlled Reader tests.
- Java17 compiled only Publisher and the focused test; all five tests passed, including real isolated v25 store installation/reopening and exact projection/persisted-body equality.
- Released the serial slot and latest classpath to Root; this child has no remaining production edits or heavy verification.

## Current state

Complete: v25 metadata publication is verified by five focused cases. Tests use a controlled package-local verifier and isolated real artifact installation, explicitly not source authentication. Root owns actual source callback authentication, Reader replay and Runtime integration. No Java verification slot is held.

## Decisions

- Reuse the existing ConfiguredByTargetCorrectionVerifier and its package-private construction boundary; do not add a capability constructor.
- Producer v25, current-business-view five schemas v3 and recipe-v15; preserve original WITHHELD/formal false and semantic-review state.
- Keep only the public derived view in catalog. Private log retains full small before/candidate/effective record, exact receipt and historical output; it must not duplicate the large derived view.
- Exact upstream list comes from verifier; all payloads use existing standalonePayload/jsonlPayload/install.
- Writer must reject a non-closed wrapper, receipt mismatch, source-basis/original-output/scope drift and unsafe public data before installation. It does not independently recalculate business meaning.
- Root owns centralized durable owner-design synchronization and separate Reader/Runtime wiring.
- Runtime supplies execution mode/tasks/modelStarts and sourceReferences; the writer preserves them and checks only the approved closed execution shape. It never derives dispatch counts from candidate run equality.
- Public deterministic five-file projection shares the same schema/field/hash construction with Reader after each caller's separate verifier authentication. Its mutable returned nodes are independent of wrapper/receipt inputs; the map is immutable.

## Changed files

- progress/current-correction-publisher.md
- src/main/java/org/sourceanalysis/app/analysis/knowledge/OntologyCatalogPublisher.java (new publisher, pure projection and its two private shape helpers)
- src/test/java/org/sourceanalysis/app/adapter/cli/OntologyCurrentCorrectionPublisherTest.java

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| git status --short --untracked-files=no | Read | Existing unrelated changes preserved |
| Java17 focused test compile and DirectJUnit before implementation | Intended RED | Five tests fail for missing publishCurrentRecordCorrection, after correcting a separate launcher-classpath omission |
| Formatter on new block/test | Guard caught collateral format | Source --lines unexpectedly reformatted existing prefix hunks; saved diagnostic snapshot and restored 14 whitespace-only hunks against Root's baseline after whole-prefix non-whitespace/literal equality proof |
| Existing prefix restoration | Pass | Prefix before new block byte-identical to the supplied baseline; new block and following suffix retained, no whole-file baseline overwrite |
| Java17 Publisher/focused test compile | Pass | Existing Publisher deprecated API note only; test compilation clean |
| DirectJUnit focused Writer metadata tests | Pass | Five found/successful, zero skipped/failed; no models or actual source authentication |

## Blockers

- None.

## Exact next action

Root continues Reader and Runtime integration using current-correction-publisher/green/classpath.txt. Root owns actual source verification and centralized owner-document synchronization.

## Resume checks

Read Root's latest artifact-key agreement and obtain the newest Atomic-v25 classpath before test installation. Never format the entire existing Publisher.

## Closeout

- Root centrally records final writer-v25 contract in the owner design.
- Logs and delivery receipt: .workspace/ontology-current-record-correction-subplan-implementation-20261101/current-correction-publisher/
