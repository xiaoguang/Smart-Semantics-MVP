# Progress: R-v3 scene isolation and runtime fixture correction

- Status: COMPLETE
- Agent role: Test author
- Model: GPT-6
- Started: 2026-10-29
- Last updated: 2026-10-29
- Scope: Correct the mixed CATALOG runtime fixture expectation, add one R-v3 GENERAL_LINK sibling-isolation counterexample, and narrow the forged-SHA test claim to its retained origin anchor. No production edits or build/test commands.
- Owning plan: `docs/plans/evidence-ontology-fresh-recognition-thin-implementation-20261029.md` and section A of its remediation design.
- Approved inputs: Root's next-red report and review instructions; actual `fixedPageGeneralLinkCase`; existing R-v3 response, validator, and proof helpers.
- Current branch/worktree: Shared user-approved dirty checkout; preserve unrelated work.

## Completed

- Read the prior R3 progress, report template, and root's current task.
- Corrected the mixed affected runtime selector and helper: the real fixture has only GENERAL_LINK B, so its selected affected stage now contains C/R plus one empty B. Assertions require zero B Provider requests and successful C/R outcomes.
- Narrowed the registration SHA counterexample to the changed locator/private row conflicting with an unchanged same-path `bodyOrigins` hash; synchronized the report wording.
- Added a scope note explaining why no R-v3 cross-side alias regression was added: the actual prepared schema rejects that alias before record validation. Root confirmed not to widen or mutate schema for the test; existing schema-valid source-match isolation remains the direct control.

## Current state

- Changed the mixed affected-runtime case to include only its actual empty GENERAL_LINK B plus independent C/R work; it now asserts no B Provider request and successful C/R outcomes.
- Renamed the mixed selector to describe the actual fixture. The v16 nonempty-B positive remains uncovered; the existing dedicated historical positive is unchanged.
- Limited the forged-SHA test to disagreement with an unchanged same-path `bodyOrigins` hash, and updated its handoff report.
- Investigated the actual R-v3 schema/proof flow. `OntologyUseWireContract.installReferenceV2Root` currently emits scene-side-only key enums, so an issued alias absent from that side is rejected before resolver validation. Asked root how to align the requested schema-valid regression with the prepared schema; no test-only schema mutation has been made.

## Changed files

- `progress/r3-scene-isolation-tests-20261029.md`
- `src/test/java/org/sourceanalysis/app/artifact/OntologyUseConfiguredRuntimeTest.java`
- `src/test/java/org/sourceanalysis/app/analysis/interpretation/ontology/OntologyScopedReferenceValidationTest.java`
- `.workspace/fresh-recognition-thin-remediation-20261029/reports/affected-runtime-gate-tests.md`
- `.workspace/fresh-recognition-thin-remediation-20261029/reports/r3-reference-unit-registration-tests.md`
- `.workspace/fresh-recognition-thin-remediation-20261029/reports/r3-scene-isolation-test-boundary.md`

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| Source/report reads | Read-only | Confirmed actual fixed-page schema uses scene-side enums; root confirmed the cross-side alias cannot form a prepared-schema-valid raw response and directed that no synthetic widening be used. |
| Build/test/model | Not run | Parent owns serialized compile and focused selector verification. |
| `git status --short` | Read-only | Shared checkout is broadly dirty; scoped files were already untracked before these edits. Preserved all unrelated work. |
| Compile/test/build | Not run by assignment | Root owns serialized verification; this task explicitly forbids build/test commands. |

## Decisions

- An R-v3 candidate/current alias is invalid only when it is absent from that exact issued scene side; names, assumed roles, or direction do not establish invalidity.
- A registry without independent source-byte evidence cannot reject a hash solely because it is untrusted when both mutable records agree; this test will preserve an unchanged origin anchor.

## Blockers

- Static full-response resolver scanning remains a review/performance concern, but there is no schema-valid cross-side alias counterexample under the current response contract. The report records this limit; no fake schema proof was added.

## Exact next action

- Send root the final selectors, changed reports, and verification boundary; root runs serialized compilation and the requested focused verification.

## Resume checks

- Re-read touched test methods and reports. Do not edit production or invoke build/test/model tools.

## Plan closeout destinations

- Durable decisions: Existing R-v3 remediation design.
- Remaining issues: Independent Step01 source-byte verification.
- Verification and output references: `.workspace/fresh-recognition-thin-remediation-20261029/reports/r3-scene-isolation-test-boundary.md`, `reports/affected-runtime-gate-tests.md`, and `reports/r3-reference-unit-registration-tests.md`.
