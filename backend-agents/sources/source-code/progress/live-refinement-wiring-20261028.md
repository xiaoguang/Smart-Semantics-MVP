# Progress: live refinement wiring

- Status: IN_PROGRESS
- Agent role: production wiring and owning design
- Model: inherited session model
- Started: 2026-10-28
- Last updated: 2026-10-28
- Scope: first-layer fast choice, versioned nonzero v2 refinement, publication, fresh Reader and candidate view
- Owning plan: docs/plans/evidence-ontology-business-view-production-migration.md; current user-authorized continuation
- Approved inputs: new same-source scoped catalog; old results only for comparison
- Current branch/worktree: shared workspace; preserve pre-existing changes and immutable live build

## Completed

- Scoped first-layer fast selection, frozen identity replay and Provider binding passed a targeted scripted CLI test.
- New v6/v14 refinement uses authenticated typed/mixed v4 parent, source menu, target slots and v2 fast material; v8 saves private raw and reading evidence, and a source-aware Reader independently reopens the parent and physical source.
- Following independent review, added v8 base-v2 guards, shared strict canonical candidate matcher with optional nonblank role, sequence-v2 evidence, and pre-install raw/response/slot/Overlay checks.
- Candidate projection now preserves final object snapshots, exact REFERENCE fixed-owned property/identity, same-binding reference/handoff, source-task scopes and safe v6 details. Two targeted pure projection tests passed.
- Durable design records current behavior and limits in docs/modules/evidence-ontology/business-view-derivation.md.

## Current state

- Fresh v8 display follow-up: observed LOCAL metrics may have businessQuestion but no businessName, and source scopes have no own graph. Following direct RED, the two display classes use saved metric labels, sanitized literal formula details, and per-scope nodes/explicit edges. Root compiled the display classes and the targeted tests passed 11/11 (`fresh-display-consumer-green.log`); real saved-run overlay export and browser interaction remain pending. The formal CLI export uses an immutable build and is unaffected by scratch edits.
- A separate source-assembly issue was traced: each locator currently embeds its whole physical file again in private originalBodies/bodyOrigins. The four prepared menus contain 416/249/181/211 locators over 86/81/57/63 physical files, with estimated duplicated bytes of 8.45/3.54/2.37/2.80 MB. The exact-path-and-hash deduplication design is deferred and not implemented; these measurements do not establish it as the main memory cost. Existing v6/v7 wire and the current zero-call v7 preflight are preserved, with no new source-assembly test or change.
- For the new live v2 tasks, the existing response-schema builder repeats large source-key enums, producing measured schemas of 215,711–525,977 bytes. After a direct synthetic RED, the v7/v15 implementation shares identical enum definitions with `$defs` while keeping source keys, model input, answers, and v6/v14 replay semantics. Root is compiling the two changed classes; direct GREEN and the v7 CLI/fresh Reader regression remain pending. Full actual request sizes and live Provider execution are not established by the schema-only measurement.
- Recovery in progress: scoped CATALOG reached canonical publication after 226 physical calls and exhausted its 8 GiB heap; the original run remains RUNNING with no output. Read-only inventory finds 226 same-run job directories with started, raw and terminal outcome files. Following the targeted RED, an opt-in saved-outcomes-only mode rejects missing prepared outcomes before budget or journal writes; the helper also denies provider calls. The targeted test passed all three cases, including strict same-run terminal reuse and no additional writes for missing or uncertain outcomes (`saved-only-direct-green.log`). The helper records actual classpath and binary differences from the initial frozen build. Actual recovery remains pending with root. The immutable live build remains untouched; a separate class overlay and a larger heap are required, which is not a memory fix.
- Root observed `review-deltas-v8-direct.log` RED for COMPUTATION technical records incorrectly reported as business issues. The bounded code change filters only the nine categories emitted by the actual computation directory and displays saved singular `field` and `mechanism` in v8 details. Compilation, the targeted GREEN and live page interaction remain pending with root.
- Latest two-task scripted CLI test reached and passed role, order, raw/response/slot/sequence/proposal rejection and v8 parent rejection; its final HTML assertion failed because the test expected private `instanceLocator.evidence` to be public. The test correction and final rerun are owned by root and Luna; it is not yet GREEN.
- The technical-category filtering change has not yet been verified. Unmapped nontechnical records still produce `UNPROJECTED_REGISTERED_*` issues and are not automatically confirmed business errors.
- Real first-layer execution is running on its separately frozen classes; it is not modified by these scratch changes. Scripted checks do not establish live semantic correctness or formal admission.

