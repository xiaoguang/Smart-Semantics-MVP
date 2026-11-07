# Progress: repository-run-config-v4 full-load tests

- Status: TESTS_ADDED_NOT_EXECUTED
- Agent role: test-only work
- Scope: complete v4 prepared-source configuration loading and rejection of mixed legacy source fields
- Owning plan: `docs/plans/source-preparation-implementation-plan.md`

## Completed

- Added a complete `repository-run-config-v4` configuration fixture to
  `RepositoryRunConfigurationSourceBasisTest`.
- Added assertions that full loading preserves the exact `PREPARED_SOURCE`
  selection and leaves `repositoryPath`, `repositoryIdentity`, and `commitId`
  null.
- Added independent rejection cases for `repositoryPath`,
  `declaredRepositoryIdentity`, and `commitId` mixed into the v4 source object.

## Current state

The test calls `RepositoryRunConfiguration.load(Path)` with the full YAML
document. This work unit changed no production files. The fixture and assertions
have not been compiled or executed.

## Changed files

- `src/test/java/org/sourceanalysis/app/adapter/cli/RepositoryRunConfigurationSourceBasisTest.java`
- `progress/source-preparation-config-v4-load-tests.md`

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| Maven test/build | Not run, as assigned | No Maven command was run |
| `git diff --no-index --check /dev/null <new-file>` | No whitespace diagnostics | Both new files show only the expected no-index difference status |
| `rg -n '[\t ]+$' <changed-files>` | No matches | No trailing whitespace found |

## Decisions

- Used the complete configuration shape already exercised by the model-jobs
  configuration test, with a prepared-source v4 branch and no model-job
  provider setup.
- Kept the new source-selection accessor assertion reflective so the test file
  remains compilable before the production loader exposes `sourceSelection()`.

## Blockers

- A targeted test run is still needed after the production v4 loader is wired.

## Exact next action

Parent task: run the targeted source-basis test after the production change is
ready, then record its result in the owning implementation handoff.

## Resume checks

- Inspect this file and `git status --short` before any follow-up edit.
- Keep production files outside this work unit's scope.

## Plan closeout destinations

- Durable decisions: the existing v4 source-selection contract in
  `docs/modules/source-preparation/cli-and-skill.md`.
- Remaining issues: compile and execute the targeted test after production
  wiring.
- Verification and output references: no command output was generated yet.
