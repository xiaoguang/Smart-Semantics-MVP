# Source-first remediation fixture correction

## Scope

- Correct only `.workspace/source-first-remediation-20261017/test_adapter.py`
  helper `closed_graph_response()` field `measure.expression`.
- Add exactly two direct RED representation tests in
  `.workspace/source-first-remediation-20261017/test_adapter_gap_compaction.py`.
- Do not modify production code, adapters, schemas, validators, existing
  assertions/negative cases, archived materials, frozen sources, or other
  progress records.

## Plan

1. Read the source-scoped instructions and named fixture/tests, arithmetic
   tests, frozen result log, and pure grouped-row reference functions.
2. Apply the smallest valid fixture correction using the real `B_FIXTURE`
   binding and a supported expression operator/arity.
3. Add two direct tests: exact lossless grouped-row expansion and the frozen
   75% UTF-8 size threshold, both expected to be RED before implementation.
4. Run only the requested adapter test discovery and record exact results.
5. Write `test-contract-lock-v2.json` with the original/new hashes and parent
   archive hash; preserve the original lock.

## Status

- Progress record created before inspection or implementation.
- Read the frozen E116 prepared-02 packet, response schema, arithmetic review
  tests, archived 38-pass/one-invalid-fixture log, and the two pure grouped-row
  reference functions without importing the historical audit script.
- Corrected only `closed_graph_response()`'s `measure.expression`: explicit
  required fields, `ABS`, and one `BINDING` operand for `B_FIXTURE`.
- Added exactly two direct RED tests in
  `.workspace/source-first-remediation-20261017/test_adapter_gap_compaction.py`.
- Final authorized discovery result: 41 discovered, 39 passed, 2 expected
  failures, 0 errors. The 39 passing tests are the original 26 plus immutable
  review 13. The RED checks observe current uncompressed `technicalGaps` at
  155140 UTF-8 bytes versus the 116355-byte 75% ceiling, and list-of-dict
  `SAVED_CALL_*` details are still arrays rather than grouped rows.
- Wrote `test-contract-lock-v2.json` and
  `fixture-corrected-plus-compaction-red.log`; the v1 lock and archive hashes
  remain retained and unmodified. Final RED test hash is
  `ac906ca4eba39b89866b080a4ecca9be53e23075c6112079fd6c42786bc6232a`, and
  final log hash is
  `1b755f82d38fa1e96e7d58857f6d25e72dda7155cd72a0d70cf655a5b8b1a39b`.
  No production, adapter, schema, validator,
  source, scanner, model, network, JDT, or customer-build action occurred.
