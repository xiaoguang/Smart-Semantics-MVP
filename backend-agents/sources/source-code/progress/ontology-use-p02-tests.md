# Progress: P02 formal use material preparation tests

- Status: COMPLETE
- Agent role: TEST AUTHOR ONLY
- Model: gpt-5.6-luna/xhigh
- Started: 2026-10-18
- Last updated: 2026-10-18
- Scope: Add the focused P02 formal-branch behavior tests, only a small neutral
  `src/test/resources/ontology/use-material/` fixture set if needed, and this
  progress handoff. Production and existing tests are read-only.
- Owning plan: P02 formal use material preparation
- Approved inputs: `progress/TEMPLATE.md`; `docs/modules/evidence-ontology/source-first-input-contract.md`,
  especially sections 8.1 and 8.3; current `OntologyReadingProjector`,
  `OntologyEvidenceHydrator`, `OntologySourceSupport`, `OntologyReadingPacket`,
  `OntologyEvidenceCorpus`, and directly relevant frontend/projection fixtures.
- Current branch/worktree: `codex/technical-analysis-cli-vue-deps`; pre-existing
  unrelated modifications and untracked files are preserved.

## Completed

- Read the nearest source-scoped instructions and the progress template.
- Read the formal source-first input contract, including the full-material
  conservation rules and the `prepareUses`/`OntologyUseMaterials` seam.
- Confirmed the legacy `project(...)` API remains implemented and the new formal
  branch is not implemented yet.
- Confirmed the existing Step05 fixture conventions: frontend unit records use
  `path`, `sourceSha256`, `sourceUnitId`, `sourceUnitKind`,
  `sourceUnitRange`, and page/request records use the separately shaped
  `pageContexts`, `requestUses`, and `candidateRequestUses` data.
- Confirmed verified-source fixtures can be built from
  `SelectedSourceBasis`, `VerifiedSourceTextDocument`,
  `VerifiedSourceTextSet`, `JavaDeclarationCatalog`, and `SourceRange`.
- Added six focused tests in
  `src/test/java/org/sourceanalysis/app/analysis/interpretation/ontology/OntologyUseMaterialPreparationTest.java`:
  - `retainsCandidateRequestRootsWhenPageContextsAreEmptyAndKeepsBackendOnlyOperation`
  - `keepsIndependentSelectionContextsAndSharedBodiesByIdentity`
  - `recoversCompleteVerifiedPageAndExplicitBindingSourceWithoutOverlappingSnippetBodies`
  - `blocksMissingOrConflictingRequiredDependenciesWithoutLocalFallback`
  - `movesJavaDiagnosticsProgramSideWithoutDroppingCoreOrSupportingIdentities`
  - `defensivelyCopiesAllFormalMaterialViewsAndClosesUnitUseSelectionBodyRefs`
- Corrected the review findings without changing the six behavior outcomes:
  - all Jackson builder mutations now use explicit `ObjectNode` locals where
    `.set(...)`/`.with(...)` would otherwise narrow the fluent type;
  - `candidateRequestUses[].pageContexts` now contains deep-copied complete
    page-context objects, with membership carried by `requestIds` and physical
    source tuples and no invented candidate-level `contextId`;
  - the two selection contexts now contain two physical `DIRECT_CALL`
    observations with ordered formal/actual arguments, bindings, call ranges,
    and real caller/shared-picker/client source units; no synthetic submit
    context is used for this two-source fixture;
  - invented `frontend.sourceInventory`, `frontend.frontendPublication`,
    `java.nodeAst`, and raw diagnostic shapes were removed. Java diagnostics are
    explicitly synthetic neutral `java.observations` records, while duplicate
    syntax uses actual method `signature`, `controls`, and `exits` fields;
  - the recovery page is a valid neutral Vue SFC, and the saved unit is the
    exact `submit` function slice with registration outside that slice;
  - recovered-source assertions now locate each path and compare its own
    `byteCount` with the UTF-8 byte count of that fixture.
- Applied the final P02 fixture/alias review corrections:
  - the model-facing selection test resolves generated `unitRef` values from
    private source-unit mappings and checks `bodyRef`, `useRefs`, and
    `selectionRefs` closure without requiring generated alias spelling or raw
    frontend `sourceUnitId` values;
  - original source-unit IDs, request IDs, page-context membership, and original
    condition membership are checked only through the organization
    receipt/private source map; the model still checks two distinct condition
    expressions, while relative page labels remain model-visible business
    context;
  - the two-source fixture now has one `request-submit` candidate whose nested
    request uses `ReservationPage#default`; `selection-context-a` and
    `selection-context-b` are the complete candidate contexts, each with its
    picker request ID plus `request-submit`, one real `DIRECT_CALL`, and its
    own caller/shared-picker/client units;
  - the fixture no longer creates picker or submit child candidate requests;
    the test requires one `PAGE_OPERATION` root and two distinct selections
    linked to that root through `useRefs` and `ownerUseRefs`.
