# Progress: ontology-use-p02-xml-line-endings

- Status: COMPLETE
- Agent role: Production implementation
- Model: Terra/xhigh task assignment
- Started: 2026-10-18
- Last updated: 2026-10-18
- Scope: Restore raw, continuous XML evidence for finite static write bindings whose DOM text normalized physical CRLF or lone-CR line endings.
- Owning plan: docs/plans/evidence-ontology-use-first-implementation.md
- Approved inputs: Existing finite machine-write contract and the root-provided 40-test corrected-boundary receipt; no source capture, model, network, or scan.
- Current branch/worktree: Existing shared dirty worktree; preserve all unrelated changes.

## Completed

- Read the source-scoped instructions, finite machine-write contract, current XML binding implementation, and existing regression fixture assertions.
- Confirmed the failure is at evidence location only: `root.getTextContent()` uses XML-normalized line endings while the selected source body retains raw CRLF.
- Added a private normalized-to-raw UTF-16 boundary map that changes only physical CRLF and lone CR to LF for unique context matching.
- Evidence quote and surrounding context are sliced only from the original raw source body after an exact raw token proof.

## Current state

- Implementation is complete; root owns the requested serial verification.

## Changed files

- progress/ontology-use-p02-xml-line-endings.md
- src/main/java/org/sourceanalysis/app/analysis/interpretation/ontology/OntologyXmlWriteBindings.java

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| No tests/builds/scans | Not run by task instruction | Root owns serial verification; existing three regression tests are already RED. |

## Decisions

- Match the unique DOM leaf context against raw source normalized only for CRLF and lone CR to LF, then take quote and surrounding context from the corresponding continuous raw offsets.
- Retain exact ambiguity rejection, token proof, static/dynamic guards, and the SQL-site column offset behavior.
- Do not add entity decoding, SQL analysis, a general XML parser, or broader unsupported-form coverage.
- A token crossing a normalized line ending still fails raw-token equality; this correction only restores leaf-token location where XML line-ending normalization caused the context mismatch.

## Blockers

- Root serial verification remains pending by explicit task instruction.

## Exact next action

- Root runs the existing three static-binding regressions and reports the result.

## Resume checks

- Inspect only the two scoped files and preserve the shared worktree changes.

## Plan closeout destinations

- Durable decisions: This narrow regression handoff records the physical line-ending limitation and correction.
- Remaining issues: Root must run the existing three static-binding regressions and report the result.
- Verification and output references: verification/use-boundaries-corrected-receipt.json and its associated log/XML artifacts.
