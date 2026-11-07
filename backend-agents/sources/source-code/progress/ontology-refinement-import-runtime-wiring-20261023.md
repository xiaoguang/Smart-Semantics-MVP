# Progress: ontology refinement import and runtime wiring

- Status: HANDOFF_READY
- Agent role: Terra/xhigh production implementation
- Model: GPT-5
- Started: 2026-10-23
- Last updated: 2026-10-23
- Scope: `OntologyRefinementImport`, `OntologyConfiguredRuntime`, and `OntologyRefinementExecutionContext` only
- Owning plan: `docs/plans/evidence-ontology-two-layer-implementation.md` (T01/T07/T08 finite private-import and frozen-reopen wiring)
- Approved inputs: Immutable `actual-private-import-receipt-v2.json`, frozen existing publications, and direct fixture tests only; no Provider/model/customer execution
- Current branch/worktree: existing shared dirty worktree; unrelated changes preserved

## Completed

- Read the source-agent instructions, approved plan sections, assigned coordination inbox, existing typed `ImportReceipt` contract, actual import-boundary tests, and current v9 runtime implementation.
- Added the closed physical-file importer. It verifies declared local artifact bytes and hashes, strict UTF-8 raw text, normalized payload equivalence, source-map basis keys, and schema pointers before typed import; raw captures are derived from verified files only.
- Wired the existing nullable private-import and historical-replay plan bindings through v9 preparation. The runtime now opens only those exact files, verifies them through their owned loaders, reopens the matching prepared source set for history, and freezes both declared resource hashes plus the post-import input hash.
- Changed the historical effective-catalog binding from raw-array equality to exact input-raw subset validation. Duplicate identities or changed matching raw values fail; independently verified historical raw captures remain allowed.

## Current state

- The importer accepts only the two already-established frozen `SelectedSourceBasis` encodings: public runtime wire first, then typed metadata wire. It does not introduce a new basis representation.
- The importer correctly retains the 19 available physical raw captures of the partially failed composite and leaves only `part-06` unavailable. The separately owned test correction now asserts those exact raw captures, and all three Import3 cases pass.
- The runtime parses the closed nullable `{path, sha256}` plan fields, defers byte/hash proof to the import/history owners, and reconstructs the same input/history during preflight so the frozen v9 configuration fails on drift before provider construction.
- The historical-replay class is owned by the separately assigned History worker and was compiled only as the explicit current source dependency; it was not edited here.

## Changed files

- `progress/ontology-refinement-import-runtime-wiring-20261023.md`
- `src/main/java/org/sourceanalysis/app/analysis/knowledge/OntologyRefinementImport.java`

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| `serial_verify.py … run_refinement_checks.py t01-t08-import3 …OntologyRefinementImportTest` | RED after compile | 3 tests compiled; 1 passed, 2 failed only at source-basis wire decoding before artifact assertions. |
| `serial_verify.py … run_refinement_checks.py t01-t08-import3-sourcekey …OntologyRefinementImportTest` | RED after compile | 3 tests compiled; source key passed; ordinary test exposed the descriptor-shape implementation bug and the composite test now retains all 19 valid physical raw captures before reaching its contradictory final assertion. |
| `serial_verify.py … run_refinement_checks.py t01-t08-import2-ordinary-r2 …#ordinary,…#tamper` | GREEN | Both directly relevant ordinary physical-file boundary tests passed after the descriptor correction. |
| `serial_verify.py … run_refinement_checks.py t01-t08-import3-current-20261023 …OntologyRefinementImportTest` | RED after compile | 2/3 tests passed. The sole failure was the test-only stale `doesNotContain(FAILED_COMPOSITE)` assertion; root corrected it separately. |
| `serial_verify.py … run_refinement_checks.py t01-t08-import3-green-20261023 …OntologyRefinementImportTest` | GREEN | Fresh main/test compilation; all 3/3 physical import boundary tests passed, including exact preservation of 19 raw siblings and missing `part-06`. |
| `serial_verify.py … run_refinement_checks.py t01-t08-runtime2-import-wiring-20261023 …OntologyRefinementConfiguredRuntimeTest` | GREEN | Main and test compilation succeeded; 2/2 runtime configuration tests passed with the current Import, History, v9 runtime, and context sources. |

## Decisions

- No generative model is used; implementation validates immutable local files and preserves `OntologyRefinementInput` as the typed authority.
- The new importer interprets only closed artifact references named by the existing private-V2 receipt contract.
- Source-map key validation must decode the existing public runtime `SelectedSourceBasis` wire, then calculate the normal ontology source key; it must not change the typed input's later validation.

## Blockers

- None in this ownership scope. Root retains the separately authorized real-CLI acceptance and actual-395 checks.

## Exact next action

- Root may run its separately leased real formal-plan/actual-receipt acceptance. Do not issue a Provider call, source analysis rerun, Maven build, or broad suite from this handoff.

## Resume checks

- Re-read the assigned root inbox, verify the shared worktree status, and inspect the existing import tests before an edit or verification command.

## Plan closeout destinations

- Durable decisions: applicable ontology two-layer design/plan documentation only if implementation changes an approved contract.
- Remaining issues: root coordination inbox / approved plan backlog.
- Verification and output references: this handoff and the assigned verification receipt directory.
