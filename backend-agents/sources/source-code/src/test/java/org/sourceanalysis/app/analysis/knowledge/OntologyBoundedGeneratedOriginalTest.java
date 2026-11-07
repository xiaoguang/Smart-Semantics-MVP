package org.sourceanalysis.app.analysis.knowledge;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Comparator;
import java.util.HexFormat;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.sourceanalysis.app.adapter.provider.StructuredModelRawCapture;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUsePublishedOutcome;
import org.sourceanalysis.app.analysis.inventory.PreparedSourceReference;
import org.sourceanalysis.app.artifact.*;
import org.sourceanalysis.app.runtime.SelectedSourceBasis;
import org.sourceanalysis.app.runtime.modeljob.PrivateModelJobResultStore;

/** Independent saved-publication fixtures, with no original customer corpus or model dispatch. */
class OntologyBoundedGeneratedOriginalTest {
  private static final CanonicalJsonCodec JSON = new CanonicalJsonCodec();
  private static final String TASK = "bounded-build", SLOT = "slot-1", LOCAL = "local-a", REF = "reference-a";
  private static final String POINTER = "/byTarget/slot-1/records/links/0";
  private static final String SCOPE = "e".repeat(64), MANIFEST = "b".repeat(64);
  private static final List<String> CATEGORIES = List.of("objects", "detailLines", "relations", "actions", "rules", "measures", "metrics", "dimensions", "effects", "processes");
  @TempDir Path temporary;

  @Test
  void authenticatesSavedNativeCandidatesAndBuildWithoutWholeInputOrPublicationReopen() throws Exception {
    try (Fixture f = fixture(d -> {})) {
      var verified = verify(f, f.policy);
      assertThat(verified.original().path("key").asText()).isEqualTo("isolated-link");
      assertThat(verified.original().path("to").asText()).isEqualTo("unresolved-object");
      assertThat(verified.boundedOriginalAddress()).isEqualTo("response-local:bounded-build:slot-1:relations:isolated-link");
      verified.boundedNamespace().removeAll(); verified.boundedReadingEvidence().removeAll(); verified.boundedReadingResult().removeAll();
      assertThat(verified.boundedNamespace()).hasSize(2);
      assertThat(verified.boundedReadingResult().path("taskKey").asText()).isEqualTo(TASK);
      assertThat(f.origin.beforeSlotKeys()).isEmpty();
      assertThat(f.origin.inputSha256()).isEqualTo("d".repeat(64));
      ObjectNode detached = verified.original(); detached.removeAll();
      assertThat(verified.original().path("key").asText()).isEqualTo("isolated-link");
    }
  }

  @Test
  void actualSavedIsolatedRecordDigestRetainsItsInnerRecordMeaning() throws Exception {
    // A small read-only selected row from the actual v8 artifact; no catalog tree is reopened.
    ObjectNode saved = (ObjectNode) JSON.parseStrictJson(ImmutableBytes.copyOf(Files.readAllBytes(Path.of(
        ".workspace/ontology-current-record-correction-subplan-implementation-20261101/bounded-original/actual-isolated/selected-row.json"))));
    assertThat(hash(saved.path("record"))).isEqualTo("8fb1ca49698c605c68399baeae93ad2846fea314bd0ed8d20e84e18a35054328");
    assertThat(hash(saved)).isEqualTo("229b8d1c26d8f70fe4e25750fc64efd11d4dfc295ebe896628531bd0d724a9e8");
    try (Fixture f = fixture(d -> { d.rawLink.removeAll(); d.rawLink.setAll((ObjectNode) saved.path("record").deepCopy()); })) {
      var original = verify(f, f.policy);
      assertThat(original.original()).isEqualTo(saved.path("record"));
      ObjectNode wrongDigest=f.policy.deepCopy();
      ((ObjectNode)wrongDigest.at("/targets/0/originalBuildReceipt")).put("isolatedRecordSha256",hash(saved));
      assertThatThrownBy(() -> verify(f,wrongDigest)).isInstanceOf(IllegalArgumentException.class);
    }
    for (Consumer<Data> mutation : List.<Consumer<Data>>of(
        d -> ((ObjectNode)d.catalog.at("/isolated/0")).set("record",d.rawLink.deepCopy().put("meaning","changed inner record")),
        d -> ((ObjectNode)d.catalog.at("/isolated/0")).put("isolationReason","DIFFERENT_REASON"))) {
      try (Fixture f = fixture(d -> {
        d.rawLink.removeAll(); d.rawLink.setAll((ObjectNode)saved.path("record").deepCopy()); mutation.accept(d);
      })) { assertThatThrownBy(() -> verify(f,f.policy)).isInstanceOf(IllegalArgumentException.class); }
    }
  }

  @Test
  void selectedNativePayloadMustRegenerateTheSavedCanonicalSourceRecord() throws Exception {
    try (Fixture f = fixture(d -> {
      ObjectNode row = d.localRows.get(1), outcome = (ObjectNode) row.path("outcome");
      ((ObjectNode) outcome.at("/response/ontology/entities/0")).put("name", "different-native-answer");
      outcome.put("responseFingerprint", hash(outcome.path("response")));
      row.put("outcomeSha256", hash(outcome));
    })) {
      assertThatThrownBy(() -> verify(f, f.policy)).isInstanceOf(IllegalArgumentException.class);
    }
  }

