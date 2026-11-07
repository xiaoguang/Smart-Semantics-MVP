package org.sourceanalysis.app.adapter.cli;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.Arrays;
import java.util.HexFormat;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.sourceanalysis.app.analysis.inventory.PreparedSourceReference;
import org.sourceanalysis.app.analysis.knowledge.OntologyCatalogPublisher;
import org.sourceanalysis.app.analysis.knowledge.OntologyPublication;
import org.sourceanalysis.app.analysis.knowledge.OntologyPublicationSupport;
import org.sourceanalysis.app.artifact.*;
import org.sourceanalysis.app.runtime.OntologyRunOutput;
import org.sourceanalysis.app.runtime.SelectedSourceBasis;

/** Controlled verifier fixtures test writer metadata, never actual source authentication. */
class OntologyCurrentCorrectionPublisherTest {
  private static final CanonicalJsonCodec JSON = new CanonicalJsonCodec();
  private static final AnalysisRunId RUN = run('a');
  private static final String RECIPE = "ontology-current-business-view-recipe-v15";
  @TempDir Path temporary;

  @Test
  void installsControlledV25WithExactlyFiveV3ArtifactsAndUnchangedUpstream() throws Exception {
    try (Fixture f = new Fixture()) {
      OntologyPublication publication = publish(f);
      ReopenedModulePublication saved = f.modules.reopen(publication.checkpoint());
      assertThat(saved.receipt().moduleVersion()).isEqualTo("v25");
      assertThat(saved.receipt().upstreamArtifacts()).isEqualTo(f.upstream);
      assertThat(saved.receipt().payloadArtifacts())
          .extracting(ArtifactDescriptor::fileName)
          .containsExactly(
              "ontology-admission.json",
              "ontology-catalog.json",
              "ontology-coverage.json",
              "ontology-refinement.jsonl",
              "ontology-source-map.jsonl");
      assertThat(saved.receipt().payloadArtifacts())
          .extracting(ArtifactDescriptor::schemaVersion)
          .containsExactly(
              "ontology-current-business-view-admission-v3",
              "ontology-current-business-view-catalog-v3",
              "ontology-current-business-view-coverage-v3",
              "ontology-current-business-view-log-v3",
              "ontology-current-business-view-source-map-v3");
      assertThat(fieldSet(publication.catalog()))
          .containsExactlyInAnyOrder(
              "schemaVersion",
              "sourceBasis",
              "scope",
              "handoffCheckpoint",
              "baseViewCheckpoint",
              "recipeVersion",
              "derivedView",
              "currentRecordCorrectionSha256");
      assertThat(publication.catalog().path("recipeVersion").asText()).isEqualTo(RECIPE);
      assertThat(publication.catalog().path("derivedView"))
          .isEqualTo(f.wrapper.path("derivedView"));
      assertThat(publication.coverage().path("counts").path("relations").asInt()).isEqualTo(1);
      @SuppressWarnings("unchecked")
      var projected =
          (java.util.Map<String, JsonNode>)
              OntologyCatalogPublisher.class
                  .getMethod(
                      "currentRecordCorrectionDocuments",
                      AnalysisRunId.class,
                      ObjectNode.class,
                      ObjectNode.class)
                  .invoke(null, RUN, f.wrapper, f.receipt);
      assertThat(projected).hasSize(5);
      for (var entry : projected.entrySet()) {
        byte[] bytes = payload(saved, entry.getKey());
        JsonNode actual;
        if (entry.getKey().endsWith(".jsonl"))
          actual = JsonNodeFactory.instance.arrayNode().addAll(rows(bytes));
        else {
          ObjectNode body = (ObjectNode) JSON.parseCanonical(ImmutableBytes.copyOf(bytes));
          body.remove(List.of("artifactId", "artifactType"));
          actual = body;
        }
        assertThat(actual).isEqualTo(entry.getValue());
      }
      assertThatThrownBy(projected::clear).isInstanceOf(UnsupportedOperationException.class);
      ((ObjectNode) projected.get("ontology-catalog.json")).removeAll();
      ((ObjectNode)
              projected.get("ontology-refinement.jsonl").get(1).path("currentRecordCorrection"))
          .put("publicationRunId", "mutated-output-tree");
      assertThat(f.wrapper.path("derivedView").path("publicMarker").asText())
          .isEqualTo("fixture-public-view-marker");
      assertThat(f.receipt.path("publicationRunId").asText()).isEqualTo(RUN.value());
    }
  }

