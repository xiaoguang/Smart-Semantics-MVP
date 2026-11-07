# Progress: R3 prior-corroboration v2 tests

- Status: COMPLETE
- Agent role: Test author
- Model: GPT-6
- Started: 2026-10-29
- Last updated: 2026-10-29
- Scope: Neutral direct tests for v1/v2 prior-corroboration and input-v4 body-scoped evidence menus, plus the existing rich-v8 fixture's source-map row selection correction.
- Owning plan: `.workspace/fresh-recognition-thin-remediation-20261029` fresh-recognition remediation.
- Approved inputs: Root-directed test-only task; neutral fixtures and existing published test artifacts.
- Current branch/worktree: Shared `source-code` worktree.

## Completed

- Added v1 narrow-exception control and v2 nested-condition/independent-record assertions to `OntologyScopedReferenceValidationTest`.
- Corrected the rich-v8 source-menu fixture to read actual v4 `SOURCE_MAP` rows (`taskRef`, `sourceMap.sourceLocators`) and updated its owning report.

## Current state

The test-authoring unit is frozen. Root's targeted javac found one nonexistent test getter; the assertion now reads the actual public `toJson().isolatedRecords` projection. Root's serialized RED showed that the clean v1 control retained only identity/property records; its relation assertion now includes the actual report JSON and separately checks selected-observation eligibility with the prepared source map. Added input-v4 body-menu fidelity and malformed-menu rejection tests. The v2/input-v4 tests remain unverified and depend on production implementation. No build or test was run by this agent.

## Changed files

- `src/test/java/org/sourceanalysis/app/analysis/interpretation/ontology/OntologyScopedReferenceValidationTest.java`
- `docs/modules/evidence-ontology/reference-prior-corroboration.md`
- `.workspace/fresh-recognition-thin-remediation-20261029/reports/r3-prior-corroboration-v2-tests.md`
- `src/test/java/org/sourceanalysis/app/artifact/OntologyBusinessViewNonzeroV2RuntimeE2ETest.java`
- `docs/modules/evidence-ontology/reference-prior-corroboration.md`
- `.workspace/fresh-recognition-thin-remediation-20261029/reports/t4-formal-adoption-tests.md`
- `.workspace/fresh-recognition-thin-remediation-20261029/reports/r3-prior-corroboration-v2-tests.md`
- `progress/r3-prior-corroboration-v2-tests.md`

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| Source/test compilation or test execution | Not run | Root owns serialized verification. |
| `git status --short` | Read only | Shared worktree contains broad unrelated/pre-existing changes; preserve them. |

## Decisions

- Keep version v1's direct-condition exception as a regression control.
- Use actual prepared R3 requests, saved LOCAL snapshots, response parsing, and `OntologyResultValidator`; do not fabricate source authority.
- Keep malformed old observation invalid and test the exact nested diagnostic path; v2 only establishes eligibility for independent new evidence.

## Blockers

- Production v2 protocol and eligibility reissue are not implemented in this test unit; Root/Terra own implementation and serialized verification.

## Exact next action

Root performs serialized compilation and selector runs for `corroborationV1KeepsItsDirectConditionExceptionNarrow`, `corroborationV2AcceptsOnlyTheNestedConditionLocationAndKeepsIndependentRecords`, `corroborationV2MovesEvidenceMenusByBodyWithoutChangingV3Units`, and `corroborationV4RejectsUnknownBodiesAndDuplicateBodyMenuUnits`.

## Resume checks

- Read the current corroboration design and the two changed test sections.
- Check Root's serialized compile/test output before claiming any test passes.

## Plan closeout destinations

- Durable decisions: `docs/modules/evidence-ontology/reference-prior-corroboration.md`
- Remaining issues: Root/Terra implementation and versioned Reader/Publisher authorization wiring.
- Verification and output references: `.workspace/fresh-recognition-thin-remediation-20261029/reports/r3-prior-corroboration-v2-tests.md`

