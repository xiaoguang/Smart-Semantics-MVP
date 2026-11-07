# Progress: T2C v9 policy fixture

- Status: COMPLETE
- Agent role: Test author
- Model: GPT-6
- Started: 2026-10-29
- Last updated: 2026-10-29
- Scope: Add a test-only canonical policy registry fixture for the affected native catalog coverage-v3 output, and use it only in the T2C affected execution case. No test/build execution.
- Owning plan: Parent's fresh-recognition thin remediation, T2C actual affected-task execution.
- Approved inputs: Existing business-view-v7 policy fixture, current configured runtime test harness, root's reported policy-registration failure.
- Current branch/worktree: Shared user-approved dirty checkout.

## Completed

- Added `affectedCatalogV9PolicyRegistryBytes()` based on unchanged business-view-v7 registry bytes. It adds only `REPOSITORY_KNOWLEDGE_ONTOLOGY_COVERAGE` / `ontology-use-coverage-v3`, sorts the policy list, and recomputes its registry ID with the existing digest/framing methods.
- Updated only the affected-computation branch to install the new registry and append existing Step06-v4 policy combinations for its LOCAL prerequisite. All other branches retain their previous Step06-v4 and Step07-v4 policy fixture setup.
- Wrote `.workspace/fresh-recognition-thin-remediation-20261029/reports/affected-policy-fixture.md`.

## Current state

- Fixture/test changes are ready for root's serial focused compile/run. No commands beyond source reads/status were run to verify code behavior.

## Changed files

- `src/test/java/org/sourceanalysis/app/artifact/OntologyP09StorageFixture.java`
- `src/test/java/org/sourceanalysis/app/artifact/OntologyUseConfiguredRuntimeTest.java`
- `.workspace/fresh-recognition-thin-remediation-20261029/reports/affected-policy-fixture.md`
- This progress record.

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| Focused source/status reads | Read-only | Confirmed existing canonical registry framing/digest helpers, existing business-view-v7 policies, and the T2C-only helper flag seam. |
| Test/build execution | Not run by assignment | Root owns serial compile/run. |

## Decisions

- Preserve the existing business-view-v7 helper bytes and all historical fixture branches.
- Install the new registry only for `executeAffectedComputationOnly`; append only the existing Step06-v4 fixture policy combinations after that base so the real LOCAL prerequisite can run.
- Keep policy validation and schemas strict; register the schema the native v9 publication requires.

## Blockers

- None for this fixture-only task. Root must verify the focused selector.

## Exact next action

- Root reruns `OntologyUseConfiguredRuntimeTest#scopedAffectedComputationCatalogExecutesOnlyTheIssuedTaskAndReopensSubset` serially and reports any remaining fixture or behavior failure separately.

## Resume checks

- Do not edit production, run tests/builds, call models, read business raw data, or spawn subagents.

## Plan closeout destinations

- Durable decisions: Parent T2C policy-registry contract.
- Remaining issues: Root's focused verification and affected-execution implementation gaps.
- Verification and output references: `.workspace/fresh-recognition-thin-remediation-20261029/reports/affected-policy-fixture.md` and root's serial test report.
