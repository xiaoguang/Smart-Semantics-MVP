# Progress: R3 alias and missing-SHA registration tests

- Status: COMPLETE
- Agent role: Test author
- Model: GPT-6
- Started: 2026-10-29
- Last updated: 2026-10-29
- Scope: Correct the R-v3 alias counterexample in `OntologyScopedReferenceValidationTest.java`, add thin optional-file-SHA registration tests, and correct the compile setup issues reported by root in the affected runtime tests. No production edits or test/build commands.
- Owning plan: `docs/plans/evidence-ontology-fresh-recognition-thin-implementation-20261029.md` and section A of its remediation design.
- Approved inputs: Parent instruction to avoid source/current role assumptions, select an issued alias outside the scene's current side when available, otherwise use an explicitly unissued alias and report missing cross-scene coverage; keep private source location out of model input; test missing-file-SHA registration without claiming source-byte verification; repair the six compile issues identified by root.
- Current branch/worktree: Shared user-approved dirty checkout; preserve unrelated work.

## Completed

- Replaced the hard-coded first candidate alias with a lookup against the actual scene-side arrays. The test uses a distinct issued candidate alias missing from `currentDefinitions` when possible; otherwise it uses an explicitly unissued alias and labels the narrower assertion.
- Adjusted the R-v3 request-menu assertions to use `projectedStartOffsetUtf16` and to reject model-visible physical path, SHA, source-basis/task identity, physical offset, and body text. Physical span assertions use the private source-map registration row.
- Added a positive registration test for a real span with locator and private-row SHA omitted, plus a negative registration test for body-ref, out-of-range span, and fabricated-hash changes.
- Fixed four runtime helper invocations to pass the operation separately from CLI options, and restored a blocked-outcome assertion helper that checks status, no dispatch/raw/source map/prepared public fields, public outcome reopen equality, exact receipt key set and fingerprint linkage, and bounded provenance fields.
- Added `.workspace/fresh-recognition-thin-remediation-20261029/reports/r3-reference-unit-registration-tests.md` with selectors and limits.

## Current state

The R3 and runtime fixture edits are ready for root's serialized compile/RED pass. The scene's actual issued cross-side membership and the new test outcomes remain unverified here.

## Changed files

- `src/test/java/org/sourceanalysis/app/analysis/interpretation/ontology/OntologyScopedReferenceValidationTest.java`
- `src/test/java/org/sourceanalysis/app/artifact/OntologyUseConfiguredRuntimeTest.java`
- `.workspace/fresh-recognition-thin-remediation-20261029/reports/r3-reference-unit-registration-tests.md`
- `progress/r3-reference-registration-tests-20261029.md`

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| Source reads | Read-only | Located the alias arrays, source-menu issuer, private registration table, direct blocked-receipt contract, and root's javac report. |
| `git status --short` | Read-only | Checkout already broadly dirty; changes kept in the authorized test/report files. |
| Compile/test/build | Not run by this agent | Root's serialized javac attempt found six test setup errors now addressed in source; serialized compile rerun and focused selectors pending. |

## Decisions

- `FIRST_TO_SECOND` and `SECOND_TO_FIRST` are both allowed; tests must not encode a presumed business direction.
- A missing file SHA permits only registered span identity. It does not authenticate bytes; Reader verification remains a separate requirement.
- The runtime receipt helper validates the fixed schema, exact field set, outcome fingerprint binding, blocked stage/reason, and absence of dispatched/raw/prepared data. Direct factory tests remain the independent check for exact context, source origins, and measurements.

## Blockers

- The real candidate/current intersection and any resulting behavior RED/GREEN have not been observed because no test command was run.
- Independent source-byte verification remains outside this test seam.

## Exact next action

- Root reruns serialized javac. If green, execute the targeted R3/runtime selectors and report whether the actual scene fixture had a distinct issued opposite-side alias or fell back to the unissued case.

## Resume checks

- Re-read the three R-v3 selectors and the runtime helper before any follow-up. Do not change production or claim Reader-level source verification.

## Plan closeout destinations

- Durable decisions: Existing R-v3 remediation design.
- Remaining issues: Cross-scene issued alias coverage if the fixture falls back; independent Reader source-byte verification.
- Verification and output references: `.workspace/fresh-recognition-thin-remediation-20261029/reports/r3-reference-unit-registration-tests.md`.
