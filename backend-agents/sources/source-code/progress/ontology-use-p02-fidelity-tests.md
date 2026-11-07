# Progress: P02A reviewed fidelity regressions — tests only

- Status: COMPLETE
- Agent role: TEST AUTHOR ONLY
- Model: gpt-5.6-luna/xhigh
- Started: 2026-10-18
- Last updated: 2026-10-18
- Scope: Add four focused P02A fidelity-regression tests and update only the stale
  test-class Javadoc. Production, configuration, build files, fixtures outside the
  two named test classes, customer source, and existing behavior assertions are
  out of scope.
- Owning plan: P02A reviewed fidelity regressions
- Approved inputs: `AGENTS.md`, `progress/TEMPLATE.md`,
  `docs/modules/evidence-ontology/source-first-input-contract.md`, the current
  `prepareUses` / `OntologyUseMaterials` representation, and the existing
  `OntologyUseMaterialPreparationTest` / `OntologyDirectedHydrationTest` fixtures.
- Current branch/worktree: existing dirty worktree preserved; only the two allowed
  test files and this progress handoff were authored.

## Completed

- Read the source-scoped instructions, progress template, and current source-first
  input contract before editing.
- Updated the stale `OntologyUseMaterialPreparationTest` Javadoc that claimed the
  production formal branch was absent.
- Added `OntologyUseMaterialPreparationTest#recordsFullFileRangeForRecoveredPageWhileRetainingSavedFunctionRange`.
  It requires the recovered full-page body’s public source-map locator and body
  origin to use `[0, full.length())`, while the original evidence keeps the saved
  function range separately traceable.
- Added
  `OntologyUseMaterialPreparationTest#rejectsUnknownAndSubstringSourceReferencesWithoutFallbackAndKeepsDuplicateInventoryOwnership`.
  It covers unknown from/to references, a same-physical reference shortened to
  length `1`, no selection-unit fallback, non-READY preparation, and two entries
  sharing the same method and unit identities/pointers with explicit entry
  ownership on each original-inventory row.
- Added
  `OntologyDirectedHydrationTest#prepareUsesHydratesMapperAndSqlWhenOriginalEntryHasNoPersistence`.
  It calls formal `prepareUses`, supplies the existing directed hydrator and
  `f.persistence`, and requires the recovered Mapper method plus the real select
  and include bodies in `bodyStore`, with recovered source identity separate from
  `originalInventory` and the immutable original entry unchanged.
- Added
  `OntologyDirectedHydrationTest#doesNotMarkVerifiedPreparationReadyWhenRequiredXmlIncludeIsMissing`.
  It removes the actual XML include target from the saved persistence resource and
  requires the verified-source preparation to remain non-READY with the concrete
  `MISSING_XML_DEPENDENCY` gap.
- Reused existing neutral fixture bodies, actual ObjectNode page contexts, explicit
  source arguments, UTF-16 ranges, `prepareUses`, directed hydration, and XML
  closure. No parallel adapter, production-only hook, fixture customer name, or
  duplicate old saved body was introduced.
- No generative model or other content generation is planned: none.

## Current state

- The four new tests are authored against the current exposed JSON/input and
  source-map fields. Existing tests remain intact, including the known root-owned
  `keepsIndependentSelectionContextsAndSharedBodiesByIdentity` regression where
  `PAGE_OPERATION` is currently observed as 3 instead of the existing expected 1.
- Expected assertion-level RED causes after root compilation:
  - malformed frontend references currently fall through to all frontend units;
    physical matching currently permits a length-1 prefix match against a longer
    physical range; duplicate `originalInventory` rows currently have no explicit
    entry owner;
  - recovered full-page text currently carries the old saved function range in
    both the locator and body origin;
  - hydrated Java/persistence material is not consumed by `prepareUses` when the
    original entry has no `persistence` object, so the recovered SQL bodies are not
    prepared;
  - an unresolved required XML include contributes a technical gap but currently
    does not prevent a `READY` preparation state.
- No GREEN result is claimed. Root owns serial compilation and test execution and
  will forward the concrete failures to Terra for the minimal production fix.

## Changed files

- `src/test/java/org/sourceanalysis/app/analysis/interpretation/ontology/OntologyUseMaterialPreparationTest.java`
- `src/test/java/org/sourceanalysis/app/analysis/interpretation/ontology/OntologyDirectedHydrationTest.java`
- `progress/ontology-use-p02-fidelity-tests.md`

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| Read-only inspection of AGENTS, template, input contract, current production representation, and existing fixtures | PASS | Confirmed the four public seams and the actual current failure paths. |
| Focused compilation | NOT RUN | Root owns compilation. |
| Test execution / Maven / build | NOT RUN | Explicitly forbidden for this test-author turn. |
| Model, network, source scan, customer-code execution, sub-agent, commit | NOT RUN | None used. |

## Decisions

- Keep the known six-test regression unchanged; do not weaken its expected count.
- Use verified full-page support in the malformed-reference variants so a READY
  baseline is possible and the required non-READY result is tied to the bad source
  reference rather than absent support.
- Assert source-map ranges through the fields already exposed by `prepareUses`:
  `sourceLocators`, `bodyOrigins`, and preserved `originalEntries`; do not require
  an invented original-span field.
- Treat recovered Mapper/SQL material as a single formal preparation result and
  verify its source identities against the existing private alias and inventory
  representation; do not add a test adapter or call the legacy `project` path.
- Require blocking only for the concrete unresolved XML closure dependency in the
  new XML test; harmless hydrator gaps are not generalized into a global gate.

## Blockers

- None for test authoring. Root-owned compilation and serial execution remain
  intentionally pending.

## Exact next action

Root should compile and run the four new selectors plus the directly relevant
  existing ontology material tests, preserve the known `PAGE_OPERATION` failure,
  and send the exact failing assertions to Terra. This author will not execute
  tests or modify production.

## Resume checks

- Confirm the only authored paths are the two allowed ontology test classes and
  this progress file.
- Confirm no existing test assertion was changed except the stale class Javadoc.
- If root reports a compile issue, adjust only the allowed test files and preserve
  the same observable contract; do not add production hooks, fixtures, or helpers
  outside scope.

## Plan closeout destinations

- Durable decisions: P02A reviewed fidelity regression contract and minimal Terra
  fix handoff.
- Remaining issues: root compilation/execution and production corrections for the
  listed RED paths.
- Verification and output references: the four method selectors above and this
  progress handoff.
