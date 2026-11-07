# Progress: technical frontend address-qualified markdown green

- Status: COMPLETE — renderer-only presentation fix and direct verification finished.
- Agent role: production implementation
- Model: gpt-5.6-terra / xhigh
- Started: 2026-09-27
- Scope: render already-persisted dynamic baseURL evidence and conservative route-only qualification in Step05 frontend request Markdown. Do not change discovery, R1 matching, configuration evaluation, or JavaScript interpretation.
- Approved RED: `CodeReadingMaterialFrontendV2Test#rendersDynamicBaseUrlFallbackAndQualifiesLinkAsRouteOnly` — 1 test, 1 behavioral failure because Markdown printed `MATCHED_UNIQUE` without the baseURL expression, fallback, or address-unverified qualification.

## Implemented shape

- `CodeReadingMaterialMarkdown.appendFrontendSelection` now emits non-null `baseUrlExpression` and `baseUrlStaticFallback` already carried by the selected request.
- A `MATCHED_UNIQUE` link is labelled as a route/method match only with deployment address unverified. This is presentation of existing semantics, not a new resolution outcome.
- The frontend discovery contract records the Markdown boundary: no configuration file evaluation and no runtime address claim.

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| `CodeReadingMaterialFrontendV2Test#rendersDynamicBaseUrlFallbackAndQualifiesLinkAsRouteOnly` (Luna) | RED | 1 test, 1 behavioral failure: Markdown emitted only `link=MATCHED_UNIQUE`. |
| Same selector after the renderer patch | GREEN | 1 test, 0 failures/errors/skips; Maven total 48.753 s. |
| `CodeReadingMaterialFrontendV2Test` | GREEN | 3 tests, 0 failures/errors/skips; Maven total 3.330 s. |
| `git diff --check` | GREEN | No whitespace errors. |

## Retained limitations

- This does not resolve a dynamic deployment address, evaluate a selected configuration file, or make `MATCHED_UNIQUE` a runtime-destination claim.
- `FrontendHttpDiscoverer.link` still performs its existing route/method comparison; configured `httpMappings` remain a separately documented, unimplemented address-resolution boundary.
