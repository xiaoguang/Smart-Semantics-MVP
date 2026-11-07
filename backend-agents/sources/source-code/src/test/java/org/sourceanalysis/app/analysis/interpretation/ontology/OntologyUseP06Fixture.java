package org.sourceanalysis.app.analysis.interpretation.ontology;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Test-only P06 material: real P05 requests plus a small neutral response builder. */
final class OntologyUseP06Fixture {
  private static final JsonNodeFactory J = JsonNodeFactory.instance;
  private static final OntologyRequestFactory FACTORY = new OntologyRequestFactory();
  private static final List<String> LOCAL_CATEGORIES =
      List.of(
          "entities",
          "identities",
          "properties",
          "relations",
          "actions",
          "rules",
          "processes",
          "dimensions",
          "measures",
          "metrics");
  private static final List<String> DETAILS =
      List.of("identities", "properties", "actions", "rules", "processes", "dimensions");
  private static final List<String> FAMILIES =
      List.of(
          "UI_CURRENT",
          "VALIDATION_NEW",
          "VALIDATION_EDIT",
          "POST_SAVE_AGGREGATE",
          "ANALYSIS_PROPOSAL");

  private OntologyUseP06Fixture() {}

  static PreparedOntologyUseRequest localPrepared() {
    return prepare(
        OntologyUseTestFixture.p03(),
        task(OntologyUseTestFixture.p03(), OntologyUseKind.LOCAL, null, true),
        Map.of());
  }

  static PreparedOntologyUseRequest projectionPrepared() {
    String page = OntologyUseMaterialPreparationTest.actualProjectionPageText();
    String signature = "function submit(form) {";
    int signatureStart = page.indexOf(signature);
    if (signatureStart < 0) {
      throw new AssertionError("actual projection page has no submit function signature");
    }
    int lineEnd = page.indexOf('\n', signatureStart + signature.length());
    if (lineEnd < 0) {
      throw new AssertionError("actual projection page has no submit function line ending");
    }
    String lineEnding = lineEnd > 0 && page.charAt(lineEnd - 1) == '\r' ? "\r\n" : "\n";
    page =
        page.substring(0, lineEnd + 1)
            + "  const cleanQuote = 'form   :class';"
            + lineEnding
            + page.substring(lineEnd + 1);
    OntologyUseTaskPlannerTest.Fixture fixture =
        OntologyUseMaterialPreparationTest.p06ActualProjectionFixture(page);
    UseTaskManifest manifest = OntologyUseTaskPlannerTest.planForTests(fixture);
    return prepare(fixture, manifest, task(manifest, OntologyUseKind.LOCAL, null, true), new LinkedHashMap<>())
        .prepared();
  }

  static PreparedOntologyUseRequest computationPrepared() {
    OntologyUseTaskPlannerTest.Fixture fixture = archivedComputationFixture();
    return prepare(
        fixture,
        task(fixture, OntologyUseKind.COMPUTATION, null, false),
        Map.of());
  }

  static PreparedOntologyUseRequest sourceReferencePrepared() {
    OntologyUseTaskPlannerTest.Fixture fixture = insertBindingFixture();
    UseTaskManifest manifest = OntologyUseTaskPlannerTest.planForTests(fixture);
    UseTaskManifest.Task target = sourceSelectionWithInsert(manifest, fixture.materials());
    return prepare(fixture, manifest, target, new LinkedHashMap<>()).prepared();
  }

  static PreparedOntologyUseRequest generalReferencePrepared() {
    OntologyUseTaskPlannerTest.Fixture fixture = OntologyUseTestFixture.p03();
    UseTaskManifest manifest = OntologyUseTaskPlannerTest.planForTests(fixture);
    UseTaskManifest.Task target =
        manifest.tasks().stream()
            .filter(value -> value.kind() == OntologyUseKind.REFERENCE)
            .filter(value -> "GENERAL_LINK".equals(value.recipe().path("kindVariant").asText()))
            .filter(value -> value.entryIds().equals(List.of("entry-peer", "entry-third")))
            .filter(
                value ->
                    value.dependencyTaskRefs().stream()
                            .map(manifest::task)
                            .filter(dependency -> dependency.kind() == OntologyUseKind.LOCAL)
                            .count()
                        == 2)
            .findFirst()
            .orElseThrow(() -> new AssertionError("P06 unique two-local GENERAL_LINK not found"));
    return prepare(fixture, manifest, target, new LinkedHashMap<>()).prepared();
  }

  /**
   * P07's one finite BUSINESS_BINDING request, assembled from the actual P03 manifest and
   * validated P06 prerequisite snapshots. This is intentionally not a second preparation
   * framework; it only switches the existing fixture recursion to the P06 report snapshot seam.
   */
  static PreparedOntologyUseRequest businessBindingPrepared() {
    return businessBindingPrepared(null);
  }

  static PreparedOntologyUseRequest businessBindingPrepared(String variant) {
    OntologyUseTaskPlannerTest.Fixture fixture = archivedComputationFixture();
    UseTaskManifest manifest = OntologyUseTaskPlannerTest.planForTests(fixture);
    UseTaskManifest.Task target =
        manifest.tasks().stream()
            .filter(value -> value.kind() == OntologyUseKind.BUSINESS_BINDING)
            .filter(
                value ->
                    variant == null
                        || variant.equals(value.recipe().path("kindVariant").asText()))
            .filter(
                value ->
                    value.recipe().path("computationTaskRefs").isArray()
                        && archivalComputation(manifest, value.recipe().path("computationTaskRefs")) != null)
            .findFirst()
            .orElseThrow(
                () ->
                    new AssertionError(
                        "P07 BUSINESS_BINDING task does not depend on the actual archival computation: "
                            + "no declared C edge matched entry-current"));
    UseTaskManifest.Task computation =
        archivalComputation(manifest, target.recipe().path("computationTaskRefs"));
    if (computation == null || !target.dependencyTaskRefs().contains(computation.taskRef())) {
      throw new AssertionError("P07 BUSINESS_BINDING task does not depend on its declared archival computation");
    }
    return prepareWithValidatedSnapshots(fixture, manifest, target, new LinkedHashMap<>()).prepared();
  }

  static PreparedOntologyUseRequest businessBindingPreparedWithTwoEntities(String variant) {
    OntologyUseTaskPlannerTest.Fixture fixture =
        "GENERAL_LINK".equals(variant)
            ? OntologyUseTestFixture.p03()
            : archivedComputationFixture();
    UseTaskManifest manifest = OntologyUseTaskPlannerTest.planForTests(fixture);
    for (UseTaskManifest.Task target : manifest.tasks()) {
      if (target.kind() != OntologyUseKind.BUSINESS_BINDING
          || !variant.equals(target.recipe().path("kindVariant").asText())) {
        continue;
      }
      UseTaskManifest.Task computation =
          target.recipe().path("computationTaskRefs").isArray()
              ? ("GENERAL_LINK".equals(variant)
                  ? firstComputation(manifest, target.recipe().path("computationTaskRefs"))
                  : archivalComputation(manifest, target.recipe().path("computationTaskRefs")))
              : null;
      if (computation == null || !target.dependencyTaskRefs().contains(computation.taskRef())) {
        continue;
      }
      PreparedTask prepared =
          prepareWithValidatedSnapshots(fixture, manifest, target, new LinkedHashMap<>());
      JsonNode catalog = prepared.prepared().packet().input().path("entityCatalog");
      if (catalog.path("entity-1").isObject() && catalog.path("entity-2").isObject()) {
        return prepared.prepared();
      }
    }
    throw new AssertionError(
        "P07 BUSINESS_BINDING task does not provide two actual entity catalog entries: "
            + variant);
  }

