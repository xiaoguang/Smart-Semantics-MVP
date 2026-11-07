# Progress: native owner, G1 provenance, and P05 regression RED

- Status: VALID RED HANDOFF — awaiting Terra production repair
- Agent role: Fast Luna, test author and focused verification owner
- Date: 2026-10-18
- Scope: test-only fixture correction, bounded G1 regression, and direct Java 17 verification
- Generative model use: none
- Production edits: none

## Test changes

- `OntologyUseTestFixture.java`: corrected the actual `ArrayNode` type for the native caller array.
- `OntologyUseMaterialPreparationTest.java`: changed only the native catalog fixture's method owner to the canonical `neutral.NativeMapper`; saved material remains short `NativeMapper`. Renamed the no-legacy-hash test descriptively without changing its assertions.
- `OntologyUseRequestFactoryTest.java`: added a neutral producer-shaped G1 regression with two entries sharing one original method key. Entry A has only the required Java body missing; entry B retains the body. The test asserts generated provenance, blocks A through `prepareUses -> planUses -> prepareUse`, and permits B.

The G1 fixture does not hand-author a gap: it starts from `OntologyT03T04T05Fixture.javaEntry`, removes unrelated fixture methods/calls, and lets `prepareUses` generate `JAVA_METHOD_BODY_MISSING`.

## Verification

The first attempted receipt, `verification/p02-p05-native-owner-g1-p05-red-v1-receipt.json`, compiled main sources but stopped at a test-only AssertJ fixture type error. That receipt is preserved. The v2 receipt compiled all selected tests, including `OntologyValidationFixture.java`, but the initial G1 lookup was an oracle error (`findValues` searched property names rather than the `code` value); its XML/log are preserved.

Final corrected command:

```text
python3 .workspace/ontology-use-implementation-20261018/run_targeted_verification.py p02-p05-native-owner-g1-p05-red-v3 'OntologyUseMaterialPreparationTest#resolvesOpaqueNativeMethodKeyThroughSameBasisTypeOwnershipAndRejectsWrongOwner+recoversOpaqueNativeMapperProofWithoutLegacySourceHash+rejectsWrongExplicitHashForOpaqueNativeMethodEvenWhenCatalogBasisMatches,OntologyUseRequestFactoryTest#keepsRequiredJavaBodyGapBoundToItsEntryWhenOriginalMethodKeyIsShared+retainsRelatedAggregateCallerAndDirectReturnArithmeticInComputationNavigation+measuresActualStructuredRequestAndBlocksBeforeDispatchWithoutTruncation'
```

Result: Java 17 main compile passed; Java 17 test compile passed; goal-only Surefire ran 6 tests and exited 1. The script reported stable source hashes and no source changes during verification.

| Direct scope | Tests | Failures | Errors | Result |
| --- | ---: | ---: | ---: | --- |
| Native identity | 3 | 2 | 0 | Intended RED: canonical-owner and no-legacy-hash positive proofs are empty; wrong explicit SHA negative passes. |
| G1 same-key provenance | 1 | 1 | 0 | Intended RED: generated `entryIds` is `[`entry-intact-body`, `entry-missing-body`]`; sibling B is incorrectly affected. |
| P05 caller/direct-return | 1 | 1 | 0 | Intended RED: `methodCandidates` has size 0 instead of 2. |
| P05 byte fields | 1 | 1 | 0 | Intended RED: expected organization receipt bytes `19549`, actual `0`. |

## Durable receipts

- [v3 command record](../.workspace/ontology-use-implementation-20261018/verification/p02-p05-native-owner-g1-p05-red-v3-command.json)
- [v3 receipt](../.workspace/ontology-use-implementation-20261018/verification/p02-p05-native-owner-g1-p05-red-v3-receipt.json)
- [v3 behavior log](../.workspace/ontology-use-implementation-20261018/verification/p02-p05-native-owner-g1-p05-red-v3-behavior.log)
- [native Surefire XML](../.workspace/ontology-use-implementation-20261018/verification/p02-p05-native-owner-g1-p05-red-v3-OntologyUseMaterialPreparationTest.xml)
- [P05/G1 Surefire XML](../.workspace/ontology-use-implementation-20261018/verification/p02-p05-native-owner-g1-p05-red-v3-OntologyUseRequestFactoryTest.xml)

No full suite, business call, source analysis, native reader, network access, or production implementation was run.
