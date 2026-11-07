# Progress: P06 record validation test preparation

- Status: COMPLETE (bounded P06 test preparation)
- Agent role: Fast Luna; test-only preparation
- Model: gpt-5.6-luna / xhigh
- Started: 2026-10-18
- Last updated: 2026-10-18 (five-shape preflight and API-red compile complete)
- Scope: P06 typed record-validation tests and frozen regression fixture only
- Owning plan: docs/plans/evidence-ontology-use-first-implementation.md (P06)
- Approved inputs: P06 response contract §10.10, acceptance EO-U05/06/07/09/11/12/15/22/23/25, actual P05 prepared requests, archived C-SHARED/B132 facts
- Current branch/worktree: shared worktree; pre-existing changes preserved; bounded fixture javac/java lane released to root

## Completed

- Read repository, backend-agent, source-scoped AGENTS.md files and the P06 coordination inbox.
- Read the formal response contract, acceptance contract, and P06 plan entry.
- Identified the actual P05 `prepareUse` seam. The existing P04 response builders are private in
  this checkout, so the P06 files use a separate thin neutral builder instead of editing shared
  tests or fixtures.
- Recorded the frozen C-SHARED archive object SHA and archive manifest SHA for the B132 regression fixture.
- Repaired the duplicate `pointerToken` helper and kept the fixture surface at ten finite tests.
- Rebased computation preparation on the existing neutral aggregate-caller P05 fixture, then attached
  the durable B132 method and B383/B406 SQL bytes through `OntologyReadingProjector.prepareUses` and
  the normal task planner; the source-level call index now has two distinct mapper calls.
- Rebuilt the INSERT positive around a neutral mapper interface, canonical XML INSERT, real mapper
  binding and a fresh P02 projector run. The saved `entry-current` service method contains the
  exact declaration-only NativeMapper call, and the fixture carries forward only the existing P03
  literal-navigation facts so its SOURCE_SELECTION candidate remains real. The test separates a
  schema-valid wrong record path from a schema-invalid unknown binding.
- Selected the existing positive two-LOCAL `GENERAL_LINK` pair (`entry-peer`/`entry-third`) instead
  of relying on the first general-reference task.
- Removed the nonexistent projection-segment requirement. The local quote seam uses the actual
  prepared body/source identity and performs an explicit schema preflight.
- Made positive response setup schema-preflight before validation; B132 uses `Value<Text>` expressions,
  typed `RecordRef` query references, distinct query/callee bindings, and exact archived source quotes.
- B132 now asserts independent call/query addresses, branch isolation, program `algorithmCoverage`
  (`NO_CHILD_INDEX`/`PARTIAL_INDEX` plus `NOT_VERIFIED`) and program `callPairs`; it does not treat
  model `declaredCoverage=COMPLETE` as algorithm acceptance.
- Replaced the vacuous serialized-response assertion with `response()` presence and diagnostics checks
  that reject complete raw/prior duplication. Unresolved observations/calls remain reviewable rather
  than being asserted as confirmed facts.
- Simplified the INSERT consumer fixture to the supported no-`OntologySourceSupport` path: it copies
  the base P03 entries, adds the explicitly qualified `neutral.NativeMapper#save(NeutralRecord)`
  declaration and exact static XML binding, and keeps the saved caller body/hash consistent.
- Rebound the existing base P03 literal-navigation records by matching body text and registered
  alias originals. This preserves real source-selection membership without manufacturing new
  membership. The P06 fixture is a consumer/path check only; native-reader identity trust remains
  owned by the existing P02 native-reader tests.
- Fixed the two Jackson fluent-chain typing errors in the P06 test by using explicit `ObjectNode`
  variables. Removed the P06-only source-support wrapper; the larger source-support helper remains
  because existing P02 tests still consume it.
- Corrected the remaining test-only contract oracles: SOURCE_SELECTION has no type-correspondence
  entry, `SOURCE` is a permitted reference holder side, prepared persistence bodies are the exact
  selected `<insert>` statement, and response write-binding keys come from model-visible `write-*`
  keys cross-checked through `useFirstBindingKeyMap`.
- Added only the required unresolved handoff fields to the neutral response fixture so the existing
  reference response is schema-complete; no production validation rule was changed.

## Current state

- Added a separate P06 test class, P06 prepared-request fixture, and P06-only archived-facts
  resource.
- No production or shared-contract code was changed. The existing P02 material-preparation test
  has only the package-visible, test-only factories explicitly requested by root; P06 remains
  source-scoped and does not alter P02 assertions. Verification is authorized only through the
  bounded fixture/helper/schema preflight; Maven, Surefire, full suite, and heavy commands remain
  out of scope.
- The current P06 fixture intentionally does not claim that `OntologyReadingProjector` is a trusted
  native reader. It only supplies enough registered machine proof/path for P06 validation; the
  separate P02 native-reader replay and identity tests own that claim.
- The bounded fixture lane is complete. The five positive shapes pass with a fresh prefix, and the
  exact API-red compile is intentionally blocked only by the still-absent production report type
  and typed validator overload.

## Changed files

