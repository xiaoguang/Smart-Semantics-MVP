# Source-preparation formal execution boundary — GREEN

Scope: `SourceAnalysisExecution.java` only.

Implemented the minimal formal execution boundary required by source-preparation Step 5.

- Added `withSelectedSourceBasis(AnalysisRunOutput, SelectedSourceBasis)`: historical outputs are
  returned unchanged; prepared-source executions are persisted as `analysis-run-output-v7` through
  `AnalysisRunOutput.analysisV7`.
- Moved configured source verification ahead of model-job configuration in the formal Activity and
  Process entry paths: M10 Activity/sample, Step05 Activity, reuse-only Activity, M10 Process and
  Step05 Process.
- Prepared selections verify explicitly supplied reuse, retry and Activity-batch inputs before
  their checkpoints are reopened. An unbound historical result therefore fails with
  `SOURCE_BASIS_NOT_BOUND` instead of reaching model configuration or reuse.
- New prepared-source batches bind the freshly reopened source basis in their persisted request;
  historical batches keep the original v2-compatible request construction.
- Coordinator-produced Activity and Process outputs carry the same prepared basis when present;
  historical outputs retain their existing shapes.
- A prepared selection now also requires its named source-preparation run to be `FINISHED` before
  reopening its report. A `RUNNING`, `QUEUED`, or failed preparation cannot be treated as a stable
  basis even if a partial report happened to be written.

No model provider, JDT, Activity generation, business-process generation, or Maven command was
run in this work item. `git diff --check` passed after the edits. The root agent owns the targeted
Maven verification.
