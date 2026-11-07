package org.sourceanalysis.app.analysis.interpretation.ontology;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.BiFunction;
import org.sourceanalysis.app.adapter.provider.CodexSubscriptionCommand;
import org.sourceanalysis.app.adapter.provider.CodexSubscriptionProfile;
import org.sourceanalysis.app.adapter.provider.CodexSubscriptionStructuredProvider;
import org.sourceanalysis.app.adapter.provider.StructuredModelProviderFailure;
import org.sourceanalysis.app.analysis.interpretation.ModelRuntimeIdentityV1;
import org.sourceanalysis.app.analysis.interpretation.activity.ActivityRetryProfile;
import org.sourceanalysis.app.analysis.inventory.PreparedSourceReference;
import org.sourceanalysis.app.analysis.knowledge.OntologyPublicationContext;
import org.sourceanalysis.app.artifact.AnalysisRunId;
import org.sourceanalysis.app.artifact.AnalysisStepArtifactRoot;
import org.sourceanalysis.app.artifact.AnalysisStepPublicationAddress;
import org.sourceanalysis.app.artifact.AnalysisStepPublicationReference;
import org.sourceanalysis.app.artifact.AnalysisStepReceiptId;
import org.sourceanalysis.app.artifact.ArtifactControls;
import org.sourceanalysis.app.artifact.ArtifactId;
import org.sourceanalysis.app.artifact.ArtifactPolicyRegistryReference;
import org.sourceanalysis.app.artifact.ArtifactReference;
import org.sourceanalysis.app.artifact.ImmutableBytes;
import org.sourceanalysis.app.artifact.ModuleArtifactRoot;
import org.sourceanalysis.app.artifact.ModulePublicationReference;
import org.sourceanalysis.app.artifact.ModuleReceiptId;
import org.sourceanalysis.app.artifact.Sha256Digest;
import org.sourceanalysis.app.runtime.SelectedSourceBasis;
import org.sourceanalysis.app.runtime.modeljob.ModelJobExecutionConfiguration;
import org.sourceanalysis.app.runtime.modeljob.ModelJobProviderBinding;

final class OntologyT09T11Fixture {
  static final ModelRuntimeIdentityV1 IDENTITY =
      new ModelRuntimeIdentityV1("codex_subscription", "fixture-model", "medium", "read-only");
  static final CodexSubscriptionProfile CODEX_PROFILE =
      new CodexSubscriptionProfile(
          Path.of("/usr/bin/codex"), "fixture-model", "medium", java.time.Duration.ofSeconds(5));
  static final OntologyProfile PROFILE =
      new OntologyProfile(Set.of(), false, Set.of(), 1, 9, 1, 20, 2_000_000, 2_000_000);

  private OntologyT09T11Fixture() {}

  static OntologyMaterialInput materialInput() {
    var c = context();
    return new OntologyMaterialInput(
        c.evidencePublication(),
        c.evidencePublication().address().runId(),
        c.sourceBasis(),
        c.controls(),
        org.sourceanalysis.app.analysis.material.publish.EntryEvidenceContract.V2_ENTRY_SCHEMA);
  }

  static String manifestFingerprint(OntologyTaskManifest manifest) {
    return sha256(manifest.canonicalJson().copyToByteArray());
  }

  static ModulePublicationReference singleCheckpoint(AnalysisRunId run) {
    var c = context().firstRoundCheckpoint();
    return new ModulePublicationReference(
        new org.sourceanalysis.app.artifact.AnalysisStepModuleAddress(
            run,
            org.sourceanalysis.app.artifact.AnalysisStepKey.FLOW_INTERPRETATION,
            12,
            "ontology-single-recognizer"),
        c.moduleArtifactRoot(),
        c.moduleReceiptId(),
        c.moduleReceiptSha256());
  }

  static AnalysisStepPublicationReference step(
      org.sourceanalysis.app.artifact.AnalysisStepKey key) {
    return stepReference(key);
  }

  static ArtifactReference modelConfigurationRef() {
    return new ArtifactReference(
        ArtifactId.parse("model-execution-configuration:" + sha256("config")), digest("config"));
  }