  @Test
  void rejectsNonClosedWrapperWrongSchemaAndReceiptDrift() throws Exception {
    for (Consumer<Fixture> mutation :
        List.<Consumer<Fixture>>of(
            f -> f.wrapper.put("unexpected", true),
            f -> f.wrapper.remove("privateCurrentRecord"),
            f -> f.wrapper.put("schemaVersion", "ontology-current-record-correction-wrapper-v2"),
            f -> f.receipt.put("policySha256", "f".repeat(64)))) {
      try (Fixture f = new Fixture()) {
        mutation.accept(f);
        assertRejected(f);
      }
    }
  }

  @Test
  void rejectsRunSourceHistoryScopeAndExecutionMetadataDrift() throws Exception {
    for (Consumer<Fixture> mutation :
        List.<Consumer<Fixture>>of(
            f -> f.program("publicationRunId", run('f').value()),
            f -> {
              f.wrapper.withObject("/sourceBasis").put("kind", "WRONG");
              f.rebindHashes();
            },
            f -> f.wrapper.withObject("/historicalOutput").put("executionComplete", false),
            f -> f.program("sourceScopeSha256", "f".repeat(64)),
            f -> f.program("sourceBasisSha256", "f".repeat(64)),
            f -> {
              f.execution().put("modelStarts", 1);
              f.syncReceipt();
            },
            f -> {
              f.execution().withArray("tasks").add("other-task");
              f.syncReceipt();
            },
            f -> {
              f.execution().put("mode", "newRequest");
              f.execution().withArray("tasks").add("wrong-task");
              f.syncReceipt();
            })) {
      try (Fixture f = new Fixture()) {
        mutation.accept(f);
        assertRejected(f);
      }
    }
    for (int starts : new int[] {0, 1}) {
      try (Fixture f = new Fixture()) {
        f.execution().put("mode", "newRequest").put("modelStarts", starts);
        f.execution().withArray("tasks").add("fixture-candidate-task");
        f.syncReceipt();
        assertThat(publish(f).coverage().path("execution")).isEqualTo(f.execution());
      }
    }
  }

  @Test
  void preservesWithheldAdmissionAndTheCompleteOriginalOutputMetadata() throws Exception {
    try (Fixture f = new Fixture()) {
      OntologyPublication publication = publish(f);
      ObjectNode admission = publication.admission();
      assertThat(admission.path("admission").asText()).isEqualTo("WITHHELD");
      assertThat(admission.path("formallyAdmitted").asBoolean()).isFalse();
      assertThat(admission.path("semanticReviewState").asText()).isEqualTo("PARTIAL_SUPPORTED");
      assertThat(publication.coverage().path("historicalOutput"))
          .isEqualTo(OntologyPublicationSupport.metadataNode(f.original));
      assertThat(publication.coverage().path("execution")).isEqualTo(f.execution());
      assertThat(publication.catalog().toString())
          .doesNotContain("/private/fixture", "fixture-before");
    }
  }