- This progress handoff.
- `src/test/java/org/sourceanalysis/app/analysis/interpretation/ontology/OntologyUseMaterialPreparationTest.java`
- `src/test/java/org/sourceanalysis/app/analysis/interpretation/ontology/OntologyUseP06Fixture.java`
- `src/test/java/org/sourceanalysis/app/analysis/interpretation/ontology/OntologyUseRecordValidationP06Test.java`
- `.workspace/ontology-use-implementation-20261018/run_p06_preflight.py`
- `.workspace/ontology-use-implementation-20261018/P06FixturePreflight.java`
- `.workspace/ontology-use-implementation-20261018/development/p06-fixture-schema-and-projection-completion/verification-lane-released.txt`
- `.workspace/ontology-use-implementation-20261018/verification/p06-overload-api-red-final.log`
- `.workspace/ontology-use-implementation-20261018/verification/p06-overload-api-red-final-receipt.json`

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| Resource JSON parse + SHA check | PASS (read-only) | Durable B132/B383/B406 text hashes match their committed hash fields. |
| Static scoped review (`rg`) | PASS (read-only) | Ten `@Test` cases, one `pointerToken`, no projection-segment dependency, no vacuous response-path assertion. |
| v3 fixture/schema preflight baseline | EXPECTED RED | LOCAL and GENERAL_LINK schema passed; SOURCE_SELECTION had no candidate and COMPUTATION used the empty read-use enum. |
| v5-v9 bounded preflight iterations | RED/diagnostic | Fresh helper compilation passed; LOCAL/PROJECTION/COMPUTATION became schema-valid. v9 showed the INSERT body was already in the SOURCE_SELECTION source set; zero candidates came from re-preparing without P03 `literalNavigation`. |
| v10 fixture/helper compile | RED before schema | Chained Jackson call in the new saved-call fixture had static type `JsonNode` before `putArray`; no schema result was produced. The test-fixture type fix is applied. |
| Root stable P02/P05 batch | ROOT-REPORTED 85/86 | Root reports 86 tests, 85 pass, and one error-free failure in the old legitimate `<set>id=#{id},</set>` handling; Terra is applying one finite correction. |
| `python3 .workspace/ontology-use-implementation-20261018/run_p06_preflight.py p06-final-v16` | PASS | LOCAL, PROJECTION, REFERENCE (2 write bindings), GENERAL_LINK, and COMPUTATION all `SCHEMA_PASS`; fresh fixture/helper compilation passed. |
| Exact command from `p06-overload-api-red-v1-command.json` | EXPECTED RED | Cascading unresolved `OntologyUseValidationReport` references plus the two incompatible calls because the `PreparedOntologyUseRequest` overload is absent; no fixture/source/test typing errors. |

## Decisions

- Use actual P05 task manifest/request material and bind neutral builders to dynamic task keys, source-unit refs, and retained body quotes.
- Keep `validReferences` assertions separate from semantic acceptance and algorithm completeness.
- Preserve the complete parsed response and diagnostics in assertions; correction targets are not operational dependency edges.
- Use only the necessary exact B132/B383/B406 regression strings in a committed test resource, with archive object provenance; never read ignored `.workspace` content from tests.
- The B132 fixture retains two independent call candidates after a bad branch quote and leaves
  program algorithm verification `NOT_VERIFIED` with a partial/no child index; it does not assert a
  new provider/model success. The model-side fixture deliberately declares `COMPLETE` to guard
  against a validator upgrading program coverage from model claims.
- The coordination inbox later required program-level `algorithmCoverage` and `callPairs` assertions;
  those are now included without changing production or shared contracts.
- Root required the INSERT fixture to use an actual saved Java call and rejected posthoc source
  membership. The current fixture follows that rule and preserves P03 literal facts across the
  fresh P02 preparation instead of manually attaching units to a SOURCE_SELECTION.
- The final consumer fixture deliberately avoids the artificial partial source-support object. Its
  native method owner is explicitly qualified, its declaration source is declaration-only, and its
  XML namespace/statement id match the saved binding. That is bounded consumer setup, not a second
  frozen-source fixture framework and not P02 reader verification.
- Root’s later contract review supplied four P06 oracle corrections; all four were applied within
  the existing fixture/tests without changing production or creating a new source-support
  framework.

## Blockers

- The production `OntologyUseValidationReport` and typed validator overload are not present in the
  current worktree; the final compile-red receipt records that deliberate pending API boundary.

## Exact next action

No further P06 fixture action remains. The production lane can implement the typed
`OntologyResultValidator.validate(PreparedOntologyUseRequest, ImmutableBytes)` overload and
`OntologyUseValidationReport` against the captured test contract.

## Resume checks

- Keep the P06 fixture and `OntologyUseMaterialPreparationTest` helpers frozen while the production
  API lane consumes this handoff.

## Plan closeout destinations

- Durable decisions: P06 implementation/design owner docs if root requests consolidation.
- Remaining issues: production typed report API and exact direct/indirect machine-call proof group remain for the production lane.
- Verification and output references: this handoff and root’s later W/verification record.
