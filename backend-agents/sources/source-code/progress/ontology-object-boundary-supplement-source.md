# Progress: object boundary experiment supplemental source units

- Status: COMPLETE
- Agent role: frozen-source extraction and independent source check only
- Model: inherited parent model
- Started: 2026-11-02
- Last updated: 2026-11-02
- Scope: up to eight additional real units from the same snapshot; no model/Java execution, production edits or business after-image
- Owning plan: docs/plans/evidence-ontology-object-boundary-thin-experiment-validation.md
- Approved inputs: existing W/materials/sources.json and its exact prepared-source-archive manifest/blobs
- Current branch/worktree: existing source-code worktree; unrelated changes preserved

## Completed

- Confirmed the actual income page is ItemInModal.vue, with billMain.type set to income; MoneyInModal.vue is the receipt page.
- Located MaterialService, MaterialExtendService, generated MaterialExtendMapper, supplemental MaterialExtendMapperEx and Depot entity in the exact approved manifest.
- Checked the serial source comment and SQL: the term translated as redemption is present in a comment, while the implementation restores the serial sold flag; no financial redemption inference follows.
- Extracted eight original-newline-preserving units S37–S44 from six verified files; source text totals 25,308 bytes.
- Wrote supplemental-sources.json and supplemental-source-check.json; physical file, line range and body hashes are checked against the same snapshot.

## Current state

- The parent can use the additional units for the authorized local correction; scopeRefs match the existing finance/stock material convention.
- No classification or parent answer was written into source material or the evidence-only findings report.

## Changed files

- This progress file.
- W/materials/supplemental-sources.json.
- W/materials/supplemental-source-check.json.

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| Read approved manifest entries and blobs | PASS | Selected file SHA values match the immutable archive |
| Review current S13/S18/S27/S29/S30 | READ | Receipt/income scope, stored price field and serial cancellation boundaries separated |
| Eight contiguous UTF-8 ranges | PASS | Original newline bytes and complete selected methods/SQL elements verified |
| Existing sources.json preservation | PASS | Exact before/after SHA retained; original requests not modified |

## Decisions

- Do not modify existing sources, original requests or model responses.
- Supply complete relevant methods/SQL elements using verified contiguous literal ranges; no new parser or framework.
- Keep source findings separate from any accepted model after-image.

## Blockers

- None in the limited source-extraction scope. Model classification, local correction and adoption remain the parent's responsibility.

## Exact next action

- Parent: select the relevant additional units in the next authorized request, preserving original requests and avoiding a supplied business after-image.

## Resume checks

- Recheck source archive identity and ensure existing sources/requests remain byte-identical.

## Plan closeout destinations

- Durable decisions: experiment design.
- Remaining issues: actual source or claim gaps only.
- Verification and output references: W/materials/supplemental-sources.json and supplemental-source-check.json.
