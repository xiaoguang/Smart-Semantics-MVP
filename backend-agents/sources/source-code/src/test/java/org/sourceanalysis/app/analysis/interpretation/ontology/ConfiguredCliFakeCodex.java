package org.sourceanalysis.app.analysis.interpretation.ontology;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.sourceanalysis.app.adapter.provider.StructuredModelRequest;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;
import org.sourceanalysis.app.artifact.ImmutableBytes;

/** Small child-process responder for the configured CLI transport proof. */
public final class ConfiguredCliFakeCodex {
  private static final CanonicalJsonCodec CODEC = new CanonicalJsonCodec();
  private static final String INPUT_MARKER = "结构化输入：\n";
  private static final String SCHEMA_MARKER = "\n\n只返回与提供 JSON Schema";
  private static final String SOURCE_CONSTRAINED_BUILD_TASK_ENV =
      "P11_CONFIGURED_FAKE_SOURCE_CONSTRAINED_BUILD_TASK_KEY";
  private static final String SOURCE_CONSTRAINED_PATCH_TASK_ENV =
      "P11_CONFIGURED_FAKE_SOURCE_CONSTRAINED_PATCH_TASK_KEY";
  private static final String PROTECTED_V18_PATCH_TASK_ENV =
      "P11_CONFIGURED_FAKE_PROTECTED_V18_PATCH_TASK_KEY";
  private static final String PROTECTED_V18_INVALID_JSON_PATCH_TASK_ENV =
      "P11_CONFIGURED_FAKE_PROTECTED_V18_INVALID_JSON_PATCH_TASK_KEY";
  private static final String PROTECTED_V18_ISOLATED_ENDPOINT_FIX_ENV =
      "P11_CONFIGURED_FAKE_PROTECTED_V18_ISOLATED_ENDPOINT_FIX";
  private static final String PROTECTED_V18_ISOLATED_ENDPOINT_KEY_ENV =
      "P11_CONFIGURED_FAKE_PROTECTED_V18_ISOLATED_ENDPOINT_KEY";
  private static final String R3_GENERAL_LINK_BINDING_TASK_ENV =
      "P11_CONFIGURED_FAKE_R3_GENERAL_LINK_BINDING_TASK_REF";
  private static final String R3_GENERAL_LINK_BINDING_NAME_ENV =
      "P11_CONFIGURED_FAKE_R3_GENERAL_LINK_BINDING_NAME";
  private static final String LOCAL_TWO_ENTITY_FIXTURE_ENV =
      "P11_CONFIGURED_FAKE_LOCAL_TWO_ENTITY_FIXTURE";
  private static final String R3_GENERAL_LINK_SECOND_LEFT_ENTITY_TASK_ENV =
      "P11_CONFIGURED_FAKE_R3_GENERAL_LINK_SECOND_LEFT_ENTITY_TASK_REF";
  private static final String R2_GENERAL_LINK_BINDING_TASK_ENV =
      "P11_CONFIGURED_FAKE_R2_GENERAL_LINK_BINDING_TASK_REF";
  private static final String SINGLE_BINDING_QUANTITY_FIXTURE_ENV =
      "P11_CONFIGURED_FAKE_SINGLE_BINDING_QUANTITY_FIXTURE";

  private ConfiguredCliFakeCodex() {}

