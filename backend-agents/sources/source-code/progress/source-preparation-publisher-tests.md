# Progress: source-preparation-publisher-tests

- Status: TESTS_STAGED_WAITING_FOR_STEP3_API
- Agent role: test-only Step 3 RED tests; prior Step 2 regression handoff
- Model: GPT-6
- Started: 2026-09-25
- Last updated: 2026-09-25
- Scope: Step 3 direct RED tests for canonical four-file publication/reopen and saved NEEDS_DECISION result. No production changes. Existing strict historical v2 tests remain in the targeted root verification set. The Step 2 regression set remains recorded below.
- Owning plan: `docs/plans/source-preparation-implementation-plan.md`, Steps 2–3
- Approved inputs: Root's Step 3 test task and Sol's frozen signatures/wire contract in `docs/modules/source-preparation/contracts-and-storage.md` §6.2; existing canonical stores and strict v2 reader.
- Current branch/worktree: `codex/source-preparation`, shared dirty checkout at `backend-agents/sources/source-code`

## Completed

- Read the full applicable `AGENTS.md`, implementation plan, and source-preparation README, storage contracts, and CLI/Skill docs.
- Read the existing Step 3 API decisions, controller rulings, integration notes, and Task 2 test/implementation reports.
- Proposed the real-store typed publisher/reader test seam and minimal behavioral cases to root. Root accepted this as a test draft, not as a production API ruling.
- Root's Sol preflight confirms Step 2 reader output currently exposes only `SourcePreparationResult`; Step 3 must add `CapturedSourcePreparation` and a staged-byte reopen path that never rereads customer source.
- Read the current Git reader, staged writer and direct reader tests, plus the latest directory contract. Confirmed the existing `DirectorySourceAccess.readAttributes(Path)` seam supports deterministic child-attribute failure injection.

## Current state

The Step 2 direct tests are complete at root-confirmed RED and Step 2 review is closed. Promoted `PreparedSourcePublicationTest` targets Sol's frozen `CapturedSourcePreparation` / `SourcePreparationPublisher` / `SourcePreparationReader` seam. It exercises READY and NEEDS_DECISION captures through real filesystem canonical stores, closes/reopens them, asserts all four receipt descriptors and payload hashes, checks an empty issues JSONL and omitted new line-index fields, and confirms unavailable entries are not opened while staged sibling bytes are. The historical-v2 strict reader and exact three-file publication cases are already covered in `PersistedVerifiedSourceTextReaderTest` and `VerifiedSourceInventoryPublicationSpecifierTest`; Sol confirmed that is sufficient for this RED batch. Root ran targeted Step 3 test compilation and reported 16 missing-symbol errors for the frozen Step 3 production types, exit 1; no behavioral test assertions ran. Root owns the only Maven run; this agent has not run a build.

## Changed files

- `progress/source-preparation-publisher-tests.md` — refreshed this handoff with current scope and sequencing.
- `.workspace/source-preparation-implementation-20260925/task-3-publisher-test-draft.md` — ignored draft of the first READY, partial-result, and historical-v2 cases.
- `src/test/java/org/sourceanalysis/app/capture/preparation/GitSourcePreparationTest.java` — two direct regression tests and test-only stream/sink fixtures.
- `src/test/java/org/sourceanalysis/app/capture/preparation/DirectorySourcePreparationTest.java` — unknown-child issue scope/action regression.
- `src/test/java/org/sourceanalysis/app/analysis/inventory/PreparedSourcePublicationTest.java` — two real-store Step 3 roundtrip tests, READY and named partial issue.
- `src/test/java/org/sourceanalysis/app/adapter/cli/SourcePreparationPolicyFixture.java` — test helper using the production policy-set-to-registry loader for the frozen source-preparation policy set.

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| `git status --short` | inspected | Existing shared dirty checkout preserved; Task 2 and Activity changes left untouched. |
| Read-only source/doc inspections | complete | Confirmed the reader access seams and Sol's unknown-child assertion ruling. |
| `mvn -t .mvn/toolchains.local.xml -Dtest=GitSourcePreparationTest,DirectorySourcePreparationTest test` | root-run RED | 14 tests, 3 failures (the new regressions), 0 errors; failures matched the intended missing behaviors. |
| Root-run Step 3 targeted test compilation | failed as expected | Exit 1, 16 missing-symbol errors for the not-yet-added frozen Step 3 publisher/archive/reader types; test assertions did not run. Exact Maven command was not reported to this agent. |
| `git diff --check` | pass | Promoted tests and progress handoff have no whitespace errors; no Maven/build run by this agent. |

## Decisions

- Step 3 cases: (1) READY publication through real canonical stores, fresh reopen, four payload/receipt hashes, zero-byte issues, no v3 line-index fields, and one read of each staged blob despite changed customer-root bytes; (2) a named `SOURCE_ENTRY_READ_FAILED` remains SAVED/reopenable as NEEDS_DECISION with a safe source-version identity and a matching gap reference; (3) the existing historical v2 exact three-file publication and v2 reader tests remain part of the targeted verification set.
- Use canonical module and analysis-step stores, not a test-local publisher/store. Reuse the existing v2 fixtures and history reader rather than broadening them.
- Step 3 method/record signatures and M1/M2/v3 policy keys are frozen in the current storage contract. No caller-built canonical payloads or reflection are used.

## Blockers

- Step 3 behavioral RED remains pending until the frozen production types and policy fixture are present. The observed compile failure is not a behavioral assertion failure. Root owns the next build and any later test promotion.

## Exact next action

Wait for root's Step 3 implementation/build follow-up. If the seam changes, adjust only these test sources and preserve the existing strict historical v2 reader/publication coverage.

## Resume checks

- Re-read this file and `git status --short`.
- Confirm the frozen Step 3 API and current root build result before further edits.
- Preserve all unrelated changes in the shared checkout.

## Plan closeout destinations

- Durable decisions: `docs/modules/source-preparation/contracts-and-storage.md`.
- Remaining issues: owning source-preparation implementation plan/backlog.
- Verification and output references: source-preparation delivery record, after root runs the targeted tests.
