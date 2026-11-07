# Progress: semantic store byte verification

- Status: IN_PROGRESS
- Agent role: production implementation
- Model: Terra
- Started: 2026-10-31
- Last updated: 2026-10-31
- Scope: canonical byte verification, v7/current readers, semantic projection and in-memory replay/handoff, and the v11 publisher
- Owning plan: docs/plans/evidence-ontology-current-business-view-thin-plan.md
- Approved inputs: section 11 of business-view-derivation.md; existing canonical store implementation
- Current branch/worktree: shared workspace; initial status includes unrelated and untracked work

## Completed

- Read scoped instructions and inspected receipt, filesystem and reopening boundaries.
- Coordinated the small receipt-and-descriptor return shape with the direct test author.

## Current state

The parent reports the limited byte-verification seam, v7 lineage seam, semantic projection, replay, in-memory handoff, v11 Publisher/Reader, v12 derivation and v12 publication/data-set direct checks GREEN. The public artifact Reader route is implemented after direct RED and awaits parent-run GREEN. The authenticated import exposes its reviewed plan as a detached value for comparison with the separately authenticated v7 lineage. The four-argument formal seal binds a runtime-owned opaque provenance carrier and validates its closed source-run, review, archive-conservation and budget metadata. The v11 Publisher requires that formal carrier, and its Reader validates the preserved provenance after authenticating all five files; coverage, log and source-map bind its canonical hash. Actual runtime minting remains separate work; this structural seam is not a claim that source authentication has run.

## Changed files

- `CanonicalModuleArtifactStore.java`: default fail-closed method and package-constructed small receipt/descriptor result.
- `FileSystemCanonicalModuleArtifactStore.java`: forwards the method to the filesystem engine.
- `AtomicCanonicalPublicationEngine.java`: validates receipt identity, registered descriptor policy, module root, expected and exact inventory, then streams only selected payloads with fixed memory and NOFOLLOW. Existing full reopening is unchanged.
- `OntologyArtifactReader.java`: reuses the existing full v7 verification once and exposes the same saved internal derivation and plan with defensive copies; the old method delegates and returns the derivation.
- The same Reader now obtains an opaque current semantic projection from one actual v10 authentication, preserving the verified catalog descriptor and shared existing output checks.
- `OntologyBusinessViewImport.java`: pure untrusted projection with deduplicated structured records, original state, scoped transport pointers, protected after-images, and local dependency issues.
- The same Importer now captures private finite replay inputs after authentication and uses the same four-branch derivation for initial output and detached replays.
- The Importer also combines the authenticated current and reviewed handles into a private-constructed in-memory handoff with exact source, scope, provenance and replay-seed bindings.
- `OntologyCatalogPublisher.java`: publishes five v11 files from the opaque handoff, checks policy exposure, preserves historical flags and withheld admission, and binds actual source descriptors/receipts.
- The Reader delegates v11 reopening to the Importer, where the configured store is used once and the typed binding, inventories, policies, hashes, provenance, references and seed replay are checked before a publication-bound carrier is returned.
- The Importer derives a current view from that published carrier, preserving the old replay and keeping current dependencies, relations and evidence in an independently keyed namespace. Its existing dependency mapping now also rewrites the typed fromRef/toRef positions of referenceDirection and businessDirection without changing their other fields or order.
- The Publisher emits v12 public-only content with the v11 binding; the Reader reopens v12 then v11 and recomputes its private view before comparing the public projection.
- Both Reader artifact-query overloads route v11/v12 through that verification, exposing only authorized public files and rendering v12 from the authenticated public catalog. The output-aware path checks the current execution as complete independently of the historical execution state, while retaining the historical contract, scope, review and all source bindings.

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| `git status --short` | complete | Preserved pre-existing modifications and untracked work. |
| Parent's direct Maven selector | RED | Missing method and nested result before implementation; parent holds the log. |
| Parent's direct `surefire:test` selector | GREEN | 20 tests, zero failures or skips; parent separately reports unrelated full test-compilation errors. |
| Parent's v7 lineage direct test | RED | Missing `reopenBusinessViewLineage` before implementation. |
| Parent's v7 lineage direct test | GREEN | One named synthetic fixture, including the positive and negative lineage cases. |
| Parent's semantic projection direct test | RED | Missing `projectCurrentSemanticState` before implementation. |
| Parent's projection direct test | 2/3 passed | One fixture expectation mismatch; a further real-shape counterexample is being added. |
| Parent's DOCUMENT endpoint counterexample | RED | Two unresolved parent references, while the typed objects collection contains the parent. |
| Parent's projection direct test | GREEN | Three tests pass after the collection-aware correction. |
| Parent's current-state carrier direct test | RED | Missing `reopenCurrentSemanticState` before implementation. |
| Parent's business-view replay direct test | RED | Missing `replayBusinessView` after successful synthetic source-aware import. |
| Parent's replay direct tests | GREEN | FINITE and RETAINED fixtures, plus directly related Importer class. |
| Parent's handoff direct test | RED | Missing `sealSemanticHandoff` before implementation. |
| Parent's v11 publisher direct test | RED | Missing `publishSemanticHandoff` before implementation. |
| Parent's v11 publisher direct test | GREEN | Published and freshly reopened five-file synthetic v11 fixture. |
| Parent's v11 semantic Reader direct test | RED | Missing `reopenSemanticHandoff` before implementation. |
| Parent's v11 semantic Reader direct test | GREEN | One module-only fixture, with no old Reader/step access. |
| Parent's v12 derive direct test | RED | Missing `deriveCurrentBusinessView` before implementation. |
| Parent's v12 derive direct test | GREEN | Direct synthetic fixture. |
| Parent's v12 Publisher/Reader direct test | RED | Missing `publishCurrentBusinessView` before implementation. |
| Parent's v12 public Reader direct test | RED | `ONTOLOGY_VIEW_HTML` was rejected by the legacy Reader dispatch. |
| `git diff --check` for the three files and this progress record | passed | No whitespace errors. |
| `git diff --no-index --check /dev/null` on untracked Reader | no diagnostics | Exit 1 reflects file differences; no whitespace diagnostics. |

## Decisions

- Default byte verification fails closed. The filesystem implementation verifies receipt, policy, inventory, root and directory, and streams only explicitly selected payloads.
- The small return contains the actual receipt and selected checked descriptors, not payloads or semantic verification.
- Existing full reopen is unchanged. Empty selection does not establish payload or entry-evidence semantic closure.

## Blockers

- Await parent-run public Reader GREEN and direct coverage for other keys and binding failures; public payloads are rejected on named private fields and recognizable local absolute paths. BASELINE and HISTORICAL need direct coverage, and seed content, other unhandled reference positions and persisted run binding need audit. Main design synchronization belongs to the parent.

## Exact next action

Parent recompiles and reruns the targeted typed-direction reference RED selector after the limited rewrite fix. The parent reports the separated-output status fix, four-argument signature and formal v11 publication/reopen tests GREEN. Parent compiles and directly tests the reviewed-plan getter; Publisher component rejection and formal v11 reopen await parent-run GREEN. Parent compiles the Reader and Importer and runs the direct v12 HTML Reader selector; persisted-run authentication and normal runtime remain separate work.

## Resume checks

- Check Git status and read the test result and parent message before production edits.

## Plan closeout destinations

- Durable decisions: current evidence-ontology design.
- Remaining issues: owning plan and parent handoff.
- Verification and output references: owning plan delivery record.