  private static UseTaskManifest.Task firstComputation(UseTaskManifest manifest, JsonNode refs) {
    for (JsonNode ref : refs) {
      if (!ref.isTextual()) continue;
      UseTaskManifest.Task task = manifest.task(ref.asText());
      if (task.kind() == OntologyUseKind.COMPUTATION) return task;
    }
    return null;
  }

  private static UseTaskManifest.Task archivalComputation(UseTaskManifest manifest, JsonNode refs) {
    for (JsonNode ref : refs) {
      if (!ref.isTextual()) continue;
      UseTaskManifest.Task computation = manifest.task(ref.asText());
      if (computation.kind() != OntologyUseKind.COMPUTATION) continue;
      for (JsonNode scope : computation.recipe().path("backendScopes")) {
        if ("entry-current".equals(scope.path("entryId").asText())) return computation;
      }
    }
    return null;
  }

  private static PreparedTask prepareWithValidatedSnapshots(
      OntologyUseTaskPlannerTest.Fixture fixture,
      UseTaskManifest manifest,
      UseTaskManifest.Task task,
      Map<String, PreparedTask> cache) {
    PreparedTask existing = cache.get(task.taskRef());
    if (existing != null) return existing;
    List<PreparedTask> dependencies =
        task.dependencyTaskRefs().stream()
            .map(manifest::task)
            .map(dependency -> prepareWithValidatedSnapshots(fixture, manifest, dependency, cache))
            .toList();
    OntologyUsePrerequisites prerequisites =
        dependencies.isEmpty()
            ? OntologyUsePrerequisites.none()
            : OntologyUsePrerequisites.of(
                dependencies.stream().map(PreparedTask::snapshot).toList());
    PreparedOntologyUseRequest prepared =
        FACTORY.prepareUse(
            manifest,
            task.taskRef(),
            fixture.corpus(),
            fixture.materials(),
            prerequisites,
            OntologyUseTaskPlannerTest.profile(),
            OntologyUseTestFixture.executionIdentity());
    ObjectNode raw = validResponse(prepared);
    OntologyUseResponse parsedResponse =
        OntologyUseResponse.parse(bytes(raw), prepared.schema());
    OntologyUseValidationReport report =
        new OntologyResultValidator().validate(prepared, bytes(raw));
    OntologyUsePrerequisites.Snapshot snapshot =
        report
            .snapshot()
            .orElseThrow(
                () ->
                    new AssertionError(
                        "P07 prerequisite did not produce a P06 validation snapshot: "
                            + report.toJson()));
    PreparedTask result =
        new PreparedTask(
            task,
            prepared,
            parsedResponse,
            snapshot);
    cache.put(task.taskRef(), result);
    return result;
  }

  static ObjectNode validResponse(PreparedOntologyUseRequest prepared) {
    UseTaskManifest.Task task = prepared.packet().task();
    ObjectNode response =
        switch (task.kind()) {
          case LOCAL -> localResponse(task.taskRef(), selectionKeys(prepared.packet().input()));
          case REFERENCE ->
              referenceResponse(task.taskRef(), prepared.packet().input().path("task").path("kindVariant").asText());
          case COMPUTATION -> computationResponse(task.taskRef());
          case BUSINESS_BINDING ->
              businessResponse(
                  task.taskRef(), prepared.packet().input().path("task").path("kindVariant").asText());
        };
    bindActualPreparedValues(response, prepared);
    addFixtureCorrections(response, prepared);
    return response;
  }

  private static void addFixtureCorrections(
      ObjectNode response, PreparedOntologyUseRequest prepared) {
    if (prepared.packet().task().kind() != OntologyUseKind.REFERENCE) return;
    JsonNode prerequisites = prepared.packet().input().path("taskPrerequisites");
    if (!prerequisites.isArray() || prerequisites.isEmpty()) return;
    if (response.path("comparisons").isObject()) {
      response.path("comparisons").fields().forEachRemaining(entry ->
          addCorrection((ObjectNode) entry.getValue(), prerequisites, prepared));
    }
    if (response.path("linkResults").isObject()) {
      response.path("linkResults").fields().forEachRemaining(entry ->
          addCorrection((ObjectNode) entry.getValue(), prerequisites, prepared));
    }
  }

  private static void addCorrection(
      ObjectNode parent, JsonNode prerequisites, PreparedOntologyUseRequest prepared) {
    JsonNode firstSnapshot = prerequisites.path(0);
    JsonNode firstReference = firstSnapshot.path("validReferences").path(0);
    if (!firstReference.isObject()) return;
    ObjectNode correction = parent.withArray("correctionRequests").addObject();
    correction.set("targetPriorRef", firstReference.deepCopy());
    correction.put("problem", "P06 correction target is retained for review only");
    correction.put("suggestedAction", "REPORT_ONLY");
    correction.putNull("replacement");
    correction.putArray("evidence").add(actualEvidence(prepared));
    correction.putArray("affectedScope").addObject().put("kind", "TASK").put("taskRef", prepared.packet().task().taskRef());
  }

  private static ObjectNode actualEvidence(PreparedOntologyUseRequest prepared) {
    return J.objectNode()
        .put("sourceRef", firstSourceRef(prepared))
        .put("quote", firstSourceBody(prepared))
        .put("contextBefore", "")
        .put("contextAfter", "");
  }

  static List<OntologyRecordRef> minimumValidReferences(
      PreparedOntologyUseRequest prepared, OntologyUseResponse response) {
    String task = prepared.packet().task().taskRef();
    List<OntologyRecordRef> references = new ArrayList<>();
    ObjectNode value = response.toJson();
    if (value.path("ontology").path("entities").size() > 0) {
      references.add(new OntologyRecordRef(task, "entities", "/ontology/entities/0"));
    }
    for (String key : selectionKeys(prepared.packet().input())) {
      references.add(
          new OntologyRecordRef(
              task, "sourceObservations", "/sourceObservations/" + pointerToken(key)));
    }
    return List.copyOf(references);
  }

  static String firstSourceRef(PreparedOntologyUseRequest prepared) {
    List<String> taskUnitRefs = taskSourceUnitRefs(prepared);
    if (taskUnitRefs.isEmpty()) {
      throw new AssertionError("P06 task has no actual source-unit refs");
    }
    return taskUnitRefs.get(0);
  }

  static String firstSourceBody(PreparedOntologyUseRequest prepared) {
    return bodyForSourceRef(prepared, firstSourceRef(prepared));
  }

  static String bodyForSourceRef(PreparedOntologyUseRequest prepared, String sourceRef) {
    JsonNode sourceUnit = sourceUnit(prepared, sourceRef);
    String bodyRef = sourceUnit.path("bodyRef").asText();
    for (JsonNode body : prepared.packet().input().path("bodyStore")) {
      if (bodyRef.equals(body.path("bodyRef").asText())) return body.path("text").asText();
    }
    throw new AssertionError("prepared source unit has no body: " + bodyRef);
  }

