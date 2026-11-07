# Progress: technical policy registry loading and CLI errors

- Status: IN_PROGRESS
- Agent role: direct test author, Luna / xhigh
- Model: GPT-6 Luna / xhigh
- Started: 2026-09-28
- Last updated: 2026-09-28
- Scope: maintain two targeted direct tests only: load the repository-owned technical policy set through the production loader, and preserve `ARTIFACT_POLICY_REGISTRY_INVALID` through the formal configured CLI. Current follow-up replaces the CLI negative's now-valid repository policy path with a test-owned deliberately unsorted temporary policy set. No production or repository policy-file edits.
- Owning plan: [technical analysis CLI and Vue cleanup](../docs/plans/technical-analysis-cli-and-vue-cleanup-design.md)
- Approved inputs: parent task assignment; current source-code instructions; TDD guidance
- Current branch/worktree: `codex/technical-analysis-cli-vue-deps`, formal source-code checkout; extensive pre-existing dirty changes preserved

## Completed

- Read the scoped `AGENTS.md`, prior agent progress and template; checked `git status --short` in the source-code checkout.
- Confirmed the real technical policy set is unsorted under the registry's strict `(artifactType, schemaVersion)` order, and `TechnicalAnalysisConfiguredRuntime.executeInternal` currently maps uncaught runtime failures to `TECHNICAL_CONFIGURATION_INVALID`.
- Identified a small existing READY-R0 fixture path in `TechnicalAnalysisSourceAdmissionTest`; configured `inspect` of a non-R0 run ID loads the policy registry before looking up that run, with no JDT/Node startup.

## Current state

- Added one direct loader test against the actual repository technical policy set and one formal configured-runtime test using a READY synthetic R0. Updated the CLI negative to create a minimal deliberately unsorted temporary policy set, after Terra sorted the repository file. The config includes marker-backed JDT/Node paths; the test asserts no marker and no store mutation.
- Updated the owning runtime document with the stable invalid-registry error contract. No production code or policy file was edited.

## Changed files

- `src/test/java/org/sourceanalysis/app/adapter/cli/SourceAnalysisExecutionFrozenSourceInputTest.java`
- `src/test/java/org/sourceanalysis/app/adapter/cli/TechnicalAnalysisSourceAdmissionTest.java`
- `docs/modules/technical-analysis/cli-and-runtime.md`
- `progress/technical-policy-registry-error-tests.md`

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| `git status --short` | Complete | Checkout already has broad unrelated modifications/untracked files; preserved. |
| Prior named Maven run, before Terra's policy-order fix | RED (then-current behavior) | Two tests ran; 1 failure, 1 error, 0 skipped; 41.810 s. The actual policy file failed registry order and runtime generalized its error. This result predates the parent-directed test fixture update and is not verification of the updated selector. |

## Decisions

- The loader contract test reads the actual repository policy file; no sorted fixture may stand in for it.
- The CLI negative uses a valid prepared R0 and a temporary unsorted registry, then observes a non-R0 ID so policy loading occurs before the ID lookup. Test-owned JDT/Node launch markers verify neither tool starts.
- Keep public diagnostics limited to the stable registry error code; do not assert or expose host paths or exception messages.

## Blockers

- No blocker; parent asked Terra to run the updated selector after the test-only fixture change.

## Exact next action

- Hand `TechnicalAnalysisSourceAdmissionTest#configuredInspectPreservesInvalidArtifactPolicyRegistryCodeWithoutOpeningTools` to Terra for the named run; do not start Maven here.

## Resume checks

- Re-read this progress record and inspect Git status before resuming.
- Do not edit production code or `technical-analysis-artifact-policy-set-v1.json`.

## Plan closeout destinations

- Durable decisions: `docs/modules/technical-analysis/cli-and-runtime.md`.
- Remaining issues: parent/Terra production follow-up for policy ordering and structured CLI error propagation.
- Verification and output references: this progress record and named targeted Maven results.