  public static void main(String[] arguments) throws Exception {
    if (arguments.length != 3) {
      throw new IllegalArgumentException("fake Codex requires schema, output, and prompt files");
    }
    Path schemaFile = Path.of(arguments[0]);
    Path outputFile = Path.of(arguments[1]);
    String prompt = Files.readString(Path.of(arguments[2]), StandardCharsets.UTF_8);
    JsonNode schema = CODEC.parseCanonical(ImmutableBytes.copyOf(Files.readAllBytes(schemaFile)));
    if (java.util.Set.of("ontology-native-reading-review-response", "ontology-issue-guided-native-response", "ontology-existing-claim-response",
        "ontology-existing-claim-with-program-material-menu-response")
        .contains(schema.at("/properties/schemaVersion/const").asText())) {
      ConfiguredNativeReviewFakeCodex.main(arguments); return;
    }
    String declaredTaskKey = schema.path("properties").path("taskKey").path("const").asText();
    if (schema.path("properties").path("patch").isObject()
        && declaredTaskKey.equals(System.getenv(PROTECTED_V18_PATCH_TASK_ENV))) {
      if (declaredTaskKey.equals(System.getenv(PROTECTED_V18_INVALID_JSON_PATCH_TASK_ENV))) {
        Files.write(outputFile, "{\"schemaVersion\":".getBytes(StandardCharsets.UTF_8));
        return;
      }
      Files.write(
          outputFile,
          CODEC
              .encodeCanonical(protectedV18PatchResponse(declaredTaskKey, prompt, schema))
              .copyToByteArray());
      return;
    }
    if (schema.path("properties").path("patch").isObject()
        && declaredTaskKey.equals(System.getenv(SOURCE_CONSTRAINED_PATCH_TASK_ENV))) {
      Files.write(
          outputFile,
          CODEC
              .encodeCanonical(sourceConstrainedPatchResponse(declaredTaskKey, prompt, schema))
              .copyToByteArray());
      return;
    }
    if (isBuildRefinementSchema(schema)) {
      String taskKey = schema.path("properties").path("taskKey").path("const").asText();
      if (taskKey.equals(System.getenv(SOURCE_CONSTRAINED_BUILD_TASK_ENV))) {
        Files.write(
            outputFile,
            CODEC
                .encodeCanonical(sourceConstrainedBuildResponse(taskKey, prompt, schema))
                .copyToByteArray());
        return;
      }
      if (taskKey.equals(System.getenv("P11_CONFIGURED_FAKE_INVALID_JSON_TASK_KEY"))) {
        Files.write(outputFile, "{\"schemaVersion\":".getBytes(StandardCharsets.UTF_8));
        return;
      }
      if (taskKey.equals(System.getenv("P11_CONFIGURED_FAKE_SCHEMA_INVALID_TASK_KEY"))) {
        ObjectNode response = emptyBuildRefinementResponse(taskKey);
        response.put("fixtureBadShape", true);
        Files.write(outputFile, CODEC.encodeCanonical(response).copyToByteArray());
        return;
      }
      Files.write(
          outputFile,
          CODEC.encodeCanonical(emptyBuildRefinementResponse(taskKey)).copyToByteArray());
      return;
    }
    String taskRef = schema.path("properties").path("taskRef").path("const").asText();
    String kindName = schema.path("properties").path("kind").path("const").asText();
    if (taskRef.isBlank() || kindName.isBlank()) {
      throw new IllegalArgumentException("structured schema has no use identity");
    }
    int start = prompt.indexOf(INPUT_MARKER);
    int end = prompt.lastIndexOf(SCHEMA_MARKER);
    if (start < 0 || end <= start) {
      throw new IllegalArgumentException("structured prompt envelope is missing");
    }
    JsonNode input =
        CODEC.parseStrictJson(
            ImmutableBytes.copyOf(
                prompt.substring(start + INPUT_MARKER.length(), end)
                    .getBytes(StandardCharsets.UTF_8)));
    if (!(input instanceof ObjectNode inputObject)) {
      throw new IllegalArgumentException("structured input is not an object");
    }

    OntologyUseKind kind = OntologyUseKind.valueOf(kindName);
    ObjectNode responseInput = inputObject.deepCopy();
    if ("ontology-model-reading-with-shared-navigation".equals(inputObject.path("schemaVersion").asText()))
      decodeVisibleSourceUnits(responseInput);
    UseTaskManifest.Task task = taskFromInput(responseInput, taskRef, kind);
    PreparedUse preparedUse =
        new PreparedUse(
            task,
            responseInput,
            JsonNodeFactory.instance.objectNode(),
            JsonNodeFactory.instance.objectNode());
    StructuredModelRequest request =
        new StructuredModelRequest(
            taskRef,
            kind.name(),
            "configured CLI fixture response",
            CODEC.encodeCanonical(inputObject),
            CODEC.encodeCanonical(schema),
            2_000_000);
    PreparedOntologyUseRequest prepared =
        new PreparedOntologyUseRequest(
            preparedUse,
            request,
            "c".repeat(64),
            schema,
            JsonNodeFactory.instance.objectNode(),
            JsonNodeFactory.instance.objectNode().put("fixture", "configured-cli"));
    ObjectNode response;
    if (kind == OntologyUseKind.REFERENCE
        && "urn:sourceanalysis:ontology-reference-response-v3"
            .equals(schema.path("$id").asText())) {
      response = corroboratedReferenceV3Response(prepared);
    } else if (kind == OntologyUseKind.REFERENCE
        && ("urn:sourceanalysis:ontology-reference-response-v2".equals(schema.path("$id").asText())
            || ReferenceReadingCapability.SELECTED_ENDPOINTS_WITH_QUOTES.referenceProtocol().equals(schema.path("$id").asText()))) {
      String kindVariant = inputObject.path("task").path("kindVariant").asText();
      response =
          switch (kindVariant) {
            case "SOURCE_SELECTION" -> OntologyScopedReferenceValidationTest.sourceResponse(prepared);
            case "GENERAL_LINK" ->
                prepared.packet().task().taskRef().equals(System.getenv(R2_GENERAL_LINK_BINDING_TASK_ENV))
                    ? OntologyScopedReferenceValidationTest.generalHasBindingResponseFromVisibleInput(prepared)
                    : OntologyScopedReferenceValidationTest.generalNoLinkResponseFromVisibleInput(prepared);
            default ->
                throw new IllegalArgumentException(
                    "unsupported REFERENCE v2 fixture variant: " + kindVariant);
          };
      if (ReferenceReadingCapability.SELECTED_ENDPOINTS_WITH_QUOTES.referenceProtocol().equals(schema.path("$id").asText())) {
        String root = "SOURCE_SELECTION".equals(kindVariant) ? "comparisons" : "linkResults";
        for (JsonNode scene : response.path(root)) for (JsonNode binding : scene.path("bindings")) {
          String key = binding.path("SOURCE_SELECTION".equals(kindVariant) ? "sourceEntityKey" : "leftEntityKey").asText();
          ObjectNode relation = (ObjectNode) binding.path("relation");
          boolean forward = relation.path("fromEntityRef").equals(inputObject.path("entityCatalog").path(key));
          relation.remove(List.of("fromEntityRef", "toEntityRef"));
          relation.put("direction", forward ? "FIRST_TO_SECOND" : "SECOND_TO_FIRST");
        }
      }
    } else if (kind == OntologyUseKind.BUSINESS_BINDING
        && "urn:sourceanalysis:ontology-business-binding-response-v2"
            .equals(schema.path("$id").asText())) {
      response = businessV2ResponseFromVisibleInput(prepared);
    } else {
      response =
          kind == OntologyUseKind.LOCAL
                  && "1".equals(System.getenv(LOCAL_TWO_ENTITY_FIXTURE_ENV))
              ? localResponseWithSecondEntity(prepared)
              : OntologyUseP06Fixture.validResponse(prepared);
    }
    Files.write(outputFile, CODEC.encodeCanonical(response).copyToByteArray());
  }

