# Source-first remediation: schema-type RED tests

Status: complete; handed off as RED for the adapter repair.

Scope is limited to two bounded RED tests for the actual E116 provider-schema
rejection. The tests will exercise the current adapter against the immutable
`business/E116-r1` fixture, require explicit primitive `type` declarations for
`const`/`enum` schema nodes, and prove that the intended repair adds no other
schema changes.

No adapter, existing tests or locks, frozen source, formal Java, business
service, model, network, JDT, customer build, or full-suite changes are in
scope.

The isolated run discovered exactly two tests and produced two assertion
failures with zero errors. The immutable test/log hashes and old41 v2 lock
reference are recorded in
`.workspace/source-first-remediation-20261017/schema-type-test-lock.json`.
