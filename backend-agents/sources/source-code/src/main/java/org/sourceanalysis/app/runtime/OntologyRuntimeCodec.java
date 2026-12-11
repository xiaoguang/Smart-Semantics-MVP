package org.sourceanalysis.app.runtime;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.sourceanalysis.app.analysis.graph.ProgramGraphsReference;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyMaterialInput;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyProfile;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUseKind;
import org.sourceanalysis.app.analysis.inventory.PreparedSourceReference;
import org.sourceanalysis.app.artifact.AnalysisRunId;
import org.sourceanalysis.app.artifact.AnalysisStepModuleAddress;
import org.sourceanalysis.app.artifact.AnalysisStepPublicationAddress;
import org.sourceanalysis.app.artifact.AnalysisStepPublicationReference;
import org.sourceanalysis.app.artifact.ArtifactId;
import org.sourceanalysis.app.artifact.ArtifactPolicyRegistryReference;
import org.sourceanalysis.app.artifact.ArtifactReference;
import org.sourceanalysis.app.artifact.ModuleArtifactRoot;
import org.sourceanalysis.app.artifact.ModulePublicationReference;
import org.sourceanalysis.app.artifact.ModuleReceiptId;
import org.sourceanalysis.app.artifact.Sha256Digest;
import org.sourceanalysis.app.capture.localgit.SourceRegistrationReference;

/** Strict wire codec for ontology-only v7/v8 requests and v11/v12 outputs. */
public final class OntologyRuntimeCodec {

  public static final String REQUEST_SCHEMA = "analysis-run-request-v7";
  public static final String SCOPED_REQUEST_SCHEMA = "analysis-run-request-v8";
  public static final String OUTPUT_SCHEMA = "analysis-run-output-v11";
  public static final String SCOPED_OUTPUT_SCHEMA = "analysis-run-output-v12";

