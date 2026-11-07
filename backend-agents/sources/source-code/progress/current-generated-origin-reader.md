# Progress: current generated origin reader

- Status: COMPLETE
- Agent role: bounded generated-origin reader implementer
- Model: inherited parent model
- Started: 2026-11-01
- Last updated: 2026-11-01
- Scope: new OntologyGeneratedOriginReader, its focused test, and this handoff only
- Owning plan: docs/plans/evidence-ontology-current-record-correction-subplan.md
- Approved inputs: saved immutable v8 publication; one ISOLATED_GENERATED relation; independent frozen fixture
- Current branch/worktree: shared existing worktree; unrelated changes preserved

## Completed

- Read existing Store stream API, old scoped/isolated validation, and source-scoped guidance.
- Confirmed the real append-only profile: four ordered response-v2 BUILD readings, one slot each, empty effective baseline.
- Focused positive test established RED with `bounded generated-origin reader is missing` after the independent fixture installed its real five-file publication.
- Implemented the finite streaming selector and defensive metadata carrier; no legacy parent or whole-byte reopen.
- Java 17 compile and all five focused tests passed, including the independent real-store five-file fixture and directly relevant negatives.
- Retained classes and observed RED/GREEN receipts under `.workspace/ontology-current-record-correction-subplan-implementation-20261101/origin-reader/` without deleting temporary originals.

## Current state

The owned reader unit is ready for Root integration. It authenticates stored bytes, metadata and selection only; Root owns canonical authority, source proof, Loop/Overlay integration and durable owner documentation. Two catalog visitor passes choose indices before materializing selected rows, so rows whose key/task occurs after source fields do not force unselected body materialization. Real-data execution of this new Reader is not claimed by this unit's fixture checks.

## Changed files

- progress/current-generated-origin-reader.md
- src/test/java/org/sourceanalysis/app/analysis/knowledge/OntologyGeneratedOriginReaderTest.java
- src/main/java/org/sourceanalysis/app/analysis/knowledge/OntologyGeneratedOriginReader.java
- Parent-authorized ignored verification artifacts in `.workspace/ontology-current-record-correction-subplan-implementation-20261101/origin-reader/`

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| Read-only source/material inspection | COMPLETE | No model, tests, source scan or production-data writes |
| Java 17 focused positive test, missing Reader | EXPECTED RED | 1 test failed on the missing capability assertion |
| Java 17 compile, new Reader + focused test only | PASS | Independent classes retained in origin-reader/green |
| DirectJUnit OntologyGeneratedOriginReaderTest | PASS | 5 tests successful, 0 failed; 4226 ms |

## Decisions

- No complete parent reopen, source tree, synthetic partial input, new provider call or generalized profile.
- Use verified payload visitors and Jackson; retain selected records/read evidence plus identity metadata.
- Historical inputSha256 remains a recorded assertion; this reader does not claim full Input semantic replay.

## Blockers

None for this owned unit. Whole-plan integration, actual upstream authority and source verification remain Root-owned.

## Exact next action

Root integrates VerifiedFacts into the bounded Loop gate, supplies independently authenticated selected native outcomes, and runs the separately coordinated real material gate. Do not call this carrier correction authorization or a complete v8/395 replay.

## Resume checks

Read this file, inspect assigned-path Git status, and coordinate the verification slot with Root.

## Plan closeout destinations

- Durable decisions: parent-owned business-view-derivation design
- Remaining issues: parent-owned child plan
- Verification and output references: parent delivery record

Retained receipt: `.workspace/ontology-current-record-correction-subplan-implementation-20261101/origin-reader/verification.json`.

API: public static `open(store, v8, selectedBuildTask, slot, relationPointer, candidateTaskRefs)` returns a private-constructor `VerifiedFacts`. Metadata getters return defensive copies. `verifiedBytes` and `streamedBytes` sum the separate Store passes; there is no whole-payload capture metric or once-IO claim.