  private static ObjectNode corroboratedReferenceV3Response(
      PreparedOntologyUseRequest prepared) {
    boolean sourceSelection =
        "SOURCE_SELECTION"
            .equals(prepared.packet().task().recipe().path("kindVariant").asText());
    ObjectNode response =
        sourceSelection
            ? OntologyScopedReferenceValidationTest.sourceResponseV3(prepared)
            : OntologyScopedReferenceValidationTest.generalNoLinkResponseFromVisibleInput(prepared);
    String selectionKey = prepared.packet().task().recipe().path("selectionKey").asText();
    String selectedUnitKey = null;
    List<JsonNode> issuedUnits =
        OntologyScopedReferenceValidationTest.referenceEvidenceUnits(prepared.packet().input());
    for (JsonNode unit : issuedUnits) {
      for (JsonNode selected : unit.path("selectionRefs")) {
        if (selectionKey.equals(selected.asText())) {
          selectedUnitKey = unit.path("unitKey").asText();
          break;
        }
      }
      if (selectedUnitKey != null) break;
    }
    if (selectedUnitKey == null && !sourceSelection) {
      if (!issuedUnits.isEmpty()) selectedUnitKey = issuedUnits.get(0).path("unitKey").asText();
    }
    if (selectedUnitKey == null || selectedUnitKey.isBlank()) {
      throw new IllegalArgumentException("R-v3 fixture has no unit for the selected position");
    }

    if (!sourceSelection
        && prepared.packet().task().taskRef().equals(System.getenv(R3_GENERAL_LINK_BINDING_TASK_ENV))) {
      return neutralGeneralLinkV3BindingResponse(prepared, selectedUnitKey);
    }

    if (sourceSelection) {
      JsonNode comparisons = response.path("comparisons");
      var scenes = comparisons.fields();
      while (scenes.hasNext()) {
        var sceneEntry = scenes.next();
        ObjectNode scene = (ObjectNode) sceneEntry.getValue();
        String sceneSelectionKey =
            prepared.packet().input().path("fixedComparisons").path(sceneEntry.getKey())
                .path("selectionKey").asText();
        String sceneUnitKey = unitForSelection(prepared, sceneSelectionKey);
        ArrayNode bindings = (ArrayNode) scene.path("bindings");
        for (JsonNode value : bindings) {
          String sourceAlias = value.path("sourceEntityKey").asText();
          String currentAlias = value.path("currentEntityKey").asText();
          confirmAlias(response, sourceAlias, sceneUnitKey);
          confirmAlias(response, currentAlias, sceneUnitKey);
          ObjectNode sourceMatch = scene.with("sourceMatches").with(sourceAlias);
          sourceMatch.put("matchesSelectedSource", "YES");
          sourceMatch.withArray("evidence").removeAll();
          sourceMatch.withArray("evidence").addObject().put("unitKey", sceneUnitKey);
        }
      }
    } else replaceQuotedEvidenceWithUnitKeys(response, selectedUnitKey);
    return response;
  }

  static ObjectNode neutralGeneralLinkV3BindingResponse(
      PreparedOntologyUseRequest prepared, String unitKey) {
    if (!"GENERAL_LINK".equals(prepared.packet().task().recipe().path("kindVariant").asText())) {
      throw new IllegalArgumentException("neutral R-v3 binding fixture requires GENERAL_LINK");
    }
    ObjectNode response =
        OntologyScopedReferenceValidationTest.generalNoLinkResponseFromVisibleInput(prepared);
    replaceQuotedEvidenceWithUnitKeys(response, unitKey);
    addNeutralGeneralLinkBinding(prepared, response, unitKey);
    String proposedName = System.getenv(R3_GENERAL_LINK_BINDING_NAME_ENV);
    if (proposedName != null && !proposedName.isBlank()) {
      String pairKey = prepared.packet().input().path("fixedLinkPairs").fieldNames().next();
      ObjectNode binding =
          (ObjectNode) response.path("linkResults").path(pairKey).path("bindings").path(0);
      ((ObjectNode) binding.path("relation")).put("businessName", proposedName);
    }
    return response;
  }