  @Test
  void referenceMustBindTheActualLocalCheckpointMembershipAndScopedBase() throws Exception {
    for (Consumer<Data> mutation : List.<Consumer<Data>>of(
        d -> ((ObjectNode) d.prerequisite()).put("outcomeTaskRefsSha256", "0".repeat(64)),
        d -> ((ObjectNode) d.prerequisite()).put("useManifestSha256", "0".repeat(64)),
        d -> ((ObjectNode) d.prerequisite().path("checkpoint")).put("moduleReceiptId", "module-receipt:" + "0".repeat(64)),
        d -> d.base.put("scopeReceiptSha256", "0".repeat(64)),
        d -> ((ObjectNode) d.basis.path("effectiveScopeDigest")).put("value", "0".repeat(64)),
        d -> {
          ObjectNode task = (ObjectNode) d.reading.at("/metadata/frozenTask"); task.putArray("scopeTaskRefs").add(REF);
          ((ObjectNode) d.reading.at("/metadata/sourceMap")).set("refinementTask", task.deepCopy());
        },
        d -> d.base.withArray("priorTaskRefs").removeAll())) {
      assertThatThrownBy(() -> {
        try (Fixture f = fixture(mutation)) { verify(f, f.policy); }
      }).isInstanceOf(IllegalArgumentException.class);
    }
  }

  @Test
  void privateBuildAndOriginalIsolationCannotBeReplacedByPolicyClaims() throws Exception {
    try (Fixture f = fixture(d -> {})) {
      for (String field : List.of("startedSha256", "outcomeSha256", "rawSha256", "isolatedRecordSha256")) {
        ObjectNode changed = f.policy.deepCopy();
        ((ObjectNode) changed.at("/targets/0/originalBuildReceipt")).put(field, "0".repeat(64));
        assertThatThrownBy(() -> verify(f, changed)).isInstanceOf(IllegalArgumentException.class);
      }
      ObjectNode changed = f.policy.deepCopy();
      ((ObjectNode) changed.at("/targets/0/originalBuildReceipt")).put("isolationReason", "OTHER_REASON");
      assertThatThrownBy(() -> verify(f, changed)).isInstanceOf(IllegalArgumentException.class);
    }
  }

  @Test
  void candidateRecordProvenanceAndExtraIsolatedObjectDependenciesFailClosed() throws Exception {
    try (Fixture f = fixture(d -> {})) {
      for (Consumer<ObjectNode> mutation : List.<Consumer<ObjectNode>>of(
          p -> ((ObjectNode) p.at("/targets/0/recipes/0/taskTemplate/candidateMenu/0/record")).put("name", "forged-canonical"),
          p -> ((ObjectNode) p.at("/targets/0/recipes/0/taskTemplate/candidateMenu/1/record")).put("name", "forged-generated"),
          p -> ((ObjectNode) p.at("/targets/0/recipes/0/taskTemplate/candidateMenu/1/sourceFacets/0")).put("readingTaskKey", "other-build"),
          p -> {
            ObjectNode object = (ObjectNode) p.at("/targets/0/recipes/0/taskTemplate/candidateMenu/1");
            object.put("key", "extra-isolated-object");
            ((ObjectNode) object.path("record")).put("key", "extra-isolated-object");
          })) {
        ObjectNode changed = f.policy.deepCopy(); mutation.accept(changed);
        assertThatThrownBy(() -> verify(f, changed)).isInstanceOf(IllegalArgumentException.class);
      }
    }
  }

  @Test
  void namespaceAndGlobalAddressClaimsMustMatchTheSavedBuild() throws Exception {
    for (Consumer<Data> mutation : List.<Consumer<Data>>of(
        d -> ((ObjectNode) d.catalog.at("/metadata/responseLocalKeyOrigins/0")).put("localKey", "other-local-key"),
        d -> {
          String address = d.catalog.at("/objects/0/key").asText() + ":2";
          ((ObjectNode) d.catalog.at("/objects/0")).put("key", address);
          ((ObjectNode) d.catalog.at("/metadata/responseLocalKeyOrigins/0")).put("address", address);
        },
        d -> d.catalog.withArray("rules").addObject().put("key", d.rawLink.path("key").asText()),
        d -> ((ArrayNode) d.reading.at("/response/byTarget/slot-1/records/links")).add(d.rawLink.deepCopy()))) {
      assertThatThrownBy(() -> {
        try (Fixture f = fixture(mutation)) { verify(f, f.policy); }
      }).isInstanceOf(IllegalArgumentException.class);
    }
  }

