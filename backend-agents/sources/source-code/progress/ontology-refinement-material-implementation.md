# Progress: Ontology refinement material implementation

- Status: IN_PROGRESS
- Agent role: T02 production implementation
- Model: Terra/xhigh, normal
- Started: 2026-10-23
- Last updated: 2026-10-23
- Scope: Add only the package-private continuous-block projection and QUOTE physical-location helpers in `OntologyRefinementMaterial`.
- Owning plan: `docs/plans/evidence-ontology-two-layer-implementation.md` (T02)
- Approved inputs: Frozen `bodyStore`/`sourceUnits` material and private source-map structures supplied to the existing reader boundary; no filesystem scan or Provider input.
- Current branch/worktree: Existing `codex/technical-analysis-cli-vue-deps` checkout; preserve unrelated pending work.

## Completed

- Read the T02 RED receipt, bounded direct test contract, frozen fixtures, source-first contracts, plan, source-scoped instructions, and root coordination inbox.
- Confirmed this scope has no model generation, Provider call, source scan, customer execution, external side effect, or build/test command.
- Implemented the package-private projection and quote-location helper. It preserves continuous block boundaries, performs only registered-source-map navigation, and keeps direct business text while omitting diagnostics/registration state.
- Corrected quote hints to compare the external registered `sourceRef#blockRef` form. Quote output now keeps projected and physical UTF-16 positions separately, with `startOffsetUtf16` as the absolute physical source position.
- Normalized the already saved actual source-map shape without I/O: explicit original bodies take priority, with body-origin and registered-locator text/range fallbacks only when they exist. Explicit source-range mappings remain authoritative and locators remain range-checked.

## Current state

- The source changes are ready for root-owned serial compilation and direct T02 test verification. The root is adding the actual-metadata fixture; no test, build, request construction, or Provider command ran in this assignment.

## Changed files

- `progress/ontology-refinement-material-implementation.md` (this handoff).
- `src/main/java/org/sourceanalysis/app/analysis/knowledge/OntologyRefinementMaterial.java` (continuous source-map projection and quote location).
- `docs/modules/evidence-ontology/source-first-input-contract.md` and `docs/modules/evidence-ontology/source-first-response-contract.md` (implemented boundary and location semantics).

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| Not run | Per assignment | Root owns serial compilation and direct JUnit verification. |

## Decisions

- Rows carry body/original-body identity, text, source navigation, role and exact use/selection references; request-level body de-duplication remains a later T05 responsibility.
- A quote result describes physical `path`/`sha256`/UTF-16 range and its source aliases. Only a registered `sourceRef#blockRef` hint can constrain aliases; arbitrary path-offset text does not.
- These helpers preserve declared source-map facts for downstream validation but do not independently open or verify original source bytes.
- For actual unchanged blocks, a locator/body-origin physical start plus the projected offset is the physical source start. This is not a scan or an inference from a path/digest.

## Blockers

- None.

## Exact next action

- Root: compile the current source and run the direct `OntologyRefinementMaterialTest` selector, including the new actual-metadata fixture when it is available.

## Resume checks

- Re-read the root coordination inbox before every edit, verification, and final handoff.
- Preserve all unrelated checkout changes and do not execute tests or builds.

## Plan closeout destinations

- Durable decisions: source-first input/response contract sections for the derived T01/T02 interfaces.
- Remaining issues: T05 request construction and all Provider work remain out of scope.
- Verification and output references: T02 RED receipt at `.workspace/ontology-two-layer-implementation-20261023/verification/t02-red-results.json`; root-owned selector `org.sourceanalysis.app.analysis.knowledge.OntologyRefinementMaterialTest`.
