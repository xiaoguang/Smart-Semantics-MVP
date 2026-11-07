# Progress: native R3 persistence and source verification

- Status: IN_PROGRESS
- Agent role: bounded production implementation
- Model: delegated production agent
- Started: 2026-10-29
- Last updated: 2026-10-29
- Scope: v16 R3 dispatch, source verification, row-v3 publication, verified reader and existing B/Fresh consumers
- Owning plan: docs/plans/evidence-ontology-fresh-recognition-thin-implementation-20261029.md
- Approved inputs: current frozen-source interfaces, direct test fixtures and RED report
- Current branch/worktree: shared workspace

## Completed

- Inspected scoped design, existing core and parent-observed direct RED.

## Current state

- Protocol, source authentication, versioned row, Reader and B/Fresh consumers implemented and frozen for parent serial verification.

## Changed files

- src/main/java/org/sourceanalysis/app/adapter/cli/OntologyConfiguredRuntime.java
- src/main/java/org/sourceanalysis/app/runtime/OntologyUseExecutionContext.java
- src/main/java/org/sourceanalysis/app/runtime/PersistedOntologyRunExecutor.java
- src/main/java/org/sourceanalysis/app/runtime/OntologyArtifactReader.java
- src/main/java/org/sourceanalysis/app/analysis/interpretation/ontology/OntologyUseRequestAssembler.java
- src/main/java/org/sourceanalysis/app/analysis/interpretation/ontology/OntologySourceSupport.java
- src/main/java/org/sourceanalysis/app/analysis/knowledge/OntologyCatalogPublisher.java
- src/main/java/org/sourceanalysis/app/analysis/knowledge/OntologyCheckpointReader.java
- src/main/java/org/sourceanalysis/app/analysis/knowledge/OntologyFreshCandidateView.java
- src/main/java/org/sourceanalysis/app/artifact/AtomicCanonicalPublicationEngine.java
- docs/modules/evidence-ontology/reference-prior-corroboration.md
- .workspace/fresh-recognition-thin-remediation-20261029/reports/native-r3-persistence-implementation.md
- This progress file.

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| git status --short | Completed | Pre-existing workspace changes preserved. |
| Parent native R3 RED | 2 failures, 0 errors | v16 still freezes R2 protocol; t3-native-r3-red.log. |

## Decisions

- Parent owns serial compilation and targeted tests; no tests, builds, models, customer raw or subagents here.

## Blockers

- Source has not been compiled or validated; exact behavior remains subject to parent direct tests.

## Exact next action

- Parent to serially compile changed main classes and run the two native R3 selectors, then related old controls.

## Resume checks

- Inspect status and coordinate before further edits.

## Plan closeout destinations

- Durable decisions: reference-prior-corroboration owning design.
- Remaining issues: parent integration handoff.
- Verification and output references: parent serial verification.

Parent serial javac identified a local name collision in the publisher; the local and its references are renamed. Recompilation and targeted tests remain pending with parent.

Parent confirmed the canonical persistence roundtrip RED: equal integral values can reopen as different Jackson number-node types. The two reissue comparisons now use CanonicalJsonCodec bytes; physical checks remain in place. Parent verification is pending.

Authority unit: reissued entity and side directories and closed corroboration from exact LOCAL prerequisites; dispatch, publisher and independent Reader call the gate. Fixed page pairs use exact frozen membership in the material-free gate; actual request generation still checks material page locators. Parent javac and targeted authority/native tests pending.

Bare R3 compatibility RED was confirmed by parent; the gate compares qualification only if present, while native v16 caller sites require it. Fixed-page membership extracted from existing generation checks; parent compilation and targeted positive/negative controls remain pending.
