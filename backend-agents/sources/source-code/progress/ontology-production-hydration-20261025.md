# Progress: ontology production hydration

- Status: COMPLETE
- Agent role: bounded AUD-01/02 hydration implementation coordinator
- Model: GPT-6.1 Sol; delegated test writing Luna/xhigh and production implementation Terra/xhigh, all fast
- Started: 2026-10-25
- Last updated: 2026-10-25
- Scope: invocation argument presence/count, varargs candidate retention, and restored source deduplication in `OntologyEvidenceHydrator`; its direct test and Hydrator contract paragraph only
- Owning plan: `docs/plans/evidence-ontology-production-remediation-implementation.md`, AUD-01/02 of `docs/plans/evidence-ontology-audit-remediation-design.md`
- Approved inputs: existing frozen fixture/catalog/source support and user-directed bounded development runner; no customer or business calls
- Current branch/worktree: shared repository checkout; root status contains pre-existing unrelated changes and this module is untracked at repository root

## Completed

- Read owning instructions, implementation plan, AUD-01/02 design, runner binding, and current repository status.
- Confirmed saved Hydrator and direct-test preimages in the implementation workspace match current source hashes before test edits; prepared a bounded Luna test brief.
- Root-launched permission-repaired Luna/xhigh fast call completed successfully and added three direct JUnit counterexamples in the authorized test file; candidate assertions are explicit and nonempty.
- Root executed the three direct tests serially and confirmed genuine behavioral RED (`verification/hydration-red/results.json`): one-string call selected zero-arg overload, varargs zero-tail had no candidate, and source A was duplicated.
- Preserved the first Luna test state before a narrow additional all-masked two-string/comment boundary test.
- Narrow second Luna/xhigh fast call completed: the fourth direct test covers `find("x","y")`, comment-only zero arguments, and a call-like expression wholly inside a comment. Saved the resulting test and Hydrator contract preimages before production work.
- Terra/xhigh fast implementation call completed successfully; only the authorized Hydrator and its contract paragraphs changed. The direct test source matches its pre-Terra image.
- Root independently confirmed the fourth argument-presence counterexample RED, then the complete direct class GREEN (17/17). Performed static scope review and sent root a read-only, bounded accurate-call wiring recommendation.
- Independent review found a generic-type comma false-candidate case. Luna/xhigh fast added one direct JUnit regression for `find(new Box<String, Integer>())` plus a simple-`<` comparison control; only the direct test changed, and Hydrator production SHA stayed `81f8cc6c...`. Root confirmed behavioral RED: one test compiled and failed because the two-argument overload was recovered.
- The first Terra runner completed with no edits because its brief mistakenly prohibited source-reading commands; that receipt is preserved as a development-brief error. A corrected unique fast Terra call edited only Hydrator and its contract, detecting unsupported generic-constructor commas for both direct and recursive lexical recovery. Root independently confirmed the complete direct class GREEN (18/18).

## Current state

- The AUD-01/02 bounded lexical fallback and origin deduplication plus independent-review generic-comma follow-on are directly verified: complete `OntologyDirectedHydrationTest` 18/18, no skips, failures or container failures. `find(new Box<String,Integer>())` now produces an unresolved arity Gap instead of a false two-parameter candidate, while a simple `<` comparison retains one-parameter candidates. This does not complete the material-boundary unit or prove historical business material correctness. All development runner receipts report businessCalls=0.

## Changed files