  private static final ObjectMapper JSON =
      new ObjectMapper().configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, true);
  private static final Set<String> REQUEST_FIELDS =
      Set.of("schemaVersion", "requestKind", "ontologyInputs", "selectedSourceBasis");
  private static final Set<String> INPUT_FIELDS =
      Set.of(
          "operation",
          "evidenceInput",
          "navigationPublication",
          "persistencePublication",
          "profile",
          "manifestFingerprint",
          "selectedTaskRefs",
          "firstRoundCheckpoint",
          "modelExecutionConfigurationRef");
  private static final Set<String> EVIDENCE_FIELDS =
      Set.of(
          "step05Reference",
          "expectedRunId",
          "independentlySelectedBasis",
          "expectedControls",
          "entrySchema");
  private static final Set<String> OUTPUT_FIELDS = Set.of("schemaVersion", "ontologyOutput");
  private static final Set<String> ONTOLOGY_OUTPUT_FIELDS =
      Set.of(
          "kind",
          "singleCheckpoint",
          "catalogCheckpoint",
          "evidencePublication",
          "sourceBasis",
          "manifestFingerprint",
          "executionComplete",
          "contractComplete",
          "requiredScopeComplete",
          "semanticReviewState");
  private static final Set<String> ARTIFACT_REFERENCE_FIELDS = Set.of("artifactId", "sha256");
  private static final Set<String> MODULE_FIELDS =
      Set.of("address", "moduleArtifactRoot", "moduleReceiptId", "moduleReceiptSha256");
  private static final Set<String> MODULE_ADDRESS_FIELDS =
      Set.of("runId", "analysisStepKey", "moduleNumber", "moduleKey");
  private static final Set<String> STEP_FIELDS =
      Set.of(
          "address",
          "analysisStepArtifactRoot",
          "analysisStepReceiptId",
          "analysisStepReceiptSha256");
  private static final Set<String> STEP_ADDRESS_FIELDS = Set.of("runId", "analysisStepKey");
  private static final Set<String> BASIS_FIELDS =
      Set.of("kind", "preparedSource", "legacyCapture", "snapshotId", "effectiveScopeDigest");
  private static final Set<String> PREPARED_FIELDS =
      Set.of("sourceVersionId", "publication", "schemaBundleRef", "artifactPolicyRegistryRef");
  private static final Set<String> LEGACY_FIELDS =
      Set.of("sourceRegistrationId", "snapshotId", "snapshotManifestRef", "captureReceiptRef");
  private static final Set<String> PROFILE_FIELDS =
      Arrays.stream(OntologyProfile.class.getRecordComponents())
          .map(component -> component.getName())
          .collect(java.util.stream.Collectors.toUnmodifiableSet());

  /** Compares the closed frozen profile with a typed profile without imposing set order. */
  public static boolean matchesFrozenProfile(JsonNode value, OntologyProfile requestProfile) {
    ObjectNode frozenProfile = object(value);
    requireFields(frozenProfile, PROFILE_FIELDS);
    for (String field :
        List.of("excludedMethodKeys", "excludedPathFragments", "specificMethodPathFragments")) {
      JsonNode entries = frozenProfile.get(field);
      if (!(entries instanceof ArrayNode)) throw invalid();
      Set<String> members = new HashSet<>();
      for (JsonNode member : entries) {
        if (!member.isTextual() || member.textValue().isBlank() || !members.add(member.textValue()))
          throw invalid();
      }
    }
    if (!frozenProfile.path("excludeConstructors").isBoolean()) throw invalid();
    for (String field :
        List.of("ratioNumerator", "ratioDenominator", "minimumCommonFeatures", "maxSpecificFrequency")) {
      JsonNode number = frozenProfile.get(field);
      if (number == null || !number.isIntegralNumber() || !number.canConvertToInt()) throw invalid();
    }
    for (String field : List.of("maxModelInputBytes", "maxModelOutputBytes")) {
      JsonNode number = frozenProfile.get(field);
      if (number == null || !number.isIntegralNumber()) throw invalid();
    }
    try {
      return JSON.treeToValue(frozenProfile, OntologyProfile.class).equals(requestProfile);
    } catch (JsonProcessingException | RuntimeException malformed) {
      throw invalid();
    }
  }

  public ObjectNode requestJson(AnalysisRunRequest request) {
    if (request == null
        || request.requestKind() != AnalysisRunRequest.RequestKind.ONTOLOGY_ANALYSIS) {
      throw invalid();
    }
    ObjectNode value = JsonNodeFactory.instance.objectNode();
    value.put(
        "schemaVersion",
        request.ontologyInputs().scopeSelection() == null ? REQUEST_SCHEMA : SCOPED_REQUEST_SCHEMA);
    value.put("requestKind", AnalysisRunRequest.RequestKind.ONTOLOGY_ANALYSIS.name());
    value.set("ontologyInputs", inputsJson(request.ontologyInputs()));
    selectedSourceBasis(value.putObject("selectedSourceBasis"), request.selectedSourceBasis());
    return value;
  }

  public AnalysisRunRequest requestFromJson(ObjectNode value) {
    requireFields(value, REQUEST_FIELDS);
    String schema = text(value, "schemaVersion");
    if (!(REQUEST_SCHEMA.equals(schema) || SCOPED_REQUEST_SCHEMA.equals(schema))
        || !AnalysisRunRequest.RequestKind.ONTOLOGY_ANALYSIS
            .name()
            .equals(text(value, "requestKind"))) {
      throw invalid();
    }
    OntologyRunInputs inputs =
        inputsFromJson(object(value.path("ontologyInputs")), SCOPED_REQUEST_SCHEMA.equals(schema));
    return AnalysisRunRequest.ontology(
        inputs, selectedSourceBasis(value.path("selectedSourceBasis")));
  }

  public ObjectNode outputJson(AnalysisRunOutput output) {
    if (output == null || output.ontologyOutput() == null) {
      throw invalid();
    }
    ObjectNode value = JsonNodeFactory.instance.objectNode();
    value.put("schemaVersion", isScopedOutput(output.ontologyOutput().kind())
        ? SCOPED_OUTPUT_SCHEMA : OUTPUT_SCHEMA);
    value.set("ontologyOutput", ontologyOutputJson(output.ontologyOutput()));
    return value;
  }

  public AnalysisRunOutput outputFromJson(ObjectNode value) {
    requireFields(value, OUTPUT_FIELDS);
    String schema = text(value, "schemaVersion");
    if (!OUTPUT_SCHEMA.equals(schema) && !SCOPED_OUTPUT_SCHEMA.equals(schema)) {
      throw invalid();
    }
    OntologyRunOutput output = ontologyOutputFromJson(object(value.path("ontologyOutput")));
    if (isScopedOutput(output.kind()) != SCOPED_OUTPUT_SCHEMA.equals(schema)) {
      throw invalid();
    }
    return AnalysisRunOutput.ontology(output);
  }

  private static boolean isScopedOutput(OntologyRunOutput.Kind kind) {
    return kind == OntologyRunOutput.Kind.ONTOLOGY_SCOPED_SINGLE
        || kind == OntologyRunOutput.Kind.ONTOLOGY_SCOPED_CATALOG;
  }

  /** Encodes the strict runtime wire representation of one selected source basis. */
  public static ObjectNode encodeSelectedSourceBasis(SelectedSourceBasis basis) {
    ObjectNode value = JsonNodeFactory.instance.objectNode();
    selectedSourceBasis(value, basis);
    return value;
  }

  /** Decodes only the strict runtime wire representation of one selected source basis. */
  public static SelectedSourceBasis decodeSelectedSourceBasis(ObjectNode value) {
    if (value == null) throw invalid();
    return selectedSourceBasis(value);
  }

  private static ObjectNode inputsJson(OntologyRunInputs inputs) {
    ObjectNode value = JsonNodeFactory.instance.objectNode();
    value.put("operation", inputs.operation().name());
    value.set("evidenceInput", evidenceJson(inputs.evidenceInput()));
    nullableRecord(value, "navigationPublication", inputs.navigationPublication());
    nullableStep(value, "persistencePublication", inputs.persistencePublication());
    ObjectNode profile = object(JSON.valueToTree(inputs.profile()));
    requireFields(profile, PROFILE_FIELDS);
    value.set("profile", profile);
    value.put("manifestFingerprint", inputs.manifestFingerprint());
    ArrayNode tasks = value.putArray("selectedTaskRefs");
    inputs.selectedTaskRefs().stream().sorted().forEach(tasks::add);
    nullableModule(value, "firstRoundCheckpoint", inputs.firstRoundCheckpoint());
    artifactReference(
        value.putObject("modelExecutionConfigurationRef"), inputs.modelExecutionConfigurationRef());
    if (inputs.scopeSelection() != null) {
      ObjectNode scope = value.putObject("scopeSelection");
      scope.put("mode", inputs.scopeSelection().mode());
      scope.put("receiptSha256", inputs.scopeSelection().receiptSha256());
      if (inputs.scopeSelection().readingKind() == null) scope.putNull("readingKind");
      else scope.put("readingKind", inputs.scopeSelection().readingKind().name());
      scope.set("prerequisiteRuns", prerequisiteRunsToJson(inputs.scopeSelection().prerequisiteRuns()));
    }
    return value;
  }

  /** Encodes the runtime prerequisite directory using its explicit wire representation. */
  public static ArrayNode prerequisiteRunsToJson(List<OntologyRunInputs.PrerequisiteRun> prerequisites) {
    ArrayNode result = JsonNodeFactory.instance.arrayNode();
    for (OntologyRunInputs.PrerequisiteRun prerequisite : prerequisites) {
      ObjectNode item = result.addObject();
      item.put("runId", prerequisite.runId().value());
      module(item.putObject("checkpoint"), prerequisite.checkpoint());
      item.put("sourceKey", prerequisite.sourceKey());
      item.put("useManifestSha256", prerequisite.useManifestSha256());
      item.put("outcomeTaskRefsSha256", prerequisite.outcomeTaskRefsSha256());
    }
    return result;
  }

  private static OntologyRunInputs inputsFromJson(ObjectNode value, boolean scoped) {
    Set<String> fields = new HashSet<>(INPUT_FIELDS);
    if (scoped) fields.add("scopeSelection");
    requireFields(value, fields);
    List<String> tasks = sortedDistinctStrings(value.path("selectedTaskRefs"));
    ObjectNode profile = object(value.path("profile"));
    requireFields(profile, PROFILE_FIELDS);
    try {
      return new OntologyRunInputs(
          OntologyRunInputs.Operation.valueOf(text(value, "operation")),
          evidenceFromJson(object(value.path("evidenceInput"))),
          nullableRecord(value.path("navigationPublication"), ProgramGraphsReference.class),
          nullableStep(value.path("persistencePublication")),
          JSON.treeToValue(profile, OntologyProfile.class),
          text(value, "manifestFingerprint"),
          Set.copyOf(tasks),
          nullableModule(value.path("firstRoundCheckpoint")),
          artifactReference(value.path("modelExecutionConfigurationRef")),
          scoped ? scopeSelection(value.path("scopeSelection")) : null);
    } catch (JsonProcessingException | RuntimeException invalid) {
      throw invalid();
    }
  }

  private static OntologyRunInputs.ScopedSelection scopeSelection(JsonNode value) {
    ObjectNode scope = object(value);
    requireFields(scope, Set.of("mode", "receiptSha256", "readingKind", "prerequisiteRuns"));
    JsonNode kindNode = scope.get("readingKind");
    OntologyUseKind kind = kindNode.isNull() ? null : OntologyUseKind.valueOf(text(scope, "readingKind"));
    if (!(scope.get("prerequisiteRuns") instanceof ArrayNode array)) throw invalid();
    List<OntologyRunInputs.PrerequisiteRun> prerequisites = new ArrayList<>();
    for (JsonNode node : array) {
      ObjectNode item = object(node);
      requireFields(item, Set.of("runId", "checkpoint", "sourceKey", "useManifestSha256", "outcomeTaskRefsSha256"));
      prerequisites.add(new OntologyRunInputs.PrerequisiteRun(
          AnalysisRunId.parse(text(item, "runId")), module(item.path("checkpoint")),
          text(item, "sourceKey"), text(item, "useManifestSha256"), text(item, "outcomeTaskRefsSha256")));
    }
    return new OntologyRunInputs.ScopedSelection(text(scope, "mode"), text(scope, "receiptSha256"), kind, prerequisites);
  }

  private static ObjectNode evidenceJson(OntologyMaterialInput evidence) {
    ObjectNode value = JsonNodeFactory.instance.objectNode();
    step(value.putObject("step05Reference"), evidence.step05Reference());
    value.put("expectedRunId", evidence.expectedRunId().value());
    selectedSourceBasis(
        value.putObject("independentlySelectedBasis"), evidence.independentlySelectedBasis());
    value.set("expectedControls", JSON.valueToTree(evidence.expectedControls()));
    value.put("entrySchema", evidence.entrySchema());
    return value;
  }

  private static OntologyMaterialInput evidenceFromJson(ObjectNode value) {
    requireFields(value, EVIDENCE_FIELDS);
    try {
      return new OntologyMaterialInput(
          step(value.path("step05Reference")),
          AnalysisRunId.parse(text(value, "expectedRunId")),
          selectedSourceBasis(value.path("independentlySelectedBasis")),
          JSON.treeToValue(
              value.path("expectedControls"),
              org.sourceanalysis.app.artifact.ArtifactControls.class),
          text(value, "entrySchema"));
    } catch (JsonProcessingException | RuntimeException invalid) {
      throw invalid();
    }
  }

  private static ObjectNode ontologyOutputJson(OntologyRunOutput output) {
    ObjectNode value = JsonNodeFactory.instance.objectNode();
    value.put("kind", output.kind().name());
    nullableModule(value, "singleCheckpoint", output.singleCheckpoint());
    nullableModule(value, "catalogCheckpoint", output.catalogCheckpoint());
    step(value.putObject("evidencePublication"), output.evidencePublication());
    selectedSourceBasis(value.putObject("sourceBasis"), output.sourceBasis());
    value.put("manifestFingerprint", output.manifestFingerprint());
    value.put("executionComplete", output.executionComplete());
    value.put("contractComplete", output.contractComplete());
    value.put("requiredScopeComplete", output.requiredScopeComplete());
    value.put("semanticReviewState", output.semanticReviewState());
    return value;
  }

  private static OntologyRunOutput ontologyOutputFromJson(ObjectNode value) {
    requireFields(value, ONTOLOGY_OUTPUT_FIELDS);
    if (!value.path("executionComplete").isBoolean()
        || !value.path("contractComplete").isBoolean()
        || !value.path("requiredScopeComplete").isBoolean()) {
      throw invalid();
    }
    try {
      return new OntologyRunOutput(
          OntologyRunOutput.Kind.valueOf(text(value, "kind")),
          nullableModule(value.path("singleCheckpoint")),
          nullableModule(value.path("catalogCheckpoint")),
          step(value.path("evidencePublication")),
          selectedSourceBasis(value.path("sourceBasis")),
          text(value, "manifestFingerprint"),
          value.path("executionComplete").booleanValue(),
          value.path("contractComplete").booleanValue(),
          value.path("requiredScopeComplete").booleanValue(),
          text(value, "semanticReviewState"));
    } catch (RuntimeException invalid) {
      throw invalid();
    }
  }

  private static void artifactReference(ObjectNode value, ArtifactReference reference) {
    value.put("artifactId", reference.artifactId().value());
    value.put("sha256", reference.sha256().value());
  }

  private static ArtifactReference artifactReference(JsonNode value) {
    ObjectNode object = object(value);
    requireFields(object, ARTIFACT_REFERENCE_FIELDS);
    return new ArtifactReference(
        ArtifactId.parse(text(object, "artifactId")), Sha256Digest.parse(text(object, "sha256")));
  }

  private static void step(ObjectNode value, AnalysisStepPublicationReference reference) {
    ObjectNode address = value.putObject("address");
    address.put("runId", reference.address().runId().value());
    address.put("analysisStepKey", reference.address().analysisStepKey().wireValue());
    value.put("analysisStepArtifactRoot", reference.analysisStepArtifactRoot().value());
    value.put("analysisStepReceiptId", reference.analysisStepReceiptId().value());
    value.put("analysisStepReceiptSha256", reference.analysisStepReceiptSha256().value());
  }

  private static AnalysisStepPublicationReference step(JsonNode value) {
    ObjectNode object = object(value);
    requireFields(object, STEP_FIELDS);
    ObjectNode address = object(object.path("address"));
    requireFields(address, STEP_ADDRESS_FIELDS);
    return new AnalysisStepPublicationReference(
        new AnalysisStepPublicationAddress(
            AnalysisRunId.parse(text(address, "runId")),
            org.sourceanalysis.app.artifact.AnalysisStepKey.parse(
                text(address, "analysisStepKey"))),
        org.sourceanalysis.app.artifact.AnalysisStepArtifactRoot.parse(
            text(object, "analysisStepArtifactRoot")),
        org.sourceanalysis.app.artifact.AnalysisStepReceiptId.parse(
            text(object, "analysisStepReceiptId")),
        Sha256Digest.parse(text(object, "analysisStepReceiptSha256")));
  }

  private static void nullableStep(
      ObjectNode parent, String field, AnalysisStepPublicationReference value) {
    if (value == null) parent.putNull(field);
    else step(parent.putObject(field), value);
  }

  private static AnalysisStepPublicationReference nullableStep(JsonNode value) {
    return value.isNull() ? null : step(value);
  }

  private static void module(ObjectNode value, ModulePublicationReference reference) {
    if (!(reference.address() instanceof AnalysisStepModuleAddress address)) throw invalid();
    ObjectNode addressValue = value.putObject("address");
    addressValue.put("runId", address.runId().value());
    addressValue.put("analysisStepKey", address.analysisStepKey().wireValue());
    addressValue.put("moduleNumber", address.moduleNumber());
    addressValue.put("moduleKey", address.moduleKey());
    value.put("moduleArtifactRoot", reference.moduleArtifactRoot().value());
    value.put("moduleReceiptId", reference.moduleReceiptId().value());
    value.put("moduleReceiptSha256", reference.moduleReceiptSha256().value());
  }

  private static ModulePublicationReference module(JsonNode value) {
    ObjectNode object = object(value);
    requireFields(object, MODULE_FIELDS);
    ObjectNode address = object(object.path("address"));
    requireFields(address, MODULE_ADDRESS_FIELDS);
    if (!address.path("moduleNumber").isInt()) throw invalid();
    return new ModulePublicationReference(
        new AnalysisStepModuleAddress(
            AnalysisRunId.parse(text(address, "runId")),
            org.sourceanalysis.app.artifact.AnalysisStepKey.parse(text(address, "analysisStepKey")),
            address.path("moduleNumber").intValue(),
            text(address, "moduleKey")),
        ModuleArtifactRoot.parse(text(object, "moduleArtifactRoot")),
        ModuleReceiptId.parse(text(object, "moduleReceiptId")),
        Sha256Digest.parse(text(object, "moduleReceiptSha256")));
  }

  private static void nullableModule(
      ObjectNode parent, String field, ModulePublicationReference value) {
    if (value == null) parent.putNull(field);
    else module(parent.putObject(field), value);
  }

  private static ModulePublicationReference nullableModule(JsonNode value) {
    return value.isNull() ? null : module(value);
  }

  private static void selectedSourceBasis(ObjectNode value, SelectedSourceBasis basis) {
    if (basis == null) throw invalid();
    value.put("kind", basis.kind().name());
    value.put("snapshotId", basis.snapshotId().value());
    value.put("effectiveScopeDigest", basis.effectiveScopeDigest().value());
    if (basis.kind() == SelectedSourceBasis.Kind.PREPARED_V1) {
      PreparedSourceReference prepared = basis.preparedSource();
      ObjectNode node = value.putObject("preparedSource");
      node.put("sourceVersionId", prepared.sourceVersionId().value());
      step(node.putObject("publication"), prepared.publication());
      artifactReference(node.putObject("schemaBundleRef"), prepared.schemaBundleRef());
      artifactReference(
          node.putObject("artifactPolicyRegistryRef"),
          new ArtifactReference(
              prepared.artifactPolicyRegistryRef().artifactId(),
              prepared.artifactPolicyRegistryRef().sha256()));
      value.putNull("legacyCapture");
    } else {
      SourceRegistrationReference legacy = basis.legacyCapture();
      ObjectNode node = value.putObject("legacyCapture");
      node.put("sourceRegistrationId", legacy.sourceRegistrationId().value());
      node.put("snapshotId", legacy.snapshotId());
      artifactReference(node.putObject("snapshotManifestRef"), legacy.snapshotManifestRef());
      artifactReference(node.putObject("captureReceiptRef"), legacy.captureReceiptRef());
      value.putNull("preparedSource");
    }
  }

  private static SelectedSourceBasis selectedSourceBasis(JsonNode value) {
    ObjectNode object = object(value);
    requireFields(object, BASIS_FIELDS);
    try {
      SelectedSourceBasis.Kind kind = SelectedSourceBasis.Kind.valueOf(text(object, "kind"));
      ArtifactId snapshotId = ArtifactId.parse(text(object, "snapshotId"));
      Sha256Digest scope = Sha256Digest.parse(text(object, "effectiveScopeDigest"));
      if (kind == SelectedSourceBasis.Kind.PREPARED_V1) {
        if (!object.path("legacyCapture").isNull()) throw invalid();
        ObjectNode prepared = object(object.path("preparedSource"));
        requireFields(prepared, PREPARED_FIELDS);
        return new SelectedSourceBasis(
            kind,
            new PreparedSourceReference(
                ArtifactId.parse(text(prepared, "sourceVersionId")),
                step(prepared.path("publication")),
                artifactReference(prepared.path("schemaBundleRef")),
                new ArtifactPolicyRegistryReference(
                    artifactReference(prepared.path("artifactPolicyRegistryRef")).artifactId(),
                    artifactReference(prepared.path("artifactPolicyRegistryRef")).sha256())),
            null,
            snapshotId,
            scope);
      }
      if (!object.path("preparedSource").isNull()) throw invalid();
      ObjectNode legacy = object(object.path("legacyCapture"));
      requireFields(legacy, LEGACY_FIELDS);
      return new SelectedSourceBasis(
          kind,
          null,
          new SourceRegistrationReference(
              ArtifactId.parse(text(legacy, "sourceRegistrationId")),
              text(legacy, "snapshotId"),
              artifactReference(legacy.path("snapshotManifestRef")),
              artifactReference(legacy.path("captureReceiptRef"))),
          snapshotId,
          scope);
    } catch (RuntimeException invalid) {
      throw invalid();
    }
  }

  private static void nullableRecord(ObjectNode parent, String field, Object value) {
    if (value == null) parent.putNull(field);
    else parent.set(field, JSON.valueToTree(value));
  }

  private static <T> T nullableRecord(JsonNode value, Class<T> type) {
    if (value.isNull()) return null;
    try {
      return JSON.treeToValue(value, type);
    } catch (JsonProcessingException invalid) {
      throw invalid();
    }
  }

  private static List<String> sortedDistinctStrings(JsonNode value) {
    if (!value.isArray()) throw invalid();
    List<String> result = new ArrayList<>();
    String previous = null;
    for (JsonNode item : value) {
      if (!item.isTextual()
          || item.textValue().isBlank()
          || (previous != null && previous.compareTo(item.textValue()) >= 0)) throw invalid();
      previous = item.textValue();
      result.add(previous);
    }
    return List.copyOf(result);
  }

  private static ObjectNode object(JsonNode value) {
    if (!(value instanceof ObjectNode object)) throw invalid();
    return object;
  }

  private static String text(ObjectNode value, String field) {
    JsonNode node = value.path(field);
    if (!node.isTextual() || node.textValue().isBlank()) throw invalid();
    return node.textValue();
  }

  private static void requireFields(ObjectNode value, Set<String> expected) {
    Set<String> actual = new HashSet<>();
    value.fieldNames().forEachRemaining(actual::add);
    if (!actual.equals(expected)) throw invalid();
  }

  private static IllegalArgumentException invalid() {
    return new IllegalArgumentException("ONTOLOGY_RUNTIME_CODEC_INVALID");
  }
}
