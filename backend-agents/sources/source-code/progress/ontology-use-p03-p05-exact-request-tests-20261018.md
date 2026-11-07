# P03/P05 exact request tests — Fast Luna handoff

Date: 2026-10-18

## Scope and boundary

This work is test-only. No production source, source scan, business call,
network access, model invocation, sub-agent, deployment, or commit was used.
Generative product content: none. Fixtures are neutral, schema-validated
transport values.

The coordination inbox was read before each edit and verification:
`.workspace/ontology-use-implementation-20261018/development/p03-p05-exact-request-tests/root-inbox.md`.

## Test corrections and coverage

- Corrected P03 computation identity expectations for the legitimate shared
  backend partition after `LINK_SEMANTICS`; the unchanged group remains and the
  changed group gets a distinct identity.
- Corrected P03 business-binding closure expectations so the current owner,
  selected candidate, and shared backend are not misclassified as sibling
  leakage. Shared computation is asserted to contain backend/persistence
  units only.
- Corrected P05 fixture transport references to expose actual local
  `sourceObservations`, retain complete diagnostics, parse bodyStore values
  instead of counting escaped JSON substrings, preserve
  `urn:sourceanalysis:ontology-response-v1`, and measure named byte fields.
- Added direct P05 coverage for local selection ownership, missing computation
  prerequisite isolation, concrete CURRENT SUBTYPE, multiple source owners,
  empty source-selection definition pairs, closed SOURCE_SELECTION and
  GENERAL_LINK context/pair keys, forged source-unit/link metadata, the actual
  presented-prompt fingerprint wrapper, and distinct prior-array accounting.

## Verification receipts

The exact Java 17 test compilation used the frozen classpath from
`verification/test-classpath.txt`, with `target/classes`,
`target/test-classes`, and the actual `OntologyValidationFixture.java` source.
No Maven lifecycle was run.

Compilation receipt:

- `verification/p03-p05-exact-request-tests-20261018-compile-assertall.log`

P05-only focused Surefire receipt:

- Command: `mvn -o -Dtest=OntologyUseRequestFactoryTest -Dsurefire.failIfNoSpecifiedTests=true surefire:test`
- Log: `verification/p03-p05-exact-request-tests-20261018-direct-red-assertall.log`
- XML: `verification/p03-p05-exact-request-tests-20261018-direct-red-assertall.xml`
- Result: 20 tests, 6 intentional assertion failures, 1 intentional error from
  current production rejecting the required SUBTYPE owner. The failures are
  the expected REDs for missing pair fields, prompt-wrapper fingerprinting,
  frozen source metadata rejection, closed B context keys, definition-pair
  suppression, and multiple-owner rejection.

Earlier corrected receipts are preserved separately:

- `verification/p03-p05-exact-request-tests-20261018-direct-red.xml`
- `verification/p03-p05-exact-request-tests-20261018-direct-red.log`
- `verification/p03-p05-exact-request-tests-20261018-corrected-red.log`

P03-only focused Surefire receipt:

- Command: `mvn -o -Dtest=OntologyUseTaskPlannerTest -Dsurefire.failIfNoSpecifiedTests=true surefire:test`
- Log: `verification/p03-p05-exact-request-tests-20261018-p03-red.log`
- XML: `verification/p03-p05-exact-request-tests-20261018-p03-red.xml`
- Result: 15 tests, 1 failure, 0 errors. The remaining failure is the current
  planner behavior exposing a SOURCE_SELECTION use reference through a LOCAL
  task; it is preserved as a behavior RED and was not weakened.

No full suite was run. Root owns the subsequent serial production compilation
and joined GREEN verification.
