# Progress: native reference correction goal and budget

- Status: FROZEN_FOR_REVIEW
- Scope: one authenticated native REFERENCE record, versioned goal, existing global and per-record budgets.
- Owning contract: docs/modules/evidence-ontology/t4-native-correction-budget-api.md
- Verification: parent owns serial compilation and targeted tests. No builds, customer source, raw business data or models are used here.
- Current state: implementing bounded store and runtime seams from the existing APIs; the native goal CLI selector is RED and the anchor method is absent.

## Implemented and frozen for parent verification

- `PrivateModelJobResultStore`: first-writer native anchor bound to the existing source/cohort lock, atomic journal pin, contiguous record reservation; previous explicit round entry point also rejects gaps.
- `OntologyNativeReferenceRecordCorrectionGoal`: closed parsed goal value and canonical digest. Its fields are claims only and it cannot create an authenticated target.
- `docs/modules/evidence-ontology/t4-native-correction-budget-api.md`: records partial status.

## Remaining

- Authenticate the original run request, frozen config, checkpoint reference and strict Reader result against the current source, receipt, manifest, selected scope and original budget cohort. Match actual private started/outcome/raw bytes and the exact valid typed record, response/input fingerprints and preimage.
- Reopen each proposed BUILD history run, frozen plan and task slot, and started/outcome/raw; prove it corrected this exact pre-existing native record before atomically seeding the ledger. Initial native generation is never history.
- Formal v17 CLI freeze/reopen and private verified-target handoff to the executor's actual Provider reservation are not wired. Native selectors remain RED. No Provider calls or build/tests were performed here.

## Original Native R verifier frozen

- `OntologyConfiguredRuntime.verifyNativeOriginal` is a private, side-effect-free preflight seam. It reopens the content-addressed original v12/v16 frozen config without applying current framework-resource validation, the original run/output, the full scoped catalog through the source-aware Reader, and the exact private started/outcome/raw records. It compares original and current complete scope and budget, source/basis/manifest/receipt, exact registered typed relation, response/input fingerprints, canonical preimage and captured UTF-8 hash; stable identity derives via the existing correction policy only after these checks. Both v4 mixed and v9 catalog layouts use the same Reader path. It neither seeds history nor dispatches a Provider.
- This helper is not yet wired into a CLI and has not been compiled or tested. Historical BUILD authentication, v17 and executor binding remain outstanding. Parent owns serial compilation and a direct actual-goal preflight selector.

Original verifier correction: the target need not belong to validReferenceCatalog. It must exist in the complete raw response record directory; the original validation and diagnostics remain unchanged. The previous valid-only check was a production verifier defect, not a fixture defect.

## Historical BUILD verifier frozen

- `verifyNativeHistory` reopens each actual saved v15/V7 refinement run and canonical frozen plan, checks the exact base native module and complete cohort/scope, fixed slot typed source reference and original preimage, candidate provenance, frozen task and actual started/outcome/raw captures. The original native run is explicitly rejected as history. Stored request fingerprint is recomputed from the original request, task and model configuration, rather than today's prompt resources; presented slots and candidates must agree with the frozen plan and private source map. It returns claims only after all verify; it does not seed or dispatch.
- No historical positive fixture or helper execution was available here; parent compile and real neutral negative/metadata checks remain necessary.

## v17 and dispatch wiring frozen

- CLI accepts a canonical goal file only for scoped CATALOG / REFERENCE with exactly one affected task. Start reopens original and all claimed history before freezing the goal and SHA in a v17 envelope. Execute reconstructs the ordinary v16 scope, independently reauthenticates the frozen goal and compares the full v17 configuration. The original v16 path remains separate.
- The private capability is created by the configured authenticator and handed through the execution context to the single-target provider path. Before provider entry, it pins the original anchor, idempotently seeds fully authenticated BUILD attempts, rejects missing occupied origins, and reserves the next contiguous record round with the original global cohort. Targeted corrections do not take cross-run response reuse.
- Parent compiled original/history helpers and ran 11 budget controls before the latest CLI/dispatch edits. The latest six-file wiring is not compiled or tested; parent owns serial verification. No real provider or customer source was touched here. No neutral historical BUILD positive fixture exists.