  private static void addNeutralGeneralLinkBinding(
      PreparedOntologyUseRequest prepared, ObjectNode response, String unitKey) {
    ObjectNode input = prepared.packet().input();
    var pairKeys = input.path("fixedLinkPairs").fieldNames();
    if (!pairKeys.hasNext()) {
      throw new IllegalArgumentException("flagged R-v3 GENERAL_LINK task has no issued fixed pair");
    }
    String pairKey = pairKeys.next();
    JsonNode pair = input.path("fixedLinkPairs").path(pairKey);
    JsonNode leftDefinitions = pair.path("leftDefinitions");
    String leftKey = leftDefinitions.path(0).asText();
    if (prepared.packet().task().taskRef().equals(
        System.getenv(R3_GENERAL_LINK_SECOND_LEFT_ENTITY_TASK_ENV))) {
      if (!leftDefinitions.isArray() || leftDefinitions.size() < 2) {
        throw new IllegalArgumentException(
            "P1 GENERAL_LINK fixture has fewer than two issued left-side definitions");
      }
      leftKey = leftDefinitions.path(1).asText();
    }
    String rightKey = pair.path("rightDefinitions").path(0).asText();
    if (leftKey.isBlank()
        || rightKey.isBlank()
        || !input.path("entityCatalog").path(leftKey).isObject()
        || !input.path("entityCatalog").path(rightKey).isObject()) {
      throw new IllegalArgumentException(
          "flagged R-v3 GENERAL_LINK task has no issued endpoint aliases");
    }
    ObjectNode link = (ObjectNode) response.path("linkResults").path(pairKey);
    if (!"NO_LINK".equals(link.path("state").asText())) {
      throw new IllegalArgumentException("neutral GENERAL_LINK fixture expected its original NO_LINK result");
    }
    link.put("state", "HAS_BINDINGS");
    link.withArray("gaps").removeAll();
    ObjectNode binding = link.putArray("bindings").addObject();
    binding.put("leftEntityKey", leftKey).put("rightEntityKey", rightKey);
    binding.set("relation", neutralGeneralRelation(unitKey));
    binding.set("linkAssessment", neutralSupportedLinkAssessment(unitKey));
    confirmAlias(response, leftKey, unitKey);
    confirmAlias(response, rightKey, unitKey);
  }

  private static ObjectNode localResponseWithSecondEntity(
      PreparedOntologyUseRequest prepared) {
    ObjectNode response = OntologyUseP06Fixture.validResponse(prepared);
    JsonNode entitiesNode = response.path("ontology").path("entities");
    if (!(entitiesNode instanceof ArrayNode entities) || entities.size() != 1) {
      throw new IllegalArgumentException(
          "P1 LOCAL fixture requires the existing single schema-valid entity response");
    }
    ObjectNode second = ((ObjectNode) entities.get(0)).deepCopy();
    second
        .put("businessName", "P1 neutral second issued entity")
        .put("meaning", "A second distinct candidate emitted by the same saved LOCAL task")
        .put("responsibility", "P1 neutral second entity responsibility");
    entities.add(second);
    return response;
  }

  private static ObjectNode neutralGeneralRelation(String unitKey) {
    ObjectNode relation = JsonNodeFactory.instance.objectNode();
    relation
        .put("nature", "BUSINESS_INTERPRETATION")
        .put("businessName", "Neutral configured GENERAL_LINK fixture")
        .put("meaning", "One test-only relation between the issued fixed aliases")
        .put("direction", "FIRST_TO_SECOND")
        .put("relationKind", "UNKNOWN")
        .put("mechanism", "Neutral test fixture");
    relation.putArray("conditions");
    relation.putArray("evidence").addObject().put("unitKey", unitKey);
    relation
        .putArray("limitations")
        .add("Test-only configured response; no business conclusion.");
    relation.set("carrier", unknownValue("The neutral fixture does not assert a carrier field."));
    relation.set("optional", unknownValue("The neutral fixture does not assert optionality."));
    ObjectNode cardinality = relation.putObject("cardinality");
    cardinality.set("from", neutralMultiplicity());
    cardinality.set("to", neutralMultiplicity());
    return relation;
  }

  private static ObjectNode neutralSupportedLinkAssessment(String unitKey) {
    ObjectNode result = JsonNodeFactory.instance.objectNode();
    result
        .put("mechanism", "Neutral configured GENERAL_LINK fixture")
        .put("state", "SUPPORTED");
    result.putArray("conditions");
    result.set("direction", knownValue(JsonNodeFactory.instance.textNode("LEFT_TO_RIGHT")));
    result.putArray("evidence").addObject().put("unitKey", unitKey);
    result.putArray("gaps");
    return result;
  }

  private static ObjectNode neutralMultiplicity() {
    ObjectNode result = JsonNodeFactory.instance.objectNode();
    result.set("minimum", knownValue(JsonNodeFactory.instance.numberNode(0)));
    result.set(
        "maximum",
        knownValue(JsonNodeFactory.instance.objectNode().put("kind", "UNBOUNDED")));
    result.put("scope", "Neutral test fixture only");
    return result;
  }

  private static ObjectNode knownValue(JsonNode value) {
    ObjectNode result = JsonNodeFactory.instance.objectNode().put("state", "KNOWN").putNull("reason");
    result.set("value", value.deepCopy());
    return result;
  }

