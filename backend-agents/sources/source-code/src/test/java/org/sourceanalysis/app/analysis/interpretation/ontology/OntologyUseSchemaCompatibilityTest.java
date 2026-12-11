package org.sourceanalysis.app.analysis.interpretation.ontology;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.BiConsumer;
import org.junit.jupiter.api.Test;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;
import org.sourceanalysis.app.artifact.ImmutableBytes;

/** RED contract for the finite P04/P05 use-first schema correction. */
class OntologyUseSchemaCompatibilityTest {
  private static final JsonNodeFactory J = JsonNodeFactory.instance;
  private static final CanonicalJsonCodec CANONICAL = new CanonicalJsonCodec();
  private static final String DRAFT_2020_12 = "https://json-schema.org/draft/2020-12/schema";
  private static final List<String> FAMILIES =
      List.of(
          "UI_CURRENT",
          "VALIDATION_NEW",
          "VALIDATION_EDIT",
          "POST_SAVE_AGGREGATE",
          "ANALYSIS_PROPOSAL");

  @Test
  void allKindsAndContextsUseReachableClosedProviderCompatibleSchemas() {
    for (CaseSpec spec : cases()) {
      Material material = material(spec);
      assertSchemaShape(material.schema(), material.kind(), material.taskRef());
      assertRoundTrip(material.schema(), material.response());
    }
  }

  @Test
  void providerSafeSchemasAcceptEmptyAndUniqueReadUseRefsButRejectDuplicatesOnParseAndReopen() {
    for (CaseSpec spec : cases()) {
      Material material = material(spec);
      JsonNode schema = providerSafeSchema(material.schema());
      List<String> legalUseRefs = legalUseRefs(schema);
      ObjectNode empty = withReadUseRefs(material.response(), List.of());
      assertRoundTrip(schema, empty);
      if (legalUseRefs.isEmpty()) {
        rejectsParseAndCanonicalReopen(
            withReadUseRefs(material.response(), List.of("outside-the-input-use-catalog")), schema);
        continue;
      }

      ObjectNode unique = withReadUseRefs(material.response(), legalUseRefs);
      assertRoundTrip(schema, unique);

      ObjectNode duplicate = unique.deepCopy();
      readUseRefs(duplicate).add(legalUseRefs.get(0));
      rejectsParseAndCanonicalReopen(duplicate, schema);
    }
  }

  @Test
  void nonemptyFixturesRejectTypedReferenceAndFixedKeyDrift() {
    PreparedOntologyUseRequest prepared = OntologyUseP06Fixture.localPrepared();
    JsonNode schema = prepared.schema();
    String task = prepared.packet().task().taskRef();
    ObjectNode valid = OntologyUseP06Fixture.validResponse(prepared);
    assertRoundTrip(schema, valid);

    ObjectNode wrongReferenceType = valid.deepCopy();
    ObjectNode parent = parentReference(wrongReferenceType);
    parent.put("state", "RESOLVED");
    parent.set("ref", J.textNode("not-a-record-reference"));
    parent.putNull("reason");
    rejects(wrongReferenceType, schema);

    ObjectNode wrongCategory = valid.deepCopy();
    setResolvedParent(parentReference(wrongCategory), task, "not-a-category");
    rejects(wrongCategory, schema);

    ObjectNode wrongTask = valid.deepCopy();
    setResolvedParent(parentReference(wrongTask), "other-task", "entities");
    rejects(wrongTask, schema);

    ObjectNode extra = valid.deepCopy().put("unexpectedRootField", true);
    rejects(extra, schema);

    ObjectNode missing = valid.deepCopy();
    missing.remove("scopeAssessment");
    rejects(missing, schema);

    for (String variant : List.of("SOURCE_SELECTION", "GENERAL_LINK")) {
      PreparedOntologyUseRequest reference =
          "SOURCE_SELECTION".equals(variant)
              ? OntologyUseP06Fixture.sourceReferencePrepared()
              : OntologyUseP06Fixture.generalReferencePrepared();
      ObjectNode response = OntologyUseP06Fixture.validResponse(reference);
      JsonNode referenceSchema = reference.schema();
      assertRoundTrip(referenceSchema, response);
      ObjectNode missingVariantKey = response.deepCopy();
      missingVariantKey.remove(
          "SOURCE_SELECTION".equals(variant) ? "comparisons" : "linkResults");
      rejects(missingVariantKey, referenceSchema);
    }
  }

  @Test
  void providerGateAcceptsClosedBaselineExistingReferenceAndBusinessConstText() {
    ObjectNode baseline = minimalProviderSchema();
    OntologyUseWireContract.requireProviderCompatible(baseline);

    ObjectNode existingReference = minimalProviderSchema();
    ((ObjectNode) existingReference.path("properties"))
        .set("details", J.objectNode().put("$ref", "#/$defs/details"));
    ((ObjectNode) existingReference.path("$defs"))
        .putObject("details")
        .put("type", "string");
    OntologyUseWireContract.requireProviderCompatible(existingReference);

    ObjectNode businessConst = minimalProviderSchema();
    ((ObjectNode) businessConst.path("properties"))
        .set(
            "businessData",
            J.objectNode()
                .put("type", "string")
                .put("const", "{\"not\":\"business-data\"}"));
    OntologyUseWireContract.requireProviderCompatible(businessConst);
  }

  @Test
  void providerGateAcceptsFiniteUnitKeyPatternWithExactLengthBounds() {
    ObjectNode finite = finiteUnitKeySchema(6, 6);

    assertDoesNotThrow(() -> OntologyUseWireContract.requireProviderCompatible(finite));
  }