  @Test
  void retainsPrivateSnapshotsAndSourceReferencesWithExactHashesAndDefensiveCopies()
      throws Exception {
    try (Fixture f = new Fixture()) {
      ObjectNode snapshots = f.wrapper.withObject("/privateCurrentRecord").deepCopy();
      OntologyPublication publication = publish(f);
      ReopenedModulePublication saved = f.modules.reopen(publication.checkpoint());
      byte[] logBytes = payload(saved, "ontology-refinement.jsonl");
      List<ObjectNode> log = rows(logBytes),
          map = rows(payload(saved, "ontology-source-map.jsonl"));
      assertThat(log).hasSize(2);
      assertThat(map).hasSize(2);
      ObjectNode binding = log.get(1), references = map.get(1);
      assertThat(binding.path("recordKind").asText()).isEqualTo("CURRENT_RECORD_BINDING");
      assertThat(binding.path("privateCurrentRecord")).isEqualTo(snapshots);
      assertThat(binding.path("currentRecordCorrection")).isEqualTo(f.receipt);
      assertThat(binding.path("historicalOutput"))
          .isEqualTo(OntologyPublicationSupport.metadataNode(f.original));
      assertThat(binding.has("derivedView")).isFalse();
      assertThat(new String(logBytes, StandardCharsets.UTF_8))
          .doesNotContain("fixture-public-view-marker");
      assertThat(references.path("recordKind").asText()).isEqualTo("CURRENT_RECORD_REFERENCES");
      assertThat(references.path("sourceReferences")).isEqualTo(f.receipt.path("sourceReferences"));
      assertThat(references.path("baseViewCheckpoint"))
          .isEqualTo(f.receipt.path("baseViewCheckpoint"));
      assertThat(references.path("bindingSha256").asText()).isEqualTo(hash(binding));
      assertThat(references.path("refinementLogSha256").asText())
          .isEqualTo(OntologyPublicationSupport.sha256Hex(logBytes));
      assertThat(references.path("catalogSha256").asText()).isEqualTo(hash(publication.catalog()));
      f.wrapper.removeAll();
      f.receipt.removeAll();
      publication.catalog().removeAll();
      assertThat(publication.catalog().path("recipeVersion").asText()).isEqualTo(RECIPE);
      assertThat(payload(f.modules.reopen(publication.checkpoint()), "ontology-refinement.jsonl"))
          .isEqualTo(logBytes);
    }
  }

  private static void assertRejected(Fixture f) {
    assertThatThrownBy(() -> publish(f)).isInstanceOf(IllegalArgumentException.class);
  }

  static OntologyPublication publish(Fixture f) throws Exception {
    Method method =
        OntologyCatalogPublisher.class.getMethod(
            "publishCurrentRecordCorrection",
            AnalysisRunId.class,
            ArtifactControls.class,
            ObjectNode.class,
            ConfiguredByTargetCorrectionVerifier.class);
    ConfiguredByTargetCorrectionVerifier verifier =
        new ConfiguredByTargetCorrectionVerifier(
            ignored ->
                new ConfiguredByTargetCorrectionVerifier.Verified(
                    f.wrapper, f.upstream, f.original));
    try {
      return (OntologyPublication) method.invoke(f.publisher, RUN, f.controls, f.receipt, verifier);
    } catch (InvocationTargetException wrapped) {
      if (wrapped.getCause() instanceof Exception failure) throw failure;
      if (wrapped.getCause() instanceof Error failure) throw failure;
      throw wrapped;
    }
  }

  private static byte[] payload(ReopenedModulePublication saved, String name) {
    return saved.payloads().stream()
        .filter(p -> name.equals(p.descriptor().fileName()))
        .findFirst()
        .orElseThrow()
        .canonicalUtf8()
        .copyToByteArray();
  }

  private static List<ObjectNode> rows(byte[] bytes) {
    return Arrays.stream(new String(bytes, StandardCharsets.UTF_8).split("\n"))
        .map(
            line ->
                (ObjectNode)
                    JSON.parseCanonical(
                        ImmutableBytes.copyOf(line.getBytes(StandardCharsets.UTF_8))))
        .toList();
  }

  final class Fixture implements AutoCloseable {
    final RunStoreHandle handle;
    final CanonicalModuleArtifactStore modules;
    final ArtifactControls controls;
    final OntologyCatalogPublisher publisher;
    final OntologyRunOutput original;
    final ObjectNode wrapper = object(), receipt = object();
    final List<ArtifactReference> upstream = List.of(reference("fixture-upstream", 'b'));