  private static ObjectNode unknownValue(String reason) {
    return JsonNodeFactory.instance
        .objectNode()
        .put("state", "UNKNOWN")
        .putNull("value")
        .put("reason", reason);
  }

  private static void replaceQuotedEvidenceWithUnitKeys(ObjectNode response, String unitKey) {
    replaceQuotedEvidenceWithUnitKeys((JsonNode) response, unitKey);
  }

  private static void replaceQuotedEvidenceWithUnitKeys(JsonNode value, String unitKey) {
    if (value instanceof ObjectNode object) {
      if (object.has("sourceRef") && object.has("quote")) {
        object.removeAll();
        object.put("unitKey", unitKey);
        return;
      }
      List<JsonNode> children = new ArrayList<>();
      object.elements().forEachRemaining(children::add);
      children.forEach(child -> replaceQuotedEvidenceWithUnitKeys(child, unitKey));
    } else if (value instanceof ArrayNode array) {
      array.forEach(child -> replaceQuotedEvidenceWithUnitKeys(child, unitKey));
    }
  }

  private static void confirmAlias(ObjectNode response, String alias, String unitKey) {
    ObjectNode check = response.with("entityChecks").with(alias);
    check.put("state", "CONFIRMED");
    check.withArray("evidence").removeAll();
    check.withArray("evidence").addObject().put("unitKey", unitKey);
  }

  private static String unitForSelection(PreparedOntologyUseRequest prepared, String selectionKey) {
    if (selectionKey == null || selectionKey.isBlank()) {
      throw new IllegalArgumentException("R-v3 fixture scene has no selected-position key");
    }
    for (JsonNode unit :
        OntologyScopedReferenceValidationTest.referenceEvidenceUnits(prepared.packet().input())) {
      for (JsonNode selected : unit.path("selectionRefs")) {
        if (selectionKey.equals(selected.asText())) {
          String key = unit.path("unitKey").asText();
          if (!key.isBlank()) return key;
        }
      }
    }
    throw new IllegalArgumentException(
        "R-v3 fixture has no unit for selected position " + selectionKey);
  }

  private static ObjectNode sourceConstrainedPatchResponse(
      String taskKey, String prompt, JsonNode schema) {
    ObjectNode input = parseStructuredInput(prompt);
    if (!taskKey.equals(input.path("taskKey").asText())
        || !"PATCH".equals(input.path("kind").asText())) {
      throw new IllegalArgumentException("source-constrained PATCH task identity drifted");
    }
    JsonNode patchSchema = schema.path("properties").path("patch");
    if (!patchSchema.path("properties").path("meaning").isObject()
        || !patchSchema.path("properties").path("support").isObject()) {
      throw new IllegalArgumentException(
          "source-constrained PATCH schema is not the closed contract");
    }
    String sourceKey =
        input.path("sourceUses").path(0).path("blocks").path(0).path("sourceKey").asText();
    String sourceText = input.path("sourceBodies").path(0).path("text").asText();
    String originalMeaning =
        input.path("candidates").path(0).path("record").path("meaning").asText();
    if (sourceKey.isBlank() || sourceText.isBlank() || originalMeaning.isBlank()) {
      throw new IllegalArgumentException("source-constrained PATCH input has no selected material");
    }
    ObjectNode response =
        JsonNodeFactory.instance
            .objectNode()
            .put("schemaVersion", "ontology-refinement-response-v1")
            .put("taskKey", taskKey);
    ObjectNode patch = response.putObject("patch");
    patch.put("meaning", originalMeaning + " [synthetic protected PATCH proposal]");
    addSupport(
        patch.putArray("support"),
        sourceKey,
        sourceText.substring(0, Math.min(48, sourceText.length())));
    response.putArray("readRequests");
    response.putArray("issues");
    return response;
  }

