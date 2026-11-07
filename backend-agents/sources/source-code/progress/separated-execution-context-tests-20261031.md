# Progress: separated-execution-context-tests-20261031

- Status: IN_PROGRESS
- Agent role: Luna, bounded test author
- Model: GPT-6 Luna
- Started: 2026-10-31
- Last updated: 2026-10-31
- Scope: Add bounded tests for separated execution, SEAL provenance, archive conservation and owner-journal lookup, existing-reading-ledger inspection, logical scope matching, and the v2 public business-view projection; no production implementation, customer evidence, or model calls.
- Owning plan: `docs/plans/evidence-ontology-current-business-view-thin-plan.md`
- Approved inputs: `docs/modules/evidence-ontology/business-view-derivation.md` §11 and the owning thin plan.
- Current branch/worktree: existing source-code checkout; preserve unrelated changes.

## Completed

- Confirmed `OntologyRefinementExecutionContext` currently exposes `input()` and `tasks()`; no existing runtime test targets this context directly.
- Added two reflection-based callback-branch contract tests; the parent coordinates their isolated RED/GREEN.

## Current state

- Current task: prepared read-only `CheckAdoptedView.java` at `.workspace/ontology-current-view-binding-implementation-20261031/direct/`. It fails immediately on a missing Import overload, then uses Runtime's configured stores and Reader; the fourth CLI argument is an output receipt path created with `CREATE_NEW`. It validates signed handoff binding, detached adoption plan, conserved source records, APPLY target hashes, deferred parent references, public projection, graph membership and ordered graph `fieldConnections` endpoint fields/v6 columns, plus each applied relation in its exact scope. Root reported the initial overload RED with inputs unread. I will not run the probe or read files that Root passes to it.
- Extended the neutral V2 projection fixture with two ordered typed graph field connections, each lacking precomputed source/target columns. Added public projection assertions for the exact endpoint refs, fields, order, and generated columns, plus rejection of a graph endpoint that does not resolve to an object.
- The focused projection selectors are `OntologyBusinessViewImportTest#publicCurrentBusinessViewV2RetainsTypedConnectionFieldsAndV6Columns` and `OntologyBusinessViewImportTest#publicCurrentBusinessViewV2RejectsUnknownTypedGraphEndpoint`.
- Projection fixture expectations use independent neutral literals for `holderField`, `holderRef`, `targetIdentityField`, `targetRef`, both direction objects' `fromRef`/`toRef`, and generated v6 `source`/`target` connection columns. The test checks both `effectiveCatalog.relations` and `presentationData.normalizedRecords.relations`; it does not derive expectations through an existing public projection.

