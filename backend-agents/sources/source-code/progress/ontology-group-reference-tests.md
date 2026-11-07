# Progress: finite residual GENERAL_LINK request tests

- Status: TEST AUTHORING COMPLETE; root verification pending
- Scope: `OntologyUseRequestFactoryTest.java` only, plus this handoff note.
- Model generation, provider calls, builds, tests, CLI, source capture, and
  customer execution: none.

## Added coverage

- Replaced `rejectsAmbiguousGeneralLinkWithManyTechnicalLocalsInsteadOfChoosingFirst`
  with `assemblesEveryFrozenTechnicalUseCombinationWithoutChoosingFirst`.
- The replacement keeps the existing `materialsWithAdditionalPeerBackendLocal`
  fixture and asserts the residual `UNRESOLVED_USE_PAIR`, its 1×2 frozen
  left/right use cross-product, all three LOCAL prerequisites, exact entry-owned
  current records, preserved bodies and technical gaps, GENERAL_LINK-only
  response schema, and no BUSINESS_BINDING child.
- Added
  `rejectsCorruptedResidualGeneralLinkMembershipInsteadOfCreatingFictionalPairs`
  for an empty side, a duplicate use, a nonexistent use, and a wrong entry.

## Handoff

- Root owns serial verification and Terra owns the smallest production change.
- No test/build command was run by this role.
