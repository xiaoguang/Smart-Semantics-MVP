# Progress: P02 formal use materials implementation

- Status: IN_PROGRESS — P02A fidelity corrections await root-owned compilation and targeted verification.
- Agent role: Production implementer
- Model: gpt-5.6-terra/xhigh
- Started: 2026-10-18
- Last updated: 2026-10-18
- Scope: P02A only — the existing preparation seam and its package-private use-material
  preparer. This correction changes only `OntologyUseMaterialPreparer.java` plus this handoff.
- Owning plan: P02 formal use material preparation
- Approved inputs: frozen P02 behavior test; current source-first input contract; existing
  frozen Step05 corpus and source-support primitives.
- Current branch/worktree: existing dirty worktree preserved; only the files named in scope
  will be modified by this task.

## Completed

- Read the source-scoped instructions, current P02 handoff, input contract §§8.1/8.3, the two
  directly relevant test classes, and the root-provided RED receipts. No model, network, scanner,
  customer execution, build, compilation, or test command was run.
- Applied only the confirmed fidelity corrections in `OntologyUseMaterialPreparer`:
  request-root membership now resolves before an independent page operation; DIRECT_CALL source
  units require one exact path/kind/start/length match; no first-unit/all-unit fallback remains;
  recovered full files have full-file locators while original saved ranges remain in the original
  entry mapping.
- Made hydrated persistence consume material-view resources, statements, bindings and XML closure
  even when original persistence is absent. Hydrated Java/mapper additions are separately
  receipted, retain `CANDIDATE`, and do not create original-inventory rows.
- Added entry ownership and original-reference links to private inventory, membership and source
  selection records. Required body gaps, unresolved membership and XML closure gaps now carry a
  preparation impact rather than silently leaving the result READY; generic hydrator notes remain
  explicitly non-blocking.

## Current state

- This correction has not been compiled or tested by this author. Root must first compile the
  scoped production classes, then run the specified six existing and four fidelity methods.
- It intentionally leaves legacy `project()` behavior, Node source projection, generalized
  frontend parsing, XML write classification, task assembly, and P03 untouched.

## Changed files

- `progress/ontology-use-p02-implementation.md` (this handoff)
- `src/main/java/org/sourceanalysis/app/analysis/interpretation/ontology/OntologyUseMaterialPreparer.java`

The previously scoped projector, source-support and immutable-material files are preserved without
additional changes in this correction.

## Verification

| Check | Result | Key output |
| --- | --- | --- |
| Root's prior material-first run | RED | Six direct methods compiled: five passed; independent selection emitted three `PAGE_OPERATION`s instead of one. |
| Root's prior fidelity run | RED | Four reviewed regressions compiled and failed for full-file ranges, exact source reference ownership, hydrated XML consumption, and missing-include state. |
| This correction | Not run by scope | Root owns targeted Java 17 compilation and the directly relevant ten methods. |

## Decisions

- Use the existing verified-source reader, directed hydrator and XML closure only; no parser,
  dataflow engine, runtime, task assembler, filename heuristic, or source scan was added.
- Keep full verified-file body and locator ranges separate from the saved original-unit range;
  full recovery never inherits snippet coordinates.
- `MISSING_REQUIRED_SOURCE`, `INVALID_SOURCE_SHA` and `PARTIAL_INDEX` now reflect their actual
  affected source/membership/closure condition. A hydration note without a missing source or
  unresolved membership remains a recorded non-blocking note.
- Existing legacy `project` methods and wire behavior are unchanged.

## Unsupported states

- Ambiguous or unknown frontend source references remain unbound with an explicit gap; they are
  not guessed from filenames, labels, `#default`, a prefix, a substring, the first root, or all
  frontend units.
- Hydrator additions remain candidate material. This correction does not establish runtime
  dispatch, Java call resolution, XML write semantics, or a complete dependency graph.

## Exact next action

- Root should compile the four scoped P02 production classes, then run only the six existing
  `OntologyUseMaterialPreparationTest` methods, the four named fidelity regressions in
  `OntologyUseMaterialPreparationTest` and `OntologyDirectedHydrationTest`, and the already
  scoped legacy `project()` guards. Report any compiler or assertion finding before changing
  scope.

## Resume checks

- Inspect only the scoped files and frozen P02 tests/receipts. This author must not run Maven,
  tests, builds, or customer tools.

## Plan closeout destinations

- Durable decisions: P02 formal source-first contract and its future P03 owner.
- Remaining issues: Node projection, XML machine-write classification and P03 task assembly are
  intentionally deferred.
- Verification and output references: root-owned P02 targeted compilation/Surefire receipt; do
  not claim GREEN until that receipt exists.
