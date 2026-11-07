# P03/P05 direct fidelity regressions and fixture correction

Date: 2026-10-18

## Scope

Only the five user-authorized test sources were touched:

- `OntologyUseTaskPlannerTest.java`
- `OntologyUseRequestFactoryTest.java`
- `OntologyUseTestFixture.java` (compiled; source unchanged)
- `OntologyUseContractTest.java`
- `OntologyUseMaterialPreparationTest.java`

No production source, design/documentation, source scan, network, model, sub-agent,
or commit action was used. No business-model result is claimed by these neutral
fixtures.

## Test and fixture changes

- P03 adds the real producer-shaped `DIRECT_CALL` reverse-fanout regression while
  retaining synthetic `HTTP_BACKEND_METHOD` only as an explicit graph-boundary
  fixture. That regression is GREEN; it does not claim native P02 production of
  the synthetic boundary link.
- P03 adds direct RED contracts for common-field comparison, same-owner/different-
  target resolution, unsupported raw expressions, computation identity including
  actual link semantics, empty old-singleton expansion, and per-candidate
  business-binding source closure.
- P04 removes only the Entity self `ownerEntityRef` from the local response,
  retains other ownership fields, and adds the no-self-owner/explicit-self-owner
  contract. The no-owner acceptance is RED against the current production schema;
  the injected-self-owner rejection is therefore not reached in that test.
- P04 also avoids stale record-accessor coupling by deriving the legacy schema
  enums from the actual V1 response. One existing legacy-fixture test still
  reports the pre-existing stale compiled `OntologyValidationFixture` unresolved
  compilation error; the fixture source was not edited per the requested stale-
  target-class boundary.
- P02 adds the native E116 missing-method-hash regression and the wrong-explicit-
  hash negative guard. Missing hash is RED (zero proofs instead of two); wrong
  explicit SHA remains GREEN as a rejection.
- P05 rebinds response source references, quotes, and scope context to the actual
  prepared source body; exposes only the actual local entity record as a valid
  reference; and changes the fingerprint material test to mutate a body selected
  from the target LOCAL source set before replanning. `PreparedTask.dependencies()`
  is public, and the invalid manufactured `unknowns` mutation was replaced by a
  mutation of an existing valid limitation field. The stale planner test type was
  corrected to `OntologyUseTaskPlannerTest`.

## Verification

Java 17 compilation of the four currently compilable authorized classes passed.
The separate P05-only Java 17 compilation passed in the current workspace. The
workspace already contains `OntologyRequestFactory.prepareUse` and
`PreparedOntologyUseRequest`, so the expected missing-P05-API RED was not
reproduced; no production stub was added.

The permitted narrow Surefire command was run:

```text
mvn -q -t .mvn/toolchains.local.xml surefire:test \
  -Dtest='OntologyUseTaskPlannerTest,OntologyUseContractTest,OntologyUseMaterialPreparationTest#NEW_MISSING_HASH_METHOD+rejectsWrongExplicitHashForOpaqueNativeMethodEvenWhenCatalogBasisMatches'
```

Result: 32 tests, 11 failures, 6 errors, 0 skipped.

- P03: 15 tests, 8 failures, 0 errors. The producer-shaped reverse-fanout
  regression passed. The requested production behavior remains RED for the other
  direct fidelity cases: sibling closure leakage, two common-field candidates,
  suffix promotion across different targets, concatenated literal acceptance,
  unchanged semantic-context fingerprint, empty expansion, and sibling
  candidate closure.
- P04: 15 tests, 2 failures, 6 errors. The Entity no-owner contract is RED
  because production still requires `ownerEntityRef`; existing response tests
  consequently fail at the same schema guard. One old V1 fixture path reports the
  stale compiled-fixture error described above.
- P02: 2 tests, 1 failure, 0 errors. Missing native method SHA yields zero proofs;
  the wrong explicit SHA rejection passes.

Full XML and text receipts are saved under:
`verification/p03-p05-fidelity-tests-20261018/`.

