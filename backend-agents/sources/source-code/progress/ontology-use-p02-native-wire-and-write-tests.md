# Progress: P02 native wire and bounded XML write tests

- Status: CORRECTED RED HANDOFF — awaiting Terra production implementation
- Agent role: TEST AUTHOR ONLY
- Model: gpt-5.6-luna/xhigh
- Started: 2026-10-18
- Last updated: 2026-10-18
- Scope: Add and correct the authorized native `pageContexts` reference regressions, XML dependency-status regression, and bounded `prepareUses` machine-write proof tests. Assigned TEST AUTHOR scope excludes production implementation, source scan, model call, network access, build, test execution, commit, and sub-agent work; root/Terra owns focused compilation and test execution.
- Owning plan: P02 real native wire regressions and bounded XML write proofs
- Approved inputs: `AGENTS.md`; `progress/TEMPLATE.md`; `docs/modules/evidence-ontology/source-first-input-contract.md` sections 3.2, 8.1, and 8.7; existing `OntologyUseMaterialPreparationTest` and directly relevant frozen fixture shapes.
- Current branch/worktree: Existing dirty worktree preserved; only the authorized files in this work unit were changed.

## Completed

- Added neutral full-object and string-reference coverage using the existing `independentSelectionEntry()` fixture.
- Added unknown string-reference coverage requiring an explicit gap, no synthetic empty page, and a registered original-inventory disposition.
- Added neutral XML coverage for `DECLARED` and `RESOLVED_STATIC` dependency statuses, while retaining a real missing dependency as a non-ready gap and keeping raw status material private.
- Added `OntologyXmlWriteBindingTest` against only `OntologyReadingProjector.prepareUses(corpus)`.
- Covered static INSERT, mirrored dynamic `<trim>` INSERT, simple UPDATE, SELECT/DELETE exclusion, WHERE exclusion, unsupported arithmetic, `${}`, nested choose, reversed/mismatched/count cases, duplicate columns, candidate Mapper bindings, evidence contiguity, Mapper-link identity, stable keys, and `NOT_VERIFIED` entry call context.
- Kept write-binding data assertions in the private `sourceMap`; the six model-facing input fields remain unchanged.
- Corrected the two string-reference original-inventory assertions to the actual `targetSourceRefs` field. Known references must target the matching generated use/source; unknown references remain empty and deferred. The separate `addedSources.targetRefs` field is not used for original-inventory assertions. Retained the exact production inventory identity field `originalIdentity`.
- Corrected neutral selection membership so `unit-http-client` retains its request use/body membership but has no `selectionRefs`, like `unit-submit`; exact DIRECT_CALL from/to units retain their selection references.
- Corrected every exact XML binding to its matching Mapper method (`namespace + statement id`), leaving the candidate binding as `CANDIDATE`.
- Replaced fabricated per-method bodies with declaration-only methods sliced from one coherent Mapper interface fixture. Each slice uses its observed non-overlapping UTF-16 range, line range, and full-file SHA.
- Reworked `guardMismatch`, `reversed`, and `countMismatch` into valid mirrored `<trim>` pairs so diagnostics cover guard, order, and count mismatches rather than unsupported direct-tag layout.
- Tightened evidence checks to require object-shaped `sourceRef` and `quote`, exact source-unit identity from `binding.statementRef`, an exact body substring, and column/parameter-specific tokens.

## Current state

- The new behavior tests are intentionally expected to be RED until Terra implements the production behavior. The captured first RED was before these fixture/oracle corrections and is not a GREEN or corrected-test result.
- Existing production code and existing test classes outside the two authorized test files were not edited.
- No model-backed or external generation is planned; generative model use: `none`.

## Changed files

- `src/test/java/org/sourceanalysis/app/analysis/interpretation/ontology/OntologyUseMaterialPreparationTest.java`
- `src/test/java/org/sourceanalysis/app/analysis/interpretation/ontology/OntologyXmlWriteBindingTest.java`
- `progress/ontology-use-p02-native-wire-and-write-tests.md`

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| Captured root first RED: `.workspace/ontology-use-implementation-20261018/verification/p02-native-write-red.log` plus the two Surefire XML files | RED, pre-correction | Test compilation succeeded; 4 `OntologyUseMaterialPreparationTest` selectors and 4 `OntologyXmlWriteBindingTest` selectors failed, with no errors/skips. The XML/log were read for the fixture/oracle corrections. |
| Static whitespace review of the three authorized files | PASS | No whitespace errors observed. |
| Build/tests after correction | NOT RUN | Deferred within the assigned TEST AUTHOR scope; no corrected-test GREEN claim is made. Terra/root owns the next focused compile and RED run. |

## Decisions

- String `candidateRequestUses[].pageContexts` values are tested as references to exact top-level contexts, never as object-shaped contexts.
- Evidence assertions require the formal object fields `sourceRef` and `quote`, resolve the exact persistence source unit named by the write binding, and check column/parameter-specific quotes against that unit body; they do not search the private full `originalEvidence` dump.
- Exact Mapper bindings use one method per statement ID. The fixture does not infer implementation behavior from the declaration-only interface; it only supplies the observed method identity and source slice needed for binding.
- The fixtures use neutral Mapper, table, column, property, and method identities and do not encode customer/JSH names.
- No test invokes SQL, evaluates MyBatis expressions, performs a runtime call, or adds a general parser expectation.

## Blockers

- Focused execution of the corrected tests is intentionally deferred within the assigned TEST AUTHOR scope; root/Terra owns the next focused compile and test run.

## Exact next action

- Root/Terra should compile and run the two corrected focused test classes, record the actual RED, then implement the production fixes in its separately authorized scope.

## Resume checks

- Confirm only the three changed-file paths above belong to this work unit.
- Compile and run only the directly relevant focused tests after production implementation is authorized.
- Preserve the existing 13 Java and 5 Node green baseline.

## Plan closeout destinations

- Durable decisions: this progress record and the formal source-first input contract.
- Remaining issues: Terra production implementation and focused RED verification.
- Verification and output references: the two test classes listed above.
