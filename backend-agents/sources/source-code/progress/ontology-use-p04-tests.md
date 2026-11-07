# Progress: P04 closed ontology-use contract tests

- Status: CORRECTION HANDOFF
- Agent role: TEST AUTHOR ONLY
- Model: gpt-5.6-luna/xhigh
- Started: 2026-10-18
- Last updated: 2026-10-18
- Scope: Add direct P04 RED tests for the frozen ontology-use API and this
  handoff only. Production, existing tests, docs/config, fixtures outside the
  test class, and shared contracts are read-only.
- Owning plan: `docs/plans/evidence-ontology-use-first-implementation.md`, P04
- Approved inputs: nearest `AGENTS.md`, `progress/TEMPLATE.md`,
  `docs/modules/evidence-ontology/source-first-response-contract.md` §§8–10,
  `docs/modules/evidence-ontology/source-first-input-contract.md`, and the
  existing v1 response fixture helper.
- Current branch/worktree: shared worktree; pre-existing changes are preserved.

## Completed

- Read the source-scoped instructions, progress template, current input
  contract, and response contract sections governing root fields, closed leaf
  types, typed addresses, variants, and prerequisites.
- Added `OntologyUseContractTest` in the existing ontology test package. It
  directly references the frozen P04 API and intentionally does not implement
  a schema or adapter in test code.
- Covered the required focused behaviors:
  - all four kinds, exact schema IDs/constants, closed roots, canonical
    parse/reopen, no response-level `schemaVersion`, and defensive response
    copies;
  - exact LOCAL selection keys, ten category dispositions, actual `K1`
    evidence, and an empty selection directory represented by `{}`;
  - SOURCE_SELECTION versus GENERAL_LINK closure, fixed keys, six current
    detail keys, rich typed unknown ReferenceStage leaves, and no free owner or
    cross-variant fields;
  - exact C query/method/callee keys, typed Call/Argument/Transform/Branch
    leaves, ordered literal formula operands, wrong category rejection, and no
    global fact/position-review arrays;
  - all five B families, known `false` and literal `0`, staged value records,
    variant-specific owner slots, and rejection of `AMOUNT`/`COUNT` aliases;
  - duplicate keys, trailing tokens, unknown schema, mismatched kind/task,
    unknown leaf fields, and strict separation from the readable v1
    `OntologyResponse` path;
  - one or many L/R/C prerequisite snapshots, complete diagnostics,
    defensive JSON/list copies, exact task/kind matching, and actual
    task/category/path reference existence.
- Reused the existing `OntologyValidationFixture` only for the v1 readability
  regression; no old response was upgraded or changed.
- No generative model or other content generation is planned: none.

## Review corrections applied

- `OntologyUseContractTest.java:351-352,414-415`: fixed the `complete` and
  `nested` diagnostics fixtures to keep an explicit root and attach the named
  child below it; their existing deep assertions now address that shape.
- `OntologyUseContractTest.java:293-299`: replaced the malformed duplicate-key
  string with syntactically structured JSON containing two exact `taskRef` keys
  and values, and asserted that exact duplicate before parser invocation.
- `OntologyUseContractTest.java:329-344`: kept the old v1 happy-read and
  old-to-new rejection, and added reverse new-response-to-old-v1 rejection
  using a new response with the old task reference and the unchanged old
  schema; the new response is also checked against its new schema first.

No Maven, compile, test, model, network, scan, build, or GREEN verification was
run for this correction-only handoff.

## Changed files

- `src/test/java/org/sourceanalysis/app/analysis/interpretation/ontology/OntologyUseContractTest.java`
- `progress/ontology-use-p04-tests.md`

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| Read-only contract/source inspection | PASS | Review findings and all `putObject` root-binding patterns were inspected. |
| Maven/build/compile/test | NOT RUN | Explicitly prohibited for this correction-only test-author turn. |
| Model/network/scanner/customer execution/subagents/commit | NOT RUN | None used. |

## Decisions

- Use neutral `UNKNOWN`, `UNRESOLVED`, and `NOT_APPLICABLE` leaves rather than
  business target names, answers, HTML, or semantic-success assertions.
- Keep response-local typed references as actual `taskRef/category/path`
  objects. The prerequisite tests use `/ontology/entities/0` from the neutral
  local response and deliberately reject a nonexistent path and a category/path
  mismatch.
- The fixed input maps use only the key-bearing shapes named by the current
  input contract. Where §8 names a candidate object with `{...}` but does not
  register additional fields, the fixture uses a neutral empty object rather
  than inventing business fields.
- The test does not assert exact `schemaVersion()` string formatting because
  the contract says it is derived from external schema identity without adding
  a model root field; it asserts nonblank identity plus exact schema `$id` and
  absence of the root field.

## Blockers

- Root's recorded `p04-contract-api-red.log` reports 100 missing-new-API
  errors and no incompatible, ambiguous, or private-access errors; root owns
  the production seam and subsequent assertion-level RED/GREEN.
- No test was executed to claim a runtime result. If root's first compilation
  exposes a contract mismatch, adjust only this new test and preserve the
  neutral/closed assertions.

## Exact next action

Root should run the focused class after production API availability, then use
the concrete selectors below for the P04 implementation handoff. This file
makes no execution or GREEN claim:

- `OntologyUseContractTest#allKindsUseClosedSchemasAndRoundTripMinimalResponses`
- `OntologyUseContractTest#localSelectionKeysAndCategoryDispositionAreExact`
- `OntologyUseContractTest#referenceVariantsUseFixedComparisonsDetailsAndNoFreeOwner`
- `OntologyUseContractTest#computationUsesExactCandidatesAndTypedAtomicLeaves`
- `OntologyUseContractTest#businessBindingUsesFiveFamiliesAndVariantOwnerSlots`
- `OntologyUseContractTest#strictNewParserRejectsMalformedOrLegacyWire`
- `OntologyUseContractTest#prerequisitesAllowOneOrManyTypedSnapshotsAndDefensivelyCopy`
- `OntologyUseContractTest#prerequisitesRequireActualTaskKindAndRecordAddresses`

## Resume checks

- Confirm the only authored paths are this progress file and the one new
  ontology test class.
- Do not run Maven, compile, tests, model calls, source/customer tools, or
  commits from this handoff.
- Preserve existing v1 tests and the v1 production reader unchanged.

## Plan closeout destinations

- Durable decisions: P04 source-first response contract and root implementation
  handoff.
- Remaining issues: root production API, schema, and serial verification.
- Verification and output references: this handoff and the eight selectors above.