- `progress/ontology-production-hydration-20261025.md` (this handoff)
- `.workspace/ontology-production-remediation-20261025/hydration-tests-brief.md` (bounded model brief)
- `src/test/java/org/sourceanalysis/app/analysis/interpretation/ontology/OntologyDirectedHydrationTest.java` (three added counterexamples and their synthetic fixture)
- `.workspace/ontology-production-remediation-20261025/hydration-two-literals-tests-brief.md` (bounded supplement brief)
- `.workspace/ontology-production-remediation-20261025/hydration-terra-implementation-brief.md` (bounded production implementation brief)
- `src/main/java/org/sourceanalysis/app/analysis/interpretation/ontology/OntologyEvidenceHydrator.java` (bounded argument presence, varargs matching, origin deduplication)
- `docs/modules/evidence-ontology/source-first-input-contract.md` (only Hydrator-specific contract paragraphs)
- `.workspace/ontology-production-remediation-20261025/hydration-generic-tests-brief.md` (review follow-on test brief)
- `.workspace/ontology-production-remediation-20261025/development/hydration-generic-preimage/` (test and production before images)
- `.workspace/ontology-production-remediation-20261025/hydration-generic-implementation-brief.md` (zero-edit first Terra brief; retained)
- `.workspace/ontology-production-remediation-20261025/hydration-generic-implementation-brief-repair1.md` (corrected Terra brief)

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| `git status --short` (repository root) | completed | pre-existing unrelated edits and untracked module retained |
| `shasum -a 256` Hydrator and direct-test source vs saved preimage | completed | matching pairs: Hydrator `06ed6bf5...`; test `f47bfa0f...` |
| `python3 .workspace/ontology-production-remediation-20261025/run_development.py hydration-aud01-aud02-tests-20261025-a tests <brief>` | failed before model output | login check passed; CLI app-server initialization `Operation not permitted (os error 1)`, exit 1, 1.52s; no test edit or business call |
| `shasum -a 256` direct test after runner failure | completed | unchanged `f47bfa0f...` |
| root-launched `run_development.py hydration-aud01-aud02-tests-20261025-prestart-repair1 tests <brief>` | completed | Luna/xhigh fast, exit 0, 183.6s, business 0; only authorized direct-test source changed |
| `diff -u` direct test against saved preimage | completed | physical call shapes/overloads, direct/recursive varargs, and stable restored-source tests added |
| `shasum -a 256` production Hydrator vs preimage | completed | unchanged `06ed6bf5...` |
| root-owned direct RED (`verification/hydration-red/results.json`) | completed | 3 tests executed, 3 behavioral failures, 0 container failures |
| `run_development.py hydration-aud01-two-literals-tests-20261025-a tests <brief>` | completed | Luna/xhigh fast, exit 0, 75.6s, business 0; only authorized direct-test source changed |
| `diff -u` test against post-first-Luna preimage | completed | one two-string/comment-boundary test plus synthetic fixture; direct selector `OntologyDirectedHydrationTest#hydratesMaskedTwoStringArgumentsAndIgnoresCommentOnlyCalls` |
| root-owned supplement RED (`verification/hydration-two-literals-red/results.json`) | completed | 1 behavioral failure: `find("x","y")` incorrectly yielded only `find()` |
| `run_development.py hydration-aud01-aud02-implementation-20261025-a implementation <brief>` | completed | Terra/xhigh fast, exit 0, 37.2s, business 0; code and Hydrator contract only |
| `diff -u` Hydrator, contract vs saved preimages | completed | dual arity-only literal mask; varargs-aware candidate filter; string-value origin dedupe; only targeted contract paragraphs |
| `shasum -a 256` test vs pre-Terra image | completed | identical `3842c696...` |
| root-owned direct GREEN (`verification/hydration-green/results.json`) | completed | complete direct class: 17/17 passed, 0 skipped/failures/container failures, exit 0 |
| `run_development.py hydration-generic-test-20261025-a tests <brief>` | completed | Luna/xhigh fast, exit 0, business 0; only direct test changed; selector `OntologyDirectedHydrationTest#genericTypeCommaDoesNotCreateTwoArgumentFindCandidate` |
| root-owned generic RED (`verification/hydration-generic-red/results.json`) | completed | 1 behavioral failure, 0 container failures: false `find(String,String)` candidate |
| `run_development.py hydration-generic-implementation-20261025-a implementation <brief>` | completed with no edits | Terra/xhigh fast, business 0; brief prohibited all commands so model could not read source; not an implementation success |
| `run_development.py hydration-generic-implementation-20261025-repair1 implementation <brief>` | completed | Terra/xhigh fast, business 0; only Hydrator and its contract paragraph edited; direct test SHA unchanged `a4751723...` |
| root-owned generic GREEN (`verification/hydration-generic-green/results.json`) | completed | complete direct class: 18/18 passed, 0 skipped/failures/container failures, exit 0 |

## Decisions

- Use the existing thin lexical fallback where accurate physical invocation facts are absent; do not claim Support currently indexes every call.
- Preserve all same-arity candidates, and retain a varargs candidate only when its last parameter is accurately marked `varArgs=true` and the actual argument count is at least formal count minus one.
- Match `restoredFrom` string values by value with stable first-occurrence order.
- The current fix is a bounded fallback. Runtime reopens the full JavaCodeIndex but passes only its catalog to Support; a separate narrow wiring change is needed to safely prefer existing physical calls and actual argument facts. Typed `ParameterView.varArgs=false` does not prove the old raw field was present.

## Blockers

- Accurate physical-call indexing and raw field-presence provenance across Support/Runtime/Reader remain a separate issue, reported to root without editing those files. The initial local runner permission failure was resolved by root; its receipt remains retained and the failed physical label must not be replayed.