  private static OntologyRecordCorrectionLoop.VerifiedByTargetOriginal verify(Fixture f, ObjectNode wire) throws Exception {
    Method entry;
    try {
      entry = OntologyRecordCorrectionLoop.class.getMethod("verifyByTargetOriginal",
          OntologyGeneratedOriginReader.VerifiedFacts.class,
          OntologySelectedCanonicalOutcomeReader.VerifiedSelection.class,
          OntologySelectedCanonicalOutcomeReader.VerifiedSelection.class,
          OntologyRecordCorrectionPolicy.class, PrivateModelJobResultStore.class);
    } catch (NoSuchMethodException missing) {
      throw new AssertionError("RED: bounded original authentication overload is missing", missing);
    }
    try {
      return (OntologyRecordCorrectionLoop.VerifiedByTargetOriginal) entry.invoke(null, f.origin, f.local, f.reference,
          OntologyRecordCorrectionPolicy.reopenProtectedV4(wire), f.jobs);
    } catch (InvocationTargetException wrapped) {
      if (wrapped.getCause() instanceof Exception failure) throw failure;
      if (wrapped.getCause() instanceof Error failure) throw failure;
      throw wrapped;
    }
  }

  private Fixture fixture(Consumer<Data> mutation) throws Exception {
    Path directory = Files.createTempDirectory(temporary, "bounded-original-");
    RunStoreHandle handle = RunStoreBootstrap.openForTest(directory);
    CanonicalArtifactPolicyRegistry registry = registry();
    CanonicalModuleArtifactStore delegate = new FileSystemCanonicalModuleArtifactStore(handle, JSON, registry,
        new ArtifactStoreLimits(8, 16_000_000, 64_000_000, 8));
    Data d = new Data();
    ModulePublicationReference localRef = installNative(delegate, registry, d, false, '1');
    d.bindLocal(localRef);
    mutation.accept(d);
    // Install the deliberately changed native row in a second immutable local publication when
    // needed. Its prerequisite is explicitly rebound so a stale checkpoint cannot mask drift.
    ModulePublicationReference selectedLocal = installNative(delegate, registry, d, false, '2');
    if (d.prerequisite().path("checkpoint").equals(wire(localRef)))
      d.bindLocalCheckpoint(selectedLocal);
    ModulePublicationReference ref = installNative(delegate, registry, d, true, '3');
    d.base.set("catalogCheckpoint", OntologyPublicationSupport.metadataNode(ref));
    ModulePublicationReference v8 = installOrigin(delegate, registry, d);
    CanonicalModuleArtifactStore guard = new CanonicalModuleArtifactStore() {
      @Override public InstalledModulePublication install(ModuleInstallRequest request) { throw new AssertionError("verification wrote publication"); }
      @Override public CanonicalArtifactPolicy resolveArtifactPolicy(ArtifactPolicyKey key) { return delegate.resolveArtifactPolicy(key); }
      @Override public ReopenedModulePublication reopen(ModulePublicationReference r) { throw new AssertionError("whole publication reopen forbidden"); }
      @Override public <T> VerifiedPayloadVisits<T> visitVerifiedPayloads(ModulePublicationReference r, Set<String> names, PayloadStreamVisitor<T> visitor) { return delegate.visitVerifiedPayloads(r, names, visitor); }
    };
    var local = OntologySelectedCanonicalOutcomeReader.open(guard, selectedLocal, Set.of(LOCAL), d.sourceKey, SCOPE);
    var reference = OntologySelectedCanonicalOutcomeReader.open(guard, ref, Set.of(REF), d.sourceKey, SCOPE);
    var origin = OntologyGeneratedOriginReader.open(guard, v8, TASK, SLOT, POINTER, Set.of(LOCAL));
    PrivateModelJobResultStore jobs = new PrivateModelJobResultStore(Files.createDirectory(directory.resolve("journal")), run('4'), "ontology-refinement");
    jobs.writeOntologyStarted(TASK, d.started);
    jobs.writeOntologyOutcome(TASK, d.reading);
    byte[] raw = JSON.encodeCanonical(d.reading.path("response")).copyToByteArray();
    jobs.writeOntologyRaw(TASK, StructuredModelRawCapture.fromActual(ImmutableBytes.copyOf(raw)));
    return new Fixture(handle, origin, local, reference, jobs, d.policy(v8, raw));
  }

  private static ModulePublicationReference installNative(CanonicalModuleArtifactStore store, CanonicalArtifactPolicyRegistry registry,
      Data d, boolean pair, char runChar) {
    List<CanonicalModulePayload> payloads = new ArrayList<>();
    String prefix = pair ? "REPOSITORY_KNOWLEDGE" : "FLOW_INTERPRETATION";
    if (pair) {
      for (String suffix : List.of("admission", "catalog", "coverage")) payloads.add(single(store, "ontology-" + suffix + ".json", prefix + "_ONTOLOGY_" + suffix.toUpperCase(), "ontology-use-" + suffix + "-v2", object()));
      payloads.add(rows(store, "ontology-pair-results.jsonl", prefix + "_ONTOLOGY_PAIR_RESULTS", "ontology-use-round-result-v2", d.pairRows()));
      payloads.add(rows(store, "ontology-source-map.jsonl", prefix + "_ONTOLOGY_SOURCE_MAP", "ontology-use-source-map-v2", d.pairMaps()));
    } else {
      payloads.add(single(store, "ontology-task-manifest.json", prefix + "_ONTOLOGY_TASK_MANIFEST", "ontology-use-task-manifest-v2", object()));
      payloads.add(single(store, "ontology-single-coverage.json", prefix + "_ONTOLOGY_COVERAGE", "ontology-use-coverage-v2", object()));
      payloads.add(rows(store, "ontology-single-results.jsonl", prefix + "_ONTOLOGY_SINGLE_RESULTS", "ontology-use-round-result-v2", d.localRows));
    }
    return install(store, registry, new AnalysisStepModuleAddress(run(runChar), pair ? AnalysisStepKey.REPOSITORY_KNOWLEDGE : AnalysisStepKey.FLOW_INTERPRETATION,
        pair ? 6 : 12, pair ? "ontology-catalog-publisher" : "ontology-single-recognizer"), "v4", payloads);
  }