  static String sourceRefForQuote(PreparedOntologyUseRequest prepared, String quote) {
    for (String unitRef : taskSourceUnitRefs(prepared)) {
      JsonNode unit = sourceUnit(prepared, unitRef);
      String bodyRef = unit.path("bodyRef").asText();
      for (JsonNode body : prepared.packet().input().path("bodyStore")) {
        if (bodyRef.equals(body.path("bodyRef").asText())
            && body.path("text").asText().contains(quote)) {
          return unit.path("unitRef").asText();
        }
      }
    }
    throw new AssertionError("prepared source has no unit containing quote: " + quote);
  }

  private static JsonNode sourceUnit(PreparedOntologyUseRequest prepared, String unitRef) {
    for (JsonNode unit : prepared.packet().input().path("sourceUnits")) {
      if (unitRef.equals(unit.path("unitRef").asText())) return unit;
    }
    throw new AssertionError("prepared source unit is not in actual input: " + unitRef);
  }

  private static List<String> taskSourceUnitRefs(PreparedOntologyUseRequest prepared) {
    List<String> refs = new ArrayList<>();
    for (JsonNode unit :
        prepared.packet().task().recipe().path("sourceSet").path("sourceUnits")) {
      String ref = unit.path("unitRef").asText();
      if (!ref.isBlank()) refs.add(ref);
    }
    return List.copyOf(refs);
  }

  static String archivedSource(JsonNode archive, String sourceRef) {
    JsonNode source = archive.path("sourceFiles").path(sourceRef);
    if (!source.isObject() || !source.path("text").isTextual()) {
      throw new AssertionError("missing durable P06 archived source: " + sourceRef);
    }
    return source.path("text").asText();
  }

  static String archivedSourceSha256(JsonNode archive, String sourceRef) {
    JsonNode source = archive.path("sourceFiles").path(sourceRef);
    return source.path("sha256").asText();
  }

  static List<String> selectionKeys(ObjectNode input) {
    List<String> keys = new ArrayList<>();
    input.path("selectionInventory").forEach(value -> keys.add(value.path("selectionKey").asText()));
    return List.copyOf(keys);
  }

  static String pointerToken(String value) {
    return value.replace("~", "~0").replace("/", "~1");
  }

  private static PreparedOntologyUseRequest prepare(
      OntologyUseTaskPlannerTest.Fixture fixture,
      UseTaskManifest.Task task,
      Map<String, OntologyUsePrerequisites.Snapshot> ignored) {
    UseTaskManifest manifest = OntologyUseTaskPlannerTest.planForTests(fixture);
    return prepare(fixture, manifest, task, new LinkedHashMap<>()).prepared();
  }

  private static PreparedTask prepare(
      OntologyUseTaskPlannerTest.Fixture fixture,
      UseTaskManifest manifest,
      UseTaskManifest.Task task,
      Map<String, PreparedTask> cache) {
    PreparedTask existing = cache.get(task.taskRef());
    if (existing != null) return existing;
    List<PreparedTask> dependencies =
        task.dependencyTaskRefs().stream()
            .map(manifest::task)
            .map(dependency -> prepare(fixture, manifest, dependency, cache))
            .toList();
    OntologyUsePrerequisites prerequisites =
        dependencies.isEmpty()
            ? OntologyUsePrerequisites.none()
            : OntologyUsePrerequisites.of(
                dependencies.stream().map(PreparedTask::snapshot).toList());
    PreparedOntologyUseRequest prepared =
        FACTORY.prepareUse(
            manifest,
            task.taskRef(),
            fixture.corpus(),
            fixture.materials(),
            prerequisites,
            OntologyUseTaskPlannerTest.profile(),
            OntologyUseTestFixture.executionIdentity());
    OntologyUseResponse response =
        OntologyUseResponse.parse(bytes(validResponse(prepared)), prepared.schema());
    OntologyUsePrerequisites.Snapshot snapshot =
        new OntologyUsePrerequisites.Snapshot(
            task.taskRef(),
            task.kind(),
            response,
            J.objectNode().put("fixture", "P06 neutral response; not a model result"),
            minimumValidReferences(prepared, response));
    PreparedTask result = new PreparedTask(task, prepared, response, snapshot);
    cache.put(task.taskRef(), result);
    return result;
  }

  private static UseTaskManifest.Task task(
      OntologyUseTaskPlannerTest.Fixture fixture,
      OntologyUseKind kind,
      String variant,
      boolean requireSource) {
    return task(OntologyUseTaskPlannerTest.planForTests(fixture), kind, variant, requireSource);
  }

  private static UseTaskManifest.Task task(
      UseTaskManifest manifest, OntologyUseKind kind, String variant, boolean requireSource) {
    return manifest.tasks().stream()
        .filter(value -> value.kind() == kind)
        .filter(
            value ->
                variant == null
                    || variant.equals(value.recipe().path("kindVariant").asText()))
        .filter(
            value ->
                !requireSource
                    || hasActualSourceSelection(value.recipe().path("sourceSet")))
        .findFirst()
        .orElseThrow(() -> new AssertionError("P06 task fixture not found: " + kind + "/" + variant));
  }

  private static boolean hasActualSourceSelection(JsonNode sourceSet) {
    for (JsonNode unit : sourceSet.path("sourceUnits")) {
      if (unit.path("selectionRefs").isArray() && !unit.path("selectionRefs").isEmpty()) {
        return true;
      }
    }
    return false;
  }

  private static UseTaskManifest.Task sourceSelectionWithInsert(
      UseTaskManifest manifest, OntologyUseMaterials materials) {
    return manifest.tasks().stream()
        .filter(value -> value.kind() == OntologyUseKind.REFERENCE)
        .filter(value -> "SOURCE_SELECTION".equals(value.recipe().path("kindVariant").asText()))
        .filter(value -> value.entryIds().contains("entry-current"))
        .filter(value -> value.recipe().path("candidates").isArray())
        .filter(value -> !value.recipe().path("candidates").isEmpty())
        .filter(value -> containsInsertSource(value, materials))
        .findFirst()
        .orElseThrow(() -> new AssertionError("P06 source selection with INSERT material not found"));
  }

  private static boolean containsInsertSource(
      UseTaskManifest.Task task, OntologyUseMaterials materials) {
    for (JsonNode unit : task.recipe().path("sourceSet").path("sourceUnits")) {
      String unitRef = unit.path("unitRef").asText();
      JsonNode inputUnit = row(materials.input().path("sourceUnits"), "unitRef", unitRef);
      String bodyRef = inputUnit.path("bodyRef").asText();
      JsonNode body = row(materials.input().path("bodyStore"), "bodyRef", bodyRef);
      if (body.path("text").asText().contains("INSERT INTO native_record")) return true;
    }
    return false;
  }

  private static JsonNode row(JsonNode rows, String key, String expected) {
    for (JsonNode row : rows) {
      if (expected.equals(row.path(key).asText())) return row;
    }
    throw new AssertionError("P06 fixture row not found: " + key + "=" + expected);
  }