    Fixture() throws Exception {
      handle = RunStoreBootstrap.openForTest(Files.createTempDirectory(temporary, "writer-"));
      CanonicalArtifactPolicyRegistry registry = registry();
      ArtifactStoreLimits limits = new ArtifactStoreLimits(8, 16_000_000, 32_000_000, 32);
      modules = new FileSystemCanonicalModuleArtifactStore(handle, JSON, registry, limits);
      controls =
          new ArtifactControls(digest('a'), digest('b'), digest('c'), null, registry.reference());
      publisher =
          new OntologyCatalogPublisher(
              modules,
              new FileSystemCanonicalAnalysisStepArtifactStore(handle, JSON, registry, limits),
              modules,
              controls);
      SelectedSourceBasis basis = basis();
      original =
          new OntologyRunOutput(
              OntologyRunOutput.Kind.ONTOLOGY_SCOPED_CATALOG,
              null,
              checkpoint('4'),
              step('5', AnalysisStepKey.BUSINESS_FLOWS),
              basis,
              "c".repeat(64),
              true,
              false,
              false,
              "PARTIAL_SUPPORTED");
      receipt.put("schemaVersion", "ontology-current-record-correction-binding-v1");
      receipt.put("policySha256", "d".repeat(64));
      receipt.put("publicationRunId", RUN.value());
      receipt.set("handoffCheckpoint", OntologyPublicationSupport.metadataNode(checkpoint('6')));
      receipt.set("baseViewCheckpoint", OntologyPublicationSupport.metadataNode(checkpoint('7')));
      receipt.putObject("candidate").put("taskKey", "fixture-candidate-task");
      receipt
          .putObject("execution")
          .put("mode", "adoptSavedPatch")
          .put("modelStarts", 0)
          .putArray("tasks");
      receipt
          .putObject("sourceReferences")
          .put("sourceRef", "fixture-exact-source")
          .put("privateFile", "/private/fixture/retained-source.java");
      wrapper.put("schemaVersion", "ontology-current-record-correction-wrapper-v1");
      wrapper.set("sourceBasis", OntologyPublicationSupport.metadataNode(basis));
      wrapper.putObject("publishedScope").putArray("taskRefs").add("fixture-source-task");
      ObjectNode view =
          wrapper.putObject("derivedView").put("publicMarker", "fixture-public-view-marker");
      ObjectNode catalog = view.putObject("effectiveCatalog");
      catalog.putArray("objects").addObject().put("id", "fixture-object");
      catalog.putArray("relations").addObject().put("id", "fixture-relation");
      catalog.putArray("records");
      view.putArray("issues");
      ObjectNode privateRecord = wrapper.putObject("privateCurrentRecord");
      for (String field : List.of("beforeFull", "candidateAfterFull", "effectiveAfterFull")) {
        ObjectNode full =
            privateRecord
                .putObject(field)
                .put("id", "fixture-relation")
                .put(
                    "description", field.equals("beforeFull") ? "fixture-before" : "fixture-after");
        full.putObject("quote").put("file", "/private/fixture/retained-source.java");
        full.putArray("evidenceRefs").add("fixture-exact-source");
      }
      wrapper.set("historicalOutput", OntologyPublicationSupport.metadataNode(original));
      rebindHashes();
    }

    ObjectNode execution() {
      return receipt.withObject("/execution");
    }

    void program(String key, String value) {
      receipt.put(key, value);
      syncReceipt();
    }

    void syncReceipt() {
      wrapper.set("currentRecordCorrection", receipt.deepCopy());
    }

    void rebindHashes() {
      receipt.put("sourceScopeSha256", hash(wrapper.path("publishedScope")));
      receipt.put("sourceBasisSha256", hash(wrapper.path("sourceBasis")));
      syncReceipt();
    }

    @Override
    public void close() {
      handle.close();
    }
  }