## Changed files

- progress/live-refinement-wiring-20261028.md
- docs/modules/evidence-ontology/business-view-derivation.md
- src/main/java/org/sourceanalysis/app/adapter/cli/OntologyConfiguredRuntime.java
- src/main/java/org/sourceanalysis/app/adapter/cli/SourceAnalysisCliCapabilities.java
- src/main/java/org/sourceanalysis/app/runtime/OntologyRefinementExecutionContext.java
- src/main/java/org/sourceanalysis/app/runtime/PersistedOntologyRunExecutor.java
- src/main/java/org/sourceanalysis/app/runtime/OntologyArtifactReader.java
- src/main/java/org/sourceanalysis/app/analysis/knowledge/OntologyCatalogPublisher.java
- src/main/java/org/sourceanalysis/app/analysis/knowledge/OntologyRefinementInput.java
- src/main/java/org/sourceanalysis/app/analysis/knowledge/OntologyCatalogRenderer.java
- src/main/java/org/sourceanalysis/app/analysis/knowledge/OntologyRefinementSourceMenu.java
- src/main/java/org/sourceanalysis/app/analysis/knowledge/OntologyFreshCandidateView.java
- src/main/java/org/sourceanalysis/app/artifact/AtomicCanonicalPublicationEngine.java

## Verification

| Command or check | Result | Key output |
| --- | --- | --- |
| git status --short | inspected | Existing unrelated changes and untracked prototype preserved. |
| Targeted fast scoped CLI test, root | RED → GREEN | W3/logs/fast-selection-true-red.log and fast-selection-true-green.log; 1/1 GREEN. |
| Original one-task v6 scripted CLI test, root | RED → GREEN | W3/logs/v6-runtime-feature-red.log and v6-runtime-first-green-attempt.log; 1/1 GREEN before review fixes. |
| Review fix Java compilation, root | passed for each listed batch | W3/logs/candidate-role-production-compile.log, fixed-owner-scope-production-compile.log, relation-details-production-compile.log, publisher-raw-guard-production-compile.log and v8-parent-gate-production-compile.log. |
| Direct candidate and REFERENCE projection tests, root | 2/2 passed | W3/logs/review-deltas-v7-direct.log. |
| Two-task v8 scripted CLI and tamper cases, root | final test not yet GREEN | W3/logs/v8-final-parent-guard-e2e.log: all earlier assertions passed; final expected private evidence was omitted by design. |

## Decisions

- Preserve strict historical versions, source gates, old raw and cumulative budgets. Candidate output remains NOT_ADOPTED and admission WITHHELD.
- v8 catalog, source-map and raw log are METADATA_ONLY; only the sanitized candidate view is public.
- New reading-evidence-v2 carries contiguous sequence; old v1 is separately read under its prior rules.
- Source-use scopes derive only from a real task, an unambiguous saved process/action label and explicit endpoint closure, not name-based merging or invented scenarios.

## Blockers

- Final corrected two-task test and independent re-review remain pending. Source and semantic results must be assessed separately from engineering checks.

## Exact next action

- Root compiles the two changed Java classes and runs the directly covering projection test; actual v8 page clicks must verify the saved `field` and `mechanism` display. Preserve frozen live classes and all raw/source artifacts.

## Resume checks

- Check root messages, working-tree status, test logs and exact owned files before further edits.

## Plan closeout destinations

- Durable decisions: business-view-derivation.md.
- Remaining issues: owning backlog and delivery record.
- Verification and output references: W3 logs and final live delivery record.