  private static OntologyUseTaskPlannerTest.Fixture insertBindingFixture() {
    OntologyUseTaskPlannerTest.Fixture base = OntologyUseTestFixture.p03();
    Map<String, JsonNode> entries = new LinkedHashMap<>(base.corpus().entries());
    ObjectNode current = (ObjectNode) entries.get("entry-current");
    String methodKey = "neutral.NativeMapper#save(NeutralRecord)";
    ObjectNode nativeEntry = OntologyUseMaterialPreparationTest.p06NativeWriteEntry(methodKey);
    ((ObjectNode) nativeEntry.path("java").path("methods").path(0))
        .put("declaringType", "neutral.NativeMapper");
    current
        .with("java")
        .withArray("methods")
        .add(nativeEntry.path("java").path("methods").path(0).deepCopy());
    ObjectNode currentPersistence = current.with("persistence");
    ObjectNode nativePersistence = (ObjectNode) nativeEntry.path("persistence");
    for (String field : List.of("resources", "statements", "bindings", "sqlAnalyses", "diagnostics")) {
      for (JsonNode value : nativePersistence.path(field)) {
        currentPersistence.withArray(field).add(value.deepCopy());
      }
    }
    addNativeCallFromCurrentRoot(current, methodKey);
    OntologyEvidenceCorpus corpus =
        new OntologyEvidenceCorpus(base.corpus().sourceKey(), entries);
    OntologyUseMaterials materials = new OntologyReadingProjector().prepareUses(corpus);
    ObjectNode sourceMap = materials.sourceMap();
    rebindBaseLiteralNavigation(base.materials(), materials, sourceMap);
    materials =
        new OntologyUseMaterials(
            materials.sourceKey(),
            materials.input(),
            materials.organizationReceipt(),
            sourceMap);
    return new OntologyUseTaskPlannerTest.Fixture(
        corpus, materials, OntologyTaskPlanner.plan(corpus, OntologyUseTaskPlannerTest.profile()));
  }

  private static void addNativeCallFromCurrentRoot(ObjectNode current, String methodKey) {
    String callerKey = "neutral.SharedService#run(String)";
    String body = nativeCallerBody();
    ObjectNode caller = (ObjectNode) current.with("java").withArray("methods").get(0);
    caller
        .with("source")
        .put("text", body)
        .put("endLine", 4)
        .put("lengthUtf16", body.length())
        .put("sha256", sha256(body));
    String expression = "nativeMapper.save(new NeutralRecord())";
    int callStart = body.indexOf(expression);
    if (callStart < 0) throw new AssertionError("P06 native call is absent from saved root body");
    ObjectNode call = current.with("java").withArray("calls").addObject();
    call
        .put("callKey", "shared-run-native-save")
        .put("callerMethodKey", callerKey)
        .put("kind", "METHOD")
        .put("expression", expression)
        .put("resolution", "RESOLVED")
        .put("resolutionDetail", "saved neutral Java call to declaration-only mapper")
        .set("navigationSite", sourceRange(callStart, expression.length()));
    call
        .putArray("targets")
        .addObject()
        .put("methodKey", methodKey)
        .put("expansion", "DECLARATION_ONLY");
  }

  private static String nativeCallerBody() {
    return "public int run(String mode) {\n"
        + "  return nativeMapper.save(new NeutralRecord());\n"
        + "}\n";
  }

  private static ObjectNode sourceRange(int start, int length) {
    return J.objectNode()
        .put("startOffsetUtf16", start)
        .put("lengthUtf16", length)
        .put("startLine", 2)
        .put("endLine", 2);
  }

  static String nativeInsertXml() {
    return "<mapper namespace=\"neutral.NativeMapper\">\n"
        + "  "
        + nativeInsertStatement()
        + "\n"
        + "</mapper>\n";
  }

  static String nativeInsertStatement() {
    return "<insert id=\"save\">INSERT INTO native_record (id, code) VALUES (#{id}, #{code})</insert>";
  }

  private static void rebindBaseLiteralNavigation(
      OntologyUseMaterials base, OntologyUseMaterials actual, ObjectNode actualSourceMap) {
    for (JsonNode literal : base.sourceMap().path("literalNavigation")) {
      ObjectNode rebound = literal.deepCopy();
      rebound.put(
          "bodyRef",
          bodyRefWithSameText(base.input(), actual.input(), literal.path("bodyRef").asText()));
      rebindAliasArray(
          rebound,
          "unitRefs",
          base.sourceMap().path("aliases").path("sourceUnits"),
          actualSourceMap.path("aliases").path("sourceUnits"));
      rebindAliasArray(
          rebound,
          "useRefs",
          base.sourceMap().path("aliases").path("uses"),
          actualSourceMap.path("aliases").path("uses"));
      rebindAliasArray(
          rebound,
          "selectionRefs",
          base.sourceMap().path("aliases").path("selections"),
          actualSourceMap.path("aliases").path("selections"));
      actualSourceMap.withArray("literalNavigation").add(rebound);
    }
  }

  private static String bodyRefWithSameText(
      ObjectNode baseInput, ObjectNode actualInput, String baseBodyRef) {
    JsonNode baseBody = row(baseInput.path("bodyStore"), "bodyRef", baseBodyRef);
    for (JsonNode actualBody : actualInput.path("bodyStore")) {
      if (baseBody.path("language").asText().equals(actualBody.path("language").asText())
          && baseBody.path("text").asText().equals(actualBody.path("text").asText())) {
        return actualBody.path("bodyRef").asText();
      }
    }
    throw new AssertionError("P06 actual material lost base literal body: " + baseBodyRef);
  }

  private static void rebindAliasArray(
      ObjectNode literal, String field, JsonNode baseAliases, JsonNode actualAliases) {
    ArrayNode rebound = J.arrayNode();
    for (JsonNode value : literal.path(field)) {
      String original = aliasOriginal(baseAliases, value.asText());
      String actual = aliasForOriginal(actualAliases, original);
      if (actual.isBlank()) {
        throw new AssertionError("P06 actual material lost literal alias: " + value.asText());
      }
      rebound.add(actual);
    }
    literal.set(field, rebound);
  }

  private static String aliasOriginal(JsonNode aliases, String alias) {
    for (JsonNode value : aliases) {
      if (alias.equals(value.path("alias").asText())) {
        String original = value.path("original").asText();
        return original.isBlank() ? alias : original;
      }
    }
    throw new AssertionError("P06 base literal alias is not registered: " + alias);
  }

  private static String aliasForOriginal(JsonNode aliases, String original) {
    for (JsonNode value : aliases) {
      if (original.equals(value.path("original").asText())
          || original.equals(value.path("alias").asText())) {
        return value.path("alias").asText();
      }
    }
    return "";
  }

  private static OntologyUseTaskPlannerTest.Fixture archivedComputationFixture() {
    OntologyUseTaskPlannerTest.Fixture computationBase =
        OntologyUseTestFixture.p03ComputationNavigationWithAggregateCaller();
    OntologyUseTaskPlannerTest.Fixture businessBase = OntologyUseTestFixture.p03();
    Map<String, JsonNode> entries = new LinkedHashMap<>(businessBase.corpus().entries());
    ObjectNode entry =
        (ObjectNode)
            computationBase.corpus().entries().get("computation-navigation-caller-entry").deepCopy();
    entry.put("entryId", "entry-current");
    entry.put("sourceKey", businessBase.corpus().sourceKey());
    entry.set(
        "frontend",
        businessBase.corpus().entries().get("entry-current").path("frontend").deepCopy());
    entries.put("entry-current", entry);
    JsonNode archive = readArchive();
    String methodText = archivedSource(archive, "B132");
    replaceMethodSource(entry, "neutral.Calculator#readState", "src/main/java/neutral/DepotHeadService.java", methodText);
    addArchivedMapperMaterial(entry, archive);
    OntologyEvidenceCorpus corpus =
        new OntologyEvidenceCorpus(businessBase.corpus().sourceKey(), entries);
    OntologyUseMaterials prepared = new OntologyReadingProjector().prepareUses(corpus);
    ObjectNode sourceMap = prepared.sourceMap();
    rebindBaseLiteralNavigation(businessBase.materials(), prepared, sourceMap);
    OntologyUseMaterials materials =
        new OntologyUseMaterials(
            prepared.sourceKey(), prepared.input(), prepared.organizationReceipt(), sourceMap);
    return new OntologyUseTaskPlannerTest.Fixture(
        corpus, materials, OntologyTaskPlanner.plan(corpus, OntologyUseTaskPlannerTest.profile()));
  }

