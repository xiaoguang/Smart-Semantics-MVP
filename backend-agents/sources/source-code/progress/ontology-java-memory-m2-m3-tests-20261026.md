# Progress: Java memory thin-remediation M2/M3 tests

- Status: TESTS_WRITTEN_NOT_RUN
- Role: Luna test writing only
- Speed: new invocation requested at NORMAL (`service_tier=default`, fast mode disabled)
- Scope: M2 Overlay input-root snapshot contract and M3 scoped Publisher typed-object round-trip budget
- Owning plan: `docs/plans/evidence-ontology-java-memory-thin-remediation.md`
- Model/content generation: none

## Completed

- Read the source-scoped instructions and the M2/M3 design, preservation, and exact test-point sections.
- Added `OntologyRefinementOverlayTest#emptyV2OverlayUsesTwoInputSnapshotsAndKeepsTypedInputAndOutputDetached`.
  - Builds the existing V2 canonical/private/failure fixture through the existing helpers.
  - Wraps only the input root in a test-only `ObjectNode` whose `deepCopy()` increments an externally held `AtomicInteger`; nested Jackson copies are not counted.
  - Resets the counter after the typed constructor's defensive copy and before `Overlay.apply(input, List.of())`.
  - Requires exactly two input-root copies, one for each private Overlay method. The current implementation is expected to reach seven and therefore produce a behavioral RED at this assertion.
  - Compares the complete effective-catalog tree with the plain-tree oracle and verifies that mutations to returned input/output trees do not mutate the typed values.
- Added the M3 root-copy budget to the existing real selector `OntologyScopedRefinementPriorBridgeTest#realReferenceV4PreservesVerifiedLocalPriorThroughZeroReadingV5`.
  - Uses the exact real R-v4 checkpoint, actual scope/source basis, verified LOCAL predecessor, zero-reading V5 catalog, and existing fresh Reader/raw/source-preservation assertions.
  - Wraps the actual `input` and `effectiveCatalog` passed to `publishScopedRefined`; constructor copies are excluded before the publisher call.
  - Requires two input-root copies: one Publisher snapshot plus one M2 Overlay binding snapshot. This is intentionally dependent on M2 being implemented first; before M2, the same M3 selector is expected to observe the old four Overlay binding copies in addition to the Publisher copy.
  - Requires six effective-catalog root copies, retaining the bound typed catalog, Overlay/output defensive copies, catalog envelope copy, and publication-result copy. Static accounting of the current method predicts seven input-root copies after M2 and ten effective-catalog root copies; the current initial reopen chains and second Overlay reopen therefore produce a behavioral RED.
  - The counters cover typed in-memory roots only and do not skip or count the independently validated external v4 files.

## Exact selectors and expected verification

| Selector | Expected pre-production result | Setup/API issue found |
|---|---|---|
| `org.sourceanalysis.app.analysis.knowledge.OntologyRefinementOverlayTest#emptyV2OverlayUsesTwoInputSnapshotsAndKeepsTypedInputAndOutputDetached` | Behavioral RED at copy budget: current seven input-root copies vs required two | None found by static inspection |
| `org.sourceanalysis.app.analysis.interpretation.ontology.OntologyScopedRefinementPriorBridgeTest#realReferenceV4PreservesVerifiedLocalPriorThroughZeroReadingV5` | Static expectation: current input/effective root counts 7/10 versus target 2/6; behavioral RED at the first violated budget, with existing real bridge controls remaining part of the selector | None found by static inspection; root owns the serial heavy run |

No Java, Maven, test, customer, Provider, runner, nested-agent, or model command was run by this task. No production code, `OntologyUseConfiguredRuntimeTest`, runner artifact, or source/customer evidence was edited.

## Changed files

- `src/test/java/org/sourceanalysis/app/analysis/knowledge/OntologyRefinementOverlayTest.java`
- `src/test/java/org/sourceanalysis/app/analysis/interpretation/ontology/OntologyScopedRefinementPriorBridgeTest.java`
- `progress/ontology-java-memory-m2-m3-tests-20261026.md`

