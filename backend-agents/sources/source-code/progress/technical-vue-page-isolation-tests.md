# Progress: technical Vue page-isolation tests

- Status: IN_PROGRESS
- Agent role: direct Step03 frontend discovery test author, Luna / xhigh
- Model: GPT-6 Luna / xhigh
- Started: 2026-09-27
- Last updated: 2026-09-27
- Scope: focused tests for the production Vue frontend discovery boundary and its owned Node helper, including fixture-chain association, page-instance isolation, and complete per-file disposition. Keep parser-only tests separate. No production implementation, dependency installation, customer source execution, or full suite.
- Owning plan: [technical analysis CLI, dependency preparation, and Vue cleanup](../docs/plans/technical-analysis-cli-and-vue-cleanup-design.md)
- Approved inputs: source-code instructions, active technical-analysis frontend discovery contract, and parent task assignment
- Current branch/worktree: `codex/technical-analysis-cli-vue-deps`, formal source-code checkout

## Completed

- Read the full source-code `AGENTS.md` and test-driven-development guidance.
- Confirmed the prior external compilation-input lifecycle selector passed and recorded its handoff separately.
- Rechecked the dirty worktree before starting this follow-up.
- Extended the self-owned Vue contract fixture with a real 4-argument/5-formal call and a 5-argument call; the fifth argument is explicitly absent in the first call. The child method still does not forward `status` into request parameters.
- Added two pages that use the same `SharedListMixin.loadData` method while declaring different static list URLs, and made the dynamic-list fixture invoke that mixin so its dynamic request is fixture behavior rather than a fabricated link.
- Corrected the production dynamic-page fixture to declare `loadHistory() { return this.loadData(1) }`, matching the test's source-bound call marker.
- Added `FrontendHttpDiscovererTest` with an injected in-memory syntax-tool result. It covers the finite purchase chain, two distinct page instances, a dynamic URL unresolved result, backend-not-run versus no-match outcomes, exact one-entry matching, and rejection of wrong-hash/out-of-R0 observations.
- Added Java file-disposition tests for the selected `.vue` and `.js` files under configured roots. The complete case retains all five statuses, hashes, and only counts PARSED paths; other in-root failures (missing, duplicate, wrong hash, parsed-path drift) are rejected. Files admitted from outside the configured roots are not part of the expected disposition set.
- The parser-only fixture remains separate. Its `LinkBillList.purchaseShow` declares the five formals needed to characterize the missing fifth argument; this change does not claim `status` is propagated into the query.
- Added a separate direct Node-helper protocol test. It supplies selected source text with SHA-256 identities and checks both purchase callsites and fifth-argument absence/supply, the finite component/mixin/Axios path, per-file dispositions, and distinct URLs/instance keys for two pages sharing one mixin.
- Added a renamed in-memory Node fixture contract that changes the page/component file names, Vue identifiers/refs, called component method/formals, page names, and imports while preserving the same AST relationships. Added a separate broken-file isolation contract: one syntax-failed Vue file must produce its FILE failure/diagnostic without suppressing the four unrelated request observations; corrupted source identity is fatal.
- Corrected the renamed history-page fixture's `mixins` arrays to reference the same `ListDriver` named import as each renamed source file.

## Current state

- The typed Java module/API has landed in the shared checkout. The direct test contract now also freezes per-file `FrontendSourceFileDisposition` closure and the distinct `baseUrlExpression` / `baseUrlStaticFallback` fields on observations and published requests. Terra's latest targeted Maven attempt is still a compile-time RED (7 test-compilation errors); no test methods ran.
- The Node helper and pinned parser dependency are present in the shared checkout. After the renamed-history mixin fixture was made internally consistent, all four direct helper contract tests passed against the shared implementation. No dependency installation or customer-source execution was performed.

## Changed files