  private static ModulePublicationReference installOrigin(CanonicalModuleArtifactStore store, CanonicalArtifactPolicyRegistry registry, Data d) {
    ObjectNode coverage = object().put("inputOrigin", "CANONICAL_PUBLICATION").put("inputSha256", "d".repeat(64));
    coverage.putObject("budget").put("planId", "independent-fixture").put("maxStarts", 1).put("maxConcurrency", 1).put("usedStarts", 0);
    coverage.putObject("counts").put("records", 2).put("sourceMaps", 2).put("rawArtifacts", 1);
    ObjectNode header = header(OntologyCatalogPublisher.SOURCE_MAP_TYPE, "ontology-refinement-source-map-v2");
    ObjectNode context = header.putObject("context").put("sourceMapCount", 2);
    for (String field : List.of("sourceBasis", "scope", "baseCheckpoint")) context.set(field, d.catalog.path(field).deepCopy());
    ObjectNode evidence = object().put("schemaVersion", "ontology-refinement-reading-evidence-v2").put("taskKey", TASK).put("sequence", 0)
        .put("rawSha256", hash(d.reading.path("response")));
    evidence.set("actualInput", d.actualInput); evidence.set("readingResult", d.reading);
    List<CanonicalModulePayload> payloads = List.of(
        single(store, OntologyCatalogPublisher.CATALOG_FILE, OntologyCatalogPublisher.CATALOG_TYPE, "ontology-refinement-catalog-v2", d.catalog),
        single(store, OntologyCatalogPublisher.COVERAGE_FILE, OntologyCatalogPublisher.COVERAGE_TYPE, "ontology-refinement-coverage-v2", coverage),
        single(store, OntologyCatalogPublisher.ADMISSION_FILE, OntologyCatalogPublisher.ADMISSION_TYPE, "ontology-refinement-admission-v2", object()),
        rows(store, OntologyCatalogPublisher.REFINEMENT_FILE, OntologyCatalogPublisher.REFINEMENT_TYPE, "ontology-refinement-log-v2", List.of(header(OntologyCatalogPublisher.REFINEMENT_TYPE, "ontology-refinement-log-v2"))),
        rows(store, OntologyCatalogPublisher.SOURCE_MAP_FILE, OntologyCatalogPublisher.SOURCE_MAP_TYPE, "ontology-refinement-source-map-v2", List.of(header, map("canonical-outcome:" + LOCAL, object().put("sourceKey", d.sourceKey)), map("refinement-reading:" + TASK, evidence))));
    return install(store, registry, new AnalysisStepModuleAddress(run('4'), AnalysisStepKey.REPOSITORY_KNOWLEDGE, 6, "ontology-catalog-publisher"), "v8", payloads);
  }

