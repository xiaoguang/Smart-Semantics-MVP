# Progress: source-preparation consumer admission RED

- Status: RED_TESTS_ADDED_NOT_RUN
- Scope: test-only Step 5 execution admission seam; no production edits and no Maven.
- Owning design: `docs/plans/source-preparation-implementation-plan.md` §5 and
  `docs/modules/source-preparation/contracts-and-storage.md` §7.
- Worktree: formal `backend-agents/sources/source-code/` directory; shared dirty
  checkout.

## Tests added

- Added `SourceAnalysisExecutionSourceBasisAdmissionTest` with two contracts on
  the `SourceAnalysisExecution` package-private admission seam:
  - A selected basis from one saved preparation publication differs from the
    actual basis independently reopened through `SourcePreparationReader` from
    another saved publication. The seam must reject with
    `SOURCE_BASIS_MISMATCH` after one actual reopen and before model Provider,
    Activity projector, or JDT initialization (all three counters remain zero).
  - An exact basis match runs each deferred consumer initializer once, in order,
    and returns the initialized values to the caller.
- The mismatch is based on complete prepared-source identity, including the
  saved publication reference; it does not infer expected identity from the
  consumed material.

## Verification

- Read the active Step 5 design, `SourceAnalysisExecutionFrozenSourceInputTest`,
  `BusinessProcessDiscoveryTest`, and the prepared-source publication/readers.
- Static inspection confirmed the existing `BusinessProcessDiscoveryTest`
  mismatch case calls a `DefaultBusinessProcessDiscovery` overload with two
  caller-supplied values; it does not cover `SourceAnalysisExecution` or fresh
  reopening of a saved upstream report.
- No Maven or test command was run, as assigned. The new tests are expected RED
  until `SourceAnalysisExecution.admitSelectedSourceBasis(...)` and its
  `AdmittedExecution` result seam are implemented and connected to the actual
  execution path.

## Remaining coverage

- A focused historical `inspect` CLI fixture proving old artifact inspection
  stays readable when the current source selection differs remains for a later
  integration pass; no synthetic shortcut was added here.
- Current implementation work still needs to connect the admission seam before
  every new Step05 material/Activity/Process consumer and verify the direct
  selectors without running a broad suite.
