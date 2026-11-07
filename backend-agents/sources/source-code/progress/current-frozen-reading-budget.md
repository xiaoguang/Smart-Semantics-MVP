# Progress: bounded frozen reading-budget metadata

- Status: COMPLETE (bounded selector component only)
- Agent role: finite saved-frozen metadata selection
- Model: GPT-6
- Started: 2026-11-02
- Last updated: 2026-11-02
- Scope: OntologyFrozenSourceRouting.java, its direct test, this progress file.
- Owning plan: docs/plans/evidence-ontology-current-record-correction-subplan.md
- Approved inputs: existing saved native scoped-reading frozen shape; independent small/streaming fixtures.
- Current branch/worktree: shared existing worktree; unrelated changes preserved.

## Completed

- Read Runtime's existing scopedRefinementBudgetProof and PrivateModelJobResultStore budget binding/locking.
- Confirmed the proof consumes the seven-field orchestration budget, scope receipt entryIds and original journal path; no manifest body is required for this computation.
- Root approved optional defensive ScopedReadingMetadata in the existing SHA-verifying Jackson selector.
- Established missing scopedReading accessor RED, implemented finite selection, then established missing budget-field-profile rejection RED and closed it with minimal checks.
- Six direct Router tests passed; the serial slot was handed to NativeWriter. The two owned Java files were formatted with the existing Google Java Format command.

## Current state

The selector returns optional finite scoped-reading metadata after its existing full-byte SHA/strict JSON scan. The exact seven budget keys, primitive types, positive integers and hash grammar are checked; the entry arrays retain their saved order and values. Both returned trees are defensive copies. Missing/null orchestration and configurations without a budget remain routable. Six direct tests pass in 1006 ms. Runtime, Writer and Core were not changed. A successful selection is authenticated frozen bytes plus metadata, not a ScopedReadingBudgetProof or permission to reserve work.

## Changed files

- src/main/java/org/sourceanalysis/app/adapter/cli/OntologyFrozenSourceRouting.java
- src/test/java/org/sourceanalysis/app/adapter/cli/OntologyFrozenSourceRoutingTest.java
- progress/current-frozen-reading-budget.md

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| Scoped consumer/store/selector inspection | Complete | Exact fixed field paths and optional legacy boundary |
| Missing extraction API, one test | Expected RED | NoSuchMethodException; child/current-frozen-reading-budget/red |
| Extraction implementation, direct Router class | PASS | 5/5, 865 ms; child/current-frozen-reading-budget/green |
| Missing fixed budget-profile rejection, one test | Expected RED | Missing quotaScope was accepted; child/current-frozen-reading-budget/profile-red |
| Finite profile implementation, direct Router class | PASS | 6/6, 1006 ms; child/current-frozen-reading-budget/profile-green |
| Existing Google Java Format, two owned Java files | PASS | Formatting only after GREEN; command/log retained |

## Decisions

- Add Metadata.scopedReading(): Optional<ScopedReadingMetadata>.
- ScopedReadingMetadata retains originalJournalDirectory as its original string, defensive budget ObjectNode and defensive scopeReceiptEntryIds ArrayNode.
- Keep whole-file SHA, strict duplicate/malformed skipped-body checks and the existing aggregate 1 MiB selected metadata limit in one scan.
- Missing/null orchestration or no budget remains Optional.empty. Present budget/receipt-entry metadata requires its complete fixed family; do not output a partial frozen document.
- Runtime remains responsible for source basis, scope equality, journal realpath, configuration/quota/limits, exact existing cohort and locked store verification. This helper does not resolve the retained journal path, mint a proof, initialize a budget or check remaining capacity.
- Entry sorting/uniqueness, equality between the two arrays and all semantic budget/source/cohort relations remain in the existing Runtime/store proof; the selector does not duplicate those checks or claim full frozen validation.
- Tests use a 495/8 declaration, independent absent original journal, defensive-copy mutation and no-budget/null legacy routing. Negatives cover incomplete families, extra/missing budget fields, selected types/hash syntax, duplicate JSON and the aggregate selected metadata limit. The four existing routing/large skipped-tree tests remain in the six-test run. No real frozen file or original source was modified.

## Blockers

- None for this component. Runtime integration and its actual saved-ledger proof belong to Root and remain outside this test claim.

## Exact next action

Root prepends child/current-frozen-reading-budget/profile-green/ and consumes Metadata.scopedReading() through its existing scoped-budget proof rules. The serial slot is released to NativeWriter. No further tests or API expansion are planned for this component.

## Resume checks

- Confirm serial slot owner before any test execution.
- Keep null orchestration and no-budget legacy configurations routable.
- Do not modify Runtime/Writer/Core or restore manifest trees.

## Plan closeout destinations

- Durable decisions: evidence-ontology current-record design, maintained by Root.
- Remaining issues: owning subplan.
- Verification and output references: child current-frozen-reading-budget receipts.

Keep this handoff while the plan is active; remove it only through the owning plan closeout.
