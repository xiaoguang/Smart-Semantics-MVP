# Progress: semantic handoff Reader tests

- Status: IN_PROGRESS
- Agent role: Test author
- Started: 2026-10-31
- Last updated: 2026-10-31
- Scope: Maintain finite direct tests for verified business-view lineage, current semantic state, replay derivation, formal-provenance semantic handoff sealing, v11 publication, fresh v11 Reader reopening/replay, canonical rehashed semantic tampering, current typed-reference remapping, and the first v12 current-view derivation seam. No production edits, customer replay data, business model calls, or local test execution.
- Owning plan: `docs/plans/evidence-ontology-current-business-view-thin-plan.md`, task two.
- Approved inputs: `docs/modules/evidence-ontology/business-view-derivation.md` §11, task-two plan, synthetic filesystem fixtures, and canonical store helpers.
- Current branch/worktree: `codex/technical-analysis-cli-vue-deps` (`linguan-prototype-v2`).

## Current state

- Root confirmed the prior v7 lineage tests and pure projection tests GREEN. They cover the opaque lineage carrier, detached getters, malformed private lineage, full structured-record conservation, transport archives, independent old overlay/current derived after-image, document dependencies, and local missing-reference reporting.
- Added `OntologySemanticHandoffTest` for the Reader seam `reopenCurrentSemanticState(ref, expectedOutput)`. The fixture installs a small synthetic v10 publication into the real filesystem store, uses the existing P09 store/control helpers and v10 policy combinations, and injects a narrow source-aware test verifier. The test checks opaque/private carrier shape, detached projection, output claim mismatches, one verifier invocation for a successful open, and rejection of a v7 reference. The test does not claim full source verification or migration coverage.
- Root confirmed the positive v11 Reader/replay path GREEN on the synthetic canonical fixture: exactly one v11 reopen, no step reads, byte-identical semantic state, and replay identical to the imported source-aware derivation.
- Wrapper correction: allow `resolveArtifactPolicy` to delegate to the fixture's current v11 registry so the Reader can verify all five exposure policies. The module wrapper still rejects every non-v11 or second `reopen`, and step reads still fail.
- Assertion correction from root's isolated GREEN diagnostics: the reopened and published semantic-state JSON values matched exactly, but Jackson numeric node implementation types made `JsonNode.equals` return false. Compare canonical encoded bytes instead; this retains exact field/value and ordered-array checking without converting either state or changing production behavior.
- Current change: extend the same v11 fixture with the first v12 derive seam, v12 publish/reopen coverage, actual `OntologyCatalogRenderer.htmlBusinessView` embedded-dataset assertions, and direct public `OntologyArtifactReader.read(runId, AnalysisRunOutput, ONTOLOGY_VIEW_HTML, maxBytes)` coverage. The read call uses source-consistent synthetic `AnalysisRunOutput` claims tied to the v12 checkpoint and reuses the store wrapper that permits only one v12 then one v11 reopen while rejecting all step reads. Compare HTML's extracted dataset by canonical JSON bytes (arrays remain ordered) because object member insertion order differs after canonical reopen; fixed template markers are asserted separately.
- The read boundary was reported GREEN by Root (6.531s). The same test now queues a real RunStore v11 owner request from the source-aware synthetic inputs, transitions it to RUNNING, publishes v11 under its generated run id, records an output pointing at that exact v11 checkpoint, and transitions to FINISHED. The separate v10 test fixture owner remains synthetic and is not used as normal-runtime authorization.
- Root requested a history/current status split check. The synthetic v10 helper now has a boolean overload while preserving its existing default; the main fixture records historical `executionComplete=false`, verifies v11 coverage preserves that value, and records/reopens the real queued v11 owner output with `executionComplete=true`. The direct v12 public-read claim also uses true while the v10 source claim stays false. Full original dependency and record/evidence conservation assertions remain true; no stored v10 bytes or verifier claims are edited after publication.
- Added an exact-byte accessor beside the existing synthetic v11/v12 policy fixture so the normal CLI config uses the same canonical registry identity as the actual module store. The current normal DERIVE CLI assertion writes a five-field v10 plan, v5 config using the actual prepared-basis publication and current store root, plus an empty source-archive directory; it asserts queued start, FINISHED execution, public HTML artifact, and zero model starts. Root will run the targeted selector; this agent did not compile or execute it.
- Projection fixture shape is read directly from the importer: `protectedRecords` rows wrap `record` and `evidence`; each `protectedDependencies` item is the flat original dependency object. The test reads those structures accordingly.
- Current derived records are located through their `memberEvidence.authority` plus canonical full `originalRecord`, then the signed namespace `id`; the test does not infer identity from names or meanings.
- The v12 coverage historical-output assertion calls the canonical equality helper directly so AssertJ does not infer an iterable type for Jackson's `JsonNode` assertion.
- The existing method still includes two rehashed tampered v11 publications: a changed seed baseline/original preimage with the stored derived view preserved, and a changed reviewed-binding scope. The helper recomputes the five-file identities and installs each through the real filesystem store before Reader rejection is asserted.
- Root reports the v12 derive/Publisher/Reader seam GREEN on the previous test version (5-file v12 publication and one v12→v11 Reader path). The actual Renderer embedded-dataset assertions are newly added and await Root's targeted run; this agent did not compile or execute tests.
- Read-only renderer check: `htmlBusinessView` projects only fixed `derivedView`/effectiveCatalog/presentationData/memberEvidence fields into its browser dataset. The template groups objects by `displayRole`, lists relations, and reads normalized/effective records; it does not consume arbitrary extra JSON fields. Current observations therefore must enter these existing records to be visible.
- Added the formal sealing provenance contract to the existing synthetic v11 publication selector. It preserves the three-argument component handoff as an expected publisher rejection, constructs a structurally complete neutral `VerifiedSealProvenance` only by reflecting its private constructor in test code, rejects unknown fields and a changed source-basis binding, then publishes and freshly reopens the formal carrier. The fixture explicitly does not prove configured Runtime authentication; it only exercises the sealer/publisher/Reader contract. Its correspondence response is neutral `UNRESOLVED` with `PROPOSAL_NOT_APPLIED`, and the historical review state/admission assertions remain unchanged.
- Extended the finite/retained import carrier test to require `VerifiedBusinessView.reviewedViewPlan()` to return the exact plan verified by that import and a detached JSON copy. The test uses the already-open opaque import result and the synthetic recipe's saved plan; it does not reread or reconstruct the plan through a production path.
- Added `rewritesTypedCurrentDirectionReferencesWithSameDependencyMap`, a small direct regression of the existing private `rewriteCurrentReferences` producer function. It verifies distinct endpoint remapping for the top-level relation fields, forward `referenceDirection`, reversed `businessDirection`, and preservation of each direction object's labels and ordered ends. The larger v11 publication test remains unchanged; no extra canonical fixture is constructed for this contract.