  @Test
  void providerGateRejectsFiniteUnitKeyPatternWithMismatchedLengthBounds() {
    ObjectNode impossibleLength = finiteUnitKeySchema(6, 5);

    rejectsProviderSchema(impossibleLength);
  }

  @Test
  void providerGateRejectsKnownAndUnknownSchemaKeywordsAndNestedIdentifiers() {
    ObjectNode oneOf = minimalProviderSchema();
    ((ObjectNode) oneOf.path("properties"))
        .set("unsupported", J.objectNode().set("oneOf", J.arrayNode().add(J.objectNode().put("type", "string"))));
    rejectsProviderSchema(oneOf);

    ObjectNode not = minimalProviderSchema();
    ((ObjectNode) not.path("properties"))
        .set("unsupported", J.objectNode().set("not", J.objectNode().put("type", "string")));
    rejectsProviderSchema(not);

    ObjectNode dynamicRef = minimalProviderSchema();
    ((ObjectNode) dynamicRef.path("properties"))
        .set("unsupported", J.objectNode().put("$dynamicRef", "#dynamic"));
    rejectsProviderSchema(dynamicRef);

    ObjectNode anchor = minimalProviderSchema();
    ((ObjectNode) anchor.path("properties"))
        .set("unsupported", J.objectNode().put("$anchor", "anchor"));
    rejectsProviderSchema(anchor);

    ObjectNode nestedId = minimalProviderSchema();
    ((ObjectNode) nestedId.path("properties"))
        .set("unsupported", J.objectNode().put("type", "string").put("$id", "urn:test:nested"));
    rejectsProviderSchema(nestedId);
  }

  @Test
  void providerGateRejectsUniqueItemsEvenWhenNested() {
    ObjectNode schema = minimalProviderSchema();
    ObjectNode readUseRefs = J.objectNode().put("type", "array").put("uniqueItems", true);
    readUseRefs.set("items", J.objectNode().put("type", "string"));
    ObjectNode scopeAssessment =
        J.objectNode().put("type", "object").put("additionalProperties", false);
    scopeAssessment.putObject("properties").set("readUseRefs", readUseRefs);
    ((ObjectNode) schema.path("properties")).set("scopeAssessment", scopeAssessment);

    rejectsProviderSchema(schema);
  }

  @Test
  void providerGateRejectsCyclicDefinitionReferences() {
    ObjectNode cyclic = minimalProviderSchema();
    ((ObjectNode) cyclic.path("properties"))
        .set("details", J.objectNode().put("$ref", "#/$defs/left"));
    ObjectNode definitions = (ObjectNode) cyclic.path("$defs");
    definitions.putObject("left").put("$ref", "#/$defs/right");
    definitions.putObject("right").put("$ref", "#/$defs/left");

    rejectsProviderSchema(cyclic);
  }

  @Test
  void populatedReferenceAndBusinessBindingCorrectionTargetsFactorOnlyTargetPriorRef() {
    for (CaseSpec spec : cases()) {
      if (!hasCorrectionTargets(spec)) continue;

      Material material = material(spec);
      JsonNode correctionSchema = correctionRequestSchema(material.schema());
      Set<String> commonShapes = new LinkedHashSet<>();
      for (JsonNode rawAlternative : correctionAlternatives(correctionSchema, material.schema())) {
        JsonNode alternative = resolveSchema(rawAlternative, material.schema());
        assertThat(alternative.path("type").asText()).isEqualTo("object");
        assertThat(alternative.path("additionalProperties").asBoolean()).isFalse();

        ObjectNode properties = (ObjectNode) alternative.path("properties");
        assertThat(properties.has("targetPriorRef")).isTrue();
        ObjectNode commonShape = (ObjectNode) alternative.deepCopy();
        ((ObjectNode) commonShape.path("properties")).remove("targetPriorRef");
        assertThat(commonShapes.add(canonical(commonShape)))
            .as("BUSINESS_BINDING correction branches must be unique apart from targetPriorRef")
            .isTrue();

        JsonNode targetSchema = resolveSchema(properties.path("targetPriorRef"), material.schema());
        List<JsonNode> targets = schemaAlternatives(targetSchema, material.schema());
        assertThat(targets).isNotEmpty();
        if (targets.size() > 1) {
          assertThat(targetSchema.path("anyOf").isArray())
              .as("multiple exact targets must remain nested under targetPriorRef")
              .isTrue();
          Set<String> targetShapes = new LinkedHashSet<>();
          for (JsonNode target : targets) {
            assertExactPriorTarget(resolveSchema(target, material.schema()), material.schema());
            assertThat(targetShapes.add(canonical(target)))
                .as("targetPriorRef anyOf must not duplicate an exact target")
                .isTrue();
          }
        } else {
          assertExactPriorTarget(resolveSchema(targets.get(0), material.schema()), material.schema());
        }
      }
    }
  }

