# Progress: current business view mapping read-only review

- Status: COMPLETE
- Agent role: Root/Sol source review; production and tests read-only
- Model: inherited GPT-6 Sol
- Started: 2026-10-31
- Last updated: 2026-10-31
- Scope: inspect actual renderer/projection consumers and the four current PATCH record shapes; return a bounded generic v12 derivation proposal
- Owning plan: docs/plans/evidence-ontology-current-business-view-thin-plan.md
- Approved inputs: existing v11 implementation, G0 receipts, single correspondence review input/outcome and approved §11
- Current branch/worktree: shared source-code checkout; pre-existing changes preserved

## Completed

- Read root/scoped instructions, §11 and owning plan; ran git status before this progress file.
- Traced `htmlBusinessView` through `businessBrowserDataset` (renderer lines 638–678) and fixed v6 template lines 34–56.
- Read small G0 receipts and the single review input/outcome. Reused `check_four_patches.selected_derived_view()` with its fixed 32MiB prefix read; decoded only the 17,204,260B derived field to identify actual flattened protected rows and dependencies. Did not load the 239MB catalog or 903 referenced files as objects.

## Current state

- Read-only review complete. No model calls, Java runs or production/test edits.
- The normal bridge can preserve the old replayed graph and add visible source cards using existing arrays. It cannot truthfully connect the stock sources to old outbound-allocation parents without a new semantic decision.
- Follow-up formal two-layer late-gate source review complete; the reported typed-direction defect is now corrected in production source by Root's implementation work. The current method explicitly rewrites both nested direction objects. Root reports two direct selectors GREEN (0.942s/6.488s); this reviewer did not execute them. No additional concrete defect was established.
- Four-current-document consistency inventory complete. This pass did not edit the four documents, run Java, or read customer raw. Its exact-line inventory below records the document state while the unique real SEAL was still running; Root owns subsequent reconciliation to actual results.
- Final late-Runtime review complete with no newly established bug affecting the current run. Root now reports real v11 and v12 FINISHED, normal execute 10.709s/peak RSS 1,550,946,304B/Xmx2g, with final fresh HTML/full-archive verification running. These are Root's reported execution results, not tests executed by this reviewer; whole-semantic acceptance is not implied.
- Final closeout document check complete. Root subsequently reports successful SEAL 1938.759s/10,096,377,856B, v12 FINISHED, fresh HTML plus full archive 34.395s/2,470,260,736B, nine actual CLI commands including two preserved failed attempts, 38/38 specified-v6 public-projection checks and closed four-PATCH typed endpoints. HTML exceeds the 2GiB target; no whole-semantic or formal-admission upgrade follows. This reviewer read only the five requested current documents and updated this progress file, without accessing business answers or invoking models/Java.
- Final unchecked-acceptance evidence inventory complete: inspected the active plan, relevant test method bodies/names and small direct-test receipts only. No Java/model invocation or business-answer read. Remaining acceptance gaps are recorded below; production source stays frozen.

## Changed files

- progress/semantic-current-view-mapping-readonly.md only

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| git status --short | Completed | Existing shared changes present; left untouched |
| Bounded G0 field extraction | Completed | 33,554,432B prefix; only 17,204,260B derived field decoded; four matching kind=relations rows |
| Renderer/template source trace | Completed | No browser runtime execution; confirmed exact selector and detail field paths |
| Formal late-gate source trace | Completed | Static inspection of the nine approved seams plus the directly invoked ledger methods; no test/build/model run |
| Four-document consistency inventory | Completed | README, layered architecture, derivation §11 and active thin plan only; no historical proposal edits |
| Final late-Runtime source review | Completed | Inspected logical scope compatibility, registered old-journal resolution, Path overloads, early routing and archive reuse; no data/raw/Java/model access |
| Final closeout document check | Completed | Five requested current documents; exact stale locations below; no document edits or business-data reads |
| Unchecked acceptance versus test evidence | Completed | Active plan, narrowly relevant test source and small direct receipts; no test execution |

## Decisions