## Changed files

- `progress/semantic-handoff-reader-lineage-red.md`
- `src/test/java/org/sourceanalysis/app/analysis/knowledge/OntologySemanticHandoffProjectionTest.java` (synthetic projection tests)
- `src/test/java/org/sourceanalysis/app/analysis/knowledge/OntologySemanticHandoffTest.java` (synthetic v10 Reader seam, current-carrier factory, and v11/v12 test registry)
- `src/test/java/org/sourceanalysis/app/analysis/interpretation/ontology/OntologyBusinessViewImportTest.java` (synthetic v7 lineage, finite/retained replay, SEAL, v11 publication/Reader, and rehashed tampering cases)

## Verification

| Check | Result |
| --- | --- |
| `git status --short -- <owned test/progress paths>` | Completed before current edits; this agent's progress and handoff test sources are untracked. |
| Targeted test / javac | Not run by this agent, per task instruction; root owns serial targeted verification. |
| Maven / suite execution | Not run by this agent. |

## Decisions

- Reuse the existing synthetic v7 test fixture and P09 canonical filesystem helpers. Do not read `.workspace` business outputs, original answers, or actual-replay fixtures.
- Use a real canonical v10 module publication for the current Reader test; the injected verifier is synthetic fixture scaffolding and is not evidence of source verification.
- The SEAL fixture passes actual Step05 reference, prepared-source basis, manifest fingerprint, scoped selection and `Scope` from the existing physical source fixture. Its source-aware verifier remains deliberately synthetic and does not claim migration or full source validation.
- The publisher test reuses that fixture's live handle only while installing the new v11 publication, then closes it and calls `RunStoreBootstrap.open` on the same store root before fresh `reopen`. Its separate registry retains the P09/v10 policies and adds the exact v11 and reserved v12 schema families with their intended exposure settings.
- The fresh Reader wrapper delegates policy lookups only to that current registry; it blocks any module reference except the exact v11 checkpoint and permits one `reopen`. It does not claim to model the trust boundary of a malicious store adapter.
- A plain projection `ObjectNode` does not construct or authorize a verified carrier. The Reader method is located reflectively so a missing seam yields a precise missing-method RED.
- Reuse `physicalFixture()`, `writeFiniteSourceReviewRecipe()`, `writeTinyRetainedReviewRecipe()`, `callOpen()`, and `deriveView()`; do not build another old-source chain or invoke a model.
- Reuse the already-opened v11 fixture for v12 derive/publish/reopen and Renderer assertions. The returned objects remain opaque; plain JSON or an unpublished sealed handoff cannot produce them.
- Root runs the exact compile and test selector serially; do not run Maven, a suite, or a live model from this subtask.

## Blockers

- Awaiting Root's targeted compile/test result for the v11 RunStore owner lifecycle and normal DERIVE CLI path, plus the Renderer dataset checks and v11 tampering assertions. Existing derive/publisher/opaque Reader checks and direct public `read` were reported GREEN before the new CLI fixture.

## Exact next action

- Root compiles/runs the targeted selector `OntologyBusinessViewImportTest#publishesSealedSemanticHandoffAsFreshlyReopenedV11FiveFileModule` to check the v11 owner lifecycle, v12 Publisher/Reader and Renderer, and normal DERIVE CLI wiring.
- Selector: `OntologyBusinessViewImportTest#publishesSealedSemanticHandoffAsFreshlyReopenedV11FiveFileModule`.

## Plan closeout destinations

- Durable decisions: retain the byte-only vs semantic-validation boundary and opaque Reader carrier shape in the owning task-two design.
- Remaining issues: handoff sealing and normal-runtime consumption remain outside this test-author subtask.
- Verification and output references: root's targeted compile/test result and this progress file.
