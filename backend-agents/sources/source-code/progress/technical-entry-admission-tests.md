# Progress: Technical configuration and execution admission tests

- Status: IN_PROGRESS
- Scope: test-only RED coverage for technical config schema dispatch and the three distinct technical execution intents; later add true upstream-publication admission once the production coordinator seam is available.
- Branch/worktree: `codex/technical-analysis-cli-vue-deps`, formal source-code checkout
- Constraints: do not edit production files; do not run customer builds/models; coordinate one Maven selector at a time; C3 Maven currently belongs to Terra.

## Frozen test contracts

- `technical-analysis-config-v1` is selected at `SourceAnalysisCli.executeConfigured` before the legacy business configuration path. A missing required field has the named `TECHNICAL_CONFIGURATION_INVALID` failure; this config intentionally contains no modelJobs/login fields.
- Technical public execution intents are exactly the names in `AnalysisRunRequest.TechnicalOperation` (`COLLECT_CODE`, `ANALYZE_PERSISTENCE`, `ASSEMBLE_MATERIALS`). `AnalysisStepExecutionRequest` carries run ID and intent only; its old generic `upstreamRunId` must remain null for technical operations. Exact upstream publication is owned by the persisted v4 request.
- True R0/R1/R2 publication reopening and `--run` queue-binding tests are deferred until the real technical coordinator/configuration seam is published; no fake coordinator forwarding is being treated as admission proof.

## Added tests

- `TechnicalAnalysisConfiguredEntryPointTest`: incomplete technical schema through the public configured CLI must produce the named technical config failure rather than generic arguments/mode failure or a legacy model-config error.
- `TechnicalExecutionIntentAdmissionTest`: each persisted technical operation maps to a distinct public execution intent and does not duplicate the typed upstream publication in the execution request.

## Verification

- Not run yet: root directed source-only preparation while Terra holds the serialized C3 Maven slot.
- `git diff --check` to be run before handing source to root.

## Next

- Coordinate with root/Terra for the first RED selector after the Maven slot is released.
- Add real R0/R1/R2 cross-run content validation and `--run` same-input QUEUED checks only after the technical CLI/coordinator seam can be exercised through real registries/stores, not a mock forwarding callback.