Root check1 compiled main and passed all 11 budget controls and the negative native CLI selector. Positive native start authenticated and froze v17, but execute was rejected before Provider by the executor's v12/v16-only streamed budget guard. The executor now validates v17 goal canonical digest and all capability-bound source, manifest, scope, target, original receipt, stable identity and history fields, and requires the exact affected task; its prior-v17 reader also checks the closed goal and scope. Existing v12/v16 paths remain distinct. Recompile and positive selector are pending.

## Parent verification handoff

- `t4-native-goal-cli-check2.log`: one positive native v17 selector passed; the scripted Provider count increased by exactly one and the run finished.
- `t4-native-goal-cli-check1.log`: negative native-goal selector passed and budget controls passed; its positive execute initially failed before the subsequent executor guard fix.
- `t4-native-budget-controls.log`: 11 direct budget controls passed, including native anchor behavior.
- The correction run's fresh Reader/artifact path has not been directly checked. No neutral historical BUILD positive exists; a metadata linkage audit is not a formal positive test. Independent security review remains pending. No customer business model call was made by this agent.

## P1 actual ledger regression

- Parent real RED `t4-native-ledger-red.log`: the native REFERENCE run finished with a scripted start but expected one record attempt and observed zero.
- Moved the capability-aware executor call from COMPUTATION to the authorized REFERENCE branch; COMPUTATION again uses its ordinary budget-only call. This is frozen for parent serial compilation and directly covering regression. The two separately reviewed P2 source/history issues remain open.

- Parent `t4-native-ledger-check1.log`: the strengthened scripted native positive passed, including record origin, shared global increment, and the new correction publication fresh Reader, task query and HTML. P2 exact-prerequisite and complete-existing-history protections remain open. Concurrent legacy V6/V7 dispatch is outside the verified guarantee; current execution is serialized and no in-flight legacy start is permitted.

## P2 guarded identity listing

- Parent actual RED `t4-native-p2-red.log` established the absent cross-run listing. Added only `PrivateModelJobResultStore.listOntologyRefinementJobIdentities` and its immutable run/job identity record. It enumerates the fixed guarded phase paths in sorted order, rejects invalid/symlink directories, does not create directories and never reads bodies. Runtime history discovery and prerequisite equality are still pending.
- Frozen for parent serial compilation and the exact Store selector; not tested by this agent.

## P2 exact prerequisite identity

- Parent real RED `t4-native-prior-red3.log`: independently valid L2 allowed an ordinary R request, but the original native goal incorrectly queued with L2 rather than rejecting. `verifyNativeOriginal` now canonical-compares exact prerequisite references from the original saved request, original frozen orchestration and current frozen orchestration before auth completes.
- Runtime single-file change frozen for parent serial compilation and positive/negative tests. Existing history-discovery P2 remains open; no tests or model calls run here.

## P2 history completeness discovery

- Parent `t4-native-prior-check1.log`: both original-goal positive and independently valid L2 replacement negative passed.
- Parent actual 0-Provider old-implementation RED: the authenticated original has a real prior BUILD, yet the old supplied-only verifier accepts an empty history; receipt and assertion are in `receipts/native-history-auth-omitted-4ccd378a.before.json` and `reports/native-history-omission-red-assertion.txt`.
- `OntologyConfiguredRuntime.requireCompleteNativeHistory` now checks the original cohort for zero in-flight before and after a guarded cross-run identity enumeration, opens each same-run request/frozen plan only once per discovery, binds source/basis/full scope and plan identity, filters exact typed target, original response fingerprint and facet preimage, and requires the complete matching started set to equal goal claims before the existing authenticator runs. Matching V14/V6, ambiguous slots and unknown/incomplete started receipts fail closed. Only matching jobs reopen raw. No concurrent legacy dispatch guarantee is claimed; the current execution boundary is controlled serial.
- Runtime single file frozen for parent javac, neutral controls and actual no-Provider full/omitted-history checks. This implementation has not yet been compiled or behaviorally verified.

Discovery is enforced inside `verifyNativeHistory` itself, so the sole authenticator cannot accept a supplied subset. A matching job with outcome or raw but no STARTED fails closed; only a completely empty matching directory may be skipped. No Provider call or validation was performed by this agent.

Parent compiled the frozen history Runtime successfully (`t4-native-complete-history-main-javac.log`). The first real full-history diagnostic failed when its diagnostic receipt tried to encode floating-point seconds; that is not a production verdict. The corrected integer-millisecond diagnostic and full-history/omitted-history checks are pending. No record ledger was seeded and no business Provider call was made.