- No new semantic judgment, name-based merge, renderer/template change, or synthetic parent entity.
- `effectiveCatalog.relations` is the actual relation directory. Adding only `records` or extra current/source JSON is insufficient. `presentationData.normalizedRecords` arrays already exist, so their fallback from records does not run; maintain corresponding object/relation mirrors.
- Existing `effectiveCatalog.objects` with `displayRole=OBSERVATION` is a real visible source-facing list. Reuse the actual current object definitions; that display role must not mint an inferred entity or owner.
- v6 relation detail shows `from/to`, both direction objects, `connections` (`holderField` and `targetIdentityField`), condition text, actions, results and states. It ignores `originalFrom/originalTo`, `parentRef/documentRef`, `identity/identities`, `instanceLocator`, arbitrary `dispositions`, and generic evidence payloads. Do not replace displayed current endpoints with legacy endpoints and claim original endpoints remain visible through `originalFrom`.
- Safest minimum: preserve all legacy arrays/graph unchanged; append current protected relation display copies into effective relations + records + normalized relations, and actual dependency display copies into effective objects + records + normalized objects with OBSERVATION display role. Keep every current state unchanged and retain source rows in v11. Current relation cards remain independently visible; no stock edges are activated onto old parents.
- Namespace only typed IDs/refs with a display mapping keyed by `(source namespace, original key)`. Legacy display IDs can remain unchanged if the allocated current namespace is proven disjoint from the complete old key set; otherwise fail or allocate a collision-free prefix. Never overwrite source keys or perform recursive text/name substitution. Current typed positions include from/to, both direction fromRef/toRef, connection holderRef/targetRef, dependency documentRef/parentRef, and copied key/id. Normalized copies must use exactly the same mapping, since template `byId` is last-writer-wins.
- Five accepted endpoint correspondences are target-local references only: finance from→priorView/o77 (parent o70); finance to→o188; stock material to→o379; stock source/target depot to→o324 with distinct roles. Retain all eight proposals and reject/hold the three stock parent mappings and finance old-observation dedup. No global alias/SAME is created, and run4/l91 remains independent.

### Actual current protected record shape

All four flattened rows are `currentProjection.protectedRecords[*].record` from `derivedView.effectiveCatalog.records`: `kind: "relations"`; key/from/to strings; referenceDirection and businessDirection objects with fromRef/toRef strings; connections is a one-element object array with holderRef/holderField/targetRef/targetIdentityField; fields and owners are empty arrays. All keep CANDIDATE / NOT_ADOPTED / SOURCE_REVIEWED / NOT_FORMALLY_ADMITTED. Their endpoint dependencies retain their own UNREVIEWED state.

Exact relation keys:

- finance: `response-local:fresh-business-record-interpretation-8b252de4:slot-1:relations:link-payment-writeback-last-debt`
- material: `response-local:fresh-business-record-interpretation-4c49c40f:slot-1:relations:allocation-detail-material`
- source depot: `response-local:fresh-business-record-interpretation-4c49c40f:slot-1:relations:allocation-detail-source-depot`
- target depot: `response-local:fresh-business-record-interpretation-4c49c40f:slot-1:relations:allocation-detail-target-depot`

Endpoint and connection fields:

| Relation | from/connection.holderRef | holderField | to/connection.targetRef |
| --- | --- | --- | --- |
| finance | `raw-record-v1-0ff2cc8bfc55c65a920e09c76649f54b6f35f67f21ac599867a9ae7192d51182` | billId | `response-local:fresh-business-record-interpretation-8b252de4:slot-1:objects:purchase-inbound-bill` |
| material | `response-local:fresh-business-record-interpretation-4c49c40f:slot-1:objects:allocation-detail` | material_id | `raw-record-v1-457947096411cb5b599be816a981910b1a159980ef787f68fd2cd8a98cc0eb98` |
| source depot | same exact built allocation-detail key as material | depot_id | `raw-record-v1-d62dab67f57f1f03132e22d8b33e0fac6b98fc84436fa782ea62305ecd26b2c1` |
| target depot | `raw-record-v1-ad71f002477dfdf7f4b18419358141bfee9de8405439acf0d879cb78089d00e9` | another_depot_id | same exact raw warehouse key as source depot |

Every targetIdentityField is string `id`. The finance conditions array has one condition object; the three stock condition arrays are empty. `actions/results` are string arrays. The built allocation-detail source has documentRef `response-local:fresh-business-record-interpretation-4c49c40f:slot-1:objects:allocation-document`; the raw target-depot source has parentRef `raw-record-v1-27519857a7a8147177784383623b6b79b8d1b0a9450a8ed5bc2f4c9695958825`. These two source definitions must not be merged by name. Their actual flattened dependency kind is `objects`, not the original BUILD kind DETAIL_LINE; source record provenance retains that distinction.

### Follow-up formal late-gate source review

