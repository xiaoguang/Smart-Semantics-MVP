# P09 strict manifest memory tests

Date: 2026-10-19

## Scope

This handoff covers only the new direct test
`OntologyUseManifestReadContractTest`. It uses the neutral
`OntologyUseTestFixture.p03Scoped()` fixture and
`OntologyUseTaskPlannerTest.planForTests`; it adds no fixture, golden, schema,
production, shared-contract, provider, model, network, or client-build change.

Generative-model inventory: none. No model call, source access, customer
execution, or external side effect was planned or used.

## Tests authored

- Canonical `ObjectNode` reopen is compared with the planned current-v1 graph,
  including canonical bytes, integrity fingerprint, and canonical SHA. The
  original object and returned recipe/JSON views are mutated after reopening to
  verify that the reopened result remains stable. The existing raw canonical
  round trip is also checked for identical bytes.
- Strict object reopen rejects an extra root field, a changed version, a
  mutated derived task count, and a changed integrity value. Each case is built
  from the actual neutral fixture fields and is passed to validation without
  mutating the object during validation.
- Raw reopen rejection retains strict transport behavior for leading
  whitespace, a leading newline, alternate root key order with the same
  logical object, duplicate root keys, and trailing JSON. Assertions require
  `IllegalArgumentException` only and do not depend on incidental messages.

## Verification and handoff

Tests were intentionally not run, per the assigned coordination boundary.
The current frozen baseline is expected to report API-RED because the new test
directly calls the planned `UseTaskManifest.reopen(ObjectNode)` overload, which
is absent before Terra's production change. No GREEN result is claimed.

Terra owns the production implementation and current design updates. Root
owns serial compilation/test verification after the overload and native-memory
changes are present. The coordination inbox reported no updates when this
work was started.
