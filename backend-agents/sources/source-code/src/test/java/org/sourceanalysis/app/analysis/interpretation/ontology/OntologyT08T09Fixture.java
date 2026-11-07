package org.sourceanalysis.app.analysis.interpretation.ontology;

import com.fasterxml.jackson.databind.node.ObjectNode;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.sourceanalysis.app.adapter.provider.CodexSubscriptionCommand;
import org.sourceanalysis.app.adapter.provider.CodexSubscriptionProfile;
import org.sourceanalysis.app.adapter.provider.CodexSubscriptionStructuredProvider;
import org.sourceanalysis.app.adapter.provider.StructuredModelProviderFailure;
import org.sourceanalysis.app.adapter.provider.StructuredModelRequest;
import org.sourceanalysis.app.analysis.interpretation.ModelRuntimeIdentityV1;
import org.sourceanalysis.app.analysis.interpretation.activity.ActivityRetryProfile;
import org.sourceanalysis.app.artifact.AnalysisRunId;
import org.sourceanalysis.app.artifact.ImmutableBytes;
import org.sourceanalysis.app.runtime.modeljob.ModelJobExecutionConfiguration;
import org.sourceanalysis.app.runtime.modeljob.ModelJobProviderBinding;

final class OntologyT08T09Fixture {
  static final ModelRuntimeIdentityV1 IDENTITY =
      new ModelRuntimeIdentityV1("codex_subscription", "fixture-model", "medium", "read-only");
  static final CodexSubscriptionProfile PROFILE =
      new CodexSubscriptionProfile(
          Path.of("/usr/bin/codex"), "fixture-model", "medium", java.time.Duration.ofSeconds(5));
  static final OntologyProfile ONTOLOGY_PROFILE =
      new OntologyProfile(Set.of(), false, Set.of(), 1, 1, 1, 10, 2_000_000, 2_000_000);

  private OntologyT08T09Fixture() {}

  static StructuredModelRequest rawRequest(int maxOutputBytes) {
    return new StructuredModelRequest(
        "raw-task",
        "ontologySingleEntry",
        "fixture instructions",
        ImmutableBytes.copyOf("{}".getBytes(StandardCharsets.UTF_8)),
        ImmutableBytes.copyOf("{}".getBytes(StandardCharsets.UTF_8)),
        maxOutputBytes);
  }

  static CodexSubscriptionStructuredProvider provider(ScriptedCommand command) {
    return new CodexSubscriptionStructuredProvider(PROFILE, command);
  }

  static PreparedOntologyRequest single(String taskRef, String localId, String name) {
    return prepared(
        taskRef, "SINGLE_ENTRY", List.of("entry-" + taskRef), name, FirstRoundInputs.none());
  }

  static PreparedOntologyRequest pair(
      String taskRef, FirstRoundInputs priors, boolean conditional, String decision) {
    return prepared(
        taskRef, "ENTRY_PAIR", List.of("entry-left", "entry-right"), "PAIR_EVIDENCE", priors);
  }

  static String body(String name) {
    return "recordType = '" + name + "';";
  }

  static ObjectNode baseResponse(String taskRef, String name) {
    ObjectNode r = OntologyT03T04T05Fixture.fullEmptyResponse(taskRef, "SINGLE_ENTRY");
    ObjectNode selection = r.withArray("evidenceSelections").addObject();
    selection
        .put("selectionRef", "selection-" + taskRef)
        .put("materialRef", "material-" + taskRef)
        .put("useRef", "use-" + taskRef)
        .put("locationRef", "location-" + taskRef)
        .put("quote", body(name))
        .put("context", "Complete frozen fixture declaration");
    ObjectNode fact = r.withArray("facts").addObject();
    fact.put("factRef", "fact-" + taskRef)
        .put("evidenceSelectionRef", "selection-" + taskRef)
        .put("observation", "A record type is explicitly declared");
    fact.putArray("limitations");
    ObjectNode review = r.withArray("locationReviews").addObject();
    review
        .put("locationRef", "location-" + taskRef)
        .put("decision", "CONTEXT")
        .put("executionContext", "fixture")
        .put("explanation", "Frozen record declaration");
    for (String key :
        List.of(
            "effectKinds",
            "readBindings",
            "writeBindings",
            "quantityRefs",
            "conditionRefs",
            "orderingClaims")) review.putArray(key);
    return r;
  }

