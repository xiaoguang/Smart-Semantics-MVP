# Source-first transport/provider remediation

## Scope and approval

- Owning plan: `docs/plans/evidence-ontology-source-first-remediation.md`.
- Authorized implementation is limited to the confirmed R2 transport and provider-boundary RED defects.
- No generative model, source/network access, JDT, customer build, or test/compile execution is performed by this agent.

## Current state

- RED evidence was supplied and inspected: `test_row_transport.py` reports two assertion failures because `row_transport.py` is absent; the four Java boundary tests report two failures for the oversized provided-material prompt and lost diagnostic tails.
- Implemented `.workspace/source-first-remediation-20261017/row_transport.py`: it deep-copies the packet, calls the existing `adapter._encode_lossless_grouped_rows` only for `sourceUnits`, `uses`, and `contextLinks`, adds the required ordinal-prefix metadata, and reconstructs only structurally valid tables in ordinal order. Legacy arrays, root key presence, nulls, duplicate rows, and nested values are retained.
- Implemented the minimum change to `ProcessCodexSubscriptionCommand`: `providedMaterials` rejects a `String.length()` above `1_048_576` before temporary-directory/process setup; non-response diagnostics use bounded Java NIO head/tail reads. Default diagnostics and the existing response-first 4,096-byte capture are retained.
- Existing command/auth/tool-flag edits and all protected test files are read-only and must remain unchanged.

## Checks and handoff

- Static inspection completed; `git diff --check` reported no whitespace errors for the owned Java file. All seven V6-locked private test hashes still exactly match `test-contract-lock-v6.json`; the two newly supplied RED test files were inspected and left unchanged.
- Not run here by instruction: Python tests, Java compilation, Java tests, old provider tests, JDT, customer builds, or full suites. This handoff is unverified, not a GREEN claim.
- Pending after implementation: root performs serial compilation and the exact four Java plus two Python tests, then the relevant protected provider tests. Verify the dynamic private import of `adapter.py` under the selected Python runner and the bounded excerpt behavior with the supplied fake process.
