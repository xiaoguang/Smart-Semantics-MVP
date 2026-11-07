# Progress: frontend address qualification in Step05 Markdown

- Status: COMPLETE
- Agent role: direct test author, Luna / xhigh
- Model: GPT-6 Luna / xhigh
- Started: 2026-09-27
- Last updated: 2026-09-27
- Scope: add one focused Step05 Markdown contract test that renders a selected frontend request's dynamic base-URL expression, static fallback, and route-only/address-unverified qualification; no production changes.
- Owning plan: [technical analysis CLI and Vue cleanup](../docs/plans/technical-analysis-cli-and-vue-cleanup-design.md)
- Approved inputs: source-code instructions, TDD guidance, and parent task assignment
- Current branch/worktree: `codex/technical-analysis-cli-vue-deps`, formal source-code checkout

## Completed

- Added a focused test through the real `DefaultCodeReadingMaterialBuilder` and `CodeReadingMaterialMarkdown.renderPacket` path. Its selected request has a dynamic base URL, a static fallback, and an exact route/method entry link.

## Current state

- The targeted selector compiled and ran exactly one test. It failed at the intended assertion: the rendered packet shows `path=/orders/list link=MATCHED_UNIQUE`, but omits the dynamic base-URL expression, static fallback, and route-only/address-unverified qualification.

## Changed files

- `src/test/java/org/sourceanalysis/app/analysis/material/CodeReadingMaterialFrontendV2Test.java`
- `progress/technical-frontend-address-qualified-markdown-red.md`

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| `mvn -Dmaven.repo.local=/private/tmp/source-analysis-technical-m2 -o -t .mvn/toolchains.local.xml -DskipITs '-Dtest=CodeReadingMaterialFrontendV2Test#rendersDynamicBaseUrlFallbackAndQualifiesLinkAsRouteOnly' test` | Expected RED; exit 1 | Tests run: 1, failures: 1, errors: 0, skipped: 0. Failure at `CodeReadingMaterialFrontendV2Test.java:150`: rendered Markdown did not contain the asserted baseURL expression, static fallback, or route-only/address-unverified qualification. Maven total 33.415 s. |

## Decisions

- Keep this as a consumer-visible Step05 Markdown assertion; do not evaluate JavaScript or infer the runtime value from the static fallback.
- Keep the route candidate and label it route/method-only with deployment address unverified; do not collapse a known route into an unresolved URL.

## Blockers

- No test/setup blocker. Production Markdown behavior remains for Terra to implement; this agent made no production edits.

## Exact next action

- Hand the named RED and exact assertion location back to the parent/Terra; stop without production edits or another build.

## Resume checks

- Re-read this progress record and inspect Git status before resuming.
- Do not modify production code, run a broad suite, or start another Maven build.

## Plan closeout destinations

- Durable contract: `docs/modules/technical-analysis/frontend-http-discovery.md`.
- Remaining implementation: Terra owns Markdown output and address qualification.
- Verification and output references: this progress record and parent-task handoff.
