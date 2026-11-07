# Progress: source-first-remediation-pair-original-schema-red

## Scope

Luna/xhigh prepared the private R2 pair original-Schema clarification suite
after review found that the original frozen Schemas were not carried through
the private pair seam. This is a test-only pending artifact. The existing
eight-test pair suite, its adapter, frozen inputs, production files, and old
locks were read-only.

## Added

- `.workspace/source-first-remediation-20261017/pending_pair_original_schema_tests.py`
  is an exact behavioral copy of `test_adapter_pair.py`, retaining all eight
  existing tests and adding exactly one ninth test.
- The private map contract now asserts exact `priorSchemas` LEFT/RIGHT values
  equal to the original snapshot Schemas, keeps raw `priorInputs` unchanged,
  and asserts neither private collection is serialized into the pair packet.
- Every existing readiness request supplies `prior_schemas`; the ninth test
  also proves that omitting actual prior Schemas is not ready while preserving
  the exact seven request output keys.
- The ninth test preserves LEFT `ontology.objectTypes.maxItems = 1`, confirms
  the valid one-object baseline, mutates only the visible LEFT prior response
  with a unique GENERAL support definition, rebuilds the real prior catalog,
  and requires the frozen original Schema to reject the mutation. An
  unconstrained Schema copy is shown to accept it; source/current maps and
  the four-field completion validation remain unchanged.
- `.workspace/source-first-remediation-20261017/pair-original-schema-test-lock.json`
  records the pending-file SHA and the unchanged existing pair-test SHA.

## Verification

Tests were not run and the adapter was not imported, per the root serial
handoff. No model, subagent, network, source scan, JDT, build, or full-suite
operation was used.

Pending test SHA256:

`4b6570fb51b968403c7637f9bf8c5baf93ba3f5b8f52eb67fc98bd8dbd55b23b`

Existing pair-test SHA256:

`2d5471c2d0dac12f110686b638d242085146edcc082639741adc480707585551`

## Handoff

Root should run this pending suite serially only after the Terra private
implementation worker exits, then archive the eight-test contract artifacts
before the expected RED run. No adapter change was made here.
