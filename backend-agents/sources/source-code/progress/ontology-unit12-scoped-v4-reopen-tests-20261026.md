# Unit 12 scoped v4 same-start input handoff tests

- Status: TESTS WRITTEN — UNVERIFIED BY DESIGN
- Agent role: bounded Luna test implementation
- Speed/authentication: no new invocation, model call, Provider call, or fast-mode path
- Scope: test-only contract for the private same-start v4 scoped-base handoff
- Owning brief: `.workspace/ontology-production-remediation-20261025/briefs/unit12-v4-scoped-verified-input-tests.md`

## Changed files

- `src/test/java/org/sourceanalysis/app/artifact/OntologyUseConfiguredRuntimeTest.java`
- `progress/ontology-unit12-scoped-v4-reopen-tests-20261026.md`

## Test contract added

The existing configured C zero-task chain and one existing mixed catalog chain now use
the same bounded helper. The helper:

1. reopens the actual v4 checkpoint independently through `OntologyCheckpointReader`;
2. builds the expected complete input with `readScopedCanonical` for COMPUTATION or
   `readScopedCatalog` for a catalog with its verified prior;
3. compares that canonical input byte-for-byte with the existing public
   `OntologyArtifactReader.openScopedRefinementBase` result; and
4. reflectively requires the private seven-argument
   `reopenRefinementScopedBase` seam (the existing five arguments followed by
   `Scope` and `Budget`), reads the returned private record's `input()` accessor,
   compares the complete canonical input again, and checks the existing
   `CountingModuleStore` observed exactly one reopen of the v4 checkpoint.

The mixed assertion is limited to the existing default mixed run with one real local
prior. No fixture, Provider, production counter, public API, source scanner, or
customer data was added.

## Expected baseline disposition

The current source has only the five-argument private helper and its
`RefinementScopedBase` record has no `input()` component. Consequently, a run against
the current compiled source is expected to stop at an explicit `API RED` assertion for
the missing private overload; this is not reported as a repeated-read behavior RED.
The independent-reader/public-opener equality is the pre-change equivalence baseline.

## Verification

Not run, per the handoff: no Maven, test, CLI, JVM, model, Provider, or development
runner invocation. Only source inspection and bounded test/progress edits were made.

## Handoff

Root should review the exact private reflection signature and the complete-input
canonical comparison, then own the serial RED/GREEN run. Terra may implement only the
private Runtime handoff after Root releases the Runtime window; the public reader and
independent verification paths remain outside this test contract.