- Resolved finding [P2]: the earlier `OntologyBusinessViewImport.rewriteCurrentReferences` omission of both direction objects was reported to Root. A source recheck now shows the same existing dependency map applied to `referenceDirection/businessDirection.fromRef/toRef`. No business-semantic widening was introduced by that correction.
- No additional concrete defect established in the requested six late gates. Actual execution checks source FINISHED state, request/reference equality, output checkpoint/basis/evidence/manifest; sealing reopens v10 and v7 using their separate frozen output policies. Formal Publisher requires the runtime-only provenance token; component-only three-argument sealing cannot publish.
- Normal v19 execute dispatches before old prepare/preflight and executor dispatches before verifyScopedEvidence. Normal artifact returns the v11/v12 Reader before legacy source-reader construction. The new Reader verifies only new five-file publications and the v12→v11 dependency/replay; it does not reopen the old chain.
- Derivation leaves old graphs in place, namespaced current observations remain separate, and saved correspondence is explicitly PROPOSAL_NOT_APPLIED. No stock legacy parent alias or global SAME is applied.
- Archive verification is explicitly ARCHIVE_BYTE_CONSERVATION_ONLY and is not used to mint semantic authority. HTML with frozen verifyFullArchive=true calls verifyBoundArchiveBeforeHtml before constructing the Reader used by `agent.artifact`, reopens the v19 owner declaration, matches signed inventory, then stream-checks actual members before rendering/return. False disables only that extra scan and does not enter old source restoration.
- Budget path prechecks existing initialization/limits/lock and the completed request event triplet before its snapshot call. `bindOntologyReadingBudget` only constructs an identity. The snapshot helper uses the existing initialized cohort and lock; no reserve/observe/finish call is on the new route and counts are not rewritten. The existing snapshot method can initialize a missing budget in general, but this new caller rejects missing files before calling it; no applicable current failure was established.
- This review is static evidence, not a claim that the five real commands or final HTML have passed. Root owns compilation/component checks and subsequent real command verification.

### Four-current-document consistency inventory

Line numbers are as read during the ongoing unique SEAL migration; Root will update once the actual outcome is known.

| Document/location | Stale or ambiguous current statement | Existing fact it should reflect |
| --- | --- | --- |
| README.md:27 | Current capability summary still describes only older v8/v9–v11 and the old three-phase audit | Add the implemented independent producer-v11/v12, v19/plan-v10, formal provenance and new Reader/early route as current code/small-fixture state; retain real-run and semantic acceptance limits |
| README.md:31 | Broad `本轮没有修改生产入口` | Scope this sentence to its old orchestration-design paragraph or state that this work added Runtime early branches; public CLI commands, Skill, Prompt and historical addresses remain unchanged |
| layered-architecture.md:3 | `4个生产类、21项直接检查` and unqualified independent handoff/normal-v12 `尚未通过` | Nine mandatory production seams implemented, store22 plus additional component/normal CLI checks passed; distinguish those from real v11/v12/final HTML not yet accepted |
| layered-architecture.md:91,95 | General second-layer Reader guidance still sounds like normal upstream checkpoint/Step06 recovery; `当前T01` describes only old v2 seam | Explicitly scope those existing paragraphs to historical/one-time import and retain them; normal new route consumes signed v11 and v12 without restoring old chain |
| business-view-derivation.md:371,373 | Heading `未实施`; G0 summary `正式接线未开始` | Code and direct checks implemented; engineering/fidelity G0 continuation permitted, full semantic unification unpassed, actual migration in progress. Preserve original G0 measured values with their diagnostic scope |
| business-view-derivation.md:514,519 | `版本预留` / `此前只有预留草案，当前未发布` conflates installed contracts with real publication | v19/plan-v10/current-recipe-v2 and v11/v12 producer/schema families are implemented and fixture-tested; real customer v11/v12 issuance remains unaccepted until actual outcome |
| business-view-derivation.md:547 | `本文件只是设计，不表示已经修改` plus provenance carrier described as Import-internal | Nine approved seams are changed; Import owns opaque semantic carriers, while formal `VerifiedSealProvenance` is owned by Runtime with a private constructor, as §11.6 already states |
| active thin plan:3 | Component summary stops at v11/SEAL declaration and calls normal-v12 path unverified without scope | Add current normal publication/Reader/CLI/HTML fixture and direction selector results; keep real three later commands pending |
| active thin plan:153 | `3个生产类` / `20项` / total `24项` is the obsolete aggregate | Replace with current per-selector evidence, fresh isolated compile of all 611 production sources and running real migration. Do not claim a full test lifecycle or suite passed merely because production compilation passed |
| layered-architecture.md:3 and active thin plan:11 | Links encode the §11 heading's `新目标设计未实施` anchor | Update both anchors if the §11 heading status changes |