  @Test
  void populatedReferenceAndBusinessBindingFixturesKeepCorrectionTargetReplacementAssociationsStrict() {
    for (CaseSpec spec : cases()) {
      if (!hasCorrectionTargets(spec)) continue;

      Material material = material(spec);
      PreparedOntologyUseRequest prepared = prepared(spec);
      assertRoundTrip(material.schema(), material.response());
      assertCorrectionSchemaAssociations(correctionRequestSchema(material.schema()), material.schema());

      List<PriorRecord> priorRecords = priorRecords(prepared);
      JsonNode evidence = firstEvidence(material.response());
      assertThat(evidence).isNotNull();
      List<PriorRecord> sameCategory = sameCategoryPair(priorRecords);
      if (sameCategory.size() == 2) {
        ObjectNode reports = responseWithCorrection(
            material.response(),
            sameCategory.get(0),
            "REPORT_ONLY",
            null,
            prepared.packet().task().taskRef(),
            evidence);
        correctionArray(reports)
            .add(correction(
                sameCategory.get(1),
                "REPORT_ONLY",
                null,
                prepared.packet().task().taskRef(),
                evidence));
        assertRoundTrip(material.schema(), reports);

        ObjectNode unknownField = reports.deepCopy();
        ((ObjectNode) correctionArray(unknownField).path(0))
            .put("unknownCorrectionField", true);
        rejectsParseAndCanonicalReopen(unknownField, material.schema());

        if (!"entities".equals(sameCategory.get(0).reference().category())
            && sameCategory.get(0).value().path("ownerEntityRef").isObject()
            && sameCategory.get(1).value().path("ownerEntityRef").isObject()
            && !sameCategory.get(0).value().path("ownerEntityRef")
                .equals(sameCategory.get(1).value().path("ownerEntityRef"))) {
          ObjectNode crossedOwner = responseWithCorrection(
              material.response(),
              sameCategory.get(0),
              "REPLACE_RECORD",
              sameCategory.get(1).value(),
              prepared.packet().task().taskRef(),
              evidence);
          rejectsParseAndCanonicalReopen(crossedOwner, material.schema());
        }
      }

      PriorRecord entity = firstRecord(priorRecords, "entities");
      if (entity != null) {
        ObjectNode entityWithdraw = responseWithCorrection(
            material.response(),
            entity,
            "WITHDRAW_RECORD",
            null,
            prepared.packet().task().taskRef(),
            evidence);
        rejectsParseAndCanonicalReopen(entityWithdraw, material.schema());

        ObjectNode entityReplace = responseWithCorrection(
            material.response(),
            entity,
            "REPLACE_RECORD",
            entity.value(),
            prepared.packet().task().taskRef(),
            evidence);
        rejectsParseAndCanonicalReopen(entityReplace, material.schema());
      }

      PriorRecord nonEntity = firstNonEntity(priorRecords);
      PriorRecord differentCategory = firstDifferentCategory(priorRecords, nonEntity);
      if (nonEntity != null && differentCategory != null) {
        ObjectNode crossCategory = responseWithCorrection(
            material.response(),
            nonEntity,
            "REPLACE_RECORD",
            differentCategory.value(),
            prepared.packet().task().taskRef(),
            evidence);
        rejectsParseAndCanonicalReopen(crossCategory, material.schema());
      }
    }
  }

  @Test
  void populatedReferenceAndBusinessBindingCorrectionTargetGroupingHasExactFiniteExpansion() {
    for (CaseSpec spec : cases()) {
      if (!hasCorrectionTargets(spec)) continue;

      Material material = material(spec);
      JsonNode correctionSchema = correctionRequestSchema(material.schema());
      List<JsonNode> actualAlternatives = correctionAlternatives(correctionSchema, material.schema());
      PreparedOntologyUseRequest prepared = prepared(spec);
      Set<String> actualBranches = new LinkedHashSet<>();
      for (JsonNode expanded : expandCorrectionBranches(actualAlternatives, material.schema())) {
        assertThat(actualBranches.add(correctionBranchKey(expanded, material.schema())))
            .as("target expansion must not duplicate a target/action pair")
            .isTrue();
      }

      Set<String> expectedBranches = new LinkedHashSet<>();
      for (PriorRecord prior : priorRecords(prepared)) {
        expectedBranches.add(correctionBranchKey(prior.reference(), "REPORT_ONLY"));
        if (("FULL_REVISION".equals(prepared.packet().input().path("task").path("correctionPolicy").asText())
            || prepared.packet().input().path("task").path("correctionPolicy").isMissingNode())
            && !"entities".equals(prior.reference().category())) {
          expectedBranches.add(correctionBranchKey(prior.reference(), "WITHDRAW_RECORD"));
          expectedBranches.add(correctionBranchKey(prior.reference(), "REPLACE_RECORD"));
        }
      }
      assertThat(actualBranches)
          .as("finite target expansion must equal the registered prerequisite language")
          .containsExactlyInAnyOrderElementsOf(expectedBranches);
    }
  }

  private static List<CaseSpec> cases() {
    List<CaseSpec> result = new ArrayList<>();
    for (OntologyUseKind kind : OntologyUseKind.values()) {
      if (kind == OntologyUseKind.REFERENCE || kind == OntologyUseKind.BUSINESS_BINDING) {
        for (String variant : List.of("SOURCE_SELECTION", "GENERAL_LINK")) {
          result.add(new CaseSpec(kind, variant, false));
          result.add(new CaseSpec(kind, variant, true));
        }
      } else {
        result.add(new CaseSpec(kind, null, false));
        result.add(new CaseSpec(kind, null, true));
      }
    }
    return result;
  }

  private static boolean hasCorrectionTargets(CaseSpec spec) {
    return spec.populated()
        && (spec.kind() == OntologyUseKind.REFERENCE
            || spec.kind() == OntologyUseKind.BUSINESS_BINDING);
  }