## Exact next action

- Root to run the complete `OntologyDirectedHydrationTest` class serially and report GREEN or precise failures. AUD-16/AUD-03 follow afterward under their own progress file.

## Resume checks

- Inspect this file, shared checkout status, all three successful development receipts, the saved before images, and root's RED/GREEN receipts before any follow-on change. The failed prestart label is retained but must not be replayed.

## Plan closeout destinations

- Durable decisions: Hydrator paragraphs of `docs/modules/evidence-ontology/source-first-input-contract.md` and owning AUD-01/02 design.
- Remaining issues: owning plan or backlog if accurate physical-call support requires a separate narrow wiring change.
- Verification and output references: development runner receipts and root-owned direct test RED/GREEN output.

Keep this handoff while the plan is active. At whole-plan closeout, consolidate
the information above into its durable destinations and remove the temporary
task file; do not archive a second copy of the progress record.


## Saved CallSite bridge development receipt (2026-10-25)

`git status --short` was checked before editing; the shared checkout contains extensive pre-existing modified and untracked work. The two Runtime method preimages below were captured before this assignment’s edits. No generation is planned.

### Preimage: hydrateTechnicalSupport

```java
  private static OntologyEvidenceCorpus hydrateTechnicalSupport(
      ProgramGraphsReference navigation,
      AnalysisStepPublicationReference persistencePublication,
      SelectedSourceBasis basis,
      AnalysisStepPublicationReference sourcePublication,
      SourcePreparationReader sourceReader,
      OpenedStores stores,
      OntologyEvidenceCorpus corpus) {
    if (navigation == null && persistencePublication == null) {
      return corpus;
    }
    if (navigation == null || persistencePublication == null) {
      throw invalid();
    }

    AnalysisStepPublicationReference codePublication = navigation.publication();
    var code = new JavaCodeIndexReader(stores.technicalSteps()).reopen(navigation);
    var verified =
        new PreparedVerifiedSourceTextReader(
                sourceReader, new PreparedSourceArchive(stores.preparedArchive()))
            .reopen(new VerifiedSourceInventoryReference(sourcePublication));
    var navigationReceipt = stores.technicalSteps().reopen(codePublication).receipt();
    List<AnalysisStepPublicationReference> upstream =
        navigationReceipt.upstreamAnalysisStepReferences();
    if (upstream.size() < 2) {
      throw invalid();
    }
    var persistence =
        new PersistenceMaterialReader(stores.technicalSteps(), stores.sourceSteps())
            .reopenTechnicalV3(
                persistencePublication,
                persistencePublication.address().runId(),
                new VerifiedSourceInventoryReference(sourcePublication),
                new ApplicationDiscoveryReference(upstream.get(1)),
                navigation,
                navigationReceipt.controls(),
                stores
                    .technicalSteps()
                    .reopen(persistencePublication)
                    .receipt()
                    .controls());
    return corpus.withSourceSupport(
        new OntologySourceSupport(basis, code.catalog(), verified, persistence));
  }
```

### Preimage: withFrontendDependencies

```java
  private static OntologyEvidenceCorpus withFrontendDependencies(
      OntologyEvidenceCorpus corpus, List<OntologySourceSupport.FrontendDependency> dependencies) {
    if (dependencies.isEmpty()) return corpus;
    OntologySourceSupport support = corpus.sourceSupport().orElseThrow(OntologyConfiguredRuntime::invalid);
    return corpus.withSourceSupport(
        new OntologySourceSupport(
            support.basis(),
            support.catalog(),
            support.sources(),
            support.persistence().orElse(null),
            dependencies));
  }
```

Implementation receipt: projected immutable entry-scoped nonempty saved calls in `OntologySourceSupport`; added physically validated direct and recursive arity use in `OntologyEvidenceHydrator`; changed only `hydrateTechnicalSupport` and `withFrontendDependencies` in Runtime; updated the Hydrator/CallSite contract above. Root's `verification/saved-callsite-bridge-api-red` established the missing Support API. Root's `verification/saved-callsite-bridge-corrected-finite-green` then compiled Support/Hydrator/Runtime and passed the complete `OntologyDirectedHydrationTest` class 24/24 (original 18 plus six saved-fact selectors), with no skipped/container failures. Independent Sol/xhigh fast review `development/exact-callsite-bridge-review-20261025-a` found no Critical/Important issue. The implementation and review calls had zero business calls. Typed empty actual arguments, missing legacy `varArgs` presence, and binding/SQL proof remain outside this finite bridge.