No requested-file statement was found asserting that normal is currently FAILED or that formal provenance is absent. Derivation §11.6 lines 525–527 already describe the four-argument private provenance path; line 535 describes the correct current/history execution-state separation, so its FAILED mention is a guard, not a stale failure status. The store22 figure at §11 line 485 is a scoped store count and remains valid. At inventory time real issuance and normal performance were still unmeasured; Root's later actual results supersede those two states. Semantic unification not passed, stock parent bindings unadopted, WITHHELD and final HTML acceptance must continue to follow their own evidence.

### Final late-Runtime review: completed without new findings

- `sameLogicalScopeSelection` compares mode, receipt SHA, readingKind and multiplicity of exact `(sourceKey, useManifestSha256, outcomeTaskRefsSha256)` tuples. This is used only as logical compatibility between independently authenticated old/current sources; it does not replace either side's physical run/checkpoint verification. The outer gate additionally compares selected task refs, basis, evidence input and manifest fingerprint.
- `locateRegisteredFrozenJournal` selects only the exact frozen-config artifact SHA registered in the already hash-bound archive declaration, rejects unsafe paths, symbols and ambiguous matching files, and hashes the selected physical file. Subsequent `reopenFrozen(Path, ref)` rechecks artifact-ID/SHA and existing version schema validation. `prepareSealingControls` binds the discovered journal to the old normalized path and also checks runStore, preparedSourceArchive, source/evidence/technical registries, basis, manifest and selected tasks.
- Old base-policy Path overload retains the existing closed snapshot name, exact parent directory, file SHA and registry identity checks. Old-v7 output and current-v10 output retain their own frozen output registries. The Import old-job store now uses `controls.reviewedJournal()` with the actual old parent run.
- Full archive member verification runs once in `prepareSealingControls` during SEAL, and its resulting JSON is passed through `SealingControls` and `SealingSources` into provenance; `sealSeparatedBusiness` does not repeat the full scan. Targeted frozen/recipe reads still independently check their own byte identity. Final HTML intentionally performs its separate final full scan.
- `prepareSealingControls`, registered-journal lookup and old source reopening remain reachable only from the SEAL branch. Normal DERIVE uses v11, and false-artifact returns the new Reader before legacy construction. True final-archive HTML reopens only v12/v11 and the v19 owner's small declaration, then hashes registered files; it does not call those SEAL/old-chain methods.
- The existing scope/run/output, private provenance, no-model and unchanged-ledger boundaries remain in place. Direction mapping correction is still present. No production/test/docs changes were made by this reviewer.

### Final closeout document status locations

These locations are from the final read before Root's one-pass current-document reconciliation:

- `business-view-derivation.md` §11: line373 still says real migration running; line491 says normal branch not formally verified; line525 says real publication still awaits acceptance. Replace those finite execution states with actual v11/v12/fresh HTML completion, retaining unpassed full semantic unification.
- Same file lines598–605 still present only old measurements/planning values. Record the three final stage measurements separately; retain the final HTML 2GiB target miss. JFR evidence is specifically for normal DERIVE (no old v10/v7 catalog, old frozen or global manifest read), not a newly inferred all-stage JFR proof.
- Same file line489 and611 describe the clean five-stage path. Keep that contract but identify this run's ninth actual CLI command as final artifact after two preserved failed attempts; do not report only five actual commands. §11.9 lines590–594 should add the actual 38/38 formal-public-projection comparison, preserving the private 23 increment records/36 source witnesses and public no-quote flattening boundary.
- `README.md` line27 omits independent v11/v12 actual delivery and still points to old audits as current. Add finite completed delivery plus HTML target miss and semantic limits. Line31's broad no-production-entry-change sentence should remain scoped to its historical orchestration design, not the completed Runtime wiring.
- `layered-architecture.md` line3 still says migration running and actual handoff/v12/HTML awaiting acceptance. Line232's blanket new-mechanism-unimplemented claim is also stale; describe the completed finite retained replay/current-observation route without opening global SAME or unproved stock parent adoption.
- Active thin plan line3 says third migration running and normal-v12/HTML/performance not passed; line155 says no actual v11/v12 issuance and normal performance NOT_RUN. Update finite results and preserve both earlier failures. Line147 still treats all new measurements as future values. Lines117–125 and157 should distinguish five planned stages from nine actual commands. Task5 checkboxes129–134 should be reconciled only to the actual receipts, without asserting unprovided checks.
- Backlog lines898/908 still say formal migration pending; line908 says ordinary measurements unmeasured. Lines918/920/922 still say actual provenance/adoption/reference equivalence unverified or NOT_RUN; line922 also stops at four seams/21 tests. Lines935–937 still say final performance and old-v7 gate/early Runtime routing await verification. Lines941/943/945/951 still frame actual source authentication/successful migration as pending despite the completed final route. Update only those finite statuses; keep old v10 historical facts, two failed migrations, broader cross-source applicability and cost obligations open where still unmet.

