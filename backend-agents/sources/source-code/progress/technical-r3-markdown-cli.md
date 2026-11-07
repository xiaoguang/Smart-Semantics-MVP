# Progress: technical-r3-markdown-cli

- Status: COMPLETE
- Agent role: production implementation
- Model: GPT-5
- Started: 2026-09-28
- Last updated: 2026-09-28
- Scope: Technical R3 Markdown artifact export only; preserve legacy artifact behavior.
- Owning plan: docs/plans/technical-analysis-cli-and-vue-cleanup-design.md
- Approved inputs: Existing saved R3 receipts and the typed CodeReadingMaterialReader.
- Current branch/worktree: shared source-code worktree

## Completed

- Confirmed the supplied R3 CLI selector is RED: it reaches technical configuration admission but rejects the requested artifact export as `TECHNICAL_CONFIGURATION_INVALID`.
- Added a configured-runtime-only Markdown branch. It accepts only `CODE_READING_MATERIALS_V2`, fresh-reopens the exact R3/R2/R1/R0 lineage using `CodeReadingMaterialReader`, applies the existing byte limit, and atomically creates the requested absolute output file.
- Updated the repository-run CLI guide to name the v2 key, R3-only export scope, exact saved-lineage reopen, and current v2 input contract.
- The named selector compiled the changed production code, but failed before its Markdown assertion in its R1 setup.
- After the test owner corrected that fixture-only mapper role, the named selector completed GREEN (1/1) and `git diff --check` passed; no further Maven run was started here.

## Current state

- Complete. The R3 Markdown selector reaches the production export and verifies its output while the fixture asserts no additional JDT or Node start.

## Changed files

- src/main/java/org/sourceanalysis/app/adapter/cli/TechnicalAnalysisConfiguredRuntime.java
- tools/repository-run/README.md
- progress/technical-r3-markdown-cli.md

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| `mvn -Dmaven.repo.local=/private/tmp/source-analysis-technical-m2 -o -t .mvn/toolchains.local.xml -DskipITs '-Dtest=TechnicalAnalysisSourceAdmissionTest#assembleMaterialsPublishesR3FromExactR0R1R2WithoutTools' test` | RED | First run: 1 test, 1 failure, 0 errors; the requested artifact form was rejected. |
| Same command after implementation | BLOCKED before Markdown | 1 test, 1 failure, 0 errors at R1 collect assertion. Test helper created mapper target role `MAPPER_METHOD`, then rejected by `EntryCodeContext.CallTarget`; no Markdown code executed. |
| Same named selector after fixture correction (Luna) | GREEN | 1 test, 0 failures, 0 errors; the R3 Markdown export succeeds without JDT or Node startup. |
| `git diff --check` (Luna) | GREEN | No whitespace errors. |

## Decisions

- Reopen only the already saved technical R3 publication through the typed reader; do not invoke JDT, Node, parsers, or any legacy business-artifact route.

## Blockers

- None.

## Exact next action

- Hand the narrow runtime/README change and verification evidence to the plan owner.

## Resume checks

- Re-run the named `TechnicalAnalysisSourceAdmissionTest` selector with the local JDK 17 toolchain.

## Plan closeout destinations

- Durable decisions: tools/repository-run/README.md and technical CLI/runtime design as needed.
- Remaining issues: real fixed-source technical acceptance remains outside this narrow CLI export task.
- Verification and output references: named R3 fixture selector and `git diff --check`.
