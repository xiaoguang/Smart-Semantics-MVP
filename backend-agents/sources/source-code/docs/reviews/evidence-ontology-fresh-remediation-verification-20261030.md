# Verification inventory at requested pause

This inventory records only the explicitly selected controls and their saved reports. It is not a full-suite result: no zero-test invocation is treated as a pass, and no full repository/module suite was run.

## Confirmed GREEN

- `history-invalid-json-formal3.log`: the invalid-JSON v18 history-round-two selector ran **1 test, 0 failures, 0 errors, 0 skipped** (67.32 s). It exercised the scripted CLI PATCH process, checked the persisted STARTED/outcome/raw capture for the terminal `INVALID_JSON` result, then authenticated the retry against the unchanged original v8 chain and checked the two occupied ledger rounds. This is an engineering transport/persistence proof using `ConfiguredCliFakeCodex`, not a Luna semantic result.
- `parent-bound-history-auth-green1.log`: **2 tests, 0 failures, 0 errors, 0 skipped**. The selected parent-bound/history controls completed with the frozen output claims and actual private history artifacts; the root progress record states that publication and independent reopening also passed.
- `history-fourth-round-control-green3.log`: **1 test, 0 failures, 0 errors, 0 skipped**. The earlier `history-ledger-controls-green2.log` had **2 passes and 1 assertion failure** because the round-four test expected the wrong exception message. This later report closes that assertion: round four is rejected at the origin validator and the ledger remains at three occupied rounds with no next recipe. The other two controls in the earlier report passed: next-recipe selection after a real started marker, and unresolved unknown-start/missing-terminal cases.
- `t4-effective-formal-test22.log`: **1/0/0**, actual scripted PATCH through protected v10 publication and independent fresh reopen, including the corrected target and unchanged sibling checks.
- `t4-isolated-formal-dependency-test3.log`: **1/0/0**, isolated-target dependency restoration through the formal route.
- `t4-cumulative-origin-anchor-green1.log`: **1/0/0**, distinct original-v8 origins/current-chain binding and digest negatives.
- `d2-closure-pure-check1.log`: **1/0/0**, neutral typed object dependency closure controls.

Earlier failures that are closed by later evidence:

- The first invalid-JSON history attempt failed because the test expected exit 0 before checking the persisted terminal job. The final selector checks the actual job and accepts only the observed exit 2 / `CONFIGURATION_INVALID` after one captured call; `history-invalid-json-formal3.log` is the closing run.
- The output-bound parent negative initially expected `IllegalArgumentException`, while the correct canonical receipt failure was `ArtifactStoreException(MODULE_PUBLICATION_INVALID)`. The corrected parent-bound selector run is recorded in `parent-bound-history-auth-green1.log`.
- `history-ledger-controls-green2.log`'s wrong fourth-round message is closed by `history-fourth-round-control-green3.log` as described above.
- The earlier effective sibling comparison selected the wrong row and counted the authorized target as an unchanged sibling. The selector was corrected to bind by the policy target key; `t4-effective-formal-test22.log` is the passing run.

## Still RED or not established

- The reports above are targeted selectors only. They do not establish a full repository suite, full ontology-module regression suite, or broad historical-input compatibility.
- These E2E controls use a deterministic scripted Provider. They prove that the configured CLI, frozen request, persistence, publication, reader, and ledger boundaries work for the scripted cases; they do **not** prove that Luna produces semantically valid corrections, selects a supported target, cites the correct source, or avoids malformed output.
- The malformed-JSON selector proves one controlled failure/retry path. Other real-provider failure shapes and broader historical combinations still need bounded coverage; the direct lifecycle controls are not substitutes for configured runtime authentication of every historical case.
- The actual fresh Luna work has a separate acceptance gate. The current progress record reports an actual answer that did not pass contract/semantic acceptance and a finance preparation path still being evaluated; neither is converted to GREEN by the scripted tests.
- Performance claims remain limited to the measured call-count/reopen selectors. No end-to-end Luna latency or resource improvement is established by these verification logs.

## Future module-test focus

1. Keep deterministic module tests centered on exact frozen requests, response capture, STARTED/terminal/raw integrity, shared and per-target ledger accounting, original-v8/current-v10 lineage, and independent reader recomputation.
2. Add targeted negative cases at the same public/configured boundaries for malformed responses, unknown starts, missing terminals, altered policy/origin/source binding, and attempts to consume a fourth round. A lower-level store assertion alone must not stand in for configured v18 history authentication.
3. Keep actual Luna acceptance separate from fake-provider E2E. Validate its saved raw response against the issued schema, physical source ranges and selected task, then separately assess semantic correctness and user-facing projection. Never count a scripted response as an actual business answer.
4. Continue running only named selectors. A broad suite or additional live-model run needs its own explicit scope and serial verification slot.