- The fixtures use the observed Step05 shapes for `frontend.units`, complete
  `pageContexts[].sourceUnits`, `candidateRequestUses[].request`, wrapper paths,
  request conditions, Java methods, supporting sources, and observations. The
  source-support scenarios construct real snapshot-verified DTOs and use the
  five-argument constructor with `FORM_BINDING` / `FORM_COLLECTION` dependencies.
- No resource file was needed; all added fixture data is small, neutral, and
  deterministic inside the authorized test class.

## Current state

- The new test class is written against the frozen formal API:
  `OntologyReadingProjector.prepareUses(OntologyEvidenceCorpus)` returning
  `OntologyUseMaterials` with `sourceKey()`, `input()`,
  `organizationReceipt()`, and `sourceMap()`.
- Six focused tests are planned for request-root retention, independent
  selection identities, verified full-file recovery and containment, required
  dependency failure, Java diagnostic/program-side movement, and defensive JSON
  copies plus conservation observability.
- No model-backed generation is planned: none.

## Changed files

- `progress/ontology-use-p02-tests.md`
- `src/test/java/org/sourceanalysis/app/analysis/interpretation/ontology/OntologyUseMaterialPreparationTest.java`

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| Read-only file inspection | PASS | Current legacy projector/support/fixture contracts inspected. |
| Focused compilation | NOT RUN | Root owns serial compilation; no build/test execution was performed. |
| Scoped status review | PASS | Only this progress file and the new P02 test are authored by this task. |
| Maven/test/build execution | NOT RUN | Explicitly forbidden for this test-author task. |

## Review-correction handoff

- Changed paths are exactly:
  - `src/test/java/org/sourceanalysis/app/analysis/interpretation/ontology/OntologyUseMaterialPreparationTest.java`
  - `progress/ontology-use-p02-tests.md`
- Expected focused RED selectors are the six test methods listed above. The
  root-owned reviewed RED artifact reports 13 missing-new-API compilation
  errors and no Jackson errors; this test-author turn did not rerun or replace
  that RED artifact.
- No production, documentation, existing test, resource, shared-contract,
  model, source snapshot, or generated artifact was edited. No model,
  sub-agent, network, build, test, or commit was used.

## Decisions

- Do not add a test-only implementation, reflection fallback, stub, or
  alternate preparer. The initial focused compilation is expected to RED at
  the missing formal production API; assertion-level RED will be reported only
  after that API exists and the test can compile.
- Keep exact source paths, SHA values, ranges, and source-map details out of
  model-facing assertions except where the formal contract requires proving
  same-basis recovery and byte accounting.
- Assert identities by fields and semantic membership, not by unrelated array
  positions or assumed equality of old/new unit-reference strings.
- Preserve unresolved request and dependency states explicitly; do not infer
  confirmed HTTP edges or provider execution behavior in P02.

## Blockers

- The formal `prepareUses`/`OntologyUseMaterials` API and the five-argument
  `OntologySourceSupport` constructor are not present in the current
  production tree. This is the expected initial RED and is not a test-author
  permission to modify production.
- The contract names the semantic `UNRESOLVED_REQUEST` and
  `BACKEND_OPERATION` outcomes but does not fix every row property name for
  those states; the tests locate the retained rows by identity and assert the
  named state in the row representation.
- The contract allows a wrong required SHA to be rejected explicitly or to
  return a non-READY preparation receipt; the test accepts either explicit
  SHA rejection or a blocked receipt, while missing required material must
  produce `MISSING_REQUIRED_SOURCE` plus a technical gap.
- The raw Step05 contract does not name a separate source-selection array;
  the independent-selection fixture therefore uses the two distinct physical
  `DIRECT_CALL` observations, their complete page contexts, explicit
  `requestIds` membership, and saved `requestConditions` as the selection roots
  that must become two `selectionInventory` records owned by one
  `PAGE_OPERATION`.
- The wrong-required-SHA contract still permits either explicit rejection or a
  non-READY receipt; the test accepts both. The recovery contract fixes
  `byteCount` as the complete recovered source's UTF-8 byte count; the test
  checks it per path rather than by a receipt-wide substring search.

## Exact next action

Hand root the authored test and this progress record. Root owns the initial
focused RED compilation, production design, implementation, and serial
verification; no Maven or test command was executed here.

## Resume checks

- Verify changed paths remain limited to this progress file and the one new
  test; the optional neutral resource directory was not used.
- Re-check that no production, existing test, shared-contract, frontend, V1,
  candidate, or generated artifact was edited.
- Report exact test method selectors, expected missing-API RED, fixture
  realism, alias/reference closure, and any contract ambiguity.

## Plan closeout destinations

- Durable decisions: P02 implementation owner / current formal contract.
- Remaining issues: production API implementation and any contract decisions
  surfaced by the RED.
- Verification and output references: focused test class and this handoff.