  static ObjectNode response(String taskRef, String useRef, String localId, String name) {
    ObjectNode r = baseResponse(taskRef, name);
    ObjectNode candidate = r.withArray("businessCandidates").addObject();
    candidate
        .put("candidateRef", "candidate-" + taskRef)
        .put("observedName", name)
        .put("observationRole", "CURRENT");
    candidate.putArray("locationRefs").add("location-" + taskRef);
    candidate.putArray("useRefs").add(useRef);
    candidate.putArray("typeConditions");
    candidate.putArray("availableIdentity").add("recordId");
    candidate.putArray("behavior").add("independently stored record");
    candidate.putArray("factRefs").add("fact-" + taskRef);
    candidate.putArray("limitations");
    ObjectNode assessment = r.withArray("typeAssessments").addObject();
    assessment
        .put("candidateRef", "candidate-" + taskRef)
        .put("reviewedBusinessName", name)
        .put("candidateDisposition", "RETAINED")
        .put("modelingDecision", "ENTITY")
        .putNull("mergeIntoCandidateRef")
        .put("reason", "Independent record is explicit in this fixture");
    ObjectNode ref = assessment.putObject("definitionRef");
    ref.put("taskRef", taskRef).put("category", "objectTypes").put("localId", localId);
    assessment.putArray("conditionRefs");
    assessment.putArray("behaviorDifferences");
    assessment.putArray("factRefs").add("fact-" + taskRef);
    ObjectNode type = r.with("ontology").withArray("objectTypes").addObject();
    type.put("localId", localId)
        .put("name", name)
        .put("meaning", "Explicit fixture record type")
        .put("nature", "BUSINESS_INTERPRETATION")
        .put("businessThing", name)
        .put("responsibility", "Stores one independent record")
        .put("instanceHandling", "Identified by recordId")
        .put("modelingKind", "ENTITY")
        .putNull("baseObjectRef");
    type.putArray("useRefs").add(useRef);
    type.putArray("conditionRefs");
    type.putArray("factRefs").add("fact-" + taskRef);
    type.putArray("limitations");
    type.putArray("typeDiscriminators");
    type.putArray("candidateRefs").add("candidate-" + taskRef);
    return r;
  }

  static ObjectNode pairResponse(
      String taskRef, FirstRoundInputs priors, boolean conditional, String decision) {
    ObjectNode r = baseResponse(taskRef, "PAIR_EVIDENCE");
    ObjectNode c = r.withArray("correspondences").addObject();
    c.put("localId", "correspondence-" + taskRef)
        .put("leftTaskRef", priors.leftResponse().path("taskRef").asText())
        .put("rightTaskRef", priors.rightResponse().path("taskRef").asText())
        .put("leftObjectRef", "E1")
        .put("rightObjectRef", "E1")
        .put("decision", decision)
        .put("reason", "Explicit fixture correspondence");
    c.putArray("factRefs").add("fact-" + taskRef);
    c.putArray("limitations");
    c.putArray("conditionRefs");
    if (conditional) {
      c.withArray("conditionRefs").add("conditional-condition");
      ObjectNode cond = r.withArray("conditions").addObject();
      cond.put("localId", "conditional-condition").put("combinator", "LEAF");
      cond.putArray("childConditionRefs");
      cond.putArray("factRefs").add("fact-" + taskRef);
      cond.putArray("useRefs").add("use-" + taskRef);
      ObjectNode expr = cond.putObject("expression");
      expr.put("operator", "EQ");
      expr.putArray("operands").addObject().put("kind", "CONSTANT").put("value", "scope-a");
      expr.withArray("operands").addObject().put("kind", "CONSTANT").put("value", "scope-a");
      expr.putNull("resultBindingRef");
      expr.putArray("conditionRefs");
      expr.putNull("sourceExpression");
      expr.putNull("gap");
    }
    ObjectNode old = c.putObject("priorEntityRefs");
    old.putArray("left").add("E1");
    old.putArray("right").add("E1");
    return r;
  }

