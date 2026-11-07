# Progress: ontology-use-p02-native-wire-and-write-implementation

- Status: HANDOFF_READY
- Agent role: Production implementation author
- Model: gpt-5.6-terra / xhigh (required production role)
- Started: 2026-10-18
- Last updated: 2026-10-18
- Scope: Only `OntologyUseMaterialPreparer.java`, `OntologyXmlClosure.java`, an optional package-private `OntologyXmlWriteBindings.java`, and this handoff.
- Owning plan: P00—P13 / P02 native material fidelity and finite XML write implementation
- Approved inputs: `AGENTS.md`; `progress/TEMPLATE.md`; `docs/modules/evidence-ontology/source-first-input-contract.md` §§3.2, 8.1, 8.6, 8.7; the corrected focused P02 Java tests; root's pre-correction RED receipts.
- Current branch/worktree: Shared dirty worktree preserved. The ontology source directory and this handoff are untracked shared worktree content, so there is no tracked-file diff baseline for these paths.

## Completed

- Read the source-scoped instructions, template, specified input-contract sections, test-author handoffs, and root's pre-correction RED receipt locations.
- Confirmed this implementation requires no Codex subprocess/session-state write, network source access, remote deployment, outside-workspace write, model invocation, scan, customer execution, build, test, or commit.
- Implemented exact top-level `contextId` resolution for textual page-context references. Known references now retain their own inventory pointer/disposition and share the one registered context; unknown or ambiguous references remain explicit gaps with no synthetic page operation or selection.
- Made context inventory targets point to the exact resolved root use, including a repeated known context reference, without rerunning its selection preparation.
- Updated XML closure so `DECLARED` and `RESOLVED_STATIC` remain private saved provenance while their matching dependency is resolved once through the secure DOM. The existing missing, ambiguous, external, and cycle paths remain gaps.
- Added private `sourceMap.writeBindings` and `sourceMap.writeBindingDiagnostics`. The bounded extractor runs only after an existing `PERSISTENCE_BINDING` link and rejects candidate/contradictory/non-unique method-root mappings.
- Implemented only static simple INSERT, exactly mirrored guarded two-trim INSERT, and direct UPDATE SET leaves. It rejects unsupported dynamic constructs, `${}`, arithmetic/function-shaped values, unpaired lists, and duplicate columns; SELECT, DELETE, and WHERE do not create write bindings.

## Current state

- Production changes are complete and limited to the permitted preparation, XML closure, private bounded extractor, and handoff files.
- Product-content/evidence/UI/document/image generation: none. This task only deterministically reorganizes frozen material and private source-map metadata.

## Changed files

- `progress/ontology-use-p02-native-wire-and-write-implementation.md`
- `src/main/java/org/sourceanalysis/app/analysis/interpretation/ontology/OntologyUseMaterialPreparer.java`
- `src/main/java/org/sourceanalysis/app/analysis/interpretation/ontology/OntologyXmlClosure.java`
- `src/main/java/org/sourceanalysis/app/analysis/interpretation/ontology/OntologyXmlWriteBindings.java`

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| Read-only instructions, contract, corrected focused tests, and pre-correction RED receipt inspection | PASS | Implemented against the final fixture shape and actual `prepareUses` path. |
| Trailing-whitespace scan of the four allowed paths | PASS | No trailing whitespace found. |
| Compile, Maven, Surefire, build, scan, customer execution, network, model, sub-agent, commit | NOT RUN | Explicitly outside this implementation turn; no GREEN claim. |

## Decisions

- Use the existing `prepareUses` pipeline and secure DOM/XML closure; do not add an experimental material path, SQL parser, MyBatis runtime, JS evaluator, branch engine, or external tool.
- Keep write binding and diagnostic detail private in `sourceMap`; retain the model-facing six-field input shape.
- A write binding preserves exact source text only: `entryCallContext.state` is always `NOT_VERIFIED`; the mapper declaration/link does not prove a physical Java-to-Mapper call or a runtime parameter path.
- Positive saved XML dependency statuses are not errors and do not upgrade persistence-link candidate state. The original status remains in private original evidence; actual DOM resolution still decides missing/ambiguous closure failure.

## Blockers

- None identified.

## Exact next action

- Root serially compiles and runs only the corrected selectors from the test handoff: `OntologyUseMaterialPreparationTest#preservesFullObjectPageContextSelectionMembership+resolvesCandidatePageContextStringReferencesWithoutSyntheticPageRoots+recordsUnknownCandidatePageContextStringAsGapWithoutCreatingAnEmptyPage+keepsDeclaredAndStaticXmlDependencyStatusesOutOfGapsButRetainsRealMissingGap` and `OntologyXmlWriteBindingTest`. Preserve any actual receipt; do not treat this handoff as GREEN.

## Resume checks

- Recheck the dirty worktree and review diffs only for the four allowed paths.
- Root owns serial compilation and focused test execution; no GREEN claim is permitted here.
- If a test exposes a concrete bounded-syntax mismatch, preserve the original XML body and add a private diagnostic rather than broadening into a SQL/MyBatis interpreter.

## Plan closeout destinations

- Durable decisions: P02 input-contract §§3.2, 8.1, 8.6, 8.7 and this bounded implementation handoff.
- Remaining issues: Root's serial focused verification after the handoff.
- Verification and output references: corrected focused selectors in `progress/ontology-use-p02-native-wire-and-write-tests.md`; pre-correction receipt at `.workspace/ontology-use-implementation-20261018/verification/p02-native-write-red.log`.