Do not edit old memory/codec experiment measurements, unrelated frontend/JDT accuracy statuses or the original 17/8 backlog aggregate merely because this finite delivery passed. No new implementation is proposed.

### Final unchecked-acceptance evidence inventory

- Plan line96: no executed 10x unconsumed-history comparison was found in the relevant handoff/Runtime test methods or same-work-unit small receipts. The existing `publishesSealedSemanticHandoffAsFreshlyReopenedV11FiveFileModule` selector constrains allowed publication reopens and proves a single neutral v11/v12/CLI path; it does not amplify unused history tenfold and compare decoded semantics/calls/metadata/hash bytes. Actual no-old-file DERIVE JFR is a different direct observation and cannot mark this scale comparison passed.
- Same line96: no executed separate semantic-member-growth comparison was found. Existing loops check every protected record/dependency in one fixture, but do not compare an intentionally enlarged semantic set while holding historical body size constant. Keep that subitem unverified.
- Plan line93: no new-v11/v12 directional source-fetch test with an observed exact opened-file-ID set was found. Existing source-supplement tests exercise their older packet/source reader, and archive tests prove registered-byte conservation; neither demonstrates that the new handoff-only route opens just selected SourceEntry files plus required dependencies, respects exclusions and localizes a missing-source failure.
- Plan line92: existing source-aware import and archive verification authenticate original bytes. A distinct post-handoff `taskRef + raw SHA -> actual raw bytes` retrieval/equality receipt was not found among this work unit's small direct receipts. Do not conflate a stored reference or full archive hash with that requested retrieval behavior. This is an evidence gap for that subclause, not a finding that conserved originals disappeared.
- Plan line111: several underlying derivation/retained/renderer tests do cover unlike guards, stale owner/body, parallel/self-loop IDs and ordered paths. The current direct receipts inspected target the new handoff/projection/Runtime helpers and do not establish that the entire listed arbitrary-cardinality/cross-domain/full negative matrix was executed on the new v11/v12 route. Do not tick the compound item wholesale without its individual coverage/evidence mapping.
- Plan line147: an Xmx4g run was not executed. Root explicitly directs no additional 4g run because actual Xmx2g derive and artifact already completed. Record that as an approved replacement of the old positive-control setting, not as an executed 4g success. The HTML peak RSS target is a separate failed target (2,470,260,736B exceeds 2GiB) despite successful Xmx2g execution.
- Plan lines131–132: Root reports Enter opens the intended source-warehouse relation, while SVG pointer selection reaches another parallel edge. Keep mouse/parallel-edge interaction as a display backlog; keyboard and structural 38/38 success do not establish pointer-interaction acceptance.

No additional run or architecture change is proposed. The remaining gaps do not invalidate the separately evidenced formal signing, finite public-projection conservation, four-PATCH closure, original-byte conservation or zero-new-model result.

## Blockers

- Required old-parent binding for the three stock observations is unproved: real source fixes subType=调拨 but does not establish type=出库. Keep them independent source observations.
- Fixed template has no dedicated correspondence display and ignores originalFrom/originalTo; target-local mappings can remain in the small derivation/application log but must not be cited as visible endpoint evidence.

## Exact next action

- Parent integrates the bounded derivation in the approved Import/Publisher/Reader seams, then directly tests visible dataset fields and unchanged old graph; no renderer change is needed for the four independent relation cards.

## Resume checks

- Recheck shared status and this file; reuse existing receipt paths without reading the 239MB catalog as a full object.

## Plan closeout destinations

- Durable decisions: parent agent's owning design update
- Remaining issues: parent agent's backlog
- Verification and output references: parent agent's review receipt

Keep this handoff while the plan is active.