  static OntologyPublicationContext context() {
    String h = sha256("publication-context");
    ArtifactId snapshot = ArtifactId.parse("snapshot:" + h);
    var policy =
        new ArtifactPolicyRegistryReference(
            ArtifactId.parse("artifact-policy-registry:" + h), digest("policy"));
    var prepared =
        new PreparedSourceReference(
            snapshot,
            stepReference(
                org.sourceanalysis.app.artifact.AnalysisStepKey.VERIFIED_SOURCE_INVENTORY),
            new ArtifactReference(ArtifactId.parse("schema-bundle:" + h), digest("schema")),
            policy);
    var basis =
        new SelectedSourceBasis(
            SelectedSourceBasis.Kind.PREPARED_V1, prepared, null, snapshot, digest("scope"));
    var controls =
        new ArtifactControls(
            digest("toolchain"), digest("profile"), digest("schema"), digest("prompt"), policy);
    var checkpoint =
        new ModulePublicationReference(
            new org.sourceanalysis.app.artifact.AnalysisStepModuleAddress(
                AnalysisRunId.parse("analysis-run:" + sha256("first-round")),
                org.sourceanalysis.app.artifact.AnalysisStepKey.FLOW_INTERPRETATION,
                12,
                "ontology-single-recognizer"),
            ModuleArtifactRoot.parse("module-root:" + h),
            ModuleReceiptId.parse("module-receipt:" + h),
            digest("module-receipt"));
    return new OntologyPublicationContext(
        AnalysisRunId.parse("analysis-run:" + sha256("output-run")),
        controls,
        stepReference(org.sourceanalysis.app.artifact.AnalysisStepKey.BUSINESS_FLOWS),
        checkpoint,
        basis);
  }

  static AnalysisStepPublicationReference stepReference(
      org.sourceanalysis.app.artifact.AnalysisStepKey key) {
    String h = sha256("step-" + key.name());
    return new AnalysisStepPublicationReference(
        new AnalysisStepPublicationAddress(
            AnalysisRunId.parse("analysis-run:" + sha256("source-run")), key),
        AnalysisStepArtifactRoot.parse("analysis-step-root:" + h),
        AnalysisStepReceiptId.parse("analysis-step-receipt:" + h),
        digest("receipt-" + key));
  }

  static OntologyEvidenceCorpus corpus(OntologyPublicationContext context) {
    String sourceKey = OntologyEvidenceCorpus.sourceKeyFor(context.sourceBasis());
    return new OntologyEvidenceCorpus(
        sourceKey, Map.of("A", entry("A"), "B", entry("B"), "C", entry("C")));
  }

  static OntologyTaskManifest manifest(OntologyEvidenceCorpus corpus) {
    OntologyTaskManifest manifest = OntologyTaskPlanner.plan(corpus, PROFILE);
    if (manifest.singletons().size() != 3 || manifest.pairs().size() != 3) {
      throw new AssertionError("neutral corpus did not produce the expected full pair universe");
    }
    return manifest;
  }

  static ModelJobExecutionConfiguration config(
      Path journal,
      CodexSubscriptionCommand command,
      AnalysisRunId runId,
      ModelRuntimeIdentityV1 expected) {
    ModelJobProviderBinding binding =
        new ModelJobProviderBinding(
            "fixture-codex",
            "fixture-quota",
            1,
            new CodexSubscriptionStructuredProvider(CODEX_PROFILE, command),
            expected);
    Map<String, List<String>> routing =
        Map.of(
            "activity", List.of(binding.key()),
            "processGroup", List.of(binding.key()),
            "repositorySummary", List.of(binding.key()),
            "report", List.of(binding.key()),
            "ontologySingleEntry", List.of(binding.key()),
            "ontologyEntryPair", List.of(binding.key()));
    return new ModelJobExecutionConfiguration(
        1,
        Map.of(binding.key(), binding),
        routing,
        journal,
        runId,
        null,
        ActivityRetryProfile.defaults(),
        null,
        PROFILE);
  }

  static List<PreparedOntologyRequest> realSingletonRequests(
      OntologyEvidenceCorpus corpus, OntologyTaskManifest manifest) {
    List<PreparedOntologyRequest> result = new ArrayList<>();
    for (OntologyTaskManifest.SingletonTask task : manifest.singletons()) {
      result.add(realSingletonRequest(corpus, task));
    }
    return result;
  }