  private static void replaceMethodSource(
      ObjectNode entry, String methodKey, String path, String text) {
    for (JsonNode value : entry.with("java").withArray("methods")) {
      if (methodKey.equals(value.path("methodKey").asText())) {
        ((ObjectNode) value).put("bodyPresent", true).set("source", sourceSlice(path, text));
        return;
      }
    }
    throw new AssertionError("missing neutral computation method: " + methodKey);
  }

  private static void addArchivedMapperMaterial(ObjectNode entry, JsonNode archive) {
    String mapper = "neutral.DepotItemMapperEx";
    String methodOne = "neutral.DepotItemMapperEx#getLinkBillDetailMaterialSum";
    String methodTwo = "neutral.DepotItemMapperEx#getBatchBillDetailMaterialSum";
    String mapperPath = "src/main/java/neutral/DepotItemMapperEx.java";
    addMapperDeclaration(entry, mapper, methodOne, "getLinkBillDetailMaterialSum", mapperPath);
    addMapperDeclaration(entry, mapper, methodTwo, "getBatchBillDetailMaterialSum", mapperPath);

    ObjectNode persistence = entry.with("persistence");
    persistence.withArray("resources").removeAll();
    persistence.withArray("statements").removeAll();
    persistence.withArray("bindings").removeAll();
    String b383 = archivedSource(archive, "B383");
    String b406 = archivedSource(archive, "B406");
    String xml =
        "<mapper namespace=\""
            + mapper
            + "\">\n"
            + "  <resultMap id=\"materialSumMap\"><id property=\"materialExtendId\" column=\"material_extend_id\"/></resultMap>\n"
            + b383
            + "\n"
            + b406
            + "\n</mapper>\n";
    persistence
        .withArray("resources")
        .addObject()
        .put("resourcePath", "mapper/depot-item.xml")
        .put("namespace", mapper)
        .put("rawSource", xml);
    addStatement(persistence, "stmt-b383", "getLinkBillDetailMaterialSum");
    addStatement(persistence, "stmt-b406", "getBatchBillDetailMaterialSum");
    addMapperBinding(persistence, "binding-b383", methodOne, "stmt-b383");
    addMapperBinding(persistence, "binding-b406", methodTwo, "stmt-b406");
    addArchivedCallFacts(entry, methodOne, methodTwo);
  }

  private static void addArchivedCallFacts(
      ObjectNode entry, String methodOne, String methodTwo) {
    ArrayNode calls = entry.with("java").withArray("calls");
    calls.removeAll();
    addArchivedCall(
        calls,
        "call-b132-link",
        "depotItemMapperEx.getLinkBillDetailMaterialSum(linkStr)",
        methodOne);
    addArchivedCall(
        calls,
        "call-b132-batch",
        "depotItemMapperEx.getBatchBillDetailMaterialSum(linkStr, linkType, depotHead.getType())",
        methodTwo);
  }

  private static void addArchivedCall(
      ArrayNode calls, String callKey, String expression, String targetMethodKey) {
    calls
        .addObject()
        .put("callKey", callKey)
        .put("callerMethodKey", "neutral.Calculator#readState")
        .put("kind", "METHOD")
        .put("expression", expression)
        .put("resolution", "RESOLVED")
        .put("resolutionDetail", "archived B132 direct mapper call")
        .putArray("targets")
        .addObject()
        .put("methodKey", targetMethodKey)
        .put("expansion", "DECLARATION_ONLY");
  }

  private static void addMapperDeclaration(
      ObjectNode entry, String mapper, String methodKey, String name, String path) {
    String declaration = name + "();\n";
    ObjectNode method = entry.with("java").withArray("methods").addObject();
    method
        .put("methodKey", methodKey)
        .put("kind", "METHOD")
        .put("declaringType", mapper)
        .put("name", name)
        .put("declaredRole", "MAPPER")
        .put("bodyPresent", false)
        .set("source", sourceSlice(path, declaration));
  }

  private static void addStatement(ObjectNode persistence, String ref, String id) {
    persistence
        .withArray("statements")
        .addObject()
        .put("statementRef", ref)
        .put("resourceRef", "mapper/depot-item.xml")
        .put("namespace", "neutral.DepotItemMapperEx")
        .put("statementKind", "select")
        .put("statementId", id)
        .put("databaseId", "default")
        .putArray("dependencyRefs");
  }

  private static void addMapperBinding(
      ObjectNode persistence, String bindingKey, String methodKey, String statementRef) {
    persistence
        .withArray("bindings")
        .addObject()
        .put("bindingKey", bindingKey)
        .put("javaInterfaceFqn", "neutral.DepotItemMapperEx")
        .put("methodKey", methodKey)
        .put("methodSignature", methodKey.substring(methodKey.indexOf('#') + 1) + "()")
        .put("candidateNature", "EXACT_NAMESPACE_AND_METHOD_ID")
        .putArray("statementRefs")
        .addObject()
        .put("statementRef", statementRef)
        .put("databaseId", "default");
  }

  private static ObjectNode sourceSlice(String path, String text) {
    return J.objectNode()
        .put("path", path)
        .put("startLine", 1)
        .put("endLine", 1 + (int) text.chars().filter(value -> value == '\n').count())
        .put("startOffsetUtf16", 0)
        .put("lengthUtf16", text.length())
        .put("sha256", sha256(text))
        .put("text", text);
  }

  private record PreparedTask(
      UseTaskManifest.Task task,
      PreparedOntologyUseRequest prepared,
      OntologyUseResponse response,
      OntologyUsePrerequisites.Snapshot snapshot) {}

  private static void bindActualPreparedValues(
      ObjectNode response, PreparedOntologyUseRequest prepared) {
    ObjectNode input = prepared.packet().input();
    String sourceRef = firstSourceRef(prepared);
    String body = firstSourceBody(prepared);
    String useRef = input.path("uses").path(0).path("useRef").asText();
    ArrayNode readUseRefs = response.with("scopeAssessment").withArray("readUseRefs");
    readUseRefs.removeAll();
    for (JsonNode taskUseRef : input.path("task").path("useRefs")) {
      readUseRefs.add(taskUseRef.asText());
    }
    replaceExact(response, "unit-1", sourceRef);
    replaceExact(response, "neutral frozen body", body);
    if (!useRef.isBlank()) replaceExact(response, "use-1", useRef);
    switch (prepared.packet().task().kind()) {
      case REFERENCE -> bindReferenceKeys(response, input);
      case COMPUTATION -> bindComputationKeys(response, input);
      default -> {}
    }
  }

  private static void bindReferenceKeys(ObjectNode response, ObjectNode input) {
    rekey(response.with("entityChecks"), keys(input.path("entityCatalog")), "E1");
    rekey(response.with("typeCorrespondences"), keys(input.path("definitionPairs")), "D1");
    if ("SOURCE_SELECTION".equals(input.path("task").path("kindVariant").asText())) {
      rekey(response.with("comparisons"), keys(input.path("fixedComparisons")), "C1");
    } else {
      rekey(response.with("linkResults"), keys(input.path("fixedLinkPairs")), "P1");
    }
  }

