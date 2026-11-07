# Progress: P02 projection integration, preparation truthfulness, and diagnostic compression

- Status: IMPLEMENTED_AWAITING_ROOT_VERIFICATION
- Agent role: Production implementer
- Model: gpt-5.6-terra/xhigh
- Started: 2026-10-18
- Last updated: 2026-10-18
- Scope: Only P02's existing `OntologyReadingProjector.java`, `OntologyUseMaterialPreparer.java`, the bounded `Object.assign` initializer recognition in `tools/frontend-syntax-helper/main.cjs`, and this handoff. No P04 contract classes, tests, design documents, legacy `project()` wire, scan protocol, task planning, or P03/P05 wiring.
- Owning plan: Approved P00–P13, P02 projection integration follow-up.
- Approved inputs: `AGENTS.md`; `progress/TEMPLATE.md`; `docs/modules/evidence-ontology/source-first-input-contract.md` §§8.3–8.6; frozen P02 Java and Node contract tests; current P02 implementation and source-support primitives; root-provided actual RED receipts.
- Current branch/worktree: Existing dirty worktree preserved. Many unrelated user/other-agent changes were present before this task; only the scoped files above will be edited.

## Completed

- Read the required local instructions, progress template, formal input contract §§8.3–8.6, P02 handoffs, full frozen test classes, Node projection contract tests, and supplied RED facts.
- Confirmed this task invokes no generative model, network, scanner, customer execution, build, or test command.
- Added the public injected `OntologyReadingProjector(NodeFrontendSyntaxTool)` constructor while preserving the no-argument constructor and both legacy `project(...)` wires. `prepareUses` now runs the existing preparer/recovery path first, then only the injected path applies verified frontend source projection.
- Kept the six input fields unchanged. The injected path uses source-support-verified exact slices only, sends one body per helper invocation, keeps `JAVASCRIPT` in the model body store for Vue, and records unprojected/no-tool cases privately without claiming layout or literal readiness.
- Added private original-body retention, projection segments, literal navigation (file-relative spans plus actual unit/use/selection membership), projection unsupported results, and compact hydration state. Full Hydrator code/subject/detail rows remain private in `hydrationDiagnostics`; model input receives one source/use-scoped `PARTIAL_NAVIGATION` summary per affected entry.
- Made a same-basis absent candidate-request page a required `MISSING_REQUIRED_SOURCE` dependency while preserving its candidate page use and independent backend use.
- Replaced zero placeholders with canonical final-input bytes, bodyless organization metadata bytes, final unique retained/projected body bytes, and de-duplicated physical moved-span UTF-8 savings. Recovery bytes remain full recovered-file bytes.
- Extended only the finite helper initializer rule: an unshadowed direct `Object.assign(...)` declaration is an object-owner clue for same-owner direct scalar assignments. It neither evaluates arguments nor accepts factories, local `Object` shadowing, computed/compound assignment, or cross-owner variables.

## Current state

- Implementation is complete within the assigned files and awaits root-owned serial compile and selectors. No GREEN result is claimed by this author.

## Changed files

- `progress/ontology-use-p02-projection-integration-implementation.md` (this handoff)
- `src/main/java/org/sourceanalysis/app/analysis/interpretation/ontology/OntologyReadingProjector.java`
- `src/main/java/org/sourceanalysis/app/analysis/interpretation/ontology/OntologyUseMaterialPreparer.java`
- `tools/frontend-syntax-helper/main.cjs`

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| Build / compilation / Java tests / Node tests | Not run by scope | Root owns serial targeted verification. |
| `git diff --check` for the tracked helper/progress scope | PASS | No whitespace finding; source-code P02 classes are pre-existing untracked worktree files, so Git does not include them in a tracked diff. |

## Decisions

- Reuse the existing source-support reader and validated projection DTO/tool; no source scan, parser, interpreter, dataflow, scheduler, task assembler, or recovery framework will be introduced.
- Use canonical encoding only after the final projected input is assembled; retain full hydration/navigation diagnostics and exact original bodies program-side.
- The private `projectionSegments` use a single canonical segment sequence per projected body; distinct verified physical alternatives remain nested under that sequence so they cannot create a false cross-deletion quotation or a duplicate model body.

## Blockers

- `NodeFrontendSyntaxTool` exposes `project(...)` but no public actual helper/configuration identity accessor. The allowed-file boundary excludes changing that adapter. This implementation records only whether its injected projector was applied; it does not claim a frozen helper-recipe/configuration digest. Bind that exact recipe only through a separately authorized adapter/P05 seam.
- Existing old Node page-context fixture-path failures are unrelated and excluded from this scope.

## Exact next action

- Root should serially compile the P02 production seam, then run only the ten `OntologyUseMaterialPreparationTest` methods, the three selected `OntologyDirectedHydrationTest` methods, the five Node projection contract tests, and the two existing legacy Node adapter guards. Preserve the documented unrelated old page-context fixture-path failure separately.

## Resume checks

- Recheck scoped diffs and read only the frozen directly relevant tests/receipts. Do not run Maven, Node tests, builds, scanners, customer tools, network, or model calls.

## Plan closeout destinations

- Durable decisions: Input contract §§8.3–8.6 and root-owned P02/P03 handoff.
- Remaining issues: P03 task planning, P05 full provider-input accounting, and any unprojectable-source review remain outside this task.
- Verification and output references: Root-owned targeted Java/Node receipts; no GREEN claim before those receipts exist.