- Added a reflection-only RED for `OntologyConfiguredRuntime.VerifiedSealProvenance`: public/final type shape, private constructors, no public static factory returning the carrier, and detached `ObjectNode` metadata reads through the private constructor in a neutral unit fixture. This fixture is not evidence that Runtime authenticated or minted provenance.
- Added a separate reflection selector for the public static four-argument `OntologyBusinessViewImport.sealSemanticHandoff` contract, with `VerifiedSealProvenance` as the fourth parameter and `VerifiedSemanticHandoff` as the return type. It constructs no authenticated component.
- Added `OntologySavedSemanticReviewTest`, which saves neutral started/raw/outcome records through `PrivateModelJobResultStore`, then reflectively calls the expected private Runtime verifier. It checks correct returned references/hashes and `PROPOSAL_NOT_APPLIED`, plus wrong cohort/hash, raw-response mismatch, unavailable capture, and missing start. Every attempt compares the complete journal path set before/after to detect writes or budget initialization.
- Corrected its persisted fixture to the actual flat saved-review envelope documented by the explicitly authorized keys/types-only `actual-review-wire-shape.json`: exact started/outcome root key sets, typed nonnegative `maxOutputBytes`/`elapsedMillis`, synthetic valid timestamps and neutral digests/identity, and no `ReadingResult`, nested `metadata`/`response`, or saved `taskKey`. The started declaration has no status, request-lifecycle booleans, or runtime identity; the outcome owns those fields and top-level `parsedResponse`. Target and private-store task key share one neutral identity. This records the fixture correction: mirror actual wire shape, changing only business values.
- Added `OntologyArchiveConservationTest` for the exact private declaration/output keys and a small two-root byte-hash case. Rejections cover source drift, missing members, wrong member/declaration digest, conflicting duplicates, traversal/absolute/cross-root paths and symlinks; every helper call snapshots all paths and file size/SHA before and after.
- Added a positive nonempty frozen-baseline selector and a bounded rejection selector. The baseline file uses the exact neutral `{schemaVersion, sourceInputs: [], entries}` shape; its control reference binds physical file SHA, `entriesField`, and member count. The tests compare unique `(rootId, relativePath, bytes, sha256)` members and reject incomplete/extra/conflicting entries, member digest/count errors, control-file hash errors, and baseline-file drift. These checks establish only declared byte-set conservation; they do not assert semantic source authority.
- Added `OntologyExistingReadingLedgerTest` with a positive completed fakejournal case and a bounded rejection selector for missing, unobserved, unfinished, wrong-cohort, and wrong-request-key ledgers. Its exact five-field budget declaration comes from `ReadingBudgetBinding`; positive output must equal the existing store snapshot. The tests compare every journal path and file byte hash before/after the private Runtime helper, and the missing-ledger fixture has no budget directory to initialize.
- Added `OntologyLogicalScopeSelectionTest` for the private `sameLogicalScopeSelection(ScopedSelection, ScopedSelection)` seam, confirmed with the Runtime design agent. Two scopes with different physical checkpoint/run identities and reversed prerequisite order keep the same logical signature and should match. Other cases reject receipt or reading-kind changes, source-key/manifest/outcome-digest changes, duplicate-count changes, and null inputs. `ScopedSelection` itself rejects a noncanonical mode at construction. All values are neutral typed records; the test does not assert Reader authenticity.
- Added `OntologyRegisteredFrozenJournalLocatorTest` for the confirmed private `locateRegisteredFrozenJournal(Path, String, ArtifactReference)` seam. It uses canonical neutral archive declarations with registered root paths and neutral configuration bytes; the success case resolves a legacy owner journal distinct from the current working journal. Rejections cover declaration/config hashes and ID mismatch, missing/unregistered members, misplaced/traversing/absolute paths, ambiguous candidates, and file/root symlinks. It tests only location and byte/path checks, not frozen plan authentication.

## Changed files

- `progress/separated-execution-context-tests-20261031.md`
- `src/test/java/org/sourceanalysis/app/runtime/OntologySeparatedExecutionContextTest.java`
- `src/test/java/org/sourceanalysis/app/adapter/cli/OntologyVerifiedSealProvenanceTest.java`
- `src/test/java/org/sourceanalysis/app/adapter/cli/OntologySavedSemanticReviewTest.java`
- `src/test/java/org/sourceanalysis/app/adapter/cli/OntologyArchiveConservationTest.java`
- `src/test/java/org/sourceanalysis/app/adapter/cli/OntologyExistingReadingLedgerTest.java`
- `src/test/java/org/sourceanalysis/app/adapter/cli/OntologyLogicalScopeSelectionTest.java`
- `src/test/java/org/sourceanalysis/app/adapter/cli/OntologyRegisteredFrozenJournalLocatorTest.java`
- `src/test/java/org/sourceanalysis/app/adapter/cli/OntologySeparatedBusinessViewPlanTest.java`
- `src/test/java/org/sourceanalysis/app/analysis/interpretation/ontology/OntologyBusinessViewImportTest.java`

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| `rg`/source read for context accessors and runtime test names | inspected | Existing accessors are `input()` and `tasks()`; no direct context test exists. |
| Static review of new test class | inspected | Two methods; no build/test command run per parent instruction. |
| Static review of provenance carrier contract test | inspected | One reflection-only method; Runtime mint/authentication is explicitly outside this test. |
| Static review of Import handoff-signature RED | inspected | Separate method resolves and asserts the exact four-argument method and visibility; no test fixture objects created. |
| Static review of neutral saved-review verifier tests | inspected | Flat neutral private-journal fixture asserts exact authorized root key sets and five rejection variants; no Runtime/business evidence synthesized. |
| Read authorized keys/types-only `actual-review-wire-shape.json` | inspected | Matched exact flat started/outcome key sets and value types; did not use original business values. |
| Static review of archive declaration and conservation test | inspected | Exact declaration/output/baseline field sets and bounded positive/rejection fixtures; parent owns baseline RED/GREEN run. |
| Static review of existing-ledger test | inspected | Exact five-field fixture comes from `ReadingBudgetBinding`; only a temporary synthetic ledger is created; no compile/test run. |
| Static review of logical-scope test | inspected | Uses the confirmed private helper signature and typed synthetic checkpoints; no source Reader or customer artifact is read. |
| Static review of frozen-journal locator test | inspected | Neutral declaration/root/member fixtures cover owner selection and path/hash/symlink/ambiguity rejection only. |
| Static review of current business-view projection selector | inspected | Uses reflection for the new public API and independently literal neutral expectations; not run. |
| Static review of v11 separated-plan selectors | inspected | Covers V11 DERIVE with an adoption file/hash declaration and rejects V11 SEAL or DERIVE without the declaration; adoption path stays absent; no build/test command run. |
| Static review of configured adopted-view probe | inspected | Added a direct-validation Java probe that fails on the missing two-argument Import overload before reading the four paths, then uses configured Runtime stores/Reader and writes a count-only receipt with `CREATE_NEW`. It does not call a Provider or access files supplied by Root. No probe/build/test command run. |
| Static review of ordered graph-field probe and neutral projection tests | inspected | Probe joins graph edges by `recordRef`/`relationKey`, matches `fieldConnections` to relation `connections` by index and checks typed values plus generated `source`/`target`. Neutral projection selectors cover the same ordered shape and unknown endpoint rejection. No build/test command run. |
| Read-only assessment of a V20 frozen-digest unit seam | inspected | Current freeze and validation methods require configured Runtime, persisted source run/output and owner stores; the parser-only fixture cannot prove the actual freeze binding. Avoided adding a synthetic-only test; Root can use the formal configured CLI path for the physical and canonical digest check. |
| Static whitespace/line-length scan of new Java tests | clean | No trailing whitespace or lines over 100 columns; no compile/test command run. |

