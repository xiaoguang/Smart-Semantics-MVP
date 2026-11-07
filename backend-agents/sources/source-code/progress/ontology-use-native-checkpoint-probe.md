# Progress: ontology-use-native-checkpoint-probe

- Status: AUTHORING_COMPLETE; verification intentionally deferred to root.
- Role: Luna bounded native transport-probe glue author.
- Scope: private `.workspace/ontology-use-implementation-20261018/OntologyNativeCheckpointCapacityProbe.java` plus this handoff.
- Inputs: actual repository-run config, actual 2314-task native full manifest, supplied output-policy registry, original read-only source/evidence store.
- Generative-content inventory: none. The probe makes no model, Provider, analyzer, customer, HTML-answer, or business-content call.

## Implemented

- Added `publish` and `read` modes with explicit config, full-manifest, private-store, output-policy, and descriptor/report-directory arguments.
- Reopens the actual corpus through `PlanAllCapturedUseNative.reopenCorpus(config)` and obtains the real source basis and Step05 evidence reference/context.
- Reopens the full native manifest and checks the bounded actual identity: 277900614 bytes, 2314 tasks, source key, manifest fingerprint, and canonical SHA.
- Publishes through `OntologyCheckpointPublisher.publishUses` to a new private `RunStoreBootstrap.openForTest` store using the real output policy registry and the formal `ArtifactStoreLimits(1000,384000000,1000000000,1100)`.
- Uses empty `OntologyUseSelection` and empty `OntologyUseRoundResultSet`; descriptor/report state is explicitly `TRANSPORT_ONLY_NOT_BUSINESS` with zero selected tasks, outcomes, Provider calls, and model responses.
- Read mode opens the private store afresh, inspects exactly three raw payloads, checks the manifest payload byte size and empty coverage, then calls the real `OntologyCheckpointReader.reopenUses` against read-only original evidence steps.
- Descriptor stores the typed `ModulePublicationReference` through `OntologyPublicationSupport.metadataNode`; read mode decodes it through the matching metadata codec.

## Coordination revision

- Root inbox added ownership of one fixture precondition line in
  `OntologyUseManifestReadContractTest.objectReopenRejectsReversedSupportedTaskRefArraysWithOriginalCountsAndIntegrity`.
- Corrected the assertion to require only `useRefs`; the test still loops over every actually supported array and does not fabricate `dependencyTaskRefs`.

## Verification and limits

- No compile, test, Maven, heavy run, Provider, model, analyzer, customer execution, or child process was run in this lane.
- Root owns serial compilation and the under-6GB publish/read execution after the main-wire guard.
- This probe does not establish native business execution, successful business outcomes, formal frozen-v8 full-request configuration, or model semantic acceptance.

## Changed paths

- `.workspace/ontology-use-implementation-20261018/OntologyNativeCheckpointCapacityProbe.java`
- `src/test/java/org/sourceanalysis/app/analysis/interpretation/ontology/OntologyUseManifestReadContractTest.java` (single root-authorized fixture precondition line)
- `progress/ontology-use-native-checkpoint-probe.md`