  private static Material material(CaseSpec spec) {
    if (!spec.populated()) {
      String task = "schema-" + spec.kind().name().toLowerCase() + "-empty";
      ObjectNode input = emptyInput(spec.kind(), task, spec.variant());
      return new Material(
          spec.kind(),
          task,
          OntologySchemaFactory.forUseTask(spec.kind(), task, input),
          emptyResponse(spec.kind(), task, spec.variant()));
    }

    PreparedOntologyUseRequest prepared = prepared(spec);
    ObjectNode response =
        spec.kind() == OntologyUseKind.BUSINESS_BINDING
            ? OntologyUseP07Fixture.positiveResponse(prepared, false)
            : OntologyUseP06Fixture.validResponse(prepared);
    JsonNode schema = prepared.schema();
    if (spec.kind() == OntologyUseKind.BUSINESS_BINDING) {
      // These cases exercise the retained explicit REPORT_ONLY contract, not the new default
      // DEFERRED_TO_DIAGNOSTICS request tested through the factory and direct contract seam.
      ObjectNode reportInput = prepared.packet().input();
      ((ObjectNode) reportInput.path("task")).put("correctionPolicy", "REPORT_ONLY");
      schema = OntologySchemaFactory.forUseTask(spec.kind(), prepared.packet().task().taskRef(), reportInput);
    }
    return new Material(
        spec.kind(), prepared.packet().task().taskRef(), schema, response);
  }

  private static PreparedOntologyUseRequest prepared(CaseSpec spec) {
    return switch (spec.kind()) {
      case LOCAL -> OntologyUseP06Fixture.localPrepared();
      case REFERENCE ->
          "SOURCE_SELECTION".equals(spec.variant())
              ? OntologyUseP06Fixture.sourceReferencePrepared()
              : OntologyUseP06Fixture.generalReferencePrepared();
      case COMPUTATION -> OntologyUseP06Fixture.computationPrepared();
      case BUSINESS_BINDING -> OntologyUseP07Fixture.prepared(spec.variant());
    };
  }

  private static ObjectNode emptyInput(OntologyUseKind kind, String task, String variant) {
    ObjectNode input = J.objectNode();
    ObjectNode taskNode = input.putObject("task").put("taskRef", task).put("kind", kind.name());
    if (kind == OntologyUseKind.REFERENCE || kind == OntologyUseKind.BUSINESS_BINDING) {
      taskNode.put("kindVariant", variant);
    }
    input
        .putArray("bodyStore")
        .addObject()
        .put("bodyRef", "body-1")
        .put("language", "JAVA")
        .put("text", "neutral frozen body");
    ObjectNode unit = input.putArray("sourceUnits").addObject();
    unit.put("unitRef", "unit-1")
        .put("role", "BACKEND_IMPLEMENTATION")
        .put("bodyRef", "body-1");
    unit.putArray("useRefs").add("use-1");
    unit.putArray("selectionRefs");
    unit.put("technicalState", "SAVED");
    input.putArray("uses").addObject().put("useRef", "use-1");
    input.putArray("necessaryLinks");
    input.putArray("technicalGaps");
    input.putArray("validReferenceCatalog");

    switch (kind) {
      case LOCAL -> input.putArray("selectionInventory");
      case REFERENCE -> addReferenceInput(input, variant);
      case COMPUTATION -> {
        input.putObject("queryCandidates");
        input.putObject("methodCandidates");
        input.putObject("calleeCandidates");
      }
      case BUSINESS_BINDING -> {
        ObjectNode context =
            input.putObject("contextKey")
                .put("referenceTask", "reference-task")
                .put("kindVariant", variant);
        context.put(
            "SOURCE_SELECTION".equals(variant) ? "comparisonKey" : "pairKey",
            "SOURCE_SELECTION".equals(variant) ? "C1" : "P1");
        input.putObject("entityCatalog");
      }
    }
    return input;
  }

  private static void addReferenceInput(ObjectNode input, String variant) {
    input.putObject("entityCatalog");
    input.putObject("definitionPairs");
    if ("SOURCE_SELECTION".equals(variant)) {
      input.putObject("sourceScope");
      input.putObject("currentContext");
      input.putObject("fixedComparisons");
      input.putArray("writeBindings");
    } else {
      input.putObject("fixedLinkPairs");
    }
  }

  private static ObjectNode emptyResponse(OntologyUseKind kind, String task, String variant) {
    ObjectNode response =
        switch (kind) {
          case LOCAL -> OntologyUseContractTest.localResponse(task, Set.of());
          case REFERENCE -> OntologyUseContractTest.referenceResponse(task, variant);
          case COMPUTATION -> OntologyUseContractTest.computationResponse(task, false);
          case BUSINESS_BINDING ->
              OntologyUseContractTest.businessResponse(
                  task, variant, "SOURCE_SELECTION".equals(variant) ? "SOURCE" : "LEFT");
        };
    if (kind == OntologyUseKind.REFERENCE) {
      ((ObjectNode) response.path("entityChecks")).removeAll();
      ((ObjectNode) response.path("typeCorrespondences")).removeAll();
      ((ObjectNode)
              response.path(
                  "SOURCE_SELECTION".equals(variant) ? "comparisons" : "linkResults"))
          .removeAll();
    } else if (kind == OntologyUseKind.COMPUTATION) {
      ((ObjectNode) response.path("queryResults")).removeAll();
      ((ObjectNode) response.path("methodResults")).removeAll();
    } else if (kind == OntologyUseKind.BUSINESS_BINDING) {
      ObjectNode families = (ObjectNode) response.path("quantityFamilies");
      for (String family : FAMILIES) {
        ObjectNode result = (ObjectNode) families.path(family);
        result.put("state", "NOT_FOUND");
        result.withArray("measures").removeAll();
        result.withArray("comparisons").removeAll();
        result.withArray("gaps").removeAll().add("no candidate in empty context");
      }
      ((ArrayNode) response.path("comparisons")).removeAll();
      ((ArrayNode) response.path("stateEffects")).removeAll();
      ((ArrayNode) response.path("correctionRequests")).removeAll();
    }
    return response;
  }

