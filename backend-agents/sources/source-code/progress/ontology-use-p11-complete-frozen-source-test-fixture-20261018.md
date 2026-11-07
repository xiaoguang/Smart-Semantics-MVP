# Progress: P11 complete frozen-source fixture and assigned test assertions

- Status: TESTS_AUTHORED_RED_HANDOFF
- Agent role: Luna/xhigh Fast; test author, no children
- Owning plan: `.workspace/ontology-use-implementation-20261018/briefs/p11-complete-frozen-source-test-fixture.md`
- Scope: Complete-source configured CLI fixture, ConfiguredEntry/UseConfiguredRuntime tests, the named P03/P05 assertion corrections, and the bounded P09 prerequisite correction released by root.
- Generative content: none. No model, network, source capture, customer execution, parser/JDT run, build, or test run is authorized for this turn.
- Current worktree: shared worktree; preserve unrelated user/agent changes.

## Approved coordination inputs

- Root inbox was read before this file was created; it currently supplies the observed P10 diagnostic that P09 rebuilt materials from the corpus and dropped the P03 fixture's explicit source-span boundary facts and backend links.
- The same inbox explicitly releases the exact ownerless-hydration test correction: use an unqualified `alpha()` declaration/call so the native null receiver case is represented. This is a test-only correction; production remains out of scope.

## Completed edits

- Added a separate finite complete-source `ConfigFixture` variant. The existing `create` path and its missing-source counterexamples remain unchanged.
- Added the smallest canonical Step05 helper overload needed to install caller-supplied entry payloads.
- Seeded actual Java/support/XML bytes before the R0 publication and made persisted method/support/resource records use the same frozen paths, hashes, text and ranges.
- Required `READY` preparation plus planned computation/business-binding coverage before the actual configured CLI dispatch; preserved the four actual transport kinds, capture count, and three fresh artifact reads.
- Replaced only the P03 object-row `textValues` calls with the existing `sourceUnitRefs` helper.
- Replaced only the P05 empty-definition-pairs assertion with the current assembler's five-field, differently addressed, same-name candidate checks; no business-type decision is asserted.
- Applied the root-released bounded P09 materials reuse correction and the exact ownerless-hydration fixture correction.

## Changed files

- `src/main/java` unchanged.
- `src/test/java/org/sourceanalysis/app/artifact/OntologyConfiguredEntryTest.java`
- `src/test/java/org/sourceanalysis/app/artifact/OntologyT10CanonicalStoreContractTest.java`
- `src/test/java/org/sourceanalysis/app/artifact/OntologyUseConfiguredRuntimeTest.java`
- `src/test/java/org/sourceanalysis/app/analysis/interpretation/ontology/OntologyUseTaskPlannerTest.java`
- `src/test/java/org/sourceanalysis/app/analysis/interpretation/ontology/OntologyUseRequestFactoryTest.java`
- `src/test/java/org/sourceanalysis/app/analysis/interpretation/ontology/OntologyUsePersistenceP09Test.java`
- `src/test/java/org/sourceanalysis/app/analysis/interpretation/ontology/OntologyDirectedHydrationTest.java`
- `progress/ontology-use-p11-complete-frozen-source-test-fixture-20261018.md`

## Verification boundary

- No build, test, live/provider, customer, network, or heavy verification will be run by this agent. Root owns serial verification and GREEN/RED claims.
- Before each edit and before final handoff, reread the coordination inbox.

## Next action

Hand off the changed paths and ask root to compile and run the named classes serially. Preserve any first failure; do not weaken readiness or artifact assertions.
