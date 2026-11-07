# Progress: schema-unique-items-tests

- Status: TESTS ADDED; VERIFICATION NOT RUN
- Agent role: Root-cause regression test author
- Model: gpt-5.6-luna / xhigh; generative model use: none
- Started: 2026-10-19
- Last updated: 2026-10-19
- Scope: Only the approved LOCAL `uniqueItems` provider-schema regression tests and the narrow acceptance note.
- Verification owner: Root; serial focused verification only.

## Completed

- Read the source-scoped instructions, the existing compatibility test, the current schema/provider route, and the root coordination inbox.
- Preserved the existing four-kind and REFERENCE/BUSINESS_BINDING variant cases and added no production code, provider call, model call, source scan, customer execution, build, test run, or commit.
- Added the all-12 schema assertion that no schema-valued node contains `uniqueItems`.
- Added `providerGateRejectsUniqueItemsEvenWhenNested`, using a nested `scopeAssessment.readUseRefs` array and `requireProviderCompatible`.
- Added `providerSafeSchemasAcceptEmptyAndUniqueReadUseRefsButRejectDuplicatesOnParseAndReopen`. It deep-copies each generated schema, removes only `uniqueItems`, accepts empty and unique legal `readUseRefs`, and requires both strict parse and canonical reopen to reject a duplicate legal ID.

## Expected RED coverage before Terra's implementation

- Current generated schemas still contain `uniqueItems` in the nested `readUseRefs` shape.
- The current provider allowlist still accepts `uniqueItems`.
- After test-level removal of `uniqueItems`, ordinary schema validation accepts duplicate IDs; the shared response consumer must reject them in both parse paths.

## Changed files

- `src/test/java/org/sourceanalysis/app/analysis/interpretation/ontology/OntologyUseSchemaCompatibilityTest.java`
- `progress/schema-unique-items-tests.md`
- `docs/modules/evidence-ontology/acceptance.md`

## Verification

No tests, builds, Provider calls, model calls, or other verification commands were run. Root owns the focused serial verification lease.

## Exact test names

- `allKindsAndContextsUseReachableClosedProviderCompatibleSchemas`
- `providerGateRejectsUniqueItemsEvenWhenNested`
- `providerSafeSchemasAcceptEmptyAndUniqueReadUseRefsButRejectDuplicatesOnParseAndReopen`

## Handoff

Root should run the directly relevant focused test after Terra removes the unsupported keyword from the generator/allowlist and adds the duplicate check in `OntologyUseResponse.fromParsed`. Existing response fields and schema-version identities remain unchanged by these tests.