  private static CanonicalArtifactPolicyRegistry registry() throws Exception {
    ObjectNode body = object().put("schemaVersion", "artifact-policy-registry-v2");
    var policies = body.putArray("policies");
    for (String part : List.of("admission", "catalog", "coverage", "log", "source-map")) {
      boolean rows = part.equals("log") || part.equals("source-map");
      String typePart = part.equals("log") ? "REFINEMENT" : part.toUpperCase().replace('-', '_');
      policies
          .addObject()
          .put("artifactType", "REPOSITORY_KNOWLEDGE_ONTOLOGY_" + typePart)
          .put("schemaVersion", "ontology-current-business-view-" + part + "-v3")
          .put("artifactIdPrefix", "current-writer-fixture-" + policies.size())
          .put("mediaType", rows ? "application/x-ndjson" : "application/json")
          .put("envelopeKind", rows ? "CANONICAL_JSONL" : "STANDALONE_JSON")
          .put("emptyJsonlAllowed", false)
          .put("publicContentExposure", rows ? "METADATA_ONLY" : "PATH_FREE_COMPLETE_UTF8");
    }
    byte[] a = frame("canonical-artifact-policy-registry-id-v2".getBytes(StandardCharsets.UTF_8)),
        b = frame(JSON.encodeCanonical(body).copyToByteArray());
    byte[] both = new byte[a.length + b.length];
    System.arraycopy(a, 0, both, 0, a.length);
    System.arraycopy(b, 0, both, a.length, b.length);
    body.put(
        "artifactPolicyRegistryId",
        "artifact-policy-registry:"
            + HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(both)));
    return CanonicalArtifactPolicyRegistry.load(JSON.encodeCanonical(body), JSON);
  }

  private static SelectedSourceBasis basis() {
    ArtifactId snapshot = ArtifactId.parse("snapshot:" + "8".repeat(64));
    PreparedSourceReference prepared =
        new PreparedSourceReference(
            snapshot,
            step('1', AnalysisStepKey.VERIFIED_SOURCE_INVENTORY),
            reference("schema-bundle", '2'),
            new ArtifactPolicyRegistryReference(
                ArtifactId.parse("artifact-policy-registry:" + "3".repeat(64)), digest('3')));
    return new SelectedSourceBasis(
        SelectedSourceBasis.Kind.PREPARED_V1, prepared, null, snapshot, digest('9'));
  }

  private static ModulePublicationReference checkpoint(char c) {
    return new ModulePublicationReference(
        new AnalysisStepModuleAddress(
            run(c), AnalysisStepKey.REPOSITORY_KNOWLEDGE, 6, "ontology-catalog-publisher"),
        ModuleArtifactRoot.parse("module-root:" + String.valueOf(c).repeat(64)),
        ModuleReceiptId.parse("module-receipt:" + String.valueOf(c).repeat(64)),
        digest(c));
  }

  private static AnalysisStepPublicationReference step(char c, AnalysisStepKey key) {
    return new AnalysisStepPublicationReference(
        new AnalysisStepPublicationAddress(run(c), key),
        AnalysisStepArtifactRoot.parse("analysis-step-root:" + String.valueOf(c).repeat(64)),
        AnalysisStepReceiptId.parse("analysis-step-receipt:" + String.valueOf(c).repeat(64)),
        digest(c));
  }

  private static AnalysisRunId run(char c) {
    return AnalysisRunId.parse("analysis-run:" + String.valueOf(c).repeat(64));
  }

  private static Sha256Digest digest(char c) {
    return Sha256Digest.parse(String.valueOf(c).repeat(64));
  }

  private static ArtifactReference reference(String prefix, char c) {
    return new ArtifactReference(
        ArtifactId.parse(prefix + ":" + String.valueOf(c).repeat(64)), digest(c));
  }

  private static ObjectNode object() {
    return JsonNodeFactory.instance.objectNode();
  }

  private static String hash(JsonNode node) {
    return OntologyPublicationSupport.sha256Hex(JSON.encodeCanonical(node).copyToByteArray());
  }

  private static Set<String> fieldSet(ObjectNode node) {
    Set<String> result = new java.util.HashSet<>();
    node.fieldNames().forEachRemaining(result::add);
    return result;
  }

  private static byte[] frame(byte[] bytes) {
    return ByteBuffer.allocate(8 + bytes.length).putLong(bytes.length).put(bytes).array();
  }
}