- `progress/technical-vue-page-isolation-tests.md`
- `src/test/java/org/sourceanalysis/app/analysis/discovery/frontend/FrontendHttpDiscovererTest.java`
- `src/test/resources/analysis/technical/vue-frontend-contract-v1/src/pages/PurchaseOrderModal.vue`
- `src/test/resources/analysis/technical/vue-frontend-contract-v1/src/components/LinkBillList.vue`
- `src/test/resources/analysis/technical/vue-frontend-contract-v1/src/pages/OrderHistoryPage.vue`
- `src/test/resources/analysis/technical/vue-frontend-contract-v1/src/pages/StockHistoryPage.vue`
- `src/test/resources/analysis/technical/vue-frontend-contract-v1/src/pages/DynamicListPage.vue`
- `tools/frontend-syntax-helper/src/test/resources/vue2-static-chain/LinkBillList.vue`
- `tools/frontend-syntax-helper/src/test/resources/vue2-static-chain/OrderHistoryPage.vue`
- `tools/frontend-syntax-helper/src/test/resources/vue2-static-chain/StockHistoryPage.vue`
- `tools/frontend-syntax-helper/src/test/js/frontend-http-helper-contract.test.cjs`

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| `git status --short` | inspected before edits | Shared checkout contains broad prior work; preserve all unrelated edits. |
| Initial `mvn ... -Dtest=FrontendHttpDiscovererTest test` | expected compile-time RED | The typed Java module had not yet been implemented; compilation could not resolve its request/index/tool/record types. |
| `node --test tools/frontend-syntax-helper/src/test/js/frontend-http-helper-contract.test.cjs` | expected RED, exit 1 | 4 tests, 0 passed, 4 failed. Original and renamed fixture chains each produced 0 purchase requests instead of 2; syntax-isolation produced 0 requests instead of 4; bad source hash exited 0. Fixture input, child process, and JSONL record parsing all completed. No install or customer npm execution. |
| `node --test tools/frontend-syntax-helper/src/test/js/frontend-http-helper-contract.test.cjs` (after renamed mixin consistency fix) | passed, exit 0 | 4 tests passed, 0 failed; duration 1.375 seconds. No dependency installation. |
| Root-coordinated `FrontendHttpDiscovererTest` selector | earlier 4 passed, 1 fixture error, then corrected; latest attempt compile-time RED | The dynamic-page fixture includes the exact `this.loadData(1)` marker. Latest Maven attempt reported 7 test-compilation errors and did not run test methods; Terra owns the Java implementation handoff. |
| `git diff --check` on Node test and corrected dynamic fixture | passed | No whitespace errors. |

## Decisions

- Test the production frontend-discovery boundary with fixture-page inputs and multiple Vue instances; leave pure parser characterization in its existing test owner.
- The first tests freeze `FrontendHttpDiscoverer.discover(FrontendHttpDiscoveryRequest)` and typed results while using an in-memory `FrontendSyntaxTool`; a direct Node-helper extraction test remains separate and is required before Step03 is complete.
- Helper observations whose path/hash is not in the admitted R0 source set fail closed with `SOURCE_OBSERVATION_SOURCE_MISMATCH`; valid dynamic expressions remain nonfatal `UNRESOLVED_REQUEST` diagnostics.
- The helper contract is separate from parser-only AST characterization. It accepts no arbitrary checkout paths and performs no backend entry matching or JavaScript execution.
- The explicit GET `/depotHead/list` fixture entry checks exact unique association, while empty backend entry lists distinguish `NO_MATCH` from `BACKEND_DISCOVERY_NOT_RUN` using the request flag.
- Stop at the test contract and send selectors for parent coordination; do not install frontend dependencies.

## Blockers

- None yet.

## Exact selectors

- `FrontendHttpDiscovererTest#preservesFinitePurchaseChainAndMissingFifthArgument`
- `FrontendHttpDiscovererTest#keepsSharedMixinRequestsIsolatedPerPageInstance`
- `FrontendHttpDiscovererTest#recordsDynamicListUrlAsUnresolvedWithoutEntryLink`
- `FrontendHttpDiscovererTest#rejectsRequestObservationsNotBoundToAdmittedSourceIdentity`
- `FrontendHttpDiscovererTest#publishesCompleteConfiguredFileDispositionsWithoutCountingOtherStatusesAsParsed`
- `FrontendHttpDiscovererTest#rejectsMissingDuplicateOrWrongHashConfiguredFileDispositions`
- `FrontendHttpDiscovererTest#rejectsExplicitEmptyFileDispositionSetForNonemptySelectedRoots`
- `FrontendHttpDiscovererTest#rejectsParsedPathsThatDisagreeWithFileDispositions`
- Node `derives source-bound finite Vue request chains with per-page instances and ordered arguments`
- Node `resolves the same finite chains after page, component, method, and import names change`
- Node `keeps good request chains when one independent Vue file has a syntax error`
- Node `fails the protocol when an admitted source hash does not match its text`

## Exact next action

- Continue the separate Step02 collector boundary RED in `progress/technical-entry-code-collector-protocol-test.md`; do not add Vue cases or run broader suites.

## Resume checks

- Recheck Git status before editing shared test files.
- Do not run Maven until explicitly released, install npm dependencies, execute customer source, or run a full suite.

## Plan closeout destinations

- Durable decisions: technical-analysis frontend discovery design.
- Remaining issues: Step03 frontend integration implementation belongs to its owning task.
- Verification and output references: parent-task handoff and this progress record.
