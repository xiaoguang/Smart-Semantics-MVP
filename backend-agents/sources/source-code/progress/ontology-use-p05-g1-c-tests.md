# Progress: P05 G1/C navigation and B scope test corrections

- Status: TEST_AUTHORED_NOT_EXECUTED
- Agent role: TEST AUTHOR ONLY
- Scope: Thin corrections to the existing P03 B-scope oracle and direct P05
  G1/C request regressions.
- Generative product content: none. Fixtures are neutral source material and
  transport-only response data; no model call or prior acceptance output is
  used as input.

## Completed

- Narrowed `keepsEachBusinessBindingCandidateClosureSeparateFromSiblingCandidates`
  to exclude only sibling units outside the selected candidate's own closure.
  Shared backend units remain required, and the binding's single computation
  dependency is checked as a COMPUTATION task with the complete backend source
  set.
- Added a real P02 → P03 → P05 G1 regression using the existing missing-known-
  request-page fixture and frozen-basis source-support helper. The affected
  PAGE_OPERATION LOCAL must fail with `MISSING_REQUIRED_SOURCE`; the separate
  BACKEND_OPERATION LOCAL remains independently preparable. The same path also
  checks an explicit page SHA mismatch as `INVALID_SOURCE_SHA`.
- Added a real P02 → P03 → P05 C navigation counterexample. The neutral source
  contains an arithmetic method, empty/assignment-only methods, an aggregate
  SQL root, and retained resultMap/include closure pieces. The request must
  expose only the arithmetic and aggregate roots as finite candidates, bind
  each candidate `sourceRef` to its actual prepared `unitRef`, retain a
  non-empty `technicalContext`, and avoid guessed physical-call/target fields.
- Changed only the visibility of the two existing P02 fixture helpers needed
  by the G1 test; no assertion in `OntologyUseMaterialPreparationTest` changed.

## Remaining limitations

- No production implementation was changed. The actual compile/test state is
  intentionally unmeasured until the root-owned production correction is
  compiled and reviewed.
- No compilation, test execution, build, scan, network access, provider/model
  invocation, sub-agent, or commit was performed here. Root owns Java 17
  compilation and serial focused tests after the concurrent production work
  returns.
- The C assertions validate finite transport navigation and source identity;
  they do not make a semantic business-meaning or model-answer claim.