  private static void bindComputationKeys(ObjectNode response, ObjectNode input) {
    rekey(response.with("queryResults"), keys(input.path("queryCandidates")), "Q1", "Q2");
    rekey(response.with("methodResults"), keys(input.path("methodCandidates")), "M1", "M2");
    List<String> callees = keys(input.path("calleeCandidates"));
    if (!callees.isEmpty()) replaceExact(response, "C1", callees.get(0));
  }

  private static void rekey(ObjectNode object, List<String> targetKeys, String... sourceKeys) {
    if (targetKeys.isEmpty()) {
      object.removeAll();
      return;
    }
    List<JsonNode> source = new ArrayList<>();
    for (String key : sourceKeys) {
      if (object.has(key)) source.add(object.get(key).deepCopy());
    }
    if (source.isEmpty()) return;
    ObjectNode rebound = J.objectNode();
    for (int index = 0; index < targetKeys.size(); index++) {
      rebound.set(targetKeys.get(index), source.get(Math.min(index, source.size() - 1)).deepCopy());
    }
    object.removeAll();
    object.setAll(rebound);
  }

  private static List<String> keys(JsonNode object) {
    List<String> keys = new ArrayList<>();
    object.fieldNames().forEachRemaining(keys::add);
    return keys;
  }

  private static void replaceExact(JsonNode node, String from, String to) {
    if (node instanceof ObjectNode object) {
      object.fields()
          .forEachRemaining(
              entry -> {
                JsonNode value = entry.getValue();
                if (value.isTextual() && from.equals(value.asText())) object.put(entry.getKey(), to);
                else replaceExact(value, from, to);
              });
    } else if (node instanceof ArrayNode array) {
      for (int index = 0; index < array.size(); index++) {
        JsonNode value = array.get(index);
        if (value.isTextual() && from.equals(value.asText())) array.set(index, J.textNode(to));
        else replaceExact(value, from, to);
      }
    }
  }

  private static ObjectNode commonResponse(OntologyUseKind kind, String task) {
    ObjectNode root = J.objectNode().put("taskRef", task).put("kind", kind.name());
    root.putArray("unknowns");
    root.putObject("scopeAssessment").putArray("readUseRefs");
    root.with("scopeAssessment").putArray("unresolvedScope");
    root.with("scopeAssessment").putArray("limitations").add("P06 fixture only");
    return root;
  }

  private static ObjectNode localResponse(String task, Collection<String> selections) {
    ObjectNode root = commonResponse(OntologyUseKind.LOCAL, task);
    ObjectNode ontology = root.putObject("ontology");
    LOCAL_CATEGORIES.forEach(ontology::putArray);
    ObjectNode entity = ontology.withArray("entities").addObject();
    assertion(entity, "BUSINESS_INTERPRETATION");
    entity.put("businessName", "P06 fixture CURRENT entity");
    entity.put("meaning", "neutral concrete current record");
    entity.put("responsibility", "fixture-local responsibility");
    entity.put("role", "CURRENT");
    entity.put("modelingKind", "BUSINESS_ENTITY");
    entity.set("parentEntity", notApplicableRef("no parent in fixture"));
    ObjectNode discriminator = entity.putObject("discriminator");
    discriminator.putArray("typeValues");
    discriminator.putArray("pageConditions");
    discriminator.put("scope", "P06 fixture scope").put("reason", "neutral fixture");
    ObjectNode locator = entity.putObject("instanceLocator");
    locator.put("kind", "UNKNOWN").putArray("fields");
    locator.put("scope", "fixture scope").put("uniqueness", "NOT_ESTABLISHED");
    locator.putArray("evidence");
    locator.putArray("limitations").add("runtime instance is outside this fixture");
    entity.putArray("behavior");

    ObjectNode observations = root.putObject("sourceObservations");
    selections.forEach(key -> sourceObservation(observations, key));
    ObjectNode disposition = root.putObject("categoryDisposition");
    for (String category : LOCAL_CATEGORIES) {
      disposition
          .putObject(category)
          .put("state", "entities".equals(category) ? "PROVIDED" : "NOT_FOUND")
          .put("reason", "P06 neutral fixture");
    }
    return root;
  }

  private static void sourceObservation(ObjectNode observations, String key) {
    ObjectNode observation = observations.putObject(key);
    observation.put("state", "SUPPORTED");
    observation.set("selectedBusinessMeaning", knownValue("P06 selected source observation"));
    observation.putArray("typeClues");
    observation.putArray("queryParameters");
    observation.putArray("conditions");
    observation.putArray("fillbacks");
    observation.putArray("evidence").add(evidence());
    observation.putArray("gaps");
  }

  private static ObjectNode referenceResponse(String task, String variant) {
    ObjectNode root = commonResponse(OntologyUseKind.REFERENCE, task).put("kindVariant", variant);
    root.putObject("entityChecks").set("E1", entityCheck());
    root.putObject("typeCorrespondences").set("D1", typeCorrespondence());
    if ("SOURCE_SELECTION".equals(variant)) {
      root.putObject("comparisons").set("C1", sourceComparison());
    } else {
      root.putObject("linkResults").set("P1", generalLink());
    }
    return root;
  }

  private static ObjectNode entityCheck() {
    ObjectNode result = J.objectNode();
    result.put("state", "UNRESOLVED").put("reason", "P06 entity check");
    result.putArray("evidence");
    result.putArray("limitations").add("P06 fixture only");
    return result;
  }

  private static ObjectNode typeCorrespondence() {
    ObjectNode result = J.objectNode();
    result.put("decision", "UNRESOLVED").put("scope", "P06 type correspondence");
    result.putArray("conditions");
    result.put("reason", "runtime instance is not asserted");
    result.putArray("evidence");
    result.putArray("limitations").add("P06 fixture has no runtime type instance");
    return result;
  }

  private static ObjectNode sourceComparison() {
    ObjectNode result = J.objectNode();
    result.putObject("comparison").put("matchesSelectedSource", "UNRESOLVED").put("reason", "P06 comparison");
    result.with("comparison").putArray("evidence");
    result.with("comparison").putArray("limitations");
    result.set("reference", referenceLeaf());
    result.set("handoff", handoffLeaf());
    result.set("currentDetails", details(true));
    result.putArray("sourceEffects");
    result.putArray("correctionRequests");
    return result;
  }

  private static ObjectNode generalLink() {
    ObjectNode result = J.objectNode();
    result.set("linkAssessment", linkAssessment());
    result.set("leftDetails", details(true));
    result.set("rightDetails", details(false));
    result.putArray("correctionRequests");
    return result;
  }

  private static ObjectNode details(boolean withIdentity) {
    ObjectNode details = J.objectNode();
    DETAILS.forEach(details::putArray);
    if (withIdentity) details.withArray("identities").add(identityDetail());
    return details;
  }

  private static ObjectNode identityDetail() {
    ObjectNode result = assertion(J.objectNode(), "BUSINESS_INTERPRETATION");
    result.putArray("fields").add(fieldPath());
    result.put("identityKind", "INTERNAL_ID").put("scope", "P06 detail scope");
    result.put("uniqueness", "NOT_ESTABLISHED");
    result.set("generation", unknownValue("identity generation unavailable"));
    result.putArray("usages");
    return result;
  }

