# Progress: ontology-use-p02-projection-implementation

- Status: HANDOFF_READY (compile compatibility repair applied; Root owns verification)
- Agent role: Production implementation author (P02B finite source projection)
- Model: gpt-5.6-terra / xhigh
- Started: 2026-10-18
- Last updated: 2026-10-18
- Scope: Only the Node frontend syntax adapter, its root helper projection operation, the new projection value type, and this handoff.
- Owning plan: docs/plans/evidence-ontology-use-first-implementation.md (P02B)
- Approved inputs: Frozen P02 projection contract in source-first-input-contract.md §§8.3–8.4; the two supplied direct tests; logged-in ChatGPT authorization is not used because this task has no model invocation.
- Current branch/worktree: Existing shared dirty worktree; target implementation files were clean before this task.

## Completed

- Read the source-scoped instructions, template, frozen contract, and both frozen direct tests.
- Confirmed the supplied RED baseline: absent `FrontendSourceProjection` API and helper rejection of the new request.
- Added the immutable finite projection DTO and `NodeFrontendSyntaxTool.project` path.
- Added Java pre-spawn verified-slice, UTF-16, SHA, duplicate-body, request-size, closed-response, scalar, and span-partition validation.
- Added the helper's closed `PROJECT_SOURCE` protocol using `vue-eslint-parser`, with AST-proven Vue style/static-decoration moves and finite same-owner scalar extraction.
- Repaired the P02B Java 17/Jackson 2.21.4 compilation incompatibility in `exactObject`: both `ObjectNode.propertyNames()` calls now use the available `fieldNames()` API. The exact expected-key set, empty-object rejection, unknown-key rejection, and required-field checks are unchanged.

## Current state

- Implementation handoff is ready after the narrow compile repair. The legacy `scan` request/response handling remains on its existing branch; Root owns direct test execution and serial verification.

## Changed files

- `src/main/java/org/sourceanalysis/app/analysis/discovery/frontend/FrontendSourceProjection.java`
- `src/main/java/org/sourceanalysis/app/analysis/discovery/frontend/NodeFrontendSyntaxTool.java`
- `tools/frontend-syntax-helper/main.cjs`
- `progress/ontology-use-p02-projection-implementation.md`

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| `git diff --check` (modified tracked owned files) | Passed | No whitespace errors. |
| Main compilation and frozen tests | Not run by this agent | User reserved build/test execution and serial verification for Root. The reported two-error compilation receipt was `.workspace/ontology-use-implementation-20261018/verification/p02-projection-main-compile.log`; this repair has not been recompiled here. |

## Decisions

- Reuse `vue-eslint-parser` and the existing process timeout/stdout/stderr path.
- No LLM, network, scan, customer-code execution, dependency change, or new parsing framework is planned.
- Unsupported/unparseable source retains the entire exact body and reports program-side metadata; no unsupported construct removes source text.

## Blockers

- None.

## Exact next action

- Root reruns the scoped Java compilation and then the two frozen direct tests/serial verification. No GREEN claim is made by this handoff.

## Resume checks

- Recheck only the two owned-file diffs before any follow-up; do not modify root-owned tests or run verification commands.

## Plan closeout destinations

- Durable decisions: source-first input contract §§8.3–8.4.
- Remaining issues: Root-owned scoped compilation, direct test, and serial verification execution; no GREEN claim is made here.
- Verification and output references: Root's prior compiler receipt is `.workspace/ontology-use-implementation-20261018/verification/p02-projection-main-compile.log`; this handoff records no post-repair build or test execution.