  private static final class Data {
    final String sourceKey;
    final ObjectNode basis, catalog = object(), base = object(), actualInput = object(), reading = object(), started = object();
    final ObjectNode pairContext, rawLink = object().put("key", "isolated-link").put("name", "original-link").put("from", "generated-object").put("to", "unresolved-object");
    final List<ObjectNode> localRows = new ArrayList<>();
    final ObjectNode sourceRecord, generated;
    Data() {
      SelectedSourceBasis selected = basis(); basis = OntologyPublicationSupport.metadataNode(selected);
      sourceKey = OntologyPublicationSupport.sourceKeyFor(selected);
      ObjectNode localContext = nativeContext(false, sourceKey); localRows.add(nativeHeader(false, localContext));
      localRows.add(nativeOutcome(false, sourceKey));
      pairContext = nativeContext(true, sourceKey);
      var scope = new OntologyRefinementInput.Scope(SCOPE, List.of(LOCAL, REF));
      ObjectNode row = localRows.get(1);
      sourceRecord = OntologyRefinementInput.canonicalSourceRecord(OntologyUsePublishedOutcome.reopen((ObjectNode) row.path("outcome"), (ObjectNode) row.path("sourceMap")), scope);
      catalog.set("sourceBasis", basis); catalog.set("scope", scope.toJson()); catalog.set("baseCheckpoint", base);
      base.put("schemaVersion", "ontology-refinement-scoped-base-v2").put("scopeReceiptSha256", SCOPE).put("operation", "CATALOG").put("readingKind", "REFERENCE").put("stageProfile", "REFERENCE");
      base.putArray("finalTaskRefs").add(LOCAL).add(REF); base.putArray("priorTaskRefs").add(LOCAL); base.putArray("stageTaskRefs").add(REF);
      for (String category : CATEGORIES) catalog.putArray(category);
      catalog.putArray("issues"); catalog.putArray("quarantined");
      ObjectNode projection = catalog.putObject("projectionData");
      ObjectNode candidate = object(); candidate.set("record", sourceRecord); candidate.set("recordKeys", sourceRecord.path("recordKeys"));
      ObjectNode identity = candidate.putObject("identity");
      for (String field : List.of("taskRef", "sourceKind", "kind", "responseFingerprint", "inputFingerprint")) identity.set(field, sourceRecord.path(field));
      // The selected profile scans every scoped task identity, including unselected REFERENCE.
      ObjectNode refCandidate = object(); refCandidate.putObject("identity").put("taskRef", REF).put("sourceKind", "CANONICAL_PUBLICATION"); refCandidate.putObject("record").put("taskRef", REF);
      projection.putArray("candidateRecords").add(candidate).add(refCandidate);
      projection.putArray("unadoptedRecords").add(candidate.deepCopy()).add(refCandidate.deepCopy());
      ArrayNode dispositions = projection.putArray("taskDispositions");
      dispositions.addObject().put("taskRef", LOCAL).putArray("candidates").add(identity.deepCopy());
      dispositions.addObject().put("taskRef", REF).putArray("candidates").add(refCandidate.path("identity").deepCopy());
      ObjectNode targetRef = object().put("taskRef", LOCAL).put("category", "entities").put("path", "/ontology/entities/0");
      actualInput.putObject("bodyStore"); actualInput.putArray("sourceUnits");
      ObjectNode slot = actualInput.putObject("targetSlots").putObject(SLOT); slot.set("targetRef", targetRef); slot.putArray("requestedKinds").add("objects").add("links");
      reading.put("taskKey", TASK).put("kind", "BUILD");
      ObjectNode sourceMap = reading.putObject("metadata").put("inputFingerprint", "c".repeat(64)).putObject("sourceMap");
      sourceMap.set("targetSlots", actualInput.path("targetSlots"));
      sourceMap.putArray("readingBlocks").addObject().put("sourceRef", "S1").put("blockRef", "B1");
      ((ObjectNode) reading.path("metadata")).putObject("frozenTask").put("taskKey", TASK).put("kind", "BUILD");
      ((ObjectNode) reading.at("/metadata/frozenTask")).putArray("scopeTaskRefs").add(LOCAL).add(REF);
      sourceMap.set("refinementTask", reading.path("metadata").path("frozenTask").deepCopy());
      ObjectNode input = object().put("schemaVersion", "ontology-refinement-material-v2").put("taskKey", TASK).put("kind", "BUILD"); input.putArray("candidates");
      reading.putObject("request").put("taskId", TASK).put("taskKind", "BUILD")
          .put("inputBase64", Base64.getEncoder().encodeToString(JSON.encodeCanonical(input).copyToByteArray()))
          .put("schemaBase64", Base64.getEncoder().encodeToString(JSON.encodeCanonical(object()).copyToByteArray()));
      ObjectNode records = reading.putObject("response").put("schemaVersion", "ontology-refinement-response-v2").put("taskKey", TASK).putObject("byTarget").putObject(SLOT).putObject("records");
      records.putArray("objects").addObject().put("key", "generated-object").put("name", "generated-saved-object"); records.putArray("links").add(rawLink);
      String address = "response-local:" + TASK + ":" + SLOT + ":objects:generated-object";
      generated = object().put("key", address).put("name", "generated-saved-object").put("targetSlot", SLOT)
          .put("candidateState", "CANDIDATE").put("adoptionState", "NOT_ADOPTED").put("sourceReviewState", "UNREVIEWED")
          .put("formalState", "NOT_FORMALLY_ADMITTED").put("candidate", true).put("adopted", false).put("sourceReviewed", false).put("formallyAdmitted", false);
      generated.set("targetRef", targetRef.deepCopy()); generated.putObject("sourceReview").put("state", "UNREVIEWED").putArray("receipts");
      catalog.withArray("objects").add(generated);
      catalog.putObject("metadata").putArray("responseLocalKeyOrigins").addObject().put("taskKey", TASK + ":" + SLOT).put("category", "objects").put("localKey", "generated-object").put("address", address);
      catalog.putArray("isolated").addObject().put("taskKey", TASK + ":" + SLOT).put("kind", "BUILD").put("category", "relations").put("isolationReason", "UNKNOWN_TYPED_ENDPOINT").set("record", rawLink);
      started.put("taskKey", TASK).put("kind", "BUILD").put("inputFingerprint", "c".repeat(64));
    }
    JsonNode prerequisite() { return pairContext.path("prerequisiteRuns").path(0); }
    void bindLocalCheckpoint(ModulePublicationReference ref) {
      ObjectNode p = (ObjectNode) prerequisite(); p.set("checkpoint", wire(ref)); p.put("runId", ((AnalysisStepModuleAddress) ref.address()).runId().value());
    }
    void bindLocal(ModulePublicationReference ref) {
      ObjectNode p = pairContext.withArray("prerequisiteRuns").addObject().put("sourceKey", sourceKey).put("useManifestSha256", MANIFEST).put("outcomeTaskRefsSha256", hash(localRows.get(0).path("context").path("selectedTaskRefs")));
      bindLocalCheckpoint(ref);
    }
    List<ObjectNode> pairRows() { return List.of(nativeHeader(true, pairContext), nativeOutcome(true, sourceKey)); }
    List<ObjectNode> pairMaps() {
      ObjectNode context = pairContext.deepCopy(); context.remove(List.of("selectedTaskRefs", "executionComplete")); context.putNull("firstCheckpoint").put("stageTaskRefsSha256", hash(pairContext.path("selectedTaskRefs")));
      ObjectNode h = header("REPOSITORY_KNOWLEDGE_ONTOLOGY_SOURCE_MAP", "ontology-use-source-map-v2"); h.set("context", context);
      ObjectNode m = object().put("sourceKey", sourceKey);
      ObjectNode row = header("REPOSITORY_KNOWLEDGE_ONTOLOGY_SOURCE_MAP", "ontology-use-source-map-v2").put("recordKind", "SOURCE_MAP").put("taskRef", REF).put("sourceMapSha256", hash(m)); row.set("sourceMap", m);
      return List.of(h, row);
    }
    ObjectNode policy(ModulePublicationReference v8, byte[] raw) {
      ObjectNode p = object().put("schemaVersion", "ontology-record-correction-policy-v4").put("sourceBasisKey", sourceKey);
      ObjectNode target = p.putArray("targets").addObject().put("originalTaskKey", TASK).put("category", "links").putNull("recordKey").put("recordPath", POINTER).put("originalPreimageSha256", hash(rawLink));
      ObjectNode identity = target.deepCopy(); identity.put("sourceBasisKey", sourceKey); target.put("stableIdentity", hash(identity));
      target.putArray("lockedFields").add("/key"); target.putArray("allowedPatchFields").add("name"); target.putArray("editableConnectionIndices"); target.putArray("historicalAttempts");
      ObjectNode recipe = target.putArray("recipes").addObject().put("round", 1);
      recipe.set("actualInput", actualInput.deepCopy()); recipe.set("sourceMap", reading.path("metadata").path("sourceMap").deepCopy());
      ObjectNode task = recipe.putObject("taskTemplate").put("taskKey", "patch-a").put("kind", "PATCH").put("targetKind", "links").put("targetKey", POINTER).put("preimageSha256", hash(rawLink));
      task.putArray("allowedFields").add("name"); task.putArray("editableConnectionIndices");
      task.putArray("sourceMenu").addObject().put("sourceRef", "S1").put("blockRef", "B1");
      ArrayNode menu = task.putArray("candidateMenu"); OntologyRefinementInput.canonicalCandidateRows(sourceRecord).forEach(menu::add);
      ObjectNode generatedCandidate = menu.addObject().put("shortKey", "G1").put("category", "objects").put("taskRef", LOCAL).put("key", generated.path("key").asText()); generatedCandidate.set("record", generated.deepCopy()); generatedCandidate.putArray("sourceFacets").addObject().put("readingTaskKey", TASK);
      ObjectNode original = menu.addObject().put("shortKey", "L1").put("category", "links").put("taskRef", LOCAL).put("key", POINTER); original.set("record", rawLink.deepCopy()); original.putArray("sourceFacets").addObject().put("readingTaskKey", TASK);
      recipe.putArray("requiredSourceBlocks").addObject().put("sourceRef", "S1").put("blockRef", "B1"); recipe.putArray("namedErrors").add("UNKNOWN_TYPED_ENDPOINT");
      ObjectNode receipt = target.putObject("originalBuildReceipt"); receipt.set("priorV8Checkpoint", wire(v8));
      receipt.put("priorRunId", run('4').value()).put("taskKey", TASK).put("startedSha256", hash(started)).put("inputFingerprint", "c".repeat(64)).put("outcomeSha256", hash(reading)).put("rawSha256", OntologyPublicationSupport.sha256Hex(raw)).put("targetSlot", SLOT).put("recordPath", POINTER).put("originKind", "ISOLATED_GENERATED").put("isolationReason", "UNKNOWN_TYPED_ENDPOINT").put("rawRecordSha256", hash(rawLink)).put("isolatedRecordSha256", hash(catalog.path("isolated").path(0).path("record")));
      return p;
    }
  }

