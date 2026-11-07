# Progress: ontology-boundary-materials-execution

- Status: IN_PROGRESS_G1_PROJECTION
- Agent role: G0 material preparation
- Model: GPT-6 Sol
- Started: 2026-11-02
- Last updated: 2026-11-02
- Scope: Read saved catalog, original responses and frozen source; write only new experiment materials.
- Owning plan: docs/plans/evidence-ontology-object-boundary-thin-experiment-validation.md
- Approved inputs: v25 formal reading, saved semantic seed and model responses, snapshot:528e8d prepared source archive.
- Current branch/worktree: shared workspace; preserve pre-existing changes.

## Completed

- Read design and validation plan; checked worktree status.
- Saved three experiment material files under `.workspace/ontology-object-boundary-reading-experiment-20261102/materials/`.
- Verified 19 frozen source blobs against snapshot SHA-256 and extracted 36 contiguous source units (166,251 UTF-8 bytes of source body), including procurement main and line insert/update Mapper statements.
- Preserved 19 current formal object definitions, 40 related catalogue relation claims, and exact historical import pointers; answer-bearing old kind, parent and display fields remain in `excludedPriorClaims`.
- Decoded and hashed both exact `17c44f...` procurement raw responses (27,842 bytes total); recorded that they directly name three distinct heads, not all six procurement scope objects.
- Recorded finance and stock historical first-raw gaps as `SOURCE_CONTEXT_UNAVAILABLE`; indexed nine current protected records by identity without relabeling them as accepted answers.
- Added isolated `project.mjs` and `render.mjs` in the new experiment workspace. They require explicit accepted review positions before producing a projected-data copy and HTML copy.
- Removed an overstrict boundary-enum gate from NEST: accepted same-scope PART_OF plus accepted NEST display evidence controls folding, including an independently identified component.
- Audited decision facets: explicit whole-object, whole-field or array-item pointers are copied separately; a nonzero accepted array index no longer brings in earlier unaccepted items.
- Added Chinese labels with expandable raw enum values and source-backed RELATED_PANEL navigation in the isolated HTML addon; the formal catalogue's main-object roles remain unchanged.

## Current state

- G0 material preparation complete. G1 projection implementation is syntax-checked but has not been run because the root reviewer has not yet saved `review/decisions.json`.

## Changed files

- progress/ontology-boundary-materials-execution.md
- `.workspace/ontology-object-boundary-reading-experiment-20261102/materials/sources.json`
- `.workspace/ontology-object-boundary-reading-experiment-20261102/materials/object-definitions.json`
- `.workspace/ontology-object-boundary-reading-experiment-20261102/materials/current-source-raw-index.json`
- `.workspace/ontology-object-boundary-reading-experiment-20261102/project.mjs`
- `.workspace/ontology-object-boundary-reading-experiment-20261102/render.mjs`

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| `git status --short` | Complete | Pre-existing changes preserved. |
| Frozen blob SHA-256 and source-unit body SHA-256 | Complete | 19 files and 36 units match stored hashes. |
| Procurement raw byte count and SHA-256 | Complete | Both decoded captures match recorded byte counts. |
| Object and relation inventory | Complete | 19 selected objects; 40 within-scope relation claims. |
| `node --check` on experiment project/render modules | Complete | Both parse without syntax errors. |
| `node project.mjs --self-check` | Complete | Accepted array item isolated from unaccepted siblings and fields; display-only NEST held; accepted PART_OF with independent boundary folds both edge endpoint positions; no accepted decision leaves graph unchanged. |
| Read-only attempt-3 comparison | Complete | Finance main-object reverse PART_OF survives. The earlier concern about “赎回” was withdrawn after directly confirming that frozen S27, SerialNumberService.java lines 162–166, uses that source term for serial-number sale-state reversal. |
| Formal HTML target graph inventory | Complete | Procurement and payment scenarios found by exact ID/title; stock has four target scopes and no dedicated scenario. |

## Decisions

- Historical seed is imported definition, not an authenticated raw answer.
- Do not place expected parent or reviewed grouping decisions in source materials.
- Only accepted response pointers may populate the experimental boundary layer. A graph NEST needs accepted same-scope PART_OF to the accepted display parent; the independent/dependent boundary enum does not decide composition by itself.
- Existing parent mapping is a projection baseline, not a model conclusion. Unaccepted or insufficient decisions retain the original graph.

## Blockers

- Historical finance and stock first-model raw answers remain unavailable in the bounded saved sources. The seed cannot replace them.

## Exact next action

- Confirm root review decision shape, then run the isolated projection against accepted positions and verify its conservation receipt and HTML copy.

## Resume checks

- Re-read design, current progress and experiment materials before editing.

## Plan closeout destinations

- Durable decisions: experiment design and validation plan.
- Remaining issues: experiment backlog.
- Verification and output references: experiment materials directory.