  /**
   * Uses the production projector and request factory; names are resolved here only to keep this
   * fixture source-compatible across T08/T09.
   */
  private static PreparedOntologyRequest realSingletonRequest(
      OntologyEvidenceCorpus corpus, OntologyTaskManifest.SingletonTask task) {
    return new OntologyRequestFactory()
        .prepare(
            new OntologyReadingProjector().project(corpus, task), FirstRoundInputs.none(), PROFILE);
  }

  static ObjectNode validResponse(ObjectNode schema) {
    String taskRef = schema.path("properties").path("taskRef").path("const").asText();
    ObjectNode response = OntologyT03T04T05Fixture.fullEmptyResponse(taskRef, "SINGLE_ENTRY");
    JsonNode locationSchema =
        schema
            .path("properties")
            .path("locationReviews")
            .path("items")
            .path("properties")
            .path("locationRef");
    if (locationSchema.path("$ref").asText().startsWith("#/")) {
      locationSchema = schema.at(locationSchema.path("$ref").asText().substring(1));
    }
    JsonNode enumNode = locationSchema.path("enum");
    if (enumNode.isArray()) {
      ArrayNode reviews = response.withArray("locationReviews");
      for (JsonNode location : enumNode) {
        ObjectNode review = reviews.addObject();
        review.put("locationRef", location.asText());
        review.put("decision", "NOT_RELEVANT");
        review.put("executionContext", "neutral-fixture");
        review.put("explanation", "Complete source was inspected and no business claim was made");
        review.putArray("effectKinds");
        review.putArray("readBindings");
        review.putArray("writeBindings");
        review.putArray("quantityRefs");
        review.putArray("conditionRefs");
        review.putArray("orderingClaims");
      }
    }
    ArrayNode unknowns = response.withArray("unknowns");
    for (String marker : List.of("FULL_LEFT", "FULL_RIGHT")) {
      ObjectNode unknown = unknowns.addObject();
      unknown.put("localId", "unknown-" + marker + "-" + sha256(taskRef).substring(0, 12));
      unknown.putNull("subjectRef");
      unknown.put("question", marker);
      unknown.put("reason", "Preserved unknown from the complete response");
      unknown.putArray("factRefs");
      unknown.putArray("limitations").add("nested marker " + marker);
    }
    return response;
  }

  static ObjectNode invalidFactResponse(ObjectNode schema) {
    ObjectNode response = validResponse(schema);
    ObjectNode fact = response.withArray("facts").addObject();
    fact.put("factRef", "fact-nonexistent-selection");
    fact.put("evidenceSelectionRef", "selection-does-not-exist");
    fact.put("observation", "This fact has no valid evidence selection");
    fact.putArray("limitations");
    return response;
  }

  static OntologyJobOutcome success(String taskRef, ObjectNode response) {
    ObjectNode validation = OntologyT03T04T05Fixture.validation(taskRef);
    ObjectNode snapshot = OntologyT03T04T05Fixture.object();
    snapshot.put("schemaVersion", "ontology-prepared-snapshot-v1");
    snapshot.put("taskRef", taskRef);
    snapshot.put("taskKind", "SINGLE_ENTRY");
    snapshot.putObject("input");
    snapshot.putObject("sourceMap");
    snapshot.putObject("schema");
    ObjectNode request = snapshot.putObject("request");
    request.put("systemInstructions", "fixture");
    request.put("maxOutputBytes", 2_000_000);
    request.put("untrustedInputBase64", "e30=");
    request.put("outputSchemaBase64", "e30=");
    ObjectNode metadata = OntologyT03T04T05Fixture.object();
    metadata.put("requestStarted", true);
    metadata.put("requestEnded", true);
    return new OntologyJobOutcome(
        taskRef,
        OntologyJobOutcome.Status.SUCCEEDED,
        true,
        response,
        validation,
        snapshot,
        sha256("input-" + taskRef),
        sha256("source-" + taskRef),
        sha256(OntologyT03T04T05Fixture.CODEC.encodeCanonical(response).copyToByteArray()),
        sha256("scope-" + taskRef),
        metadata);
  }

  static OntologyJobOutcome retag(OntologyJobOutcome original, String taskRef) {
    return new OntologyJobOutcome(
        taskRef,
        original.status(),
        original.contractComplete(),
        original.response(),
        original.validation(),
        original.preparedSnapshot(),
        original.inputFingerprint(),
        text(original.toJson(), "sourceFingerprint"),
        text(original.toJson(), "responseFingerprint"),
        text(original.toJson(), "scopeFingerprint"),
        original.completeMetadata());
  }

