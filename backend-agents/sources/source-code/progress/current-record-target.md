# Progress: authenticated current record target

- Status: COMPONENT_GREEN (Root owns the real outer gate)
- Agent role: finite historical-to-current target factory
- Model: GPT-6
- Started: 2026-11-02
- Last updated: 2026-11-02
- Scope: new OntologyCurrentRecordTarget.java, matching direct test, this progress file.
- Owning plan: docs/plans/evidence-ontology-current-record-correction-subplan.md
- Approved inputs: immutable saved v8 BUILD, two actual old PATCH policies/journals, v11 selected native, v19 saved forward decisions/definitions/operation witness, v24 baseline. Independent small fixtures only for tests.
- Current branch/worktree: shared existing worktree; unrelated changes preserved.

## Completed

- Read existing protected history/PATCH caps, bounded handoff, compact v24 Reader, pure current projector and public v2 projection.
- Fixed the proposed opaque output API with Root; history authentication does not depend on a new v5 recipe.
- Identified the required saved dependency-membership slice; current ID hashes alone cannot certify membership.
- Established missing-factory RED. Implemented history/current factories and finite forward/dependency checks.
- Six component tests passed in 3352 ms; tests 1–3 authenticate small real journals/policies, tests 4–6 cover the exact finite forward and dependency snapshot implementation.
- Seven component tests passed in 3753 ms, including independent same-value source DTO reuse and rejection of changed source metadata or complete bytes. Exact nine-input current-policy claims and separate IO counters remain covered by the six existing cases.

## Current state

All seven component tests pass. Both public caps expose requireCurrentSources, with the current cap delegating to its existing history. The history cap exposes its authenticated original address as a string. Equality compares the entire source record, including immutable complete bytes; it proves consistency with the authenticated history, not authority from the DTO type itself. No second document copy is stored. The new direct history test accepts an independently constructed same-value DTO and rejects changed snapshot, scope/completion flags, inventory reference, controls, document path or internally consistent changed body bytes. Root's actual current-cap smoke remains a separate outer check. The serial test slot has been released.

## Changed files

- progress/current-record-target.md
- src/main/java/org/sourceanalysis/app/analysis/knowledge/OntologyCurrentRecordTarget.java
- src/test/java/org/sourceanalysis/app/analysis/knowledge/OntologyCurrentRecordTargetTest.java

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| Scoped source and 87KB witness-inventory inspection | Complete | Exact v19 APPLY/definition/operation paths available |
| Missing-factory positive RED | Expected failure | Class missing; child/current-record-target/red |
| Java17 direct compile + six component tests | PASS | 6/6, 3352 ms; child/current-record-target/green |
| Final Java17 direct compile + same six component tests | PASS | 6/6, 3923 ms; child/current-record-target/final-green |
| Missing source-binding API, one direct test | Expected failure | NoSuchMethodException; child/current-record-target/source-binding-red |
| Java17 direct compile + seven component tests | PASS | 7/7, 3753 ms; child/current-record-target/source-binding-green |

Retained commands, dependency classpaths, compile logs and JUnit logs are under `.workspace/ontology-current-record-correction-subplan-implementation-20261101/current-record-target/`. Latest class files are directly in `source-binding-green/`, not a `main/` child; its classpath includes the corrected inner-record Loop. The only runtime message is the existing absent-SLF4J-provider warning. Existing neutral fixture classes are test dependencies; their tests were not run.

## Decisions

- Return only privately constructed VerifiedRecordedHistory and VerifiedCurrentEditTarget.
- Each old policy must match its own raw bytes/SHA and original cap; preserve failed terminal histories and separately select the actually retained acceptable PATCH.
- Rebuild native from the authenticated old PATCH and original namespace, then compare complete saved native before projecting full current.
- Compare full current and public current at their respective contracts via the existing public v2 projector.
- Retain one current derived-view tree; getters copy only when requested.
- Carry-forward requires exact equality of all consumed mapping paths, array identities/order, operation/facet and identity dependencies; it is not inferred from an editable field name.
- Exact current-policy forward claims use kind `REGISTERED_CURRENT_PROJECTION_INPUT`, nine actual source witnesses, common retained-native before SHA and common full-current after SHA. JSONL row 1 uses logical recordPath `/1` plus its node pointer. These are inputs to one projection, not nine ordered transformations.
- `projectionInputWitnesses()` returns the actual v5 ArrayNode wire defensively. `requireCurrentPolicy` requires a unique exact nine-item set, the old anchor/history, exact retained/full/public before-image bindings and exact current object membership. It does not validate quota or issue another recipe.
- The factory reopens its own bounded handoff and compact current publication; it never accepts the public-constructible CompactReader.Verified as authority.
- `requireCurrentSources(VerifiedSourceTextSet)` uses the existing source record's complete value equality (including ordered documents and ImmutableBytes); source DTO names alone grant no authority. Both current/history caps call the same comparison against the history's retained set, without saving another document set. `VerifiedRecordedHistory.originalAddress()` returns only the bounded original's authenticated address string.
- Complete typed-reference membership uses two Jackson-filtered saved-catalog visits. Both two-pass Store visits are counted separately; only selected dependency bodies are retained. The real inspected v11 dependencies contained each of the selected relation's two distinct references exactly once among nine dependency identities.

## Blockers

- Outer actual-material gate remains unexecuted by this component. Root owns that serial call.
- Actual o77/o188 saved legacy definitions have id but no key in the inspected v19 values. Do not add a key and call that exact current-object membership. An empty object candidate menu is supported for a meaning-only recipe; any broader normalization needs an explicit contract.

## Exact next action

Root prepends `current-record-target/source-binding-green/`, calls current-cap requireCurrentSources before evaluating a saved candidate and uses history.originalAddress() to select saved witnesses without a workspace inventory dependency. Root owns the separate actual current-cap smoke and outer BoundedHandoff/CompactReader/store gate. Do not expand to other baselines/source profiles.

## Resume checks

- Check latest parent API/verification-slot coordination.
- Preserve old digest-bound classes and Root Runtime/SavedCurrentPatch ownership.

## Plan closeout destinations

- Durable decisions: owning evidence-ontology design, maintained by Root.
- Remaining issues: owning plan/backlog.
- Verification and output references: child current-record-target receipts.

Keep this handoff while the plan is active; remove it only through the owning plan closeout.