  private static ObjectNode nativeContext(boolean pair, String sourceKey) {
    ObjectNode c = object().put("executionComplete", true).put("manifestSha256", MANIFEST).put("operation", pair ? "CATALOG" : "SINGLE").put("outcomeCount", 1).put("scopeReceiptSha256", SCOPE).put("sourceKey", sourceKey);
    c.putArray("prerequisiteRuns"); c.putArray("selectedTaskRefs").add(pair ? REF : LOCAL);
    if (pair) { c.put("readingKind", "REFERENCE").put("stageProfile", "REFERENCE"); c.putArray("stageKinds").add("REFERENCE"); } else c.putNull("readingKind"); return c;
  }
  private static ObjectNode nativeHeader(boolean pair, ObjectNode context) { ObjectNode h = header((pair ? "REPOSITORY_KNOWLEDGE_ONTOLOGY_PAIR_RESULTS" : "FLOW_INTERPRETATION_ONTOLOGY_SINGLE_RESULTS"), "ontology-use-round-result-v2"); h.set("context", context); return h; }
  private static ObjectNode nativeOutcome(boolean pair, String sourceKey) {
    String task = pair ? REF : LOCAL, kind = pair ? "REFERENCE" : "LOCAL";
    ObjectNode response = object().put("kind", kind).put("taskRef", task);
    if (!pair) {
      ObjectNode ontology = response.putObject("ontology");
      for (String category : List.of("entities", "identities", "properties", "relations", "actions", "rules", "processes", "dimensions", "measures", "metrics")) ontology.putArray(category);
      ontology.withArray("entities").addObject().put("name", "native-object"); response.putObject("sourceObservations");
    }
    ObjectNode schema = object().put("$schema", "https://json-schema.org/draft/2020-12/schema").put("$id", "urn:sourceanalysis:ontology-" + (pair ? "reference-response-v2" : "local-response-v1")).put("type", "object");
    ObjectNode properties = schema.putObject("properties");
    properties.putObject("kind").put("const", kind); properties.putObject("taskRef").put("const", task);
    ObjectNode outcome = object().put("schemaVersion", OntologyUsePublishedOutcome.VERSION).put("taskRef", task).put("kind", kind).put("status", "SUCCEEDED").put("structureValid", true).put("contractComplete", false).put("inputFingerprint", "c".repeat(64)).put("responseFingerprint", hash(response));
    outcome.set("outputSchema", schema); outcome.set("response", response); outcome.putObject("validation"); outcome.putObject("completeMetadata");
    ObjectNode map = object().put("sourceKey", sourceKey);
    ObjectNode row = header(pair ? "REPOSITORY_KNOWLEDGE_ONTOLOGY_PAIR_RESULTS" : "FLOW_INTERPRETATION_ONTOLOGY_SINGLE_RESULTS", "ontology-use-round-result-v2").put("recordKind", "OUTCOME").put("outcomeWireVersion", OntologyUsePublishedOutcome.VERSION).put("outcomeSha256", hash(outcome)).put("sourceMapSha256", hash(map));
    row.set("outcome", outcome); if (!pair) row.set("sourceMap", map); return row;
  }
  private static SelectedSourceBasis basis() {
    ArtifactId snapshot = ArtifactId.parse("snapshot:" + "a".repeat(64));
    var publication = new AnalysisStepPublicationReference(new AnalysisStepPublicationAddress(run('5'), AnalysisStepKey.VERIFIED_SOURCE_INVENTORY), AnalysisStepArtifactRoot.parse("analysis-step-root:" + "a".repeat(64)), AnalysisStepReceiptId.parse("analysis-step-receipt:" + "b".repeat(64)), digest('c'));
    var prepared = new PreparedSourceReference(snapshot, publication, new ArtifactReference(ArtifactId.parse("source-preparation-schema-bundle:" + "a".repeat(64)), digest('a')), new ArtifactPolicyRegistryReference(ArtifactId.parse("artifact-policy-registry:" + "b".repeat(64)), digest('b')));
    return new SelectedSourceBasis(SelectedSourceBasis.Kind.PREPARED_V1, prepared, null, snapshot, digest('d'));
  }
  private static CanonicalModulePayload single(CanonicalModuleArtifactStore store, String file, String type, String schema, ObjectNode body) { body.put("schemaVersion", schema); return OntologyPublicationSupport.standalonePayload(store, file, type, schema, body); }
  private static CanonicalModulePayload rows(CanonicalModuleArtifactStore store, String file, String type, String schema, List<ObjectNode> rows) { return OntologyPublicationSupport.jsonlPayload(store, file, type, schema, rows); }
  private static ModulePublicationReference install(CanonicalModuleArtifactStore store, CanonicalArtifactPolicyRegistry registry, AnalysisStepModuleAddress address, String version, List<CanonicalModulePayload> payloads) {
    return store.install(new ModuleInstallRequest(address, version, List.of(), new ArtifactControls(digest('a'), digest('b'), digest('c'), null, registry.reference()), ModuleCompletionStatus.SUCCEEDED_WITH_GAPS, List.of("fixture-unresolved"), payloads.stream().sorted(Comparator.comparing(CanonicalModulePayload::fileName)).toList())).reference();
  }
  private static CanonicalArtifactPolicyRegistry registry() throws Exception {
    ObjectNode body = object().put("schemaVersion", "artifact-policy-registry-v2"); ArrayNode policies = body.putArray("policies");
    for (String[] spec : List.of(
        new String[]{"FLOW_INTERPRETATION_ONTOLOGY_COVERAGE", "ontology-use-coverage-v2"}, new String[]{"FLOW_INTERPRETATION_ONTOLOGY_SINGLE_RESULTS", "ontology-use-round-result-v2"}, new String[]{"FLOW_INTERPRETATION_ONTOLOGY_TASK_MANIFEST", "ontology-use-task-manifest-v2"},
        new String[]{"REPOSITORY_KNOWLEDGE_ONTOLOGY_ADMISSION", "ontology-use-admission-v2"}, new String[]{"REPOSITORY_KNOWLEDGE_ONTOLOGY_CATALOG", "ontology-use-catalog-v2"}, new String[]{"REPOSITORY_KNOWLEDGE_ONTOLOGY_COVERAGE", "ontology-use-coverage-v2"}, new String[]{"REPOSITORY_KNOWLEDGE_ONTOLOGY_PAIR_RESULTS", "ontology-use-round-result-v2"}, new String[]{"REPOSITORY_KNOWLEDGE_ONTOLOGY_SOURCE_MAP", "ontology-use-source-map-v2"},
        new String[]{OntologyCatalogPublisher.ADMISSION_TYPE, "ontology-refinement-admission-v2"}, new String[]{OntologyCatalogPublisher.CATALOG_TYPE, "ontology-refinement-catalog-v2"}, new String[]{OntologyCatalogPublisher.COVERAGE_TYPE, "ontology-refinement-coverage-v2"}, new String[]{OntologyCatalogPublisher.REFINEMENT_TYPE, "ontology-refinement-log-v2"}, new String[]{OntologyCatalogPublisher.SOURCE_MAP_TYPE, "ontology-refinement-source-map-v2"})) {
      boolean rows = spec[0].endsWith("RESULTS") || spec[0].endsWith("SOURCE_MAP") || spec[1].equals("ontology-refinement-log-v2");
      boolean publicBody = spec[1].equals("ontology-refinement-admission-v2") || spec[1].equals("ontology-refinement-coverage-v2");
      policies.addObject().put("artifactType", spec[0]).put("schemaVersion", spec[1]).put("artifactIdPrefix", "bounded-fixture-" + policies.size()).put("mediaType", rows ? "application/x-ndjson" : "application/json").put("envelopeKind", rows ? "CANONICAL_JSONL" : "STANDALONE_JSON").put("emptyJsonlAllowed", false).put("publicContentExposure", publicBody ? "PATH_FREE_COMPLETE_UTF8" : "METADATA_ONLY");
    }
    List<JsonNode> ordered = new ArrayList<>(); policies.forEach(ordered::add);
    ordered.sort(Comparator.comparing((JsonNode p) -> p.path("artifactType").asText()).thenComparing(p -> p.path("schemaVersion").asText()));
    policies.removeAll(); policies.addAll(ordered);
    byte[] a = frame("canonical-artifact-policy-registry-id-v2".getBytes(StandardCharsets.UTF_8)), b = frame(JSON.encodeCanonical(body).copyToByteArray()), both = new byte[a.length + b.length]; System.arraycopy(a, 0, both, 0, a.length); System.arraycopy(b, 0, both, a.length, b.length);
    body.put("artifactPolicyRegistryId", "artifact-policy-registry:" + HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(both))); return CanonicalArtifactPolicyRegistry.load(JSON.encodeCanonical(body), JSON);
  }
  private static ObjectNode map(String ref, ObjectNode value) { ObjectNode row = header(OntologyCatalogPublisher.SOURCE_MAP_TYPE, "ontology-refinement-source-map-v2").put("recordKind", "SOURCE_MAP").put("ref", ref).put("verificationState", ref.startsWith("refinement-reading:") ? "REQUIRES_READING_VERIFICATION" : "MATCHES_REOPENED_BASE").put("valueSha256", hash(value)); row.set("value", value); return row; }
  private static ObjectNode header(String type, String schema) { return object().put("artifactType", type).put("schemaVersion", schema).put("recordKind", "HEADER"); }
  private static ObjectNode wire(ModulePublicationReference ref) {
    AnalysisStepModuleAddress a = (AnalysisStepModuleAddress) ref.address();
    ObjectNode value = object().put("moduleArtifactRoot", ref.moduleArtifactRoot().value()).put("moduleReceiptId", ref.moduleReceiptId().value()).put("moduleReceiptSha256", ref.moduleReceiptSha256().value());
    value.putObject("address").put("runId", a.runId().value()).put("analysisStepKey", a.analysisStepKey().wireValue()).put("moduleNumber", a.moduleNumber()).put("moduleKey", a.moduleKey()); return value;
  }
  private static byte[] frame(byte[] bytes) { return ByteBuffer.allocate(8 + bytes.length).putLong(bytes.length).put(bytes).array(); }
  private static String hash(JsonNode node) { return OntologyPublicationSupport.sha256Hex(JSON.encodeCanonical(node).copyToByteArray()); }
  private static ObjectNode object() { return JsonNodeFactory.instance.objectNode(); }
  private static AnalysisRunId run(char c) { return AnalysisRunId.parse("analysis-run:" + String.valueOf(c).repeat(64)); }
  private static Sha256Digest digest(char c) { return Sha256Digest.parse(String.valueOf(c).repeat(64)); }
  private record Fixture(RunStoreHandle handle, OntologyGeneratedOriginReader.VerifiedFacts origin, OntologySelectedCanonicalOutcomeReader.VerifiedSelection local, OntologySelectedCanonicalOutcomeReader.VerifiedSelection reference, PrivateModelJobResultStore jobs, ObjectNode policy) implements AutoCloseable { public void close() { handle.close(); } }
}