  private static ObjectNode referenceLeaf() {
    ObjectNode result = assertion(J.objectNode(), "BUSINESS_INTERPRETATION");
    result.put("holderSide", "CURRENT");
    result.set("fieldPath", unknownValue("reference field unavailable"));
    result.set("targetIdentity", unresolvedRef("target identity unavailable"));
    result.set("optional", unknownValue("optionality unavailable"));
    result.set("guard", unresolvedGuard());
    result.set("selection", referenceStage());
    result.set("assignment", referenceStage());
    result.set("request", referenceStage());
    result.set("javaBinding", referenceStage());
    result.set("writeBindingKey", unresolvedRef("write binding unavailable"));
    result.put("state", "UNRESOLVED").putArray("gaps").add("P06 reference is unresolved");
    return result;
  }

  private static ObjectNode referenceStage() {
    ObjectNode result = J.objectNode();
    result.put("state", "UNRESOLVED").put("meaning", "stage is not asserted");
    result.set("sourceBinding", unknownValue("source binding unavailable"));
    result.set("targetBinding", unknownValue("target binding unavailable"));
    result.set("guard", unresolvedGuard());
    result.putArray("evidence");
    result.putArray("gaps").add("P06 stage evidence unavailable");
    return result;
  }

  private static ObjectNode handoffLeaf() {
    ObjectNode result = J.objectNode();
    result.put("nature", "BUSINESS_INTERPRETATION");
    result.putArray("conditions");
    result.putArray("evidence");
    result.putArray("limitations").add("P06 handoff is unresolved");
    result.put("state", "UNRESOLVED");
    result.set("sourceContribution", unknownValue("source contribution unavailable"));
    result.set("currentUse", unknownValue("current use unavailable"));
    result.set("businessOutcome", unknownValue("business outcome unavailable"));
    result.set("optional", unknownValue("optionality unavailable"));
    result.set("guard", unresolvedGuard());
    result.putArray("sourceEvidence");
    result.putArray("gaps").add("P06 handoff is unresolved");
    return result;
  }

  private static ObjectNode linkAssessment() {
    ObjectNode result = J.objectNode();
    result.put("mechanism", "P06 fixed candidate").put("state", "UNRESOLVED");
    result.putArray("conditions");
    result.set("direction", unknownValue("direction unavailable"));
    result.putArray("evidence");
    result.putArray("gaps").add("GENERAL_LINK endpoint is not a concrete ontology record");
    return result;
  }

  private static ObjectNode computationResponse(String task) {
    ObjectNode root = commonResponse(OntologyUseKind.COMPUTATION, task);
    root.putObject("queryResults").set("Q1", queryResult());
    root.with("queryResults").set("Q2", queryResult());
    root.putObject("methodResults").set("M1", methodResult(task));
    root.with("methodResults").set("M2", methodResult(task));
    return root;
  }

  private static ObjectNode businessResponse(String task, String variant) {
    ObjectNode root = commonResponse(OntologyUseKind.BUSINESS_BINDING, task);
    ObjectNode families = root.putObject("quantityFamilies");
    for (String family : FAMILIES) {
      ObjectNode result = families.putObject(family).put("state", "PROVIDED");
      result.putArray("measures").add(businessMeasure(task, family, variant));
      result.putArray("comparisons");
      result.putArray("gaps");
    }
    root.putArray("comparisons");
    root.putArray("stateEffects");
    root.putArray("correctionRequests");
    return root;
  }

  private static ObjectNode businessMeasure(String task, String family, String variant) {
    ObjectNode result = assertion(J.objectNode(), "ANALYSIS_PROPOSAL");
    result.put("ownerSlot", "SOURCE_SELECTION".equals(variant) ? "SOURCE" : "LEFT");
    result.put("businessMeaning", "P06 finite quantity fixture");
    result.put("quantityKind", "PHYSICAL_QUANTITY");
    result.set("family", knownValue(family));
    result.set("role", unknownValue("P06 fixture role is supplied by P07"));
    result.set("sourceQueryRef", notApplicableRef("P06 fixture has no query"));
    result.set("callRef", notApplicableRef("P06 fixture has no call"));
    result.put("callState", "NOT_APPLICABLE");
    result.set("sourceBinding", knownValue(binding()));
    result.set("expression", formula());
    result.putArray("filters");
    result.putArray("joins");
    result.set("distinct", knownValue(false));
    result.set("grain", unknownValue("P06 fixture grain"));
    result.set("timeScope", unknownValue("P06 fixture time scope"));
    result.set("unit", unknownValue("P06 fixture unit"));
    result.putArray("conversions");
    result.set("nullPolicy", unknownValue("P06 fixture null policy"));
    result.set("default", knownValue("0"));
    result.set("rounding", unknownValue("P06 fixture rounding"));
    result.set("postProcessing", unknownValue("P06 fixture post-processing"));
    result.putArray("valueStages").add(businessValueStage());
    result.set(
        "valueSummary",
        businessValueSummary(
            new OntologyRecordRef(
                task,
                "valueStages",
                "/quantityFamilies/" + family + "/measures/0/valueStages/0")));
    result.set("observationExit", unknownValue("P06 fixture observation exit"));
    result.putArray("gaps");
    return result;
  }

  private static ObjectNode businessValueStage() {
    ObjectNode result = J.objectNode();
    result.set("binding", binding());
    result.set("executionContext", executionContext());
    result.put("stage", "INITIALIZE");
    result.set("guard", unresolvedGuard());
    result.set("assignment", formula());
    result.putArray("overwrittenBy");
    result.set("observationExit", unknownValue("P06 fixture stage exit"));
    result.putArray("evidence");
    result.putArray("gaps").add("P06 finite fixture only");
    return result;
  }

  private static ObjectNode businessValueSummary(OntologyRecordRef stageRef) {
    ObjectNode result = J.objectNode().put("state", "PARTIAL");
    result.putArray("stageRefs").add(stageRef.toJson());
    result.put("summary", "P06 finite quantity fixture");
    result.putArray("gaps").add("P07 supplies the quantity interpretation");
    result.putArray("runtimeUnknowns");
    return result;
  }

  private static ObjectNode queryResult() {
    ObjectNode result = assertion(J.objectNode(), "SOURCE_IMPLEMENTATION");
    result.put("state", "UNRESOLVED");
    result.set("expression", unknownValue("query expression unavailable"));
    result.set("aggregation", unknownValue("aggregation unavailable"));
    result.set("distinct", unknownValue("distinctness unavailable"));
    result.putArray("sources");
    result.putArray("joins");
    result.putArray("filters");
    result.putArray("groupBy");
    result.set("grain", unknownValue("grain unavailable"));
    result.set("unit", unknownValue("unit unavailable"));
    result.set("nullPolicy", unknownValue("null policy unavailable"));
    result.set("postProcessing", unknownValue("post-processing unavailable"));
    result.putArray("dynamicBranches");
    result.putArray("gaps").add("P06 query fixture");
    return result;
  }

  private static ObjectNode methodResult(String task) {
    ObjectNode result = J.objectNode();
    result.putArray("calls").add(callResult());
    result.putArray("transforms").add(transformResult());
    result.putArray("branches").add(branchResult());
    result.set("algorithmCoverage", algorithmCoverage());
    return result;
  }

