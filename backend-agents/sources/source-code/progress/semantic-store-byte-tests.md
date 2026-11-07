# Progress: semantic store byte verification tests

- Status: IN_PROGRESS
- Agent role: Test author
- Model: GPT-6 Luna
- Started: 2026-10-31
- Last updated: 2026-10-31
- Scope: Add finite tests for `CanonicalModuleArtifactStore.verifyPublicationBytes`; do not modify production code or read customer evidence/original answers.
- Owning plan: `docs/plans/evidence-ontology-current-business-view-thin-plan.md`, task two.
- Approved inputs: `docs/modules/evidence-ontology/business-view-derivation.md` §11, task-two plan, existing store test fixtures and implementation contracts.
- Current branch/worktree: `codex/technical-analysis-cli-vue-deps` (`linguan-prototype-v2`).

## Completed

- Read the module instructions, §11, task two, and the existing `CanonicalModuleArtifactStoreTest` fixture/contract.
- Agreed with the implementation agent and root on the narrow API: default fail-closed method; nested `PublicationBytesVerification` with `receipt()` and immutable `checkedPayloads()` descriptors.

## Current state

- Added six direct real-filesystem scenarios and one fake-interface default-method scenario in `CanonicalModuleArtifactStoreTest`; root will run the RED selector serially.

## Changed files

- `progress/semantic-store-byte-tests.md`
- `src/test/java/org/sourceanalysis/app/artifact/CanonicalModuleArtifactStoreTest.java` — seven tests plus small test-fixture helpers.

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| `git status --short` (repository root) | Completed before edits | Worktree has many unrelated pre-existing edits; preserve them. |
| `git diff --check -- backend-agents/sources/source-code/src/test/java/org/sourceanalysis/app/artifact/CanonicalModuleArtifactStoreTest.java` | Passed | No whitespace errors in the new test segment. |

## Decisions

- Cover empty selection over an invalid unselected payload, exact selected descriptor metadata with no payload result, fresh detection of changed selected bytes, unknown filename, incorrect reference SHA, selected symlink, and default fail-closed behavior without `reopen` fallback.
- Do not edit durable design prose in this delegated test unit; this progress file records the contract and boundary to avoid overlapping the implementation owner's documentation update.
- Do not run Maven or other test/build commands in this subtask; root owns the serial RED run.

## Blockers

- None.

## Exact next action

- Hand the new selector `-Dtest=CanonicalModuleArtifactStoreTest` to root for the requested serial RED run; do not run Maven in this subtask.

## Resume checks

- Recheck the exact test diff before handing it to root; do not alter production files or unrelated work.

## Plan closeout destinations

- Durable decisions: test API/byte-only boundary and selector are handed to root and the implementation agent.
- Remaining issues: the owning plan's remaining task-two requirements are outside this subtask.
- Verification and output references: root's targeted RED result and this test source.
