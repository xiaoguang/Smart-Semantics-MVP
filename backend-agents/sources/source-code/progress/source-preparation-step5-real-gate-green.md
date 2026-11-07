# Step05 prepared-source selection: minimal GREEN

## Scope

Implemented only the package-private `SourceAnalysisExecution.reopenPreparedSelection` seam
required by `SourceAnalysisExecutionPreparedSourceSelectionTest`.

## Behavior

- Rejects any non-`PREPARED_SOURCE` selection.
- Requires the selection's preparation run to match the saved preparation output's source run.
- Requires `READY` or `READY_WITH_EXCLUSIONS`; other readiness values fail with
  `SOURCE_PREPARATION_NOT_READY`.
- Requires an output checkpoint and `PREPARED_V1` selected basis.
- Reopens the supplied saved report exactly once, requires its report reference to match the
  saved output checkpoint, projects the fresh basis, and verifies it equals the saved basis.

## Verification

- `git diff --check` completed with no whitespace errors.
- Maven was intentionally not run in this subtask: the parent agent owns the combined targeted
  GREEN run after all concurrent minimal seams are present.
