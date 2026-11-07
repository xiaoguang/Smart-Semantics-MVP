# Native R3 correction budget handoff through frozen v17

**Status:** the direct runtime regression is parent-reported GREEN after the REF target handoff fix; the actual-L2 prior-binding control is added and awaits serialized review. A separate helper-level test now specifies alternate-base history classification; it does not yet prove the real CLI history path. This follow-up covers the existing single-target native R3 correction route only.

## Required execution contract

The configured CLI authenticates a native correction target during v17 preparation and stores it in `OntologyUseExecutionContext`. A real affected REFERENCE execution must pass that target through the `OntologyTaskExecutor.executeUses(prepared, phase, readingBudget, correctionTarget)` route. The correction path must not fall back to the ordinary three-argument shared-budget call, because that call can spend one shared start without creating a stable native-record slot or authenticated origin.

For one accepted actual R3 correction, the persisted journal must show all of the following under the stable identity derived from the exact source basis, original task, category, path, and original preimage:

- the stable record-attempt ledger has exactly occupied round 1;
- round 1 has an immutable origin bound to the actual correction run, `sha256(taskRef UTF-8)` task key, and that run's prepared input fingerprint;
- the journal's native-record anchor binds the same stable identity to the exact original record identity and source-receipt digest;
- the shared reading-budget cohort is unchanged and its reserved/observed start counts each increase by exactly one; unchanged in-flight count shows the physical request reached a terminal event.

The entry must still use the already frozen scope, prerequisite runs, source-basis fingerprint, full generated-entry IDs, and budget limits. Do not weaken the guard, modify the frozen goal, reconstruct an identity from a task name, or grant another slot by changing run/task labels.

The original goal binds the exact prerequisite publication run as well as source, manifest, and scope. A second real LOCAL publication can be valid for an ordinary R start on the same source and manifest, but it must not be substituted into the original goal's prior-run chain. The regression control therefore creates a second actual LOCAL publication under the same frozen scope, proves an R start without the goal queues on that L2 run, then proves the unchanged goal rejects the same L2-based start before a Provider request.

## Alternate-base history classification boundary

The stable native target is derived from source basis, original task, category, path, and canonical preimage. It intentionally excludes publication run and response fingerprint. Therefore, before the existing same-base full authenticator skips a historical run for a different base checkpoint, a same-basis frozen V7 row with that exact stable target and any recorded activity (STARTED marker, outcome, or captured raw) must be rejected. The row must first be reopened and authenticated; this classification does not itself grant history authority or consume a correction slot. A different task, category, path, or preimage is not the same stable target, and a row with no recorded activity is not an attempted correction.

`OntologyNativeHistoryBaseIsolationTest` exercises only the proposed private classifier over opaque native-goal and V7 plan wire values. It is helper-level coverage, not proof that the configured CLI discovers/authenticates an actual old BUILD based on another valid checkpoint. The formal caller must run this classification before the current different-base early skip.

The focused selectors are `rejectsRecordedAlternateBaseForSameStableTargetEvenWhenResponseFingerprintDiffers` and `allowsSameBaseNoActivityAndDifferentStableTargetRowsToReachExistingAuthenticator`. Root owns compilation and behavior verification; stale-class Surefire output after a javac failure is not evidence for this contract.

The existing test obtains identity only from the parsed actual goal plus `V16ReferenceChain.sourceKey()`. It reopens the `PrivateModelJobResultStore` for the actual correction run, inspects the stable attempt snapshot and origin, and reads the persisted anchor addressed by the production anchor-key formula. For the parent shared cohort, it rebinds `ReadingBudgetBinding` from the exact frozen budget fields and checks one additional reserved and observed start with no remaining in-flight request. It then reopens the correction checkpoint through a source-aware Reader and checks actual task-result and HTML queries.

## Regression selector

`OntologyUseConfiguredRuntimeTest#nativeReferenceCorrectionGoalUsesRealPublishedR3TargetAndFormalV17Route`

This test uses its existing real prepared-source fixture, prior LOCAL/R3 checkpoints, actual frozen v17 start, and fresh-JVM execution. It checks the ledger and anchor after the task finishes, then reopens the new R3 checkpoint with a source-aware Reader and checks task-result and HTML artifact queries. Root reports it GREEN in `t4-native-ledger-check1.log` after passing the correction target through REFERENCE execution. Existing v12 controls remain unchanged.

Add `OntologyUseConfiguredRuntimeTest#nativeReferenceCorrectionGoalRejectsDifferentValidLocalPrerequisitePublication` next to the positive: retain an actual same-basis/scope R3 goal, create and execute L2 from the actual fixture, show the ordinary R start accepts L2, then retry with the original goal and require `CONFIGURATION_INVALID` with the Provider request count unchanged.

## Current implementation seam observed

The initial P1 inspection found `executeScopedReference` dropping the v17 target while the computation branch already forwarded it. Root observed the intended RED: expected one occupied slot, got zero. After the runtime fix, the current REFERENCE branch conditionally calls the correction-target overload when `context.nativeCorrectionTarget()` is present. Root's serialized positive run passed the record origin and budget checks. The added L2 substitution control now tests exact prerequisite-run binding without altering the authenticated goal.