  private static JsonNode correctionRequestSchema(JsonNode schema) {
    JsonNode direct = schema.path("properties").path("correctionRequests");
    if (!direct.isMissingNode()) {
      JsonNode correctionArray = resolveSchema(direct, schema);
      assertThat(correctionArray.path("type").asText()).isEqualTo("array");
      return resolveSchema(correctionArray.path("items"), schema);
    }

    ObjectNode definitions = (ObjectNode) schema.path("$defs");
    Set<JsonNode> matches = new LinkedHashSet<>();
    definitions.elements().forEachRemaining(
        definition -> {
          JsonNode candidate = resolveSchema(definition, schema);
          if (isCorrectionRequestSchema(candidate, schema)) matches.add(candidate);
        });
    assertThat(matches).as("one correction request schema must be reachable").hasSize(1);
    return matches.iterator().next();
  }

  private static boolean isCorrectionRequestSchema(JsonNode candidate, JsonNode root) {
    for (JsonNode raw : schemaAlternatives(candidate, root)) {
      JsonNode alternative = resolveSchema(raw, root);
      JsonNode properties = alternative.path("properties");
      if (!properties.isObject()) return false;
      for (String name : List.of("targetPriorRef", "problem", "suggestedAction",
          "replacement", "evidence", "affectedScope")) {
        if (!properties.has(name)) return false;
      }
    }
    return true;
  }

  private static List<JsonNode> correctionAlternatives(JsonNode schema, JsonNode root) {
    return schemaAlternatives(schema, root);
  }

  private static List<JsonNode> schemaAlternatives(JsonNode schema, JsonNode root) {
    JsonNode resolved = resolveSchema(schema, root);
    JsonNode alternatives = resolved.get("anyOf");
    if (alternatives == null) return List.of(resolved);
    assertThat(alternatives).isInstanceOf(ArrayNode.class);
    List<JsonNode> result = new ArrayList<>();
    alternatives.forEach(result::add);
    return result;
  }

  private static void assertExactPriorTarget(JsonNode target, JsonNode root) {
    assertThat(target.path("type").asText()).isEqualTo("object");
    assertThat(target.path("additionalProperties").asBoolean()).isFalse();
    ObjectNode properties = (ObjectNode) target.path("properties");
    for (String field : List.of("taskRef", "category", "path")) {
      JsonNode value = resolveSchema(properties.path(field), root);
      assertThat(value.path("type").asText()).as(field).isEqualTo("string");
      if ("path".equals(field) && value.has("enum")) {
        assertThat(value.path("enum").isArray()).isTrue();
        assertThat(value.path("enum").size()).isGreaterThan(1);
        value.path("enum").forEach(path -> assertThat(path.isTextual()).isTrue());
      } else assertThat(value.path("const").isTextual()).as(field).isTrue();
    }
  }

  private static void assertCorrectionSchemaAssociations(JsonNode correctionSchema, JsonNode root) {
    for (JsonNode rawAlternative : correctionAlternatives(correctionSchema, root)) {
      JsonNode alternative = resolveSchema(rawAlternative, root);
      String action = resolveSchema(alternative.path("properties").path("suggestedAction"), root)
          .path("const")
          .asText();
      List<String> categories = new ArrayList<>();
      JsonNode targetSchema = resolveSchema(alternative.path("properties").path("targetPriorRef"), root);
      for (JsonNode target : schemaAlternatives(targetSchema, root)) {
        JsonNode targetObject = resolveSchema(target, root);
        categories.add(
            resolveSchema(targetObject.path("properties").path("category"), root)
                .path("const")
                .asText());
      }
      JsonNode replacement = resolveSchema(alternative.path("properties").path("replacement"), root);
      if ("REPORT_ONLY".equals(action) || "WITHDRAW_RECORD".equals(action)) {
        assertThat(replacement.path("type").asText()).isEqualTo("null");
      } else {
        assertThat(action).isEqualTo("REPLACE_RECORD");
        assertThat(categories).isNotEmpty().containsOnly(categories.get(0));
        assertThat(categories).doesNotContain("entities");
        assertThat(replacement.path("type").asText()).isNotEqualTo("null");
      }
      if (categories.contains("entities")) {
        assertThat(action).isEqualTo("REPORT_ONLY");
      }
    }
  }

  private static List<JsonNode> expandCorrectionBranches(
      List<JsonNode> alternatives, JsonNode root) {
    List<JsonNode> expanded = new ArrayList<>();
    for (JsonNode rawAlternative : alternatives) {
      ObjectNode alternative = (ObjectNode) resolveSchema(rawAlternative, root).deepCopy();
      ObjectNode properties = (ObjectNode) alternative.path("properties");
      JsonNode targetSchema = resolveSchema(properties.path("targetPriorRef"), root);
      for (JsonNode target : schemaAlternatives(targetSchema, root)) {
        ObjectNode targetObject = (ObjectNode) resolveSchema(target, root).deepCopy();
        JsonNode paths = resolveSchema(targetObject.path("properties").path("path"), root);
        List<JsonNode> values = new ArrayList<>();
        if (paths.has("enum")) paths.path("enum").forEach(values::add);
        else values.add(paths.path("const"));
        for (JsonNode value : values) {
          ObjectNode exactTarget = targetObject.deepCopy();
          ((ObjectNode) exactTarget.path("properties")).set("path", J.objectNode().put("type", "string").set("const", value));
          ObjectNode branch = alternative.deepCopy();
          ((ObjectNode) branch.path("properties")).set("targetPriorRef", exactTarget);
          expanded.add(branch);
        }
      }
    }
    return expanded;
  }

