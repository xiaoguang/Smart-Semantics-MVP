# Progress: P03 GENERAL_LINK and P10 proposal-guard tests

- Status: COMPLETE (test authoring handoff; root verification pending)
- Agent role: Luna/xhigh Fast, tests only
- Model: gpt-5.6-luna / xhigh
- Started: 2026-10-18
- Last updated: 2026-10-18
- Scope: Add direct P03 GENERAL_LINK planner/request coverage and P10
  correction-evidence guard coverage using existing frozen fixtures. No
  production edits, builds, test execution, network, models, or customer tools.
- Owning plan: `docs/plans/evidence-ontology-use-first-implementation.md`
- Approved inputs: root coordination inbox, source-scoped AGENTS.md,
  `docs/modules/evidence-ontology/source-first-input-contract.md` §8.2,
  `docs/modules/evidence-ontology/source-first-response-contract.md` §12,
  existing P03/P05/P09/P10 fixtures and prior test handoffs.
- Current branch/worktree: shared dirty worktree; preserve unrelated changes.

## Completed

- Read the coordination inbox before planning and before each owned edit;
  followed the released P03 lease and the later instruction to hold the handed-off
  P10 source.
- Read the source-scoped instructions and the authoritative GENERAL_LINK and
  P10 response contracts.
- Located the existing P03 planner/P05 request/P10 direct test seams and their
  actual projection/P09 fixture helpers.
- Added two P03 planner cases over the existing actual projection helper:
  exact page-path pair expansion with explicit left/right uses, two LOCAL
  prerequisites, related computation closure, and a mixed page/backend parent
  retaining one `UNRESOLVED_USE_PAIR` gap without a binding child.
- Folded finite malformed-material assertions into the mixed P03 case for a
  foreign link endpoint, foreign source-map entry, and wrong page identity.
  These fail closed as `IllegalArgumentException` expectations and do not add a
  shared negative-test harness.
- Added one P05 request/response case preserving a typed GENERAL_LINK `NO_LINK`
  assessment with `NOT_APPLICABLE` direction and no source-selection fallback.
- Added two P10 direct cases through the actual P09 scripted scenario: a
  nonempty quote absent from the declared source and a captured quote/source
  pair supplied by another task. Both accept the revision decision and require
  quarantine with no derived contribution; the existing valid-quote acceptance
  case remains unchanged.

## Current state

- P03 General, P05 typed NO_LINK, and P10 correction-evidence test authoring is
  complete and handed off for root-owned serial verification.
- The P10 source file is an existing untracked worktree test surface; no
  production source, shared contract, or fixture framework was changed.

## Changed files

- This progress handoff only.
- `src/test/java/org/sourceanalysis/app/analysis/interpretation/ontology/OntologyUseTaskPlannerTest.java`
- `src/test/java/org/sourceanalysis/app/analysis/interpretation/ontology/OntologyUseRequestFactoryTest.java`
- `src/test/java/org/sourceanalysis/app/analysis/interpretation/ontology/OntologyCatalogConsumerP10Test.java`

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| Inbox read | PASS | Root released the P03 RED lease and requested independent P10 bad-evidence tests; no heavy verification. |
| Guidance/contract inspection | PASS | GENERAL_LINK §8.2 and response §12 read |
| P03 test authoring | COMPLETE | Two direct tests added; root owns execution |
| P05 test authoring | COMPLETE | Typed NO_LINK case added; root owns execution |
| P10 test authoring | COMPLETE | Two bad-evidence proposal regressions added; root owns execution |
| Tests/builds | NOT RUN | Explicitly prohibited by assigned brief |

## Decisions

- Keep the old unique-backend pair fixture unchanged and add native page-pair
  cases around the existing actual projection helpers.
- Assert named `UNRESOLVED_USE_PAIR` coverage for unmatched uses rather than
  accepting an empty successful task.
- Add P10 non-entity correction cases with nonempty but undeclared/wrong-source
  quotes and assert quarantine/no derived contribution; retain the real-quote
  accepted case.
- Do not add a positive P10 program-metric consumer claim when the neutral C
  fixture has no real quantity output.
- P03 exact-page and mixed-scope cases use the existing actual projection
  helper and source-map membership; they do not introduce a new fixture route.

## Blockers

- Root owns serial production compilation and verification after test handoff.

## Exact next action

- Root should run the focused P03/P05/P10 selectors against the corrected
  production path and record the RED/GREEN receipts; no execution was performed
  in this tests-only handoff. The newly observed native-preparation guard is
  outside this role and remains with root's separately assigned work.

## Resume checks

- Re-read the coordination inbox, inspect `git diff` for owned test/progress
  files, and do not run builds/tests.

## Plan closeout destinations

- Durable decisions: applicable evidence-ontology input/response contracts.
- Remaining issues: root-owned implementation and serial verification receipts.
- Verification and output references: this progress file and root handoff.
