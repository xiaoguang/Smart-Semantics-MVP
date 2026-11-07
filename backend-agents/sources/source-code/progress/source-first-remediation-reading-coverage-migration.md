# Source-first reading-coverage migration

Status: complete as a tests-only expectation migration; verification intentionally deferred to root.

## Input and scope

- Frozen source test: `.workspace/source-first-remediation-20261017/test_adapter_schema_compatibility.py`.
- Preserved red receipt: `.workspace/source-first-remediation-20261017/reading-coverage-schema-red-tests.log`; it records the three assertion-level failures at missing `minItems` in 2.290s.
- New test: `.workspace/source-first-remediation-20261017/test_adapter_schema_reading_coverage.py`.
- No production code, `adapter.py`, authored `test_reading_coverage_schema.py`, fixtures, prepared/source/model inputs, raw answers, or existing six-case test was changed.
- No tests, compilation, model/tool/network/JDT/customer-build execution was performed.

## Exact migration

The copied module preserves all six test method names, fixtures, and assertions except for the obsolete schema-shape/comparator expectations:

1. `_expected_dynamic_schema_errors(schema, packet)` still requires material and use catalogs plus execution context to use lexical `$ref` IDs. Both reading fields still reuse `providedReadingItems`. That shared definition must be exactly one typed enum containing the supplied packet reading IDs when the complete generated enum budget remains at most 1000; it must be exactly the existing lexical ID `$ref` when the actual budget would exceed 1000. Arbitrary enums and duplicated inline enums are rejected.
2. `_restore_allowed_schema_changes` additionally removes only `readingItemResults.minItems` and `maxItems` in its comparison copy, matching the immutable old rejected Schema. The generated Schema is separately asserted to set both values to the actual packet reading-item count.
3. The lexical comparison-copy mutation subcases remain: unlisted material, use, execution-context, reading-item, and candidate reading-item references must pass the lexical Schema but fail program membership/scope/coverage validation without a Schema-only failure.
4. The copied test class is renamed to `SourceFirstSchemaReadingCoverageCompatibilityTest`; the frozen class remains unchanged.

Integrity details are in `reading-coverage-migration-lock.json`.