  /** Test-only PATCH-v3 response for the protected v18 CLI selector. */
  private static ObjectNode protectedV18PatchResponse(
      String taskKey, String prompt, JsonNode schema) {
    ObjectNode input = parseStructuredInput(prompt);
    if (!taskKey.equals(input.path("taskKey").asText())
        || !"PATCH".equals(input.path("kind").asText())
        || !"ontology-refinement-material-v3".equals(input.path("schemaVersion").asText())
        || !"ontology-refinement-response-v3"
            .equals(schema.at("/properties/schemaVersion/const").asText())) {
      throw new IllegalArgumentException("protected v18 PATCH-v3 task identity drifted");
    }
    String targetKey = input.at("/patch/targetKey").asText();
    ObjectNode targetCandidate = null;
    for (JsonNode candidate : input.path("candidates")) {
      if ("links".equals(candidate.path("category").asText())
          && targetKey.equals(candidate.path("key").asText())) {
        if (targetCandidate != null) throw new IllegalArgumentException("PATCH target candidate is ambiguous");
        if (candidate instanceof ObjectNode object) targetCandidate = object;
      }
    }
    if (targetCandidate == null || !(targetCandidate.path("record") instanceof ObjectNode original)) {
      throw new IllegalArgumentException("PATCH target candidate is missing");
    }
    String sourceKey = input.at("/sourceUses/0/blocks/0/sourceKey").asText();
    if (sourceKey.isBlank()) throw new IllegalArgumentException("PATCH source unit is missing");
    int slot = input.at("/patch/editableConnectionIndices/0").asInt(-1);
    if (slot < 0 || !original.path("connections").path(slot).isObject()) {
      throw new IllegalArgumentException("PATCH signed connection slot is missing");
    }

    ObjectNode response = JsonNodeFactory.instance.objectNode();
    response.put("schemaVersion", "ontology-refinement-response-v3");
    response.put("taskKey", taskKey);
    ObjectNode patch = response.putObject("patch");
    patch.putArray("support").addObject().put("sourceKey", sourceKey);
    ObjectNode changes = patch.putObject("changes");
    for (String field : List.of("from", "to", "referenceDirection", "businessDirection")) {
      if (original.has(field)) changes.set(field, original.path(field).deepCopy());
    }
    String isolatedEndpoint = null;
    if ("1".equals(System.getenv(PROTECTED_V18_ISOLATED_ENDPOINT_FIX_ENV))) {
      isolatedEndpoint = System.getenv(PROTECTED_V18_ISOLATED_ENDPOINT_KEY_ENV);
      boolean issued = false;
      for (JsonNode key : schema.at("/properties/patch/properties/changes/properties/to/enum")) {
        if (isolatedEndpoint != null && isolatedEndpoint.equals(key.asText())) issued = true;
      }
      if (!issued) throw new IllegalArgumentException("protected v18 isolated PATCH endpoint is not issued");
      changes.put("to", isolatedEndpoint);
      if (changes.path("referenceDirection") instanceof ObjectNode direction) {
        direction.put("toRef", isolatedEndpoint);
      }
    }
    for (JsonNode required : schema.at("/properties/patch/properties/changes/required")) {
      if (!changes.has(required.asText())) {
        throw new IllegalArgumentException("PATCH changes omit a required preserved field");
      }
    }
    ObjectNode replacement = ((ObjectNode) original.path("connections").path(slot)).deepCopy();
    replacement.put("holderField", "protected-v18-neutral-holder-field");
    if (isolatedEndpoint != null) replacement.put("targetRef", isolatedEndpoint);
    ArrayNode support = replacement.putArray("support");
    support.addObject().put("sourceKey", sourceKey);
    patch.putArray("connectionEdits")
        .addObject()
        .put("originalIndex", slot)
        .set("replacement", replacement);
    JsonNode patchSchema = schema.at("/properties/patch/properties");
    if (!patchSchema.path("changes").path("required").isArray()
        || !patchSchema.path("connectionEdits").isObject()
        || !patchSchema.path("support").isObject()) {
      throw new IllegalArgumentException("protected v18 PATCH-v3 schema is incomplete");
    }
    response.putArray("readRequests");
    response.putArray("issues");
    return response;
  }

  private static ObjectNode sourceConstrainedBuildResponse(
      String taskKey, String prompt, JsonNode schema) {
    ObjectNode input = parseStructuredInput(prompt);
    if (!taskKey.equals(input.path("taskKey").asText())
        || !"BUILD".equals(input.path("kind").asText())) {
      throw new IllegalArgumentException("source-constrained BUILD task identity drifted");
    }
    String sourceKey =
        input.path("sourceUses").path(0).path("blocks").path(0).path("sourceKey").asText();
    String sourceText = input.path("sourceBodies").path(0).path("text").asText();
    if (sourceKey.isBlank() || sourceText.isBlank()) {
      throw new IllegalArgumentException("source-constrained BUILD input has no selected source");
    }
    JsonNode objectSchema = schema.path("properties").path("objects").path("items");
    if (!objectSchema.isObject()) {
      throw new IllegalArgumentException("source-constrained BUILD schema has no object item");
    }
    String quote = sourceText.substring(0, Math.min(48, sourceText.length()));
    ObjectNode response = emptyBuildRefinementResponse(taskKey);
    ArrayNode objects = response.withArray("objects");
    addSourceConstrainedObject(
        objects,
        objectSchema,
        "synthetic.mixed.protected.object.one",
        "synthetic protected object",
        sourceKey,
        quote);
    addSourceConstrainedObject(
        objects,
        objectSchema,
        "synthetic.mixed.protected.object.sibling",
        "synthetic protected sibling",
        sourceKey,
        quote);
    return response;
  }

  private static void addSourceConstrainedObject(
      ArrayNode objects,
      JsonNode objectSchema,
      String key,
      String name,
      String sourceKey,
      String quote) {
    JsonNode generated = schemaValue(objectSchema);
    if (!(generated instanceof ObjectNode object)) {
      throw new IllegalArgumentException("source-constrained object schema is not an object");
    }
    object
        .put("key", key)
        .put("name", name)
        .put("meaning", "synthetic source-constrained test answer");
    ObjectNode identity = object.with("identity");
    identity.put("name", name).put("meaning", "synthetic source-constrained test answer");
    addSupport(object.putArray("support"), sourceKey, quote);
    addSupport(identity.putArray("support"), sourceKey, quote);
    objects.add(object);
  }