  private static String canonical(JsonNode value) {
    return new String(CANONICAL.encodeCanonical(value).copyToByteArray(), StandardCharsets.UTF_8);
  }

  private static String correctionBranchKey(JsonNode branch, JsonNode root) {
    JsonNode alternative = resolveSchema(branch, root);
    JsonNode properties = alternative.path("properties");
    String action = resolveSchema(properties.path("suggestedAction"), root).path("const").asText();
    JsonNode target = resolveSchema(properties.path("targetPriorRef"), root);
    JsonNode targetProperties = resolveSchema(target, root).path("properties");
    return correctionBranchKey(
        resolveSchema(targetProperties.path("taskRef"), root).path("const").asText(),
        resolveSchema(targetProperties.path("category"), root).path("const").asText(),
        resolveSchema(targetProperties.path("path"), root).path("const").asText(),
        action);
  }

  private static String correctionBranchKey(OntologyRecordRef reference, String action) {
    return correctionBranchKey(reference.taskRef(), reference.category(), reference.path(), action);
  }

  private static String correctionBranchKey(
      String task, String category, String path, String action) {
    return task + "\u0000" + category + "\u0000" + path + "\u0000" + action;
  }

  private static List<PriorRecord> priorRecords(PreparedOntologyUseRequest prepared) {
    List<PriorRecord> result = new ArrayList<>();
    for (JsonNode snapshot : prepared.packet().input().path("taskPrerequisites")) {
      String task = snapshot.path("taskRef").asText();
      OntologyUseKind kind = OntologyUseKind.valueOf(snapshot.path("kind").asText());
      ObjectNode response = (ObjectNode) snapshot.path("response");
      for (OntologyRecordRef reference :
          OntologyUsePrerequisites.completeRecordDirectory(task, kind, response)) {
        JsonNode value = response.at(reference.path());
        assertThat(value).as(reference.path()).isInstanceOf(ObjectNode.class);
        result.add(new PriorRecord(reference, (ObjectNode) value.deepCopy()));
      }
    }
    return result;
  }

  private static List<PriorRecord> sameCategoryPair(List<PriorRecord> records) {
    for (int left = 0; left < records.size(); left++) {
      for (int right = left + 1; right < records.size(); right++) {
        PriorRecord first = records.get(left);
        PriorRecord second = records.get(right);
        if (first.reference().category().equals(second.reference().category())
            && !first.reference().path().equals(second.reference().path())) {
          return List.of(first, second);
        }
      }
    }
    return List.of();
  }

  private static PriorRecord firstRecord(List<PriorRecord> records, String category) {
    return records.stream()
        .filter(record -> category.equals(record.reference().category()))
        .findFirst()
        .orElse(null);
  }

  private static PriorRecord firstNonEntity(List<PriorRecord> records) {
    return records.stream()
        .filter(record -> !"entities".equals(record.reference().category()))
        .findFirst()
        .orElse(null);
  }

  private static PriorRecord firstDifferentCategory(List<PriorRecord> records, PriorRecord source) {
    if (source == null) return null;
    return records.stream()
        .filter(record -> !source.reference().category().equals(record.reference().category()))
        .findFirst()
        .orElse(null);
  }

  private static ObjectNode responseWithCorrection(
      ObjectNode response,
      PriorRecord target,
      String action,
      JsonNode replacement,
      String task,
      JsonNode evidence) {
    ObjectNode copy = response.deepCopy();
    ArrayNode corrections = correctionArray(copy);
    assertThat(corrections).isNotNull();
    corrections.add(correction(target, action, replacement, task, evidence));
    return copy;
  }

  private static ArrayNode correctionArray(JsonNode node) {
    if (node instanceof ObjectNode object) {
      JsonNode direct = object.get("correctionRequests");
      if (direct instanceof ArrayNode array) return array;
      var fields = object.fields();
      while (fields.hasNext()) {
        ArrayNode found = correctionArray(fields.next().getValue());
        if (found != null) return found;
      }
    } else if (node instanceof ArrayNode array) {
      for (JsonNode value : array) {
        ArrayNode found = correctionArray(value);
        if (found != null) return found;
      }
    }
    return null;
  }

  private static ObjectNode correction(
      PriorRecord target, String action, JsonNode replacement, String task, JsonNode evidence) {
    ObjectNode correction = J.objectNode();
    correction.set("targetPriorRef", target.reference().toJson());
    correction.put("problem", "schema target grouping test");
    correction.put("suggestedAction", action);
    if (replacement == null) correction.putNull("replacement");
    else correction.set("replacement", replacement.deepCopy());
    correction.putArray("evidence").add(evidence.deepCopy());
    correction.putArray("affectedScope").addObject().put("kind", "TASK").put("taskRef", task);
    return correction;
  }

  private static JsonNode firstEvidence(JsonNode node) {
    if (node instanceof ObjectNode object) {
      if (object.path("sourceRef").isTextual()
          && object.path("quote").isTextual()
          && object.has("contextBefore")
          && object.has("contextAfter")) {
        return object;
      }
      var fields = object.fields();
      while (fields.hasNext()) {
        JsonNode found = firstEvidence(fields.next().getValue());
        if (found != null) return found;
      }
    } else if (node instanceof ArrayNode array) {
      for (JsonNode value : array) {
        JsonNode found = firstEvidence(value);
        if (found != null) return found;
      }
    }
    return null;
  }

