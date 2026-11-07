# Progress: T4 formal adoption test diagnostics

- Status: COMPLETE
- Agent role: Test author
- Model: GPT-6
- Started: 2026-10-29
- Last updated: 2026-10-29
- Scope: T4 configured-runtime tests, copied-policy handoff diagnostics, trusted adoption Reader injection, and a formal nonempty-B R3 integration selector.
- Owning plan: `.workspace/fresh-recognition-thin-remediation-20261029/reports/t4-formal-adoption-tests.md`
- Approved inputs: Root's serial `compile4` and `check4` findings; exact selectors and diagnostics requested in task handoff.
- Current branch/worktree: Shared source-code worktree.

## Completed

- Read repository guidance and inspected the two copied-policy selector paths and `OntologyConfiguredRuntime` private signatures.

## Current state

- Both public CLI starts intentionally return only `CONFIGURATION_INVALID`; a failure-only helper now reconstructs configuration, parses the exact start arguments, and invokes the exact three-argument `prepareScoped` overload. The NativeGoal case additionally invokes the exact `attachNativeGoal` overload if preparation succeeds.
- The NativeGoal diagnostic checks the saved goal JSON is an object before calling the production `parse(ObjectNode)` API.
- This diagnostic path runs only after a nonzero start and does not execute a queued run or call a provider.
- Replaced all three formal adoption Reader constructions that manually supplied stores/source text with reflection to the runtime's finite `nativeAdoptionArtifactReader(Configuration, OpenedStores, AnalysisRunId)` factory. The same configuration instance is paired with its opened stores, and trusted private dependencies are bound to the original saved refinement run even for synthetic reinstall addresses.
- Added a focused B positive selector with the actual R3-v3 GENERAL_LINK chain and its true nonempty program resolution, the available BUSINESS_BINDING task, its computation closure, actual configured CLI B execution, endpoint fidelity assertions, and source-aware Reader reopening. The existing empty-binding no-Provider selector is retained as the negative control.
- Corrected the copied-policy drift negative to select an artifact type/schema from a real saved LOCAL payload descriptor rather than assuming LOCAL publishes the catalog filename. The simple native adoption fixture now explicitly writes the required nullable `retainedParentCheckpoint: null`.
- Corrected the copied-policy fixture to use a valid short neutral artifact prefix and load/resolve the resulting real registry bytes before either handoff selector proceeds.
- Corrected the historical LOCAL policy drift selector to bind an actual saved LOCAL payload descriptor; updated the B positive to use the neutral fixture's real GENERAL_LINK variant and nonempty R3 resolution; added the required nullable retained-parent field to the simple adoption package.
- Extended the independent nonzero-v2 configured E2E fixture from its verified rich-v8 BUILD parent through a second same-source/same-scope actual R3 proposal and a plan-v8 adoption child. The test records full parent effective/raw continuity and checks the child receipt retains base, proposal, and rich-parent payload dependencies.

## Changed files

- `src/test/java/org/sourceanalysis/app/artifact/OntologyUseConfiguredRuntimeTest.java`
- `.workspace/fresh-recognition-thin-remediation-20261029/reports/t4-formal-adoption-tests.md`
- `progress/t4-formal-adoption-tests-20261029.md`

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| None | Not run by instruction | Root owns serial compile and selector execution. |

## Decisions

- Use exact reflective method signatures to avoid ambiguity with the five-argument `prepareScoped` overload.
- Diagnostics are attached only to nonzero positive-start results; expected historical-policy drift negatives remain unchanged.

## Blockers

- None.

## Exact next action

- Root to serially compile the updated RuntimeTest and directly rerun the two plan-v8 selectors. Their failed start now reports the private `prepareScopedRefinement` cause; the B positive compares `LEFT`/`RIGHT` request owners against the saved R3 typed resolution endpoints and accepts duplicate self-loop endpoints.
- The new adoption output-policy fixture now uses short prefixes and loads/resolves all five exact policy keys in the copied registry before attempting the CLI route. The V2 parent reopen compares the full typed input after independently applying the frozen parent's plan budget fields.
- The rich-child selector retains its exact old canonical key outside the store scope so the post-adoption derived-view check compares against the same authentic parent row.
- The NonzeroV2 fixture now uses the shared registry assertion's exact `ontology-native-adoption-*` prefixes; all five policy keys remain schema-specific.
- The rich-child E2E now opts one exact frozen GENERAL_LINK R2 task into a test-only schema-valid relation response, with all non-opted-in R2 GENERAL_LINK fixtures retaining their default NO_LINK response. The adoption target remains the actual old R2 row and the proposal remains the separate actual R3 publication.
- A failed rich-parent source-menu artifact query now triggers a test-only direct call to the exact configured private source-menu builder using the same saved run/task, so the next serial run reports the underlying exception and line.
- The R2 opt-in relation now uses only its exact prompt's visible typed endpoints and source evidence; it no longer calls a helper that requires a private source map unavailable to the fake responder.

## Resume checks

- Preserve all other agents' shared worktree changes; inspect only this test and owner report.

## Plan closeout destinations

- Durable decisions: T4 formal adoption report.
- Remaining issues: No build/test run was requested. Root owns serial compile and selector execution; fixture correctness must be confirmed there.
- Verification and output references: Root's `t4-formal-policy-binding-rich-check2.log` recorded the plan-v8 public start failure, B fixture's duplicate-null endpoint assertion, and the rich-parent budget mismatch. No rerun has been performed for these fixes; Root owns the serial compile and selector execution.

Keep this handoff while the plan is active. At whole-plan closeout, consolidate
the information above into its durable destinations and remove the temporary
task file; do not archive a second copy of the progress record.