  private static ObjectNode callResult() {
    ObjectNode result = assertion(J.objectNode(), "SOURCE_IMPLEMENTATION");
    result.put("state", "UNRESOLVED");
    result.set("expression", unknownValue("call expression unavailable"));
    result.put("callKind", "UNRESOLVED");
    result.putArray("calleeCandidates").add("C1");
    result.set("resolvedCallee", unresolvedRef("callee unresolved"));
    result.set("queryRef", unresolvedRef("query unresolved"));
    result.putArray("arguments").add(argumentResult());
    result.putArray("intermediates");
    result.set("receiver", unknownValue("receiver unavailable"));
    result.set("guard", unresolvedGuard());
    result.putArray("gaps").add("P06 call fixture");
    return result;
  }

  private static ObjectNode argumentResult() {
    ObjectNode result = J.objectNode();
    result.set("formal", unknownValue("formal unavailable"));
    result.put("actualExpression", "P06 argument");
    result.set("scope", executionContext());
    result.set("guard", unresolvedGuard());
    result.putArray("evidence");
    result.putArray("gaps").add("P06 argument fixture");
    return result;
  }

  private static ObjectNode transformResult() {
    ObjectNode result = assertion(J.objectNode(), "SOURCE_IMPLEMENTATION");
    result.put("state", "UNRESOLVED");
    result.putArray("inputs").add(binding("P06 transform left")).add(binding("P06 transform right"));
    result.set("expression", transformFormula());
    result.set("defaults", unknownValue("default unavailable"));
    result.putArray("conversions");
    result.set("rounding", unknownValue("rounding unavailable"));
    result.set("resultBinding", unknownValue("result binding unavailable"));
    result.putArray("overwrittenBy");
    result.set("observationExit", unknownValue("observation exit unavailable"));
    result.set("guard", unresolvedGuard());
    result.putArray("gaps").add("P06 transform fixture");
    return result;
  }

  private static ObjectNode branchResult() {
    ObjectNode result = assertion(J.objectNode(), "SOURCE_IMPLEMENTATION");
    result.put("state", "UNRESOLVED");
    result.set("condition", unknownValue("condition unavailable"));
    result.put("branchKind", "DEFAULT");
    result.putArray("ordering");
    result.putArray("effects");
    result.set("returnValue", unknownValue("return value unavailable"));
    result.set("applicableStage", unknownValue("stage unavailable"));
    result.set("guard", unresolvedGuard());
    result.putArray("gaps").add("P06 branch fixture");
    return result;
  }

  private static ObjectNode algorithmCoverage() {
    ObjectNode result = J.objectNode().put("declaredCoverage", "UNRESOLVED");
    result.putArray("branchRefs");
    result.putArray("unresolvedCases").add("P06 has no independent branch index");
    result.set("reading", caseReading());
    result.putArray("limitations").add("program coverage is not asserted by this fixture");
    return result;
  }

  private static ObjectNode caseReading() {
    ObjectNode result = J.objectNode();
    for (String key : List.of("defaults", "loops", "exceptions", "earlyReturns")) {
      result.putObject(key).put("state", "UNRESOLVED").put("reason", "not asserted").putArray("evidence");
    }
    return result;
  }

  private static ObjectNode assertion(ObjectNode result, String nature) {
    result.put("nature", nature);
    result.putArray("conditions");
    result.putArray("evidence").add(evidence());
    result.putArray("limitations").add("P06 fixture only");
    return result;
  }

  private static ObjectNode evidence() {
    return J.objectNode()
        .put("sourceRef", "unit-1")
        .put("quote", "neutral frozen body")
        .put("contextBefore", "")
        .put("contextAfter", "");
  }

  private static ObjectNode executionContext() {
    return J.objectNode().put("sourceRef", "unit-1").put("scopeExpression", "P06 scope");
  }

  private static ObjectNode fieldPath() {
    ObjectNode result = J.objectNode();
    result.set("context", executionContext());
    result.put("expression", "neutral.field");
    return result;
  }

  private static ObjectNode binding() {
    return binding("P06 scope");
  }

  private static ObjectNode binding(String scopeExpression) {
    ObjectNode result = J.objectNode();
    result.set("context", executionContext());
    result.put("kind", "LITERAL").put("expression", "0");
    result.with("context").put("scopeExpression", scopeExpression);
    return result;
  }

  private static ObjectNode transformFormula() {
    ObjectNode result = J.objectNode().put("operator", "SUBTRACT");
    result
        .putArray("operands")
        .add(J.objectNode().put("kind", "BINDING").set("binding", binding("P06 transform left")))
        .add(J.objectNode().put("kind", "BINDING").set("binding", binding("P06 transform right")));
    result.set("sourceExpression", knownValue("left - right"));
    result.put("explanation", "neutral ordered source formula");
    return result;
  }

  private static ObjectNode formula() {
    ObjectNode result = J.objectNode();
    result.put("operator", "ADD");
    result
        .putArray("operands")
        .add(J.objectNode().put("kind", "LITERAL").put("expression", "0"))
        .add(J.objectNode().put("kind", "LITERAL").put("expression", "1"));
    result.set("sourceExpression", knownValue("0 + 1"));
    result.put("explanation", "neutral ordered operands");
    return result;
  }

  private static ObjectNode knownValue(Object value) {
    ObjectNode result = J.objectNode().put("state", "KNOWN").putNull("reason");
    if (value instanceof JsonNode jsonValue) result.set("value", jsonValue.deepCopy());
    else if (value instanceof Boolean booleanValue) result.put("value", booleanValue);
    else if (value instanceof Integer integerValue) result.put("value", integerValue);
    else if (value instanceof Long longValue) result.put("value", longValue);
    else if (value instanceof Number numberValue) result.put("value", numberValue.doubleValue());
    else result.put("value", String.valueOf(value));
    return result;
  }

  private static ObjectNode unknownValue(String reason) {
    return J.objectNode().put("state", "UNKNOWN").putNull("value").put("reason", reason);
  }

  private static ObjectNode notApplicableRef(String reason) {
    return J.objectNode().put("state", "NOT_APPLICABLE").putNull("ref").put("reason", reason);
  }

  private static ObjectNode unresolvedRef(String reason) {
    return J.objectNode().put("state", "UNRESOLVED").putNull("ref").put("reason", reason);
  }

  private static ObjectNode unresolvedGuard() {
    ObjectNode result = J.objectNode().put("state", "UNRESOLVED");
    result.putArray("conditions");
    result.put("reason", "guard unavailable");
    return result;
  }

  private static org.sourceanalysis.app.artifact.ImmutableBytes bytes(ObjectNode value) {
    return org.sourceanalysis.app.artifact.ImmutableBytes.copyOf(value.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8));
  }

  private static JsonNode readArchive() {
    try (InputStream stream =
        OntologyUseP06Fixture.class.getResourceAsStream(
            "/evidence-ontology/p06/b132-c-shared-regression.json")) {
      if (stream == null) throw new AssertionError("missing durable P06 archived regression resource");
      return new com.fasterxml.jackson.databind.ObjectMapper().readTree(stream);
    } catch (IOException exception) {
      throw new AssertionError("cannot read durable P06 archived regression resource", exception);
    }
  }

  private static String sha256(String text) {
    try {
      return java.util.HexFormat.of()
          .formatHex(MessageDigest.getInstance("SHA-256").digest(text.getBytes(StandardCharsets.UTF_8)));
    } catch (java.security.NoSuchAlgorithmException exception) {
      throw new AssertionError("SHA-256 is unavailable", exception);
    }
  }
}