  static PreparedOntologyRequest prepared(
      String taskRef,
      String taskKind,
      List<String> entryIds,
      String name,
      FirstRoundInputs priors) {
    String material = "material-" + taskRef,
        use = "use-" + taskRef,
        location = "location-" + taskRef;
    ObjectNode input = OntologyT03T04T05Fixture.object();
    ObjectNode task = input.putObject("task");
    task.put("taskRef", taskRef).put("taskKind", taskKind);
    entryIds.forEach(task.putArray("entryRefs")::add);
    input
        .putArray("bodies")
        .addObject()
        .put("bodyRef", "body-1")
        .put("language", "TEXT")
        .put("exactText", body(name));
    input
        .putArray("materials")
        .addObject()
        .put("materialRef", material)
        .put("bodyRef", "body-1")
        .put("entryRef", entryIds.get(0))
        .put("purpose", "explicit record declaration")
        .put("context", "fixture");
    input
        .putArray("uses")
        .addObject()
        .put("useRef", use)
        .put("materialRef", material)
        .put("entryRef", entryIds.get(0))
        .put("purpose", "declaration")
        .put("context", "fixture");
    input
        .putArray("sourceLocations")
        .addObject()
        .put("locationRef", location)
        .put("materialRef", material)
        .put("useRef", use)
        .put("startOffsetUtf16", 0)
        .put("lengthUtf16", body(name).length())
        .put("executionContext", "fixture")
        .put("navigationSupport", "WHOLE_BODY");
    input.putArray("declarations");
    input.putArray("limitations");
    if (priors.isPair()) {
      input.set("firstRoundResults", priors.toJson());
      input.set("priorReferenceCatalog", PriorReferenceCatalog.from(priors).toJson());
    }
    var packet =
        new OntologyReadingPacket(
            taskRef,
            taskKind,
            entryIds,
            input,
            OntologyT03T04T05Fixture.object(),
            Set.of(material),
            Set.of(use),
            Set.of(location),
            Set.of());
    var schema =
        OntologyWireContract.schemaFor(
            taskRef,
            packet.materialRefs(),
            packet.useRefs(),
            packet.locationRefs(),
            Set.of(),
            priors);
    var inputBytes = OntologyT03T04T05Fixture.CODEC.encodeCanonical(input);
    var schemaBytes = OntologyT03T04T05Fixture.CODEC.encodeCanonical(schema);
    var request =
        new StructuredModelRequest(
            taskRef, taskKind, "fixture instructions", inputBytes, schemaBytes, 2_000_000);
    long visible =
        OntologyT03T04T05Fixture.CODEC
            .encodeCanonical(OntologyT03T04T05Fixture.visibleRequestObject(request))
            .size();
    return new PreparedOntologyRequest(
        packet,
        request,
        sha256(input.toString() + schema.toString()),
        inputBytes.size(),
        schemaBytes.size(),
        request.systemInstructions().getBytes(StandardCharsets.UTF_8).length,
        visible,
        2_000_000);
  }

  static ModelJobExecutionConfiguration fullConfig(
      Path journal, ScriptedCommand command, AnalysisRunId runId, AnalysisRunId reuseFrom) {
    return fullConfig(journal, command, runId, reuseFrom, IDENTITY, ONTOLOGY_PROFILE);
  }

  static ModelJobExecutionConfiguration fullConfig(
      Path journal,
      ScriptedCommand command,
      AnalysisRunId runId,
      AnalysisRunId reuseFrom,
      ModelRuntimeIdentityV1 expectedIdentity,
      OntologyProfile profile) {
    CodexSubscriptionStructuredProvider provider = provider(command);
    ModelJobProviderBinding binding =
        new ModelJobProviderBinding(
            "fixture-codex", "fixture-quota", 1, provider, expectedIdentity);
    Map<String, ModelJobProviderBinding> providers = Map.of(binding.key(), binding);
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
        providers,
        routing,
        journal,
        runId,
        reuseFrom,
        ActivityRetryProfile.defaults(),
        null,
        profile);
  }

  static ModelJobExecutionConfiguration legacyConfig(
      Path journal, ScriptedCommand command, AnalysisRunId runId) {
    CodexSubscriptionStructuredProvider provider = provider(command);
    ModelJobProviderBinding binding =
        new ModelJobProviderBinding("fixture-codex", "fixture-quota", 1, provider, IDENTITY);
    Map<String, List<String>> routing =
        Map.of(
            "activity", List.of(binding.key()),
            "processGroup", List.of(binding.key()),
            "repositorySummary", List.of(binding.key()),
            "report", List.of(binding.key()));
    return new ModelJobExecutionConfiguration(
        1,
        Map.of(binding.key(), binding),
        routing,
        journal,
        runId,
        null,
        ActivityRetryProfile.defaults(),
        null);
  }

  static AnalysisRunId runId(String suffix) {
    return AnalysisRunId.parse("analysis-run:" + sha256(suffix));
  }

  static String sha256(String value) {
    try {
      byte[] digest =
          MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8));
      StringBuilder result = new StringBuilder(64);
      for (byte valueByte : digest) result.append(String.format("%02x", valueByte));
      return result.toString();
    } catch (java.security.NoSuchAlgorithmException impossible) {
      throw new AssertionError(impossible);
    }
  }

  static final class ScriptedCommand implements CodexSubscriptionCommand {
    private final Deque<Object> script = new ArrayDeque<>();
    private int calls;

    ScriptedCommand response(ObjectNode response) {
      script.add(OntologyT03T04T05Fixture.CODEC.encodeCanonical(response));
      return this;
    }

    ScriptedCommand raw(ImmutableBytes response) {
      script.add(response);
      return this;
    }

    ScriptedCommand failure(StructuredModelProviderFailure failure) {
      script.add(failure);
      return this;
    }

    int calls() {
      return calls;
    }

    @Override
    public ImmutableBytes execute(
        CodexSubscriptionProfile profile, String prompt, ImmutableBytes outputJsonSchema) {
      calls++;
      Object next = script.pollFirst();
      if (next == null)
        throw new AssertionError("fixture command was called without a script step");
      if (next instanceof StructuredModelProviderFailure failure) throw failure;
      return (ImmutableBytes) next;
    }
  }
}