  static OntologyJobOutcome withSnapshot(OntologyJobOutcome original, ObjectNode snapshot) {
    ObjectNode json = original.toJson();
    return new OntologyJobOutcome(
        original.taskRef(),
        original.status(),
        original.contractComplete(),
        original.response(),
        original.validation(),
        snapshot,
        original.inputFingerprint(),
        text(json, "sourceFingerprint"),
        text(json, "responseFingerprint"),
        text(json, "scopeFingerprint"),
        original.completeMetadata());
  }

  static String taskKey(String taskRef) {
    return sha256(taskRef);
  }

  static String sha256(String value) {
    return sha256(value.getBytes(StandardCharsets.UTF_8));
  }

  static String sha256(byte[] value) {
    try {
      byte[] digest = MessageDigest.getInstance("SHA-256").digest(value);
      StringBuilder result = new StringBuilder(64);
      for (byte b : digest) result.append(String.format("%02x", b));
      return result.toString();
    } catch (Exception impossible) {
      throw new AssertionError(impossible);
    }
  }

  static StructuredModelProviderFailure providerFailure(
      String code, boolean started, boolean ended) {
    return new StructuredModelProviderFailure(code, started, ended);
  }

  private static ObjectNode entry(String id) {
    ObjectNode entry = OntologyT03T04T05Fixture.object();
    entry.put("entryId", id);
    ObjectNode java = entry.putObject("java");
    ArrayNode methods = java.putArray("methods");
    ObjectNode method = methods.addObject();
    method.put("methodKey", "neutral.Workflow#shared");
    method.put("kind", "METHOD");
    method.put("declaredRole", "SERVICE");
    method.put("bodyPresent", true);
    method.put("name", "shared");
    method.put("signature", "void shared()");
    ObjectNode source = method.putObject("source");
    source.put("path", "src/main/java/neutral/Workflow.java");
    source.put("text", "void shared() { return; }\n");
    source.put("startLine", 1);
    source.put("endLine", 1);
    source.put("startOffsetUtf16", 0);
    source.put("lengthUtf16", 26);
    source.put("sourceSha256", "a".repeat(64));
    java.putArray("calls");
    return entry;
  }

  private static Sha256Digest digest(String seed) {
    return Sha256Digest.parse(sha256(seed));
  }

  private static String text(ObjectNode value, String field) {
    return value.path(field).asText();
  }

  static final class DynamicCommand implements CodexSubscriptionCommand {
    private final Deque<Object> script = new ArrayDeque<>();
    private final List<String> prompts = new ArrayList<>();
    private BiFunction<ObjectNode, Integer, ObjectNode> override;
    private int calls;

    DynamicCommand override(BiFunction<ObjectNode, Integer, ObjectNode> value) {
      override = value;
      return this;
    }

    DynamicCommand failure(StructuredModelProviderFailure value) {
      script.add(value);
      return this;
    }

    int calls() {
      return calls;
    }

    List<String> prompts() {
      return prompts;
    }

    @Override
    public ImmutableBytes execute(
        CodexSubscriptionProfile profile, String prompt, ImmutableBytes outputJsonSchema) {
      calls++;
      prompts.add(prompt);
      Object next = script.pollFirst();
      if (next instanceof StructuredModelProviderFailure failure) throw failure;
      ObjectNode schema =
          (ObjectNode) OntologyT03T04T05Fixture.CODEC.parseCanonical(outputJsonSchema);
      ObjectNode response = validResponse(schema);
      if (override != null) response = override.apply(schema, calls);
      String marker = "结构化输入：\n";
      int start = prompt.indexOf(marker) + marker.length();
      int end = prompt.lastIndexOf("\n\n只返回与提供 JSON Schema");
      var input =
          OntologyT03T04T05Fixture.CODEC.parseStrictJson(
              ImmutableBytes.copyOf(prompt.substring(start, end).getBytes(StandardCharsets.UTF_8)));
      for (var review : response.path("locationReviews")) {
        for (var location : input.path("sourceLocations")) {
          if (review.path("locationRef").equals(location.path("locationRef"))) {
            ((ObjectNode) review)
                .put("executionContext", location.path("executionContext").asText());
          }
        }
      }
      return OntologyT03T04T05Fixture.CODEC.encodeCanonical(response);
    }
  }
}
