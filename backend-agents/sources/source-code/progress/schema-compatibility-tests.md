# Progress: Ontology schema compatibility tests

- Status: FOCUSED GATE TESTS ADDED; VERIFICATION NOT RUN
- Agent role: Test authoring
- Model: gpt-5.6-luna / xhigh
- Started: 2026-10-19
- Last updated: 2026-10-19
- Scope: Approved P04/P05 schema-correction RED tests and directly relevant documentation only.
- Owning plan: docs/plans/evidence-ontology-use-first-implementation.md
- Approved inputs: source-first-response-contract.md §10.12; source-first-input-contract.md §6.1; root coordination inbox; existing OntologyUseContractTest and P06/P07 fixtures.
- Current branch/worktree: codex/technical-analysis-cli-vue-deps, original directory.

## Completed

- Read the source-scoped instructions, formal implementation progress, schema design sections, and root coordination inbox.
- Confirmed this task requires no model invocation, live provider call, source scan, customer operation, or production-code edit.
- Added the focused schema compatibility test and the root-authorized provided-materials diagnostic regression test.

## Current state

The focused compatibility test is intentional RED coverage. It covers all four use kinds, both REFERENCE variants, empty and non-empty contexts, schema reachability/provider-shape constraints, P06/P07 fixture parse/reopen, and rejection of typed-reference and fixed-key mutations. The provider diagnostic test separately covers the root-authorized middle-marker and >1 MiB truncation-marker expectations.

The empty REFERENCE and BUSINESS_BINDING input fixtures now set `/task/kindVariant` to match the current `Context.from` contract; BUSINESS_BINDING retains the same variant under `/contextKey` for its cross-field consistency check. The all-12 response fixtures were inspected and no response mutation was changed.

This bounded update adds exactly three outbound-gate methods to `OntologyUseSchemaCompatibilityTest`:

- `providerGateAcceptsClosedBaselineExistingReferenceAndBusinessConstText`: exercises the minimal closed baseline, a normal local `$ref`, and a string `const` whose business data contains a `not` key.
- `providerGateRejectsKnownAndUnknownSchemaKeywordsAndNestedIdentifiers`: rejects `oneOf`, `not`, `$dynamicRef`, `$anchor`, and nested `$id`.
- `providerGateRejectsCyclicDefinitionReferences`: rejects a finite-generator-incompatible two-definition `$ref` cycle.

The baseline keeps root `$schema`/`$id`, typed string constants for `taskRef`/`kind`, both required fields, `additionalProperties: false`, and an empty `$defs` object. No output-size cap or arbitrary JSON-Schema engine behavior is asserted.

## Changed files

- `progress/schema-compatibility-tests.md` (this handoff)
- `src/test/java/org/sourceanalysis/app/analysis/interpretation/ontology/OntologyUseSchemaCompatibilityTest.java`
- `src/test/java/org/sourceanalysis/app/adapter/provider/ProcessCodexSubscriptionFreeTextFailureTest.java`
- `docs/modules/evidence-ontology/acceptance.md` (direct test documentation section)

## Verification

No tests or verification commands were run for this update; root owns the test/compile lease.

## Decisions

- Schema traversal will follow only schema-valued `properties`, `items`, `$defs`, `oneOf`, and `anyOf` nodes; it will not recurse into business `const` or `enum` data.
- No arbitrary root knowledge-base cap or serialized-size constant will be asserted; exact reachable-definition equality is the compression/reachability gate.
- Existing schema IDs and draft URI remain pinned at their current `v1`/Draft 2020-12 values.

## Blockers

None known.

## Exact next action

Root should run the focused serial command:

`mvn -Dtest=OntologyUseSchemaCompatibilityTest,ProcessCodexSubscriptionFreeTextFailureTest test`

No result is claimed for the new outbound-gate assertions. The test author made no model or Provider call.

## Resume checks

- Re-read `.workspace/ontology-use-implementation-20261018/development/schema-compat-tests-v2/root-inbox.md` before each edit and before final handoff.
- Preserve all unrelated worktree changes.

## Plan closeout destinations

- Durable decisions: `docs/modules/evidence-ontology/acceptance.md`
- Remaining issues: root-owned verification receipt and implementation follow-up.
- Verification and output references: root serial verification handoff.

Fixture debug ruling: the both-variant B transport fixture uses the existing positiveResponse(prepared,false) overload. Two-entity R/B fixture does not contain the computation transform required by the P07 UI binding alignment helper; this transport test still contains nonempty measures, stages and typed refs, while actual quantity/transform semantics remain in existing P07 tests. No production constraint relaxed. Root corrected the helper selection after exporting all12 cases exposed the mismatch.

Root fixture debug: retain outer oneOf/not object in two gate mutations; fluent putArray/addObject and putObject chains returned inner children and did not construct intended invalid schema. No rejection assertion removed. Original first-GREEN receipt kept; corrected gate counterexamples rerun separately.