## Decisions

- Use reflection so the test class compiles before the proposed private runtime API exists.
- A small typed `ArtifactControls` fixture is only an argument-shape test value; no reference or callback is treated as semantic verification.
- Callback failure marker proves deferred, exactly-once invocation without constructing synthetic ontology output or a verified reference.
- Keep the `ArtifactControls` fixture strictly as a typed callback argument with no authentication meaning; assert only object identity and call timing.
- Reflectively invoking the private `ObjectNode` constructor checks defensive copying only. No public static factory returning the carrier is allowed by this thin contract; the test does not claim that arbitrary test metadata is trusted.
- Persisted neutral review fixtures follow the actual flat saved-review wire; do not wrap them in the legacy `OntologyRefinementInput.ReadingResult` DTO.
- Archive conservation preserves only the supplied neutral source metadata and declared bytes; an empty baseline list limits the claim to that declaration and is not evidence of full archive completeness or semantic approval.
- A nonempty baseline is another frozen list whose bytes and member set are checked against the declaration; `sourceInputs: []` in this synthetic fixture carries no provenance or semantic authority.
- Existing-ledger verification must reject a missing ledger before any store operation that can initialize it; the synthetic fixture uses only the store's test APIs and claims no customer budget or source authority.
- Logical scope matching compares mode, receipt digest, reading kind, and a multiplicity-preserving multiset of `(sourceKey, useManifestSha256, outcomeTaskRefsSha256)`; physical reference/run identities belong to the Reader and are deliberately excluded.
- Frozen journal lookup returns only the parent of the unique registered `ontology-configurations/<sha>.json` member after rechecking its declared and physical hashes; the caller must still use the existing strict decoder and compare its normalized journal path.

## Blockers

- The carrier shape is implemented and Root reports its selector GREEN. Import and saved-review Runtime seams are separately directed REDs, pending Root's serial selectors and implementation handoff.

## Exact next action

- Hand Root the probe path and the two projection selectors; Root owns their serial run. No local probe/build/test run. A synthetic V20 freeze test was not added because the existing freeze/validation seam is configuration- and persisted-run-bound; prefer Root's formal CLI acceptance for both digest bindings.

## Resume checks

- Recheck only the target test/progress paths before editing; preserve unrelated worktree state.

## Plan closeout destinations

- Durable decisions: owning design §11 and plan.
- Remaining issues: parent coordinates isolated RED then Context/Executor implementation.
- Verification and output references: parent-run isolated selector report.
