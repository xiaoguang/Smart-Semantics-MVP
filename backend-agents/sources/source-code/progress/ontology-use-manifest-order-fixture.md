# Progress: ontology-use-manifest-order-fixture

- Status: COMPLETE
- Agent role: Assigned Luna test author, finite P09 fixture correction
- Model: gpt-5.6-luna / xhigh
- Started: 2026-10-19
- Last updated: 2026-10-19
- Scope: Correct only `OntologyUseManifestReadContractTest.java` and
  `OntologyUsePersistenceP09Test.java`, plus this handoff. No production,
  documentation, provider, model, child-agent, compile, test, or heavy work.
- Owning plan: `docs/plans/evidence-ontology-use-first-implementation.md` P09
- Approved inputs: root coordination inbox, scoped dispatch brief, existing
  p03/p03Scoped fixtures, and the existing canonical-storage seam.
- Current branch/worktree: Shared dirty worktree; unrelated changes preserved.

## Completed

- Confirmed the P09 consumer setup must pass the production
  `requireExactOriginalEntries` guard before the ObjectNode manifest-order
  mutation can be observed.
- Confirmed the source-map `originalEntries` shape is an array of `{entryId,
  originalEvidence}` objects and that p03Scoped has one immutable corpus entry.
- Preserved the existing prepared input, explicit source-span facts, and
  backend links; only copied exact entries from the newly constructed corpus
  into the rebased source map and rebound the organization-receipt root key.
- Added precondition checks, successful fresh-checkpoint reopen assertions, and
  count/integrity preservation assertions before installing the altered
  envelope.

## Current state

- The bounded test correction is complete; no RED/GREEN result is claimed.
- The default P09/P10 preparation path still uses the existing supplied
  materials rather than re-running or replacing material preparation.
- Generative product-content inventory: none.

## Changed files

- `src/test/java/org/sourceanalysis/app/analysis/interpretation/ontology/OntologyUsePersistenceP09Test.java`
- `src/test/java/org/sourceanalysis/app/analysis/interpretation/ontology/OntologyUseManifestReadContractTest.java`
  (no behavioral edit required in this correction; retained in assigned scope)
- `progress/ontology-use-manifest-order-fixture.md`

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| Read source-scoped AGENTS and root inbox | Complete | Inbox was `No updates yet`; source-specific restrictions read. |
| Read-only fixture/consumer inspection | Complete | Exact original-entry guard and fresh reader path traced. |
| Compile/tests/build/heavy/provider/model/customer execution | Not run | Explicitly prohibited and root-owned. |

## Decisions

- Do not weaken `requireExactOriginalEntries` or alter production behavior.
- Do not reprepare the supplied p03/p03Scoped materials; preserve their
  explicit test-boundary metadata and only repair the copied identity boundary.
- Do not manufacture unsupported multi-entry or multi-row fixture shapes.

## Blockers

- Root owns frozen-v4 compile and RED verification; this is not a blocker for
  the assigned test-authoring scope.

## Exact next action

- Handed off the two test files and this progress record to root; root should run
  the directly related frozen verification and classify any remaining failure
  only after the correct checkpoint reopen succeeds.

## Resume checks

- Read `.workspace/ontology-use-implementation-20261018/development/p09-manifest-order-test-fixture-review/root-inbox.md`
  before every edit, verification action, and final handoff.
- Do not run Maven, tests, builds, model/provider/customer/source-capture
  commands, or full suites.

## Plan closeout destinations

- Durable decisions: P09 manifest-order fixture correction.
- Remaining issues: root-owned implementation and frozen-v4 RED receipt.
- Verification and output references: this progress file and root’s receipt.