  private static void assertRoundTrip(JsonNode schema, ObjectNode response) {
    OntologyUseResponse parsed =
        OntologyUseResponse.parse(bytes(response.toString()), schema);
    OntologyUseResponse reopened = OntologyUseResponse.reopen(parsed.canonicalJson(), schema);
    assertThat(reopened.toJson()).isEqualTo(parsed.toJson());
    assertThat(parsed.schemaVersion()).isEqualTo(schema.path("$id").asText());
  }

  private static JsonNode providerSafeSchema(JsonNode schema) {
    JsonNode copy = schema.deepCopy();
    removeUniqueItems(copy);
    return copy;
  }

  private static void removeUniqueItems(JsonNode node) {
    if (node instanceof ObjectNode object) {
      object.remove("uniqueItems");
      object.elements().forEachRemaining(OntologyUseSchemaCompatibilityTest::removeUniqueItems);
    } else if (node instanceof ArrayNode array) {
      array.forEach(OntologyUseSchemaCompatibilityTest::removeUniqueItems);
    }
  }

  private static List<String> legalUseRefs(JsonNode schema) {
    JsonNode scopeAssessment =
        resolveSchema(schema.path("properties").path("scopeAssessment"), schema);
    JsonNode readUseRefs =
        resolveSchema(scopeAssessment.path("properties").path("readUseRefs"), schema);
    JsonNode items = resolveSchema(readUseRefs.path("items"), schema);
    List<String> result = new ArrayList<>();
    for (JsonNode value : items.path("enum")) {
      if (value.isTextual()) result.add(value.asText());
    }
    return result;
  }

  private static JsonNode resolveSchema(JsonNode schema, JsonNode root) {
    JsonNode current = schema;
    Set<String> visited = new LinkedHashSet<>();
    while (current.isObject() && current.has("$ref")) {
      String reference = current.path("$ref").asText();
      assertThat(reference).startsWith("#/");
      assertThat(visited.add(reference)).as("cyclic test schema reference").isTrue();
      current = root.at(reference.substring(1));
      assertThat(current.isMissingNode())
          .as("missing schema reference %s", reference)
          .isFalse();
    }
    return current;
  }

  private static ObjectNode withReadUseRefs(ObjectNode response, List<String> useRefs) {
    ObjectNode copy = response.deepCopy();
    ArrayNode readUseRefs = readUseRefs(copy);
    readUseRefs.removeAll();
    useRefs.forEach(readUseRefs::add);
    return copy;
  }

  private static ArrayNode readUseRefs(ObjectNode response) {
    JsonNode value = response.at("/scopeAssessment/readUseRefs");
    assertThat(value.isArray()).isTrue();
    return (ArrayNode) value;
  }

  private static void rejectsParseAndCanonicalReopen(ObjectNode response, JsonNode schema) {
    assertThatThrownBy(() -> OntologyUseResponse.parse(bytes(response.toString()), schema))
        .isInstanceOf(RuntimeException.class);
    ImmutableBytes canonical = new CanonicalJsonCodec().encodeCanonical(response);
    assertThatThrownBy(() -> OntologyUseResponse.reopen(canonical, schema))
        .isInstanceOf(RuntimeException.class);
  }

  private static void assertSchemaShape(JsonNode schema, OntologyUseKind kind, String task) {
    String schemaId = schemaId(kind);
    assertThat(schema.path("$schema").asText()).as(task).isEqualTo(DRAFT_2020_12);
    assertThat(schema.path("$id").asText()).as(task).isEqualTo(schemaId);
    assertThat(schema.path("title").asText())
        .as(task)
        .isEqualTo(schemaId.substring("urn:sourceanalysis:".length()));
    assertThat(schema.path("type").asText()).as(task).isEqualTo("object");
    assertThat(schema.path("additionalProperties").asBoolean()).as(task).isFalse();

    ObjectNode definitions = (ObjectNode) schema.path("$defs");
    Set<String> reachable = reachableDefinitions(schema, definitions);
    Set<String> installed = new LinkedHashSet<>();
    definitions.fieldNames().forEachRemaining(installed::add);
    assertThat(installed)
        .as("schema definitions must be compressed to the reachable closure for " + task)
        .containsExactlyInAnyOrderElementsOf(reachable);
    scanSchema(schema, "$", true);
  }

  private static Set<String> reachableDefinitions(JsonNode schema, ObjectNode definitions) {
    Set<String> referenced = new LinkedHashSet<>();
    collectReferences(schema, referenced);
    Set<String> reachable = new LinkedHashSet<>();
    Deque<String> pending = new ArrayDeque<>(referenced);
    while (!pending.isEmpty()) {
      String name = pending.removeFirst();
      if (!reachable.add(name)) continue;
      assertThat(definitions.has(name)).as("missing referenced definition " + name).isTrue();
      Set<String> nested = new LinkedHashSet<>();
      collectReferences(definitions.path(name), nested);
      nested.removeAll(reachable);
      pending.addAll(nested);
    }
    return reachable;
  }

  private static void collectReferences(JsonNode node, Set<String> references) {
    if (!node.isObject()) return;
    JsonNode ref = node.get("$ref");
    if (ref != null && ref.isTextual() && ref.textValue().startsWith("#/$defs/")) {
      references.add(ref.textValue().substring("#/$defs/".length()));
    }
    visitSchemaChildren(node, false, (ignored, child) -> collectReferences(child, references));
  }

