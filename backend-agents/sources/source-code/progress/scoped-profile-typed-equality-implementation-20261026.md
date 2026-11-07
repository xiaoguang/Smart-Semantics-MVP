# Progress: scoped profile typed equality

- Status: IN_PROGRESS
- Agent role: production implementation
- Model: gpt-5.6-terra; NORMAL (`service_tier=default`, fast mode disabled)
- Started: 2026-10-26
- Last updated: 2026-10-26
- Scope: unit13 typed-profile equality repair in `OntologyConfiguredRuntime`
- Owning plan: `docs/plans/evidence-ontology-production-remediation-implementation.md`, unit13
- Approved inputs: the supplied regression finding and local source/design files only; no customer run files
- Current branch/worktree: pre-existing dirty workspace; only the three paths listed below were edited for this assignment

## Completed

- Replaced the two frozen-profile-versus-reencoded-request-profile canonical comparisons with one shared typed-profile check.
- Updated the narrow scoped-profile contract without changing any public, wire, schema, prompt, source-identity, frozen-file, or test-fixture contract.

## Current state

- The scoped source-menu reader and `prepareScopedRefinement` now require the exact `OntologyProfile` field set on the original frozen `profile`, decode it to `OntologyProfile`, and compare it to the persisted request's actual `OntologyRunInputs.profile`.
- Equal `Set` members may therefore have different JSON-array iteration orders. No general array-order normalization is introduced.
- A malformed profile, unknown profile field, or typed-profile difference fails closed. `prepareScopedRefinement` still canonically compares the original frozen profile with the current configuration.

## Changed files

- `src/main/java/org/sourceanalysis/app/adapter/cli/OntologyConfiguredRuntime.java`
- `docs/modules/source-analysis-stage-orchestration.md`
- `progress/scoped-profile-typed-equality-implementation-20261026.md`

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| No JVM, build, test, runner, model, API, or source command | Not run by assignment constraint | Parent owns direct verification |
| Read-only source and contract inspection | Completed | Both consumers use the same helper; frozen/current-config canonical guard remains |

## Decisions

- The equality exception is confined to the two actual frozen-profile-to-typed-request consumers. It does not sort or re-sign frozen data and does not bypass current-configuration drift.
- The helper keeps the closed profile field set before decoding and preserves typed scalar, boolean, and Set-member equality.

## Blockers

- No implementation blocker. Parent serial verification is pending by assignment boundary.

## Exact next action

- Parent runs only `OntologyUseConfiguredRuntimeTest#scopedComputationExecutesWithoutStep06AndPublishesFiveFileStep07V4` with its approved serial verification process and records the result.

## Resume checks

- Confirm the two calls to `sameFrozenProfile` remain in `sourceMenu` and `prepareScopedRefinement`.
- Confirm `prepareScopedRefinement` retains its frozen/current-config `sameCanonical` profile guard.
- Do not access customer run files or run any JVM/model/development command under this assignment.

## Plan closeout destinations

- Durable decisions: `docs/modules/source-analysis-stage-orchestration.md`, “Scoped profile 的 Set 顺序回归合同”
- Remaining issues: parent verification outcome
- Verification and output references: parent-owned direct selector result
