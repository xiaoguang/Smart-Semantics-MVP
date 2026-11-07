# Progress: P03 frozen use task graph direct tests

- Status: TEST_FIXTURE_CORRECTED_EXPECTED_RED
- Agent role: TEST AUTHOR ONLY
- Model: gpt-5.6-luna/xhigh
- Invocation tier: Fast
- Started: 2026-10-18
- Last updated: 2026-10-18
- Scope: Correct only the direct `OntologyUseTaskPlannerTest` fixture fidelity for
  the frozen P03 `planUses` / `UseTaskManifest` contract and this handoff.
- Owning plan: Approved P00—P13, P03 frozen use task graph
- Approved inputs: `AGENTS.md`, `progress/TEMPLATE.md`,
  `docs/modules/evidence-ontology/source-first-input-contract.md` §§2, 8.1,
  8.5, 8.6, `docs/modules/evidence-ontology/README.md` §3.1, the current
  P02 `OntologyUseMaterials` implementation/tests, and the old
  `OntologyTaskPlanner` contract.
- Current branch/worktree: Existing dirty worktree preserved; only the new
  test class and this progress handoff were authored.

## Completed

- Read the required source-scoped instructions, progress template, formal input
  sections, evidence-ontology README §3.1, and the actual P02 preparation
  implementation and tests.
- Confirmed the test fixture uses P02's real `prepareUses` path, then copies its
  six-field input, organization receipt, and private source-map structure into
  package-private `OntologyUseMaterials`. Literal-navigation rows are bound to
  exact spans in neutral JavaScript bodies and to actual P02 unit/use/selection
  references; no model answers, business labels, host paths, or customer source
  execution are included.
- Added seven focused direct test methods covering:
  - LOCAL roots, SOURCE_SELECTION-to-REFERENCE scope, R/C/B dependency closure,
    and prepared source/body/link closure;
  - one-to-many complete-token candidates and dynamic, escaped, conditional,
    multi-owner, conflicting, unmatched facts remaining gaps;
  - exact C reuse and non-reuse after backend body, membership, or technical
    state changes;
  - old technical candidate/frequency/exclusion lineage and separate
    `GENERAL_LINK` versus `SOURCE_SELECTION` recipes;
  - old singleton/pair selection expansion, dependency closure, unknown and
    duplicate rejection;
  - map-order stability, changed-material fingerprinting, strict canonical
    reopen rejection, and no runtime/host identity leakage;
  - defensive graph views, unchanged old `plan`, and corpus/material source-key
    mismatch rejection.
- Kept the old `OntologyTaskPlanner.plan` fixture and assertions separate from
  the new graph API. The test does not create an alternate selector or fake
  provider/model response.
- Corrected the beta conflict fixture to use occurrence `0`, because `currentOne`
  contains exactly one `model.conflict = 'beta'` assignment.
- Corrected the two selection assertions to resolve the actual generated
  `selection-current-one:direct-call` and `selection-current-two:direct-call`
  identities.
- Corrected manually supplied literal spans to combine the local body match with
  the saved private source locator/body origin file offset, while preserving the
  exact `bodyRef`, `unitRefs`, and scalar values.
- Made each literal owner declare `const model = {};` before assignments and put
  the conditional assignment inside an actual `if` branch, without changing
  literal values or owner keys.

## Current state

- The new test references the user-approved frozen API:
  `OntologyTaskPlanner.planUses(corpus, materials, profile)`,
  `UseTaskManifest`, nested `Task`, `OntologyUseKind`, `expandSelection`,
  canonical reopen, and `ImmutableBytes`.
- P03 production implementation remains root/Terra-owned. This correction does
  not modify or verify production behavior; the test remains an expected RED
  handoff until root performs its scoped serial verification.

## Changed files

- `src/test/java/org/sourceanalysis/app/analysis/interpretation/ontology/OntologyUseTaskPlannerTest.java`
- `progress/ontology-use-p03-tests.md`

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| Required instructions, formal input §§2/8.1/8.5/8.6, README §3.1, P02 implementation/tests read | PASS | Actual six-field P02 material and private source-map shapes were used |
| Test/build/scan/customer execution/network/model/sub-agent invocation | NOT RUN | Outside this test-author turn's assigned scope; root owns serial verification |
| GREEN claim | NOT MADE | Terra/root must compile and run the exact selectors after reviewing the intended RED |

## Decisions

- No production or design file was changed.
- The neutral fixture uses `mode`, `category`, and neutral scalar values only;
  it does not encode an industry interpretation or confirmed relationship.
- C assertions use the old planner's actual technical pair data and require
  complete backend scope identity, not method-name equality.
- Malformed manifest reopen checks mutate canonical JSON without manually
  recomputing an integrity hash; rejection through the real reopen boundary is
  sufficient for this direct-test tier.

## Blockers

- Root/Terra's P03 implementation and the scoped serial verification remain
  outside this test-author turn. No local RED or GREEN receipt was produced;
  this is not a model, network, source, or schema failure.

## Exact next action

- Root should inspect the new test, compile it against the P03 implementation,
  then run only these selectors before Terra implementation claims GREEN:

  `OntologyUseTaskPlannerTest#plansLocalReferenceAndBindingScopesFromActualUseMaterials`

  `OntologyUseTaskPlannerTest#keepsOneToManyLiteralCandidatesAndGapsWithoutGuessing`

  `OntologyUseTaskPlannerTest#sharesComputationOnlyForIdenticalCompleteBackendScope`

  `OntologyUseTaskPlannerTest#preservesOldTechnicalCandidatesAndSeparatesGeneralLinksFromSourceSelection`

  `OntologyUseTaskPlannerTest#expandsOnlySelectedOldRefsAndRejectsUnknownOrDuplicateRefs`

  `OntologyUseTaskPlannerTest#keepsGraphCanonicalAcrossEntryOrderAndRejectsMalformedReopens`

  `OntologyUseTaskPlannerTest#defensivelyCopiesGraphViewsPreservesOldPlannerAndRejectsScopeMismatch`

## Resume checks

- Confirm only the two files listed under Changed files were authored in this
  work unit. Do not run Maven, tests, source scans, customer tools, network
  access, model calls, or sub-agents from this handoff.
- Preserve the direct-test fixture's use of actual P02 aliases, body refs,
  literal spans, formal/actual selection arguments, and old planner output.
- Do not claim GREEN until root's serial receipt exists.

## Plan closeout destinations

- Durable decisions: P03 frozen task-graph direct-test contract and its neutral
  P02-shaped fixture.
- Remaining issues: Root/Terra implementation, compilation, RED receipt, and
  any test corrections identified by the scoped run.
- Verification and output references: root-owned focused Java receipt for the
  seven selectors above; none exists in this test-author turn.
