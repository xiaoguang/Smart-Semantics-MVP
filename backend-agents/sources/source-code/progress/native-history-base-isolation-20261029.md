# Native history alternate-base classification test

## Scope

Add a focused test-only contract for early native-history target classification. The runtime can skip an earlier refinement run when its base catalog checkpoint differs from the correction goal's original checkpoint. Stable native-target identity omits the run/checkpoint and response fingerprint, so a prior attempt with recorded activity (STARTED, outcome, or raw) and the same source basis, task, category, path, and canonical preimage cannot be safely ignored by that branch.

## Work state

- Read `t4-history-source-facets-review.md` and inspected `OntologyConfiguredRuntime.requireCompleteNativeHistory`, V7 plan-row parsing, and the closed native-goal parser.
- Test target is the proposed private helper `rejectAlternateNativeHistoryTarget(goal, historicalPlan, jobKey, hasRecordedActivity)`. Reflection keeps the test compilable before the production seam exists and reports a specific missing-API assertion.
- Test cases distinguish recorded-activity same-stable-target/different-base rejection from same-base, no-activity, and changed task/path/category/preimage allowances. Test values use opaque hashes and valid module-reference wire values only.
- Root javac found a test fixture calling the wrong local digest helper and a same-target case with a mismatched preimage. Both are corrected: job keys use `hash(byte[])`, and the alternate-base facet now equals the goal's canonical facet while only response fingerprint/base differ.
- This is helper-level classification coverage. It does not authenticate a real old BUILD publication, prove a complete CLI history scan, or authorize counting/slot reservation.

## Verification

- No build or test command run; root owns serialized verification.
- No model calls, customer source/raw reads, or production edits.

## Outputs

- Test: `src/test/java/org/sourceanalysis/app/adapter/cli/OntologyNativeHistoryBaseIsolationTest.java`
- Durable contract update: `docs/plans/evidence-ontology-native-reference-budget-v17-followup.md`
- Focused evidence note: `.workspace/fresh-recognition-thin-remediation-20261029/reports/native-history-base-isolation-test.md`
