# Progress: ontology-use-p02-p05-oracle-corrections-native-comparison

- Status: COMPLETE
- Agent role: Fast Luna test author
- Model: gpt-5.6-luna / xhigh
- Started: 2026-10-18
- Last updated: 2026-10-18
- Scope: Three authorized P02/P05 fixture-oracle corrections and one separate
  P05 no-saved-JAVA_CALL computation-navigation regression. Tests and this
  progress handoff only; no production, P06, build, compilation, test,
  analysis, source reread, model, or business-call changes.
- Owning plan: `docs/plans/evidence-ontology-use-first-implementation.md`
- Approved inputs: `AGENTS.md`, the root coordination inbox, the stable
  join-v4 XML receipts, the assigned dispatch brief, and the existing neutral
  ontology fixtures/tests.
- Current branch/worktree: shared dirty worktree preserved; unrelated changes
  remain untouched.

## Completed

- Read the repository and source-scoped instructions, the assigned brief, the
  stable join-v4 receipts, and the current inbox.
- Confirmed the inbox has no conflict with the requested test-only scope. Its
  added mechanical-negative guidance is recorded in the native regression
  contract below and is not claimed verified here.

## Current state

- The four requested source changes are authored in the two named ontology
  test classes. The P05 regression clones the existing raw corpus entry into a
  new local corpus and does not mutate the shared fixture.
- The opaque native support catalog now gives the method the exact saved
  declaration range while retaining the enclosing full type range.
- Forged-source checks identify exactly one appended task by absence from the
  original task-ref set; the positive GENERAL_LINK test binds the peer/third
  backend-only pair, and the negative case supplies three technical locals.
- The separate no-saved-JAVA_CALL regression retains `readState` as a generic
  lexical comparison candidate, excludes `assignOnly` and the Javadoc/string
  false-arithmetic method, preserves full source context, and forbids a
  manufactured caller-to-mapper edge.
- Root owns all compilation and focused execution. No verification command has
  been run by this task.

## Changed files

- `src/test/java/org/sourceanalysis/app/analysis/interpretation/ontology/OntologyUseMaterialPreparationTest.java`
- `src/test/java/org/sourceanalysis/app/analysis/interpretation/ontology/OntologyUseRequestFactoryTest.java`
- `progress/ontology-use-p02-p05-oracle-corrections-native-comparison.md`

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| Read-only inspection | PASS | Read instructions, inbox, brief, stable join-v4 receipts, and relevant test/fixture/production seams. |
| Compilation / tests / Maven / build | NOT RUN | Explicitly forbidden; root owns heavy verification. |
| Source analysis / native reread / business call / model / network | NOT RUN | None used. |

## Decisions

- The opaque native catalog method uses the exact saved declaration range;
  the enclosing type retains the full Java range and the canonical declaring
  type remains unchanged.
- Forged-source assertions select the one appended task whose taskRef was not
  present in the original manifest; all five mutations remain.
- The positive GENERAL_LINK case selects the peer/third backend-only pair
  with exactly two LOCAL prerequisites. A separate many-technical-local case
  must reject with `GENERAL_LINK_PAIR_AMBIGUOUS` rather than choose a first
  local or form a cross-product.
- The separate P05 regression removes saved Java calls from a cloned raw
  computation-navigation entry. It requires generic lexical comparison
  candidates and full source retention without manufacturing a confirmed edge.
  The cloned source also contains a no-arithmetic method with JavaDoc `@return`
  and a string literal containing `return count * 2`; both remain context and
  are not method candidates. This inbox-requested negative is deferred to root
  verification and is not claimed tested here.
- No generative model or product-content generation is planned: none.

## Blockers

- None for the authorized test edits.
- Root-owned compilation and focused verification remain pending.

## Exact next action

Root should compile and run only the directly relevant focused selectors,
recording any production RED from the comparison/Javadoc/string regression.
No GREEN/RED result is claimed by this task.

## Resume checks

- Re-read the root inbox before each further edit, before any verification
  command, and before final handoff.
- Confirm no production, P06, shared-fixture, or unrelated test path changed.
- Do not claim GREEN/RED or execute compilation/tests in this task.

## Plan closeout destinations

- Durable decisions: this progress handoff and the named test methods.
- Remaining issues: root-owned compile/focused verification and any actual
  production result exposed by the new regression.
- Verification and output references: root stable join-v4 receipts plus the
  later root-owned verification artifacts.
