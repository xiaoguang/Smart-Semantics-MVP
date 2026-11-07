# Source-first remediation: reading-coverage Schema RED

Status: READY FOR ROOT SERIAL RUN; NOT RUN BY THIS AUTHOR

Scope is limited to the new `.workspace/source-first-remediation-20261017/test_reading_coverage_schema.py`, its immutable hash lock, and this progress handoff. No adapter implementation, existing test, prepared input, captured schema, raw answer, source snapshot, or root progress file was changed.

The contract is the existing input `readingItems` exact-coverage rule. It adds no ontology category, response field, or business task. The three direct unittest methods cover:

1. A neutral three-item packet: exact `minItems`/`maxItems`, one shared `providedReadingItems` enum, valid closed-graph baseline, three neutral unresolved results, schema rejection for two/four/foreign IDs, and post-validator rejection of a same-count duplicate.
2. The immutable prepared-06 E116 logical input: 54 unique reading items, one shared 54-ID enum, lexical material/use/context/prior paths, provider compatibility and enum-budget checks, and schema-only rejection of the frozen 106232-byte raw answer containing 23 results. The semantic validator is intentionally not called for this case.
3. A neutral 1001-item packet: exact cardinality, lexical `providedReadingItems` fallback when enumerating IDs would exceed the 1000-entry provider budget, provider compatibility, unchanged non-reading schema/source/prompt, and retained program membership rejection for a foreign ID.

The current adapter is expected to fail all three at assertion level because `make_schema` currently leaves `readingItemResults` unbounded and keeps `providedReadingItems` as the existing lexical `id` reference. The lock records the new test hash, all active existing test hashes, the adapter hash, and the prepared/actual E116 input, schema, and raw-answer hashes.

Verification performed was read-only source inspection and SHA-256/byte-count capture only. No unittest, compilation, provider/model, network, source scanner, JDT, business, or prepared-output call was made. Root should run only the focused file, serially, and record the observed RED result without changing the frozen files.
