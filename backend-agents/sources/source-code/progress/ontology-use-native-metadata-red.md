# Ontology-use native metadata RED handoff

Status: `TESTS_AUTHORED_RED_HANDOFF`

This work unit owns only the direct RED coverage for bounded program metadata. It
does not implement production behavior, edit P10, change configured-entry tests,
or change prompts or schemas. No model, network, source capture, customer
execution, or external side effect was used; generative model use is `none`.

## Approved boundary

The test contract keeps the complete global `manifest-v1` and global completion
semantics. The intended production correction is limited to the program-artifact
file cap (`256MB` to `384MB`) and task-local metadata handling: immutable cached
complete manifest identities, finite reachable source-proof maps, and a short
task receipt bound to the complete global source-map and organization-receipt
digests. The provider-facing model input remains unchanged and below `1MB` for
the neutral fixture.

## Test-only changes

- `src/test/java/org/sourceanalysis/app/analysis/interpretation/ontology/OntologyUseProgramMetadataCapacityTest.java`
  adds six direct tests using the existing `OntologyUseTestFixture.p03Scoped()`
  fixture and actual P02/P03 material paths.
- `.workspace/ontology-use-implementation-20261018/verification/p05-native-metadata-capacity-red-sources-v1.json`
  is the private extras manifest. It uses the current frozen main baseline and
  lists the new test plus the directly required existing fixtures/tests.
- This progress file records the RED handoff. `OntologyUseRequestFactoryTest.java`
  was not edited.

## Frozen provider bytes

The values below were calibrated from the actual current request during the
first RED run, then frozen in the test. They are not invented golden values.
The final isolated run passes the provider-byte test, proving that this
program-only RED does not alter the current request bytes:

| bytes | SHA-256 |
| --- | --- |
| `untrustedInputJson` | `73d940787e8c2e5d1a18d32a471ac64cc5290849ec00a67d0654df5315b59ebe` |
| `systemInstructions` | `44d0914608f2b5c86f30ea9131e1a5687e0f42e6b233f09af392186462bfb0f7` |
| `outputJsonSchema` | `a7219ec583acf11262e2cc3c9bcb33be1c7b284993ccc64bed0ddda264d93c0f` |
| `presentedPrompt` | `a9de7f2887aa5e0c2e658b3c0b9e6ee869215297fe1ec4d3ccc8715021430172` |

## Observed verification

Command, run sequentially with Java 17 and the current frozen main baseline:

```text
python3 .workspace/ontology-use-implementation-20261018/run_isolated_verification.py p05-native-metadata-capacity-red-v5 'org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUseProgramMetadataCapacityTest,org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUseRequestFactoryTest' .workspace/ontology-use-implementation-20261018/verification/p05-native-metadata-capacity-red-sources-v1.json
```

Result: the new class ran `6` tests, `3` passed and `3` failed; the existing
RequestFactory class ran `25/25` successfully. The exact final receipt and
bounded output are:

- `.workspace/ontology-use-implementation-20261018/verification/p05-native-metadata-capacity-red-v5-receipt.json`
- `.workspace/ontology-use-implementation-20261018/verification/p05-native-metadata-capacity-red-v5-behavior.log`
- `.workspace/ontology-use-implementation-20261018/verification/p05-native-metadata-capacity-red-v5-test-compile.log`

The three intended RED findings are:

1. The prepared task source map currently retains `originalEntries`; the test
   requires original evidence to remain only in global `OntologyUseMaterials`
   while retaining every selected unit/body origin/locator/projection segment
   and reachable literal/navigation/unsupported/write proof row.
2. `UseTaskManifest` currently has no `materialFingerprint()` getter. The test
   invokes the planned identity getters reflectively so this API RED is
   isolated from test compilation. It also checks the existing unsigned
   `fingerprint()` and canonical bytes once the planned getters exist.
3. The prepared task receipt currently returns the full global receipt. The test
   requires exactly `ontology-use-task-receipt-v1` with `sourceKey`, complete
   global source-map and receipt SHA-256 values, and finite `entryIds`,
   `sourceUnitRefs`, `useRefs`, `selectionRefs`, and `bodyRefs` arrays.

The defensive global/per-task getter test and wrong reachable original-corpus
rejection test pass. The first helper attempt failed mechanically because an
empty extra-main list made `javac` receive no source files; the private extras
manifest was corrected with the existing `OntologyUseKind.java` anchor before
the behavioral run. No source changed during verification (`sourceChanged: []`).

## Handoff

Terra may implement the bounded task projection, short receipt, immutable
manifest identity getters/cache, and the `384MB` program-artifact cap, then rerun
this exact isolated coverage. Do not interpret this handoff as production GREEN;
the RED is intentionally preserved for that implementation.
