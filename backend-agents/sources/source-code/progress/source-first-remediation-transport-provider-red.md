# Progress: source-first-remediation-transport-provider-red

- Status: COMPLETE — bounded RED contracts authored; runtime verification intentionally not run.
- Agent role: Luna / xhigh test author.
- Model: Luna / xhigh.
- Started: 2026-10-17
- Last updated: 2026-10-17
- Scope: approved R2 transport completion tests and one explicitly authorized compressed full E116 variant; no implementation.
- Owning plan: `docs/plans/evidence-ontology-source-first-remediation.md`
- Approved inputs: frozen `prepared-06/E116` reading packet and response Schema, existing adapter helpers, current process-boundary/provider failure contracts, and the user-authorized local scripted-process cases.
- Current branch/worktree: existing dirty source-code worktree; unrelated changes preserved.

## Completed

- Added exactly two Python unittest methods for private `row_transport.encode_packet` and `decode_packet`.
- Added exactly four JUnit5 tests in `adapter.provider` using only fake scripts under `@TempDir`.
- Added a lock recording the new hashes, all existing 61 direct Python test methods across their seven files, and protected adapter/provider production hashes.

## Current state

The Python RED contract requires only `sourceUnits`, `uses`, and `contextLinks` to use exact `LOSSLESS_GROUPED_ROWS` tables with readable `rowPrefixColumns=["ordinal"]`; all other packet content and the saved response Schema remain byte/conservation guarded. It covers full prepared E116 conservation, legacy-array decoding, malformed-table rejection, and existing validator membership continuity.

The Java RED contract covers pre-start rejection above 1,048,576 Java UTF-16 units including a surrogate pair, exact-limit acceptance plus legacy oversized acceptance, bounded private diagnostic prefix/tail capture, generic public `UNKNOWN`, and byte-exact precedence of a real partial response over logs.

## Changed files

- `.workspace/source-first-remediation-20261017/test_row_transport.py`
- `src/test/java/org/sourceanalysis/app/adapter/provider/OntologyProvidedMaterialsProcessBoundaryTest.java`
- `.workspace/source-first-remediation-20261017/transport-provider-test-lock.json`
- `progress/source-first-remediation-transport-provider-red.md`

No existing adapter, production Java, existing test, or durable documentation was modified; no prepared input, raw answer, fixture, model, subagent, network, source, JDT, customer build, compilation, or test execution was performed.

## Verification

| Check | Result | Key output |
| --- | --- | --- |
| Static contract inspection | PASS | Python has 2 `test_` methods; Java has 4 `@Test` methods; no helper test framework or live command path |
| Runtime tests and compilation | NOT RUN | Explicit user instruction; root owns serial targeted execution |
| Hash lock | RECORDED | New artifacts, seven pre-existing Python test files/61 methods, frozen E116 inputs, adapter, and provider production files are recorded |

## Decisions

- The existing `StructuredModelProviderFailure` accessors `requestStarted()`, `requestEnded()`, and `rawResponse()` are used; no public interface is changed.
- Input-boundary rejection uses the existing `UNKNOWN` failure classification and only checks that the request was not started and public text contains no prompt/source material.
- The private diagnostic test requires both stream prefixes and tail tokens while allowing the implementation's bounded layout; it does not require a terminal stderr string in public output.
- The Python test dynamically loads the missing private module so absence is an assertion-level RED rather than an import error, and imports only helper functions from the existing adapter test module.

## Blockers

Root must run the targeted Python and Java tests serially after the implementation owner supplies the bounded production changes. Any implementation contract change requires a new review before test edits.

## Exact next action

Hand off the four new artifacts and lock to root; do not run tests or compilation in this task.

## Resume checks

Read this progress file and the lock, verify the four new paths are the only task-owned additions, and compare protected hashes before any root verification.

## Plan closeout destinations

- Durable decisions: source-first remediation plan/module record.
- Remaining issues: root's targeted RED/GREEN verification receipt.
- Verification and output references: `transport-provider-test-lock.json` and the two new test files.