  private static void addSupport(
      ArrayNode support, String sourceKey, String quote) {
    support.addObject().put("sourceKey", sourceKey).put("quote", quote);
  }

  private static JsonNode schemaValue(JsonNode schema) {
    JsonNode constant = schema.get("const");
    if (constant != null) return constant.deepCopy();
    JsonNode enumeration = schema.get("enum");
    if (enumeration instanceof com.fasterxml.jackson.databind.node.ArrayNode values
        && !values.isEmpty()) {
      return values.get(0).deepCopy();
    }
    return switch (schema.path("type").asText()) {
      case "object" -> {
        ObjectNode value = JsonNodeFactory.instance.objectNode();
        JsonNode properties = schema.path("properties");
        for (JsonNode required : schema.path("required")) {
          value.set(required.asText(), schemaValue(properties.path(required.asText())));
        }
        yield value;
      }
      case "array" -> JsonNodeFactory.instance.arrayNode();
      case "string" -> JsonNodeFactory.instance.textNode("synthetic");
      case "boolean" -> JsonNodeFactory.instance.booleanNode(false);
      case "integer", "number" -> JsonNodeFactory.instance.numberNode(0);
      default -> throw new IllegalArgumentException("unsupported schema value type");
    };
  }

  private static ObjectNode parseStructuredInput(String prompt) {
    int start = prompt.indexOf(INPUT_MARKER);
    int end = prompt.lastIndexOf(SCHEMA_MARKER);
    if (start < 0 || end <= start) {
      throw new IllegalArgumentException("structured input envelope is missing");
    }
    JsonNode input =
        CODEC.parseStrictJson(
            ImmutableBytes.copyOf(
                prompt.substring(start + INPUT_MARKER.length(), end)
                    .getBytes(StandardCharsets.UTF_8)));
    if (!(input instanceof ObjectNode object)) {
      throw new IllegalArgumentException("structured input is not an object");
    }
    return object;
  }

  private static boolean isBuildRefinementSchema(JsonNode schema) {
    JsonNode properties = schema.path("properties");
    if (!properties.isObject()
        || !"ontology-refinement-response-v1"
            .equals(properties.path("schemaVersion").path("const").asText())
        || properties.path("taskKey").path("const").asText().isBlank()) {
      return false;
    }
    List<String> fields =
        List.of(
            "schemaVersion", "taskKey", "objects", "explicitDecisions", "readRequests", "issues");
    if (properties.size() != fields.size()) return false;
    for (String field : fields) {
      if (!properties.has(field)) return false;
    }
    for (String field : List.of("objects", "explicitDecisions", "readRequests", "issues")) {
      if (!"array".equals(properties.path(field).path("type").asText())) return false;
    }
    JsonNode required = schema.path("required");
    if (!required.isArray() || required.size() != fields.size()) return false;
    for (String field : fields) {
      boolean present = false;
      for (JsonNode value : required) {
        if (field.equals(value.asText())) {
          present = true;
          break;
        }
      }
      if (!present) return false;
    }
    return true;
  }

  private static ObjectNode emptyBuildRefinementResponse(String taskKey) {
    ObjectNode response =
        JsonNodeFactory.instance
            .objectNode()
            .put("schemaVersion", "ontology-refinement-response-v1")
            .put("taskKey", taskKey);
    response.putArray("objects");
    response.putArray("explicitDecisions");
    response.putArray("readRequests");
    response.putArray("issues");
    return response;
  }

  private static ObjectNode businessV2ResponseFromVisibleInput(
      PreparedOntologyUseRequest prepared) {
    JsonNode available = prepared.packet().input().path("availableBindings");
    if (supportsOwnedQuantityFixture(available)) {
      return OntologyScopedBindingValidationTest.businessV2Response(prepared);
    }

    ObjectNode source = OntologyUseP07Fixture.positiveResponse(prepared, false);
    ObjectNode result = source.deepCopy();
    result.remove("quantityFamilies");
    result.remove("comparisons");
    result.remove("stateEffects");
    result.remove("correctionRequests");
    result.put(
        "kindVariant", prepared.packet().input().path("task").path("kindVariant").asText());

    ObjectNode bindingResults = result.putObject("bindingResults");
    if (!available.isObject()) {
      throw new IllegalArgumentException("BUSINESS_BINDING v2 input has no availableBindings object");
    }
    available.fields()
        .forEachRemaining(
            entry -> {
              ObjectNode binding = bindingResults.putObject(entry.getKey());
              binding.set("bindingRef", entry.getValue().path("relationRef").deepCopy());
              ObjectNode families = binding.putObject("quantityFamilies");
              for (String family : OntologyUseP07Fixture.FAMILIES) {
                families.set(family, emptyBusinessFamily());
              }
              binding.putArray("comparisons");
              binding.putArray("stateEffects");
              binding.putArray("correctionRequests");
            });
    return result;
  }

  private static boolean supportsOwnedQuantityFixture(JsonNode available) {
    boolean supportedCount = available.size() == 2
        || (available.size() == 1
            && "1".equals(System.getenv(SINGLE_BINDING_QUANTITY_FIXTURE_ENV)));
    if (!available.isObject() || !supportedCount) return false;
    var entries = available.fields();
    while (entries.hasNext()) {
      JsonNode owners = entries.next().getValue().path("owners");
      if (!owners.isObject() || owners.size() != 2) return false;
    }
    return true;
  }

