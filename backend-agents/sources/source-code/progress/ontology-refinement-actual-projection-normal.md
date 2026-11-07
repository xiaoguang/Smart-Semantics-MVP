# Progress: ontology refinement actual projection and normal provider

- Status: IN_PROGRESS
- Agent role: T06 actual projection and normal-speed Codex process seam
- Model: Terra/xhigh
- Started: 2026-10-23
- Last updated: 2026-10-23
- Scope: `OntologyReadingProjection`, `CodexSubscriptionStructuredProvider`,
  `ProcessCodexSubscriptionCommand`, and the assigned T06 reading-view documentation only
- Owning plan: `docs/plans/evidence-ontology-two-layer-implementation.md` (T06)
- Approved inputs: The frozen direct fixtures and root-provided RED receipts; no model or other
  generative content is planned
- Current branch/worktree: Shared dirty worktree; unrelated changes are preserved

## Completed

- Read the source-agent instructions, approved two-layer plan, current direct tests/fixtures,
  existing projection/provider implementations, and the root coordination inbox.
- Confirmed the root owns all compilation and serial test execution for this task.
- Added explicit typed-child handling: root `objects[]` entries with `kind: DOCUMENT` project as
  documents, and `kind: DETAIL_LINE` entries join the exact registered document content without
  becoming independent objects. The existing `detailLines[]` input remains supported.
- Kept a valid line relationship active without a literal `role`, while retaining that field when
  it is supplied and preserving exact line/original endpoints.
- Added `forRefinementMaterials(CodexSubscriptionProfile)`. It selects the existing
  provided-materials process restrictions and adds only `service_tier=default` plus disabled
  `fast_mode`; default and existing provided-materials construction remain unchanged.
- Updated the assigned candidate-graph facts with the actual typed-layout and missing-role limits.

## Current state

- The requested code and current-fact updates are complete. No build, test, customer execution,
  live model call, or commit was run by this worker.
- Root must compile the three owned production classes and serially run the named provider and
  projection contracts before integration is considered verified.

## Changed files

- `progress/ontology-refinement-actual-projection-normal.md` — this task handoff.
- `src/main/java/org/sourceanalysis/app/analysis/knowledge/OntologyReadingProjection.java` —
  explicit typed document/detail indexing and role-optional valid line edges.
- `src/main/java/org/sourceanalysis/app/adapter/provider/CodexSubscriptionStructuredProvider.java`
  — public refinement-materials factory.
- `src/main/java/org/sourceanalysis/app/adapter/provider/ProcessCodexSubscriptionCommand.java` —
  finite normal-refinement command flag and exact normal-speed argv additions.
- `docs/modules/evidence-ontology/candidate-graph-view.md` — current T06 projection facts.

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| Tests/builds | Not run | Root owns serial verification. |

## Decisions

- Explicit `kind` and registered parent fields alone will determine document/detail layout; no
  business names, IDs, SQL, or view-role inference will be introduced.
- The new factory will add only normal-speed arguments to the existing provided-materials process
  route; default and provided-materials factories keep their established arguments.

## Blockers

- None. Root-owned verification remains pending after the implementation update.

## Exact next action

- Root: compile the two provider classes plus the projection and serially run the existing direct
  provider boundary, normal-provider test, five synthetic projection tests, and three actual
  projection tests. Preserve the prior RED receipts; do not treat this task as verified until
  those checks have their own results.

## Resume checks

- Read the root coordination inbox before every edit, verification boundary, and final handoff.
- Preserve unrelated dirty-worktree changes.

## Plan closeout destinations

- Durable decisions: `docs/modules/evidence-ontology/candidate-graph-view.md`.
- Remaining issues: Formal typed wrapper, publication, renderer wiring, and root serial
  verification remain outside this task.
- Verification and output references: Root-owned direct provider/projection receipts.
