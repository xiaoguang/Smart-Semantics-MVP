# Progress: schema-consumer-test-refresh

- Status: COMPLETE (test refresh handoff; verification reserved to root)
- Agent role: Luna/xhigh Fast, test-author refresh only
- Model: gpt-5.6-luna / xhigh / Fast; generative model use: none
- Scope: Refresh the two approved schema/provider consumer tests after the approved Schema change.

## Exact changes

- `OntologyUseProgramMetadataCapacityTest.java`: changed only `FROZEN_SCHEMA_SHA256` to
  `b3297bbac31f741fa3d8402abf8df3b75481144346d5b00e2774da09f7daea00`. The prior
  `a7219ec583acf11262e2cc3c9bcb33be1c7b284993ccc64bed0ddda264d93c0f` value is retained in
  the adjacent comment as the pre-compression calibration reference. All other frozen hashes
  and assertions are unchanged.
- `OntologyConfiguredProviderCaptureTest.java`: updated the private reflection lookup to the
  actual four-argument `modelConfiguration` signature and passes the actual reflected
  `providerExecutionIdentity(configuration).identity()` for the full use-route binding.
  Raw-byte, malformed-answer, and zero-retry assertions are unchanged.

## Frozen handoff

- No production, prompt, schema, authentication, original-main, provider, or customer-execution
  files were changed.
- Verification was not run by this role, per coordination scope. Root owns serial verification and
  the isolated-harness JVM-property correction for `ProcessCodexSubscriptionCommandTest`.
- Re-read `.workspace/ontology-use-implementation-20261018/development/schema-consumer-tests-refresh-v1/root-inbox.md`
  before final handoff; it remained `No updates yet.`
