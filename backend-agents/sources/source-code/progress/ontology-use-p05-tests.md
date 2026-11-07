# Progress: P03 scope regression and P05 real request assembly tests

- Status: TEST_AUTHORED_EXPECTED_API_RED
- Agent role: TEST AUTHOR ONLY
- Model: gpt-5.6-luna/xhigh
- Invocation tier: Fast
- Started: 2026-10-18
- Last updated: 2026-10-18
- Scope: Add the requested P03 LOCAL scope regression and direct P05 request
  assembly tests only. No production implementation, source scan, model call,
  network access, build, test execution, sub-agent, or commit was authorized.
- Approved inputs: nearest `AGENTS.md`, source-first input contract §§8.5 and
  8.8, `docs/modules/evidence-ontology/prompts.md`, response contract §10.9,
  the actual P02 preparation seam, the actual P03 planner/manifest, and the
  existing P04 response/prerequisite fixture.
- Generative product content: none. All response material is neutral,
  schema-validated test data; no model answer, customer name, source answer,
  or provider call is used.

## Completed

- Added the eighth direct P03 test to the existing
  `OntologyUseTaskPlannerTest` suite. Its neutral fixture calls real P02
  `prepareUses`, adds only two explicit saved page-to-shared-backend links,
  then calls real P03 `planUses`. Both frontend requests target the same
  backend method. The test asserts exactly two distinct LOCAL tasks and exact
  source-unit/body closure for one CURRENT page: its page and source-picker
  units plus every shared backend unit, excluding the sibling page/source
  units and bodies. It also asserts the shared Java backend remains in the C
  source set.
- Preserved the prior seven P03 tests and their corrected file-based literal
  spans, actual P02 aliases, source/body identities, and neutral fixture
  values.
- Added `OntologyUseTestFixture`, a package-private neutral helper with the
  exact execution identity fields required by P05:
  `providerId`, `model`, `reasoningEffort`, `serviceTier`, and
  `launcherSha256`.
- Added eleven direct P05 tests in `OntologyUseRequestFactoryTest`:

  1. Actual P02→P03→P05 LOCAL and COMPUTATION assembly, exact taskRef/kind,
     actual schema `$id`, exact chosen source units/bodies, one occurrence of
     each selected body, complete shared backend, and sibling-page exclusion.
  2. SOURCE_SELECTION R assembly from complete actual LOCAL snapshots,
     distinct selectedSource/candidateCurrent/currentContext, and a typed
     entity catalog limited to concrete CURRENT records.
  3. BUSINESS_BINDING B assembly with complete LOCAL/R/C response and
     diagnostic snapshots exactly once, without old pair inputs or private
     prepared-packet recursion.
  4. Exact prerequisite missing/extra/duplicate rejection while retaining a
     complete response and diagnostics when a record is not admitted.
  5. Rejection of unavailable-CURRENT and GENERAL-only prerequisites rather
     than manufacturing a concrete owner.
  6. Fingerprint changes for actual material text, actual prior responses,
     prompt/schema kind, profile, and execution identity.
  7. Defensive packet/source-map/receipt/schema/identity boundaries and
     manifest/material source-basis mismatch rejection.
  8. Actual `StructuredModelRequest.presentedUtf8Bytes()` and UTF-16 counts,
     nonzero source/metadata/prior/prompt/schema overhead, no truncation, and
     capacity rejection before any provider dispatch.
  9. Exact six use-first prompt resources and only
     common+current-kind+output assembly, with old v1 resource names and
     neutral fixture IDs absent from the prompt.
  10. Unknown and duplicate graph selection rejection before factory use.
  11. Existing v1 `OntologyRequestFactory.prepare(...)` happy path remains
      readable and unchanged.

- Changed only the permitted P04 helper visibility for four existing valid
  response builders (`localResponse`, `referenceResponse`,
  `computationResponse`, and `businessResponse`). No P04 behavior or assertion
  was edited; this avoids cloning the large schema fixture.

## API-RED expectation and limitations

- Read-only inspection found no production declarations for the frozen P05
  `OntologyRequestFactory.prepareUse` method or `PreparedOntologyUseRequest`.
  The new class therefore intentionally references the approved API and is
  expected to be API-RED until root adds that seam. No compiler output is used
  as behavioral evidence, and no local compile was attempted while the P03
  author is correcting a separate compile expression.
- The P05 helper recursively prepares actual manifest dependencies only to
  construct complete typed prerequisite snapshots for the factory call. It
  never places a prepared packet inside model input; the B assertions inspect
  the actual serialized prerequisite snapshots and diagnostics.
- The measurement assertion uses the frozen `measurements()` accessor as a
  defensive JSON value and checks actual numeric values from the real request,
  rather than inventing unapproved measurement record accessors.
- The scope regression uses a neutral explicit link fixture because the
  existing P02 neutral frontend request shape does not itself contain a
  backend method target. The backend target is still the actual shared P02
  Java method/unit, and all aliases, bodies, ranges, and source closures come
  from the real P02 preparation result.

## Changed files

- `src/test/java/org/sourceanalysis/app/analysis/interpretation/ontology/OntologyUseTaskPlannerTest.java`
- `src/test/java/org/sourceanalysis/app/analysis/interpretation/ontology/OntologyUseRequestFactoryTest.java`
- `src/test/java/org/sourceanalysis/app/analysis/interpretation/ontology/OntologyUseTestFixture.java`
- `src/test/java/org/sourceanalysis/app/analysis/interpretation/ontology/OntologyUseContractTest.java`
- `progress/ontology-use-p05-tests.md`

## Verification

| Check | Result | Notes |
| --- | --- | --- |
| Required instructions and frozen contract reading | PASS | AGENTS, input §§8.5/8.8, prompts, response §10.9, and actual P02/P03/P04 seams read |
| P03 regression and P05 test authoring | PASS | Eight P03 selectors total; eleven new P05 selectors |
| Production/source/docs/network/model/scanner/sub-agent changes | NOT RUN | Outside this turn's scope |
| Compile/build/test execution | NOT RUN | Explicitly reserved for root serial verification |
| Behavioral GREEN claim | NOT MADE | Root must record the actual API-RED and subsequent focused result |

## Exact next action for root

1. Compile the permitted test set against the P05 implementation and record the
   initial missing-API RED separately from any P03 concurrent compile fix.
2. Run only the eight `OntologyUseTaskPlannerTest` selectors and eleven
   `OntologyUseRequestFactoryTest` selectors serially after the production API
   exists.
3. If a frozen accessor or dynamic schema shape differs, correct only the
   affected test-side API expression; do not weaken source closure, typed
   prerequisite, body-count, prompt-resource, fingerprint, or capacity
   assertions.