  private static void scanSchema(JsonNode node, String path, boolean includeDefinitions) {
    if (!node.isObject()) return;
    assertThat(node.has("oneOf")).as(path + " must not use oneOf").isFalse();
    assertThat(node.has("not")).as(path + " must not use not").isFalse();
    assertThat(node.has("uniqueItems"))
        .as(path + " must not use uniqueItems")
        .isFalse();
    if (node.path("const").isTextual()) {
      assertThat(node.path("type").asText())
          .as(path + " text const must declare type")
          .isEqualTo("string");
    }
    JsonNode enumValues = node.get("enum");
    if (enumValues != null && enumValues.isArray() && enumValues.size() > 0) {
      boolean allText = true;
      for (JsonNode value : enumValues) allText &= value.isTextual();
      if (allText) {
        assertThat(node.path("type").asText())
            .as(path + " text enum must declare type")
            .isEqualTo("string");
      }
    }
    if ("object".equals(node.path("type").asText())) {
      assertThat(node.path("additionalProperties"))
          .as(path + " object must be closed")
          .isEqualTo(J.booleanNode(false));
    }
    visitSchemaChildren(
        node,
        includeDefinitions,
        (suffix, child) -> scanSchema(child, path + suffix, includeDefinitions));
  }

  private static void visitSchemaChildren(
      JsonNode node, boolean includeDefinitions, BiConsumer<String, JsonNode> visitor) {
    if (!node.isObject()) return;
    JsonNode properties = node.get("properties");
    if (properties != null && properties.isObject()) {
      properties.fields().forEachRemaining(
          entry -> visitor.accept("/properties/" + entry.getKey(), entry.getValue()));
    }
    JsonNode items = node.get("items");
    if (items != null && items.isObject()) visitor.accept("/items", items);
    JsonNode oneOf = node.get("oneOf");
    if (oneOf != null && oneOf.isArray()) {
      for (int index = 0; index < oneOf.size(); index++) {
        visitor.accept("/oneOf/" + index, oneOf.get(index));
      }
    }
    JsonNode anyOf = node.get("anyOf");
    if (anyOf != null && anyOf.isArray()) {
      for (int index = 0; index < anyOf.size(); index++) {
        visitor.accept("/anyOf/" + index, anyOf.get(index));
      }
    }
    if (includeDefinitions) {
      JsonNode definitions = node.get("$defs");
      if (definitions != null && definitions.isObject()) {
        definitions.fields().forEachRemaining(
            entry -> visitor.accept("/$defs/" + entry.getKey(), entry.getValue()));
      }
    }
  }

  private static ObjectNode parentReference(ObjectNode response) {
    return (ObjectNode) response.path("ontology").path("entities").path(0).path("parentEntity");
  }

  private static void setResolvedParent(ObjectNode parent, String task, String category) {
    parent.put("state", "RESOLVED");
    parent.set("ref", ref(task, category, "/ontology/entities/0"));
    parent.putNull("reason");
  }

  private static ObjectNode ref(String task, String category, String path) {
    return J.objectNode().put("taskRef", task).put("category", category).put("path", path);
  }

  private static void rejects(ObjectNode response, JsonNode schema) {
    assertThatThrownBy(() -> OntologyUseResponse.parse(bytes(response.toString()), schema))
        .isInstanceOf(RuntimeException.class);
  }

  private static void rejectsProviderSchema(ObjectNode schema) {
    assertThatThrownBy(() -> OntologyUseWireContract.requireProviderCompatible(schema))
        .isInstanceOf(IllegalArgumentException.class);
  }

  private static ObjectNode minimalProviderSchema() {
    ObjectNode schema = J.objectNode();
    schema.put("$schema", DRAFT_2020_12);
    schema.put("$id", "urn:sourceanalysis:test-provider-v1");
    schema.put("type", "object");
    ObjectNode properties = schema.putObject("properties");
    properties.putObject("taskRef").put("type", "string").put("const", "task-1");
    properties.putObject("kind").put("type", "string").put("const", "LOCAL");
    schema.putArray("required").add("taskRef").add("kind");
    schema.put("additionalProperties", false);
    schema.putObject("$defs");
    return schema;
  }

  private static ObjectNode finiteUnitKeySchema(int minimumLength, int maximumLength) {
    ObjectNode schema = minimalProviderSchema();
    ObjectNode finiteChoices = J.objectNode();
    finiteChoices
        .putArray("anyOf")
        .add(
            J.objectNode()
                .put("type", "string")
                .put("minLength", minimumLength)
                .put("maxLength", maximumLength)
                .put("pattern", "^(?:unit-A|unit-B)$"));
    ((ObjectNode) schema.path("properties")).set("unitKey", finiteChoices);
    return schema;
  }

  private static ImmutableBytes bytes(String value) {
    return ImmutableBytes.copyOf(value.getBytes(StandardCharsets.UTF_8));
  }

  private static String schemaId(OntologyUseKind kind) {
    return switch (kind) {
      case LOCAL -> "urn:sourceanalysis:ontology-local-response-v1";
      case REFERENCE -> "urn:sourceanalysis:ontology-reference-response-v1";
      case COMPUTATION -> "urn:sourceanalysis:ontology-computation-response-v1";
      case BUSINESS_BINDING -> "urn:sourceanalysis:ontology-business-binding-response-v1";
    };
  }

  private record CaseSpec(OntologyUseKind kind, String variant, boolean populated) {}

  private record Material(
      OntologyUseKind kind, String taskRef, JsonNode schema, ObjectNode response) {}

  private record PriorRecord(OntologyRecordRef reference, ObjectNode value) {}
}
