# Progress: ontology-use-p02-xml-final-tests

- Status: COMPLETE
- Agent role: TEST author
- Model: Luna/xhigh
- Started: 2026-10-18
- Last updated: 2026-10-18
- Scope: Correct the P02 XML write-binding oracle and add actual prepareUses diamond-closure and real-cycle regressions.
- Owning plan: P02 XML oracle correction and diamond closure regression
- Approved inputs: Existing frozen neutral XML fixtures, current source/test classes, and root-provided verification classpath; no source capture, scan, network, model, production, or full-suite work.
- Current branch/worktree: Existing shared dirty worktree; preserve unrelated changes.

## Completed

- Read the source-scoped instructions and confirmed the native-reader reservation marker is present at task start.
- Located the six XML write tests, the seventeen material-preparation tests, existing neutral XML dependency fixtures, and the private preparation-gap representation.

## Current state

- The XML oracle incorrectly applies `hasSize(1)` to two raw per-entry binding rows when checking one distinct statement reference.
- The closure implementation uses one global seen set; a diamond where branch `b` includes shared `a` is expected to expose the false cycle gap.
- The XML oracle now retains two raw rows and asserts one distinct statement reference per entry; global two-statement references, four total rows, four entry-owned keys, and two deduplicated bodies remain asserted.
- Added actual `prepareUses` diamond and recursive-cycle tests; the diamond requires three persistence roots/bodies, one shared `a` body, and no cycle gap, while the true cycle checks the exact gap diagnostic fields.
- The final marker check still found the reservation marker present, so no compile or test command was run.

## Changed files

- progress/ontology-use-p02-xml-final-tests.md
- src/test/java/org/sourceanalysis/app/analysis/interpretation/ontology/OntologyXmlWriteBindingTest.java
- src/test/java/org/sourceanalysis/app/analysis/interpretation/ontology/OntologyUseMaterialPreparationTest.java

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| Marker check at task start | PRESENT | `verification/heavy-native-reserved`; no compile/test run permitted yet. |
| Marker check before verification | PRESENT | Per task instruction, stopped without compilation or Surefire verification. |

## Decisions

- Change only the oracle assertion: retain raw binding rows, global statement-reference rows, total rows, entry-owned keys, and body deduplication while asserting one distinct statement reference per entry.
- Add two actual `prepareUses` fixture tests in the existing material test: valid diamond has root/branch/shared bodies once and no cycle diagnostic; real `a -> b -> a` retains a cycle diagnostic with its exact statement subject and detail.
- Use structured `technicalGaps` rows (`code`, `subjectRef`, `detail`) for the real-cycle proof rather than a string-only summary assertion.
- Generative model use: none.

## Blockers

- The native-reader reservation marker is present. Do not wait or remove it; recheck once immediately before verification.

## Exact next action

- Root may remove the reservation marker under its own process and run the requested two-class compile plus exact Surefire selectors; this task did not wait or run them while the marker remained present.

## Resume checks

- Confirm only the two named test files, this handoff, and explicitly requested verification artifacts changed.
- Never edit production, docs, models, fixtures outside the two test classes, another agent's tests, or the marker.

## Plan closeout destinations

- Durable decisions: This handoff records the bounded oracle and closure-test contract.
- Remaining issues: The diamond regression is expected to remain RED until the owning production agent fixes closure traversal; the true-cycle regression and the six existing XML tests are the required green baseline once verified.
- Verification and output references: `verification/p02-xml-final-tests-*` when marker-gated verification is allowed.
