# Progress: ontology-use-cli-frozen-stream-tests-v1

- Status: COMPLETE
- Agent role: Test author Luna/xhigh
- Started: 2026-10-19
- Last updated: 2026-10-19
- Scope: The new `OntologyFrozenConfigurationCanonicalContractTest` and this handoff only.
- Owning plan: P00-P13 `cli-frozen-stream-tests-v1`.
- Approved inputs: Root coordination inbox; `source-first-native-capacity-addendum.md` section 7.2; user-approved non-model engineering test scope.
- Current branch/worktree: Shared source-code worktree; unrelated dirty files are preserved.

## Completed

- Read the scoped source instructions and root coordination inbox before editing.
- Added a bounded reflection contract for the agreed private transport helpers:
  `canonicalFrozenBytes(ObjectNode)`, `parseCanonicalFrozen(byte[])`,
  `referenceFor(ObjectNode)`, and `sameCanonical(ObjectNode,ObjectNode)`.
- Compared V8 bytes and nested `useExecution.useManifest.tasks` values against the existing
  `CanonicalJsonCodec` oracle, including Unicode key ordering, supplementary characters,
  controls, integral numbers, array order, and all four task kinds.
- Added strict BOM, UTF-8, duplicate-key, trailing-token, whitespace, key-order, numeric-form,
  and escape-form rejection cases without invoking semantic V8 manifest validation.
- Preserved explicit V6 and non-V8 old-codec behavior checks.
- Missing private methods are reported as an explicit required-seam assertion failure; they are
  not classified as an intended `NoSuchMethodException` RED.

## Changed files

- `src/test/java/org/sourceanalysis/app/adapter/cli/OntologyFrozenConfigurationCanonicalContractTest.java`
- `progress/ontology-use-cli-frozen-stream-tests-v1.md`

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| Direct source inspection | Completed | Fixture and assertions are bounded and transport-only; no customer/model/live-source path is referenced. |
| Tests, build, model, customer, native CLI, and heavy commands | Intentionally not run | Root owns serial CLI16, compilation, and original native 6 GB verification. |

## Decisions

- The test deliberately uses non-domain-valid manifest metadata and non-sorted arrays to prove
  transport preservation; semantic admissibility remains with `validateFrozenV8` and existing CLI tests.
- The independent oracle is the existing `CanonicalJsonCodec`; the test does not implement a second
  canonical encoder.
- Reflection is limited to the four agreed private methods and unwraps `InvocationTargetException`
  so the assertions observe the production cause.

## Blockers

- None within the assigned test scope.

## Exact next action

- Root runs the leased compilation, existing CLI16, this contract test, and native original-CLI
  verification serially after Terra's runtime implementation is complete.

## Resume checks

- Re-read `.workspace/ontology-use-implementation-20261018/development/cli-frozen-stream-tests-v1/root-inbox.md`
  before any further edit, verification, or final handoff.
- Do not run tests, builds, models, customer execution, or heavy native commands under this lease.