  private static ObjectNode emptyBusinessFamily() {
    ObjectNode family = JsonNodeFactory.instance.objectNode().put("state", "NOT_FOUND");
    family.putArray("measures");
    family.putArray("comparisons");
    family.putArray("gaps").add("neutral visible-input Bv2 fixture");
    return family;
  }

  private static UseTaskManifest.Task taskFromInput(
      ObjectNode input, String taskRef, OntologyUseKind kind) {
    ObjectNode taskInput = object(input.path("task"), "task");
    if (!taskRef.equals(taskInput.path("taskRef").asText())
        || !kind.name().equals(taskInput.path("kind").asText())) {
      throw new IllegalArgumentException("structured input identity differs from schema");
    }
    List<String> entryIds = textList(taskInput.path("entryIds"));
    List<String> useRefs = textList(taskInput.path("useRefs"));
    ObjectNode recipe = JsonNodeFactory.instance.objectNode();
    ObjectNode sourceSet = recipe.putObject("sourceSet");
    sourceSet.set("sourceUnits", input.path("sourceUnits").deepCopy());
    sourceSet.set("bodies", input.path("bodyStore").deepCopy());
    sourceSet.set("necessaryLinks", input.path("necessaryLinks").deepCopy());
    recipe.set("gaps", input.path("technicalGaps").deepCopy());
    if (kind != OntologyUseKind.LOCAL) {
      recipe.put("kindVariant", taskInput.path("kindVariant").asText());
    }
    return new UseTaskManifest.Task(taskRef, kind, entryIds, useRefs, List.of(), recipe);
  }

  /** The fake interprets only source columns visible in the captured model input. */
  private static void decodeVisibleSourceUnits(ObjectNode input) {
    JsonNode groups = input.path("sourceUnits");
    JsonNode shapes = input.path("readingColumnShapes");
    JsonNode facts = shapes.path("sourceFacts"), members = shapes.path("sourceMembers");
    if (!groups.isArray() || !facts.isArray() || !members.isArray())
      throw new IllegalArgumentException("compact visible source columns are missing");
    var ordered = new java.util.TreeMap<Integer, ObjectNode>();
    for (JsonNode group : groups) {
      if (!group.isArray() || group.size() != 3 || !group.get(2).isArray())
        throw new IllegalArgumentException("compact visible source group is invalid");
      ObjectNode common = visibleColumns(facts, group.get(0), group.get(1));
      for (JsonNode member : group.get(2)) {
        if (!member.isArray() || member.size() != 3 || !member.get(2).isIntegralNumber()
            || !member.get(2).canConvertToInt() || member.get(2).intValue() < 0)
          throw new IllegalArgumentException("compact visible source member is invalid");
        ObjectNode row = common.deepCopy();
        ObjectNode extra = visibleColumns(members, member.get(0), member.get(1));
        extra.fieldNames().forEachRemaining(key -> {
          if (row.has(key)) throw new IllegalArgumentException("compact visible source column collision");
        });
        row.setAll(extra);
        if (ordered.put(member.get(2).intValue(), row) != null)
          throw new IllegalArgumentException("compact visible source ordinal duplicated");
      }
    }
    ArrayNode rows = input.putArray("sourceUnits");
    for (int ordinal = 0; ordinal < ordered.size(); ordinal++) {
      ObjectNode row = ordered.get(ordinal);
      if (row == null) throw new IllegalArgumentException("compact visible source ordinal missing");
      rows.add(row);
    }
  }

  private static ObjectNode visibleColumns(JsonNode shapes, JsonNode index, JsonNode values) {
    if (!index.isIntegralNumber() || !index.canConvertToInt() || index.intValue() < 0
        || index.intValue() >= shapes.size() || !values.isArray())
      throw new IllegalArgumentException("compact visible source column index is invalid");
    JsonNode names = shapes.get(index.intValue());
    if (!names.isArray() || names.size() != values.size())
      throw new IllegalArgumentException("compact visible source columns differ");
    ObjectNode result = JsonNodeFactory.instance.objectNode();
    for (int i = 0; i < names.size(); i++) {
      if (!names.get(i).isTextual() || result.has(names.get(i).textValue()))
        throw new IllegalArgumentException("compact visible source column name is invalid");
      result.set(names.get(i).textValue(), values.get(i).deepCopy());
    }
    return result;
  }

  private static ObjectNode object(JsonNode value, String name) {
    if (!(value instanceof ObjectNode object)) {
      throw new IllegalArgumentException(name + " is not an object");
    }
    return object;
  }

  private static List<String> textList(JsonNode values) {
    if (!values.isArray()) throw new IllegalArgumentException("task identity list is not an array");
    List<String> result = new ArrayList<>();
    for (JsonNode value : values) {
      if (!value.isTextual() || value.textValue().isBlank()) {
        throw new IllegalArgumentException("task identity list contains invalid text");
      }
      result.add(value.textValue());
    }
    return List.copyOf(result);
  }
}
