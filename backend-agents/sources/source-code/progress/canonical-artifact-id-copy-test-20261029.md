# Canonical artifact ID validation copy regression

## Contract under test

Standalone and module JSON IDs omit only the document's top-level `artifactId`. The direct implementation should share the parsed document's immutable child nodes for canonical encoding rather than recursively copy the full payload. It must preserve the existing full canonical ID check and reject any nested content drift.

## Test state

`AtomicCanonicalPublicationEngineIdCopyTest` has two direct selectors, one for standalone validation and one for module-envelope validation. Each uses a valid neutral ID, an instrumented nested `ObjectNode`, identity preservation assertions, and a nested mutation negative. No CLI, Reader, source fixture, provider, or production change is involved.

The test source compiled with targeted `javac`. The exact two-method `surefire:test` run produced the expected RED: both current validators deep-copied their nested subtree once. The RED is restricted to copy count; after the bounded implementation change, the same selectors also check valid ID acceptance and tamper rejection.

## Evidence

- Supplied JFR measurement: 30 seconds; 1,441 sampled events in `AtomicCanonicalPublicationEngine`, including 414 deep-copy samples and 901 at standalone artifact-ID validation.
- Targeted compile: `.workspace/fresh-recognition-thin-remediation-20261029/reports/canonical-artifact-id-copy-test-javac1.log`.
- Exact selector RED: `.workspace/fresh-recognition-thin-remediation-20261029/reports/canonical-artifact-id-copy-test-red1.log`.
- Test owner: `src/test/java/org/sourceanalysis/app/artifact/AtomicCanonicalPublicationEngineIdCopyTest.java`.
- Identity contract: `docs/references/canonical-persistence-identity-contracts.md`.
