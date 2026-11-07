# Progress: P11 actual CLI flow continuation

- Status: VERIFIED_PARTIAL_RED_HANDOFF
- Role: Luna/xhigh, test-only, no children
- Scope: Existing configured-entry/runtime tests, one minimal executable transport helper, and one bounded P10 invalid-prior correction regression. No production, schema, prompt, P03, P05, or P08 files were changed.

## Added coverage

- Added an actual fresh-JVM configured flow using the complete frozen R0 Java/XML fixture: queue the SINGLE run, execute it through the configured Codex-subscription process boundary, reopen a new JVM, queue and execute CATALOG from the real SINGLE run, then request JSON, Markdown, and HTML artifacts.
- The fixture deterministically plans all four actual use kinds (`LOCAL`, `COMPUTATION`, `REFERENCE`, and `BUSINESS_BINDING`) and records `PARTIAL_INDEX` honestly because its configured inputs contain no navigation/persistence publications.
- The fake executable implements the existing `login status` and `exec --output-schema --output-last-message` protocol. It captures command arguments, exact prompt/schema bytes, and exact response bytes in the isolated test directory.
- The child responder derives task and kind from the actual schema/input, reconstructs the prepared use packet from those actual bytes, and delegates response construction to the existing `OntologyUseP06Fixture.validResponse` Factory; it does not inject a Provider into the CLI or invent a catalog.
- The artifact assertions require all three configured artifact commands to succeed. Those commands succeed in the current run; the test then correctly fails because the provider invocation marker is absent. No provider call can be claimed: the current R0/Step05-only fixture has no persisted technical source support, and the preparer records `VERIFIED_SOURCE_SUPPORT_UNAVAILABLE` before Node projection.

## Bounded P10 regression

- The new case invalidates one actual computation leaf quote in the full C response, keeps independent valid records, and makes an actual B `REPORT_ONLY` correction target that C reference using `completeRecordDirectory`.
- Raw diagnostics, the invalid isolated record, the retained candidate directory, and the top-level `/correctionRequests/0` proposal are all observed before view consumption.
- Current production RED is isolated at `OntologyUseCatalogConsumer.proposals(...)`: it requires the correction target in the valid/admitted record map and throws instead of retaining the proposal while preserving good records. Production remains unchanged for Terra's fix.

## Generative content

- None. No model, network, source scan, customer build, JDT, or full-suite execution was used.

## Verification

- Private Java 17 isolated runner, serial, no IDE target, no Maven/full suite.
- Prior `p11-configured-owned-classes-final-20261019` result remains historical: `OntologyConfiguredEntryTest` 6/6; `OntologyUseConfiguredRuntimeTest` 4/5. Its one failure was the fixture's incorrect assumption that `exec` is argument 1, not a production/provider outcome. Receipt: `.workspace/ontology-use-implementation-20261018/verification/p11-configured-owned-classes-final-20261019-receipt.json`.
- Current fixture correction was not run locally per the root verification lease. Root must compile fresh main/test classes and run the existing direct test. The expected corrected transport accepts and validates `--no-daemon --ask-for-approval never`, locates `exec`, captures the full original argument list, and then parses the task arguments.
- `p11-p10-invalid-prior-correction-red-final-20261019`: compilation succeeded; bounded test reaches the expected current consumer RED at `OntologyUseCatalogConsumer.java:1354`. Receipt: `.workspace/ontology-use-implementation-20261018/verification/p11-p10-invalid-prior-correction-red-final-20261019-receipt.json`.
- Both receipts report `sourceChangedDuringVerification: []`. Logs and isolated binary outputs are preserved beside each receipt.
- No frontend-positive frozen-tool run was claimed. The required prerequisite is a real matching navigation/persistence publication plus actual Step05 frontend material; creating handwritten support or a fake `FROZEN` identity would violate the lease.

## Changed files

- `src/test/java/org/sourceanalysis/app/artifact/OntologyUseConfiguredRuntimeTest.java`
- `src/test/java/org/sourceanalysis/app/analysis/interpretation/ontology/ConfiguredCliFakeCodex.java` (historical prior fixture change; unchanged in this correction)
- `src/test/java/org/sourceanalysis/app/analysis/interpretation/ontology/OntologyCatalogConsumerP10Test.java`
- `.workspace/ontology-use-implementation-20261018/verification/p10-complete-binary-ancestry-sources.json`
- `progress/p11-cli-flow-tests-continuation.md`

## Root-cause correction

- Confirmed root cause: `ProcessCodexSubscriptionCommand(providedMaterials=true)` emits global flags before `exec`; `installActualTransport` rejected the valid command before any capture. The backend-only fixture's `PARTIAL_INDEX` / `VERIFIED_SOURCE_SUPPORT_UNAVAILABLE` projection remains a nonfatal fixture fact and is not being replaced with a technical publication.
- The actual four-kind assertions, response/schema checks, provider flags, and artifact checks remain unchanged apart from the direct global-prefix assertion. No `ConfiguredCliFakeCodex.java` or production file was changed.

## Next action

Root/Terra should run the fresh all-main compilation and existing direct test against this fixture correction, then report exact source hashes. Do not weaken the artifact assertions, make the frontend identity handwritten, or broaden the source fixture until technical publications are available. Frontend-positive frozen-tool and legitimate old-v6 checks remain explicitly open; no fake FROZEN identities are authorized.
