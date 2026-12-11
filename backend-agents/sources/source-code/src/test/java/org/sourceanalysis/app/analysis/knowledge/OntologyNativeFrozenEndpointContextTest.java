package org.sourceanalysis.app.analysis.knowledge;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;

/** Neutral pure data processing only: these fixtures never construct a verified capability. */
class OntologyNativeFrozenEndpointContextTest {
  private static final JsonNodeFactory N = JsonNodeFactory.instance;
  private static final CanonicalJsonCodec C = new CanonicalJsonCodec();
  private static final String REPRESENTATION = "frozen-endpoint-definitions-with-use-origins";
  private static final String TARGET = "record:relation", ORIGIN = "record:origin", TYPE = "derived-type:accepted";
  private static final String TASK = "local:current", REFERENCE = "reference:frozen";

  @Test void acceptedDerivedTypeUsesItsRealOriginWithoutChangingItsDefinitionAddress() throws Exception {
    Fixture f = fixture(); ObjectNode original = f.goal().deepCopy();
    ObjectNode prepared = context(f.goal(), f.view());
    JsonNode type = find(prepared.at("/input/records"), TYPE);
    assertThat(type.at("/value/nativeRef")).isEqualTo(derivedRef());
    assertThat(type.at("/value/definition")).isEqualTo(f.view().at("/nativeCorrections/typeDefinitions/0/definition"));
    JsonNode origin = prepared.at("/sourceMap/nativeRecordContexts").path(TYPE);
    assertThat(origin.path("qualification").asText()).isEqualTo("ACCEPTED_DERIVED_TYPE");
    assertThat(origin.path("originRecordRef").asText()).isEqualTo(ORIGIN);
    assertThat(origin.path("useTaskRef").asText()).isEqualTo(TASK);
    assertThat(origin.path("valueSha256").asText()).isEqualTo(hash(type.at("/value/definition")));
    assertThat(prepared.at("/input/taskContexts").has("derived-type-definitions:accepted")).isFalse();
    assertThat(prepared.at("/sourceMap/scopedReadingTask/scopeTaskRefs")).isEqualTo(original.at("/sourceMap/scopedReadingTask/scopeTaskRefs"));
    assertThat(f.goal()).isEqualTo(original);
  }

  @Test void acceptedTypesAndFrozenCandidatesHaveOneOrderRegardlessOfPreparationSequence() throws Exception {
    Fixture first=fixture();append(first);ObjectNode candidatesThenType=context(first.goal(),first.view());
    Fixture second=fixture();ObjectNode typeFirst=context(second.goal(),second.view());
    Fixture reversed=new Fixture(typeFirst,second.directory(),second.provenance(),second.packet(),second.view(),second.binding());
    append(reversed);ObjectNode typeThenCandidatesThenCurrent=context(reversed.goal(),reversed.view());
    assertThat(typeThenCandidatesThenCurrent).isEqualTo(candidatesThenType);
    assertThat(typeThenCandidatesThenCurrent.at("/input/records/4/recordRef").asText()).isEqualTo(TYPE);
  }

  @Test void oldRepresentationAndUnacceptedOrUnregisteredTypesGainNoOriginAuthority() throws Exception {
    Fixture old = fixture(); ((ObjectNode) old.goal().path("sourceMap")).remove(List.of("nativeEndpointContextRepresentation", "nativeRecordContexts"));
    assertThat(context(old.goal(), old.view()).at("/sourceMap/nativeRecordContexts").has(TYPE)).isFalse();
    for (String fault : List.of("unaccepted", "unregistered")) {
      Fixture f = fixture(); ObjectNode type = (ObjectNode) f.view().at("/nativeCorrections/typeDefinitions/0");
      if (fault.equals("unaccepted")) ((ObjectNode) type.path("receipt")).put("disposition", "ISOLATED");
      else type.put("originRecordRef", "record:absent");
      ObjectNode prepared = context(f.goal(), f.view());
      assertThat(find(prepared.at("/input/records"), TYPE)).isNull();
      assertThat(prepared.at("/sourceMap/nativeRecordContexts").has(TYPE)).isFalse();
    }
  }

  @Test void frozenScopesSupplyDistinctUnacceptedCandidatesAndExactCurrentDefinitions() throws Exception {
    Fixture f = fixture(); ObjectNode priorView = f.view().deepCopy();
    append(f);
    for (String ref : List.of("record:alpha", "record:beta")) {
      JsonNode candidate = find(f.goal().at("/input/records"), ref);
      assertThat(candidate).isNotNull();
      JsonNode metadata = f.goal().at("/sourceMap/nativeRecordContexts").path(ref);
      assertThat(metadata.path("qualification").asText()).isEqualTo("FROZEN_ENDPOINT_CANDIDATE");
      assertThat(metadata.path("referenceTaskRef").asText()).isEqualTo(REFERENCE);
      assertThat(metadata.path("selectedSource")).isEqualTo(f.binding().path("selectedSource"));
      assertThat(metadata.path("scopeRef").asText()).isEqualTo(ref.endsWith("alpha") ? "comparison-1" : "comparison-2");
      assertThat(metadata.path("useTaskRef").asText()).isEqualTo(candidate.at("/value/nativeRef/taskRef").asText());
      assertThat(metadata.path("valueSha256").asText()).isEqualTo(hash(candidate.at("/value/definition")));
      assertThat(metadata.path("candidateState").toString()).contains("KNOWN_ISSUE_OPEN");
      assertThat(f.goal().at("/input/taskContexts").has(metadata.path("useTaskRef").asText())).isTrue();
    }
    assertThat(find(f.goal().at("/input/records"), "record:alpha").at("/value/definition/meaning").asText())
        .isEqualTo("Current corrected meaning");
    assertThat(find(f.goal().at("/input/records"), "record:outside")).isNull();
    assertThat(f.goal().at("/sourceMap/nativeSharedSelectionContexts").isMissingNode()).isTrue();
    assertThat(f.goal().at("/input/codeUnits")).hasSize(3);
    assertThat(f.goal().at("/input/sourceUnits")).hasSize(3);
    assertThat(f.view()).isEqualTo(priorView);
  }

  @Test void sameFrozenScopeIsIdempotentButAChangedCurrentDefinitionCannotReplaceIt() throws Exception {
    Fixture f = fixture(); append(f); ObjectNode once = f.goal().deepCopy();
    append(f); assertThat(f.goal()).isEqualTo(once);
    ((ObjectNode) f.view().at("/nativeCorrections/currentDefinitions/record:alpha")).put("meaning", "Different after registration");
    assertThatThrownBy(() -> append(f)).isInstanceOf(IllegalArgumentException.class);
  }

  @Test void wrongSourceAliasMissingCaptureAndMissingDefinitionCannotSupplyAMenu() throws Exception {
    for (String fault : List.of("selection", "alias", "capture", "definition", "marker")) {
      Fixture f = fixture();
      if (fault.equals("selection")) ((ObjectNode) f.binding().path("selectedSource")).put("path", "/sourceObservations/absent");
      if (fault.equals("alias")) ((ObjectNode) f.directory().at("/tasks/3/readingContext/entityAliases"))
          .set("entity-alpha", typed("local:outside", "entities", "/ontology/entities/0"));
      if (fault.equals("capture")) ((ObjectNode) f.provenance().at("/taskAuthentication/local:alpha")).put("readable", false);
      if (fault.equals("definition")) ((ArrayNode) f.directory().path("records")).remove(2);
      if (fault.equals("marker")) ((ObjectNode) f.goal().path("sourceMap")).remove("nativeEndpointContextRepresentation");
      assertThatThrownBy(() -> append(f)).isInstanceOf(IllegalArgumentException.class);
    }
  }

  @Test void repairUseTaskResolutionKeepsDerivedNativeReferenceAndRejectsAnUnboundIndex() throws Exception {
    Fixture f = fixture(); ObjectNode group = context(f.goal(), f.view()); ObjectNode address = derivedRef();
    ObjectNode unchanged = address.deepCopy();
    assertThat(useTask((ObjectNode) group.path("sourceMap"), TYPE, address)).isEqualTo(TASK);
    assertThat(address).isEqualTo(unchanged);
    ((ObjectNode) group.path("sourceMap")).remove("nativeEndpointContextRepresentation");
    assertThatThrownBy(() -> useTask((ObjectNode) group.path("sourceMap"), TYPE, address))
        .isInstanceOf(IllegalArgumentException.class);
  }

  @Test void referenceOwnedRelationUsesOnlyItsOwnExactComparison() throws Exception {
    Fixture f = referenceOwnedFixture();
    appendScopes(f, scopedBinding(f, "comparison-1"), Map.of());
    assertThat(find(f.goal().at("/input/records"), "record:alpha")).isNotNull();
    assertThat(find(f.goal().at("/input/records"), "record:beta")).isNull();
    assertThat(f.goal().at("/sourceMap/nativeRecordContexts/record:alpha").size()).isEqualTo(7);
    Fixture crossed = referenceOwnedFixture();
    assertThatThrownBy(() -> appendScopes(crossed, scopedBinding(crossed, "comparison-2"), Map.of()))
        .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("NATIVE_SOURCE_SCOPE_REFERENCE_OWNER_DIFFERS");
  }

  @Test void multipleScopesAreOrderedByAuthenticatedDirectoryAndKeepEveryOrigin() throws Exception {
    Fixture first = fixture(); ObjectNode a = scopedBinding(first, "comparison-1", "comparison-2");
    appendScopes(first, a, Map.of());
    Fixture second = fixture(); ObjectNode b = scopedBinding(second, "comparison-2", "comparison-1");
    appendScopes(second, b, Map.of());
    assertThat(second.goal()).isEqualTo(first.goal());
    assertThat(first.goal().at("/sourceMap/nativeEndpointScopeOrigins/record:alpha")).hasSize(1);
    assertThat(first.goal().at("/sourceMap/nativeEndpointScopeOrigins/record:beta")).hasSize(1);
    assertThat(first.goal().at("/input/taskContexts").has(REFERENCE)).isTrue();
    assertThat(first.goal().at("/input/codeUnits")).anySatisfy(unit -> assertThat(unit.path("unitRef").asText()).isEqualTo("unit:reference"));
    ObjectNode betaScope = (ObjectNode) second.directory().at("/tasks/3/readingContext/endpointScopes/comparison-2");
    betaScope.put("candidateTask", "local:alpha");
    betaScope.set("candidateDefinitions", second.directory().at("/tasks/3/readingContext/endpointScopes/comparison-1/candidateDefinitions").deepCopy());
    Fixture duplicate = new Fixture(fixture().goal(), second.directory(), second.provenance(), second.packet(), second.view(), second.binding());
    appendScopes(duplicate, scopedBinding(duplicate, "comparison-2", "comparison-1"), Map.of());
    assertThat(duplicate.goal().at("/sourceMap/nativeEndpointScopeOrigins/record:alpha")).hasSize(2);
    long alphaCount = java.util.stream.StreamSupport.stream(duplicate.goal().at("/input/records").spliterator(), false)
        .filter(row -> "record:alpha".equals(row.path("recordRef").asText())).count();
    assertThat(alphaCount).isEqualTo(1);
    assertThat(duplicate.goal().at("/sourceMap/nativeRecordContexts/record:alpha/scopeRef").asText()).isEqualTo("comparison-1");
  }

  @Test void crossTaskSelectorsAreFilteredBeforeCheckingUniquePhysicalCorrespondence() throws Exception {
    Fixture f = fixture(); ObjectNode scope = (ObjectNode) f.directory().at("/tasks/3/readingContext/endpointScopes/comparison-1");
    scope.put("currentTask", "local:selector").put("selectionKey", "K15");
    scope.set("selectedSource", typed("local:selector", "sourceObservations", "/sourceObservations/K15"));
    f.directory().withArray("tasks").addObject().put("taskRef", "local:selector").put("kind", "LOCAL").set("readingContext", readingContext());
    f.provenance().with("taskAuthentication").putObject("local:selector").put("readable", true);
    f.packet().with("taskCodeUnits").putArray("local:selector").add("unit:selector");
    f.packet().with("taskSourceAliases").putObject("local:selector").put("S", "unit:selector");
    f.packet().withArray("codeUnits").add(unit("selector"));f.packet().withArray("sourceUnits").add(body("selector"));
    ObjectNode binding = scopedBinding(f, "comparison-1"); ObjectNode declared = (ObjectNode) binding.at("/scopes/0");
    declared.set("targetSelection", typed(TASK, "sourceObservations", "/sourceObservations/K6"));
    ArrayNode proofs = N.arrayNode();
    proofs.addObject().put("leftTaskRef", TASK).put("rightTaskRef", "local:selector").put("leftSelectionRef", "K6").put("rightSelectionRef", "K15");
    proofs.addObject().put("leftTaskRef", TASK).put("rightTaskRef", "local:selector").put("leftSelectionRef", "K7").put("rightSelectionRef", "K16");
    appendScopes(f, binding, Map.of(TASK + "\nlocal:selector", proofs));
    assertThat(find(f.goal().at("/input/records"), "record:alpha")).isNotNull();
    assertThat(f.goal().at("/input/taskContexts").has("local:selector")).isTrue();
    assertThat(f.goal().at("/input/sourceUnits")).anySatisfy(source -> assertThat(source.path("sourceRef").asText()).isEqualTo("source:selector"));
    Fixture crossed = fixture(); ObjectNode before = crossed.goal().deepCopy();
    ((ObjectNode) declared.path("targetSelection")).put("path", "/sourceObservations/K7");
    crossed.directory().set("tasks", f.directory().path("tasks").deepCopy());
    crossed.provenance().set("taskAuthentication", f.provenance().path("taskAuthentication").deepCopy());
    assertThatThrownBy(() -> appendScopes(crossed, binding, Map.of(TASK + "\nlocal:selector", proofs)))
        .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("NATIVE_SOURCE_SCOPE_PHYSICAL_SELECTION_UNPROVEN");
    assertThat(crossed.goal()).isEqualTo(before);
  }

  @Test void oneCandidateAcrossDifferentUsesKeepsBothCompleteContextsAndSevenFieldMaterialIndex() throws Exception {
    Fixture f = fixture(); ObjectNode additional = ((ObjectNode) f.directory().at("/tasks/3")).deepCopy();
    additional.put("taskRef", "reference:other");
    ((ObjectNode) additional.at("/readingContext/endpointScopes/comparison-1")).put("currentUse", "another-actual-use");
    f.directory().withArray("tasks").add(additional);
    f.provenance().with("taskAuthentication").putObject("reference:other").put("readable", true);
    f.packet().with("taskCodeUnits").putArray("reference:other").add("unit:other-use");
    f.packet().with("taskSourceAliases").putObject("reference:other").put("S", "unit:other-use");
    f.packet().withArray("codeUnits").add(unit("other-use"));f.packet().withArray("sourceUnits").add(body("other-use"));
    ObjectNode binding = scopedBinding(f, "comparison-1");
    ObjectNode another = ((ArrayNode) binding.path("scopes")).addObject().put("referenceTaskRef", "reference:other").put("comparisonRef", "comparison-1");
    another.set("selectedSource", f.binding().path("selectedSource").deepCopy());
    appendScopes(f, binding, Map.of());ObjectNode once = f.goal().deepCopy();appendScopes(f, binding, Map.of());
    assertThat(f.goal()).isEqualTo(once);
    assertThat(f.goal().at("/sourceMap/nativeEndpointScopeOrigins/record:alpha")).hasSize(2);
    assertThat(f.goal().at("/input/taskContexts/reference:other/endpointScopes/comparison-1/currentUse").asText()).isEqualTo("another-actual-use");
    assertThat(f.goal().at("/input/sourceUnits")).anySatisfy(source -> assertThat(source.path("sourceRef").asText()).isEqualTo("source:other-use"));
    Method material = OntologyRefinementMaterial.class.getDeclaredMethod("nativeRecordContexts", ObjectNode.class, ObjectNode.class);
    material.setAccessible(true);ObjectNode modelIndex = (ObjectNode) material.invoke(null, f.goal().path("input"), f.goal().path("sourceMap"));
    assertThat(modelIndex.path("record:alpha").size()).isEqualTo(7);
    assertThat(modelIndex.path("record:alpha")).isEqualTo(f.goal().at("/sourceMap/nativeRecordContexts/record:alpha"));
  }

  @Test void invalidLaterScopeAndConflictingTypedDefinitionDoNotPartiallyAppend() throws Exception {
    Fixture f = fixture(); ObjectNode before = f.goal().deepCopy();
    ObjectNode binding = scopedBinding(f, "comparison-1", "comparison-2");
    ((ObjectNode) binding.at("/scopes/1/selectedSource")).put("path", "/sourceObservations/K9");
    assertThatThrownBy(() -> appendScopes(f, binding, Map.of())).isInstanceOf(IllegalArgumentException.class);
    assertThat(f.goal()).isEqualTo(before);
    Fixture duplicate = fixture(); ObjectNode copy = ((ObjectNode) duplicate.directory().at("/records/2")).deepCopy();
    copy.put("recordRef", "record:conflict"); ((ObjectNode) copy.path("nativeValue")).put("meaning", "Different definition");
    duplicate.directory().withArray("records").add(copy);
    assertThatThrownBy(() -> appendScopes(duplicate, scopedBinding(duplicate, "comparison-1"), Map.of()))
        .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("NATIVE_SOURCE_SCOPE_TYPED_DEFINITION_DRIFT");
  }

  @Test void sameTypedDefinitionWithDifferentValidationStateIsNotFolded() throws Exception {
    Fixture f = fixture();ObjectNode copy = ((ObjectNode) f.directory().at("/records/2")).deepCopy();
    copy.put("recordRef", "record:other-state").put("recordValidationState", "VERIFIED");
    // Both records resolve to this same complete current value; only their source state differs.
    ((ObjectNode) copy.path("nativeValue")).put("meaning", "Current corrected meaning");
    f.directory().withArray("records").add(copy);
    ObjectNode before = f.goal().deepCopy();
    assertThatThrownBy(() -> appendScopes(f, scopedBinding(f, "comparison-1"), Map.of()))
        .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("NATIVE_SOURCE_SCOPE_TYPED_STATE_DRIFT");
    assertThat(f.goal()).isEqualTo(before);
  }

  private static Fixture referenceOwnedFixture() {
    Fixture f = fixture(); ObjectNode address = typed(REFERENCE, "relations", "/comparisons/comparison-1/bindings/0/relation");
    ((ObjectNode) f.directory().at("/records/0")).set("nativeRef", address.deepCopy());
    ((ObjectNode) f.goal().at("/input/records/0/value")).set("nativeRef", address);
    return f;
  }

  private static ObjectNode scopedBinding(Fixture f, String... comparisonRefs) {
    ObjectNode binding = N.objectNode().put("targetRef", TARGET); ArrayNode scopes = binding.putArray("scopes");
    for (String comparison : comparisonRefs) {
      ObjectNode declared = scopes.addObject().put("referenceTaskRef", REFERENCE).put("comparisonRef", comparison);
      declared.set("selectedSource", f.directory().at("/tasks/3/readingContext/endpointScopes").path(comparison).path("selectedSource").deepCopy());
    }
    return binding;
  }

  private static void appendScopes(Fixture f, ObjectNode binding, Map<String, ArrayNode> origins) throws Exception {
    invoke("appendSourceSelectionScopeCandidates", new Class<?>[] {ObjectNode.class, ObjectNode.class, ObjectNode.class,
        ObjectNode.class, ObjectNode.class, ObjectNode.class, Map.class}, f.goal(), f.directory(), f.provenance(), f.packet(), f.view(), binding, origins);
  }

  private static Fixture fixture() {
    ObjectNode goal = N.objectNode(); ObjectNode input = goal.putObject("input"), map = goal.putObject("sourceMap");
    map.put("nativeEndpointContextRepresentation", REPRESENTATION); map.putObject("nativeRecordContexts");
    map.putObject("scopedReadingTask").putArray("scopeTaskRefs").add(TASK);
    ObjectNode aliases = map.putObject("nativeSourceAliases"); aliases.putObject(TASK).put("S", "unit:current");
    map.putObject("nativeRecordAnchors");
    ObjectNode relation = N.objectNode().put("businessName", "Current relation");
    relation.set("fromEntityRef", typed(TASK, "entities", "/ontology/entities/0"));
    relation.set("toEntityRef", typed(TASK, "entities", "/ontology/entities/0"));
    ArrayNode rows = input.putArray("records");
    rows.add(row(TARGET, "relations", typed(TASK, "relations", "/ontology/relations/0"), relation));
    rows.add(row(ORIGIN, "objects", typed(TASK, "entities", "/ontology/entities/0"), N.objectNode().put("name", "Origin")));
    input.putArray("questions").addObject().putArray("targetRefs").add(TARGET);
    input.putObject("taskContexts").set(TASK, readingContext());
    input.putArray("codeUnits").add(unit("current"));
    input.putArray("sourceUnits").add(body("current"));
    ObjectNode view = N.objectNode(); view.putArray("effectiveMembership"); ObjectNode corrections = view.putObject("nativeCorrections");
    ObjectNode type = corrections.putArray("typeDefinitions").addObject().put("recordRef", TYPE).put("originRecordRef", ORIGIN);
    type.set("definitionRef", derivedRef()); type.putObject("definition").put("name", "Accepted type").put("meaning", "Limited accepted type");
    type.putObject("receipt").put("disposition", "ADOPTED").putObject("independentReview").put("decision", "ACCEPT");
    corrections.putObject("currentDefinitions").putObject("record:alpha").put("businessName", "Same display name").put("meaning", "Current corrected meaning");
    ObjectNode directory = N.objectNode(), provenance = N.objectNode(), packet = N.objectNode();
    ArrayNode registered = directory.putArray("records");
    registered.add(nativeRecord(TARGET, TASK, "relations", "/ontology/relations/0", relation));
    registered.add(nativeRecord(ORIGIN, TASK, "entities", "/ontology/entities/0", N.objectNode().put("name", "Origin")));
    registered.add(nativeRecord("record:alpha", "local:alpha", "entities", "/ontology/entities/0", N.objectNode().put("businessName", "Same display name").put("meaning", "Original alpha")));
    registered.add(nativeRecord("record:beta", "local:beta", "entities", "/ontology/entities/0", N.objectNode().put("businessName", "Same display name").put("meaning", "Original beta")));
    registered.add(nativeRecord("record:outside", "local:outside", "entities", "/ontology/entities/0", N.objectNode().put("businessName", "Same display name")));
    ArrayNode tasks = directory.putArray("tasks");
    for (String task : List.of(TASK, "local:alpha", "local:beta", REFERENCE, "local:outside")) {
      ObjectNode entry = tasks.addObject().put("taskRef", task).put("kind", task.equals(REFERENCE) ? "REFERENCE" : "LOCAL");
      entry.set("readingContext", readingContext()); provenance.with("taskAuthentication").putObject(task).put("readable", true);
    }
    ObjectNode referenceContext = (ObjectNode) tasks.get(3).path("readingContext");
    ObjectNode selected = typed(TASK, "sourceObservations", "/sourceObservations/K1");
    for (String key : List.of("alpha", "beta")) {
      String alias = "entity-" + key; ObjectNode address = typed("local:" + key, "entities", "/ontology/entities/0");
      referenceContext.with("entityAliases").set(alias, address.deepCopy());
      ObjectNode scope = referenceContext.with("endpointScopes").putObject(key.equals("alpha") ? "comparison-1" : "comparison-2");
      scope.set("selectedSource", selected.deepCopy()); scope.put("currentTask", TASK).put("candidateTask", "local:" + key)
          .put("selectionKey", "K1").put("currentUse", "current-use").put("candidateUse", key + "-use").put("candidateKey", key);
      scope.putObject("candidateDefinitions").set(alias, address.deepCopy());
      scope.putObject("currentDefinitions").set("origin", typed(TASK, "entities", "/ontology/entities/0"));
    }
    ObjectNode binding = N.objectNode().put("targetRef", TARGET).put("referenceTaskRef", REFERENCE); binding.set("selectedSource", selected);
    ObjectNode taskUnits = packet.putObject("taskCodeUnits"), taskAliases = packet.putObject("taskSourceAliases");
    ArrayNode units = packet.putArray("codeUnits"), bodies = packet.putArray("sourceUnits");
    for (String key : List.of("current", "alpha", "beta", "outside")) {
      String task = key.equals("current") ? TASK : "local:" + key;
      taskUnits.putArray(task).add("unit:" + key); taskAliases.putObject(task).put("S", "unit:" + key);
      units.add(unit(key)); bodies.add(body(key));
    }
    taskUnits.putArray(REFERENCE).add("unit:reference");taskAliases.putObject(REFERENCE).put("S", "unit:reference");
    units.add(unit("reference"));bodies.add(body("reference"));
    return new Fixture(goal, directory, provenance, packet, view, binding);
  }

  private static ObjectNode nativeRecord(String ref, String task, String category, String path, ObjectNode value) {
    ObjectNode record = N.objectNode().put("recordRef", ref).put("category", category).put("recordValidationState", "KNOWN_ISSUE_OPEN");
    record.set("nativeRef", typed(task, category, path)); record.set("nativeValue", value.deepCopy());
    record.putObject("originalAnchor").put("recordRef", ref).put("nativeValueSha256", hash(value));
    record.putArray("issues").addObject().put("code", "EXISTING_UNREVIEWED_ISSUE"); return record;
  }
  private static ObjectNode row(String ref, String category, ObjectNode nativeRef, ObjectNode definition) {
    ObjectNode row = N.objectNode().put("recordRef", ref).put("category", category);
    row.putObject("value").set("nativeRef", nativeRef); ((ObjectNode) row.path("value")).set("definition", definition.deepCopy()); return row;
  }
  private static ObjectNode readingContext() {
    ObjectNode value = N.objectNode(); value.putObject("entityAliases"); value.putObject("endpointScopes"); value.putObject("relationBindings"); return value;
  }
  private static ObjectNode unit(String key) { return N.objectNode().put("unitRef", "unit:" + key).put("sourceRef", "source:" + key).put("startLine", 1).put("endLine", 1); }
  private static ObjectNode body(String key) { return N.objectNode().put("sourceRef", "source:" + key).put("text", "Exact original " + key); }
  private static ObjectNode typed(String task, String category, String path) { return N.objectNode().put("taskRef", task).put("category", category).put("path", path); }
  private static ObjectNode derivedRef() { return typed("derived-type-definitions:accepted", "entities", "/types/accepted_type"); }
  private static String hash(JsonNode value) { return OntologyPublicationSupport.sha256Hex(C.encodeCanonical(value).copyToByteArray()); }
  private static JsonNode find(JsonNode rows, String ref) { for (JsonNode row : rows) if (ref.equals(row.path("recordRef").asText())) return row; return null; }
  private static ObjectNode context(ObjectNode group, ObjectNode view) throws Exception { return (ObjectNode) invoke("nativeRepairContext", new Class<?>[] {ObjectNode.class, ObjectNode.class}, group, view); }
  private static void append(Fixture f) throws Exception { invoke("appendFrozenEndpointScopeCandidates", new Class<?>[] {ObjectNode.class, ObjectNode.class, ObjectNode.class, ObjectNode.class, ObjectNode.class, ObjectNode.class}, f.goal(), f.directory(), f.provenance(), f.packet(), f.view(), f.binding()); }
  private static String useTask(ObjectNode map, String ref, JsonNode address) throws Exception { return (String) invoke("nativeRepairUseTask", new Class<?>[] {ObjectNode.class, String.class, JsonNode.class}, map, ref, address); }
  private static Object invoke(String name, Class<?>[] types, Object... args) throws Exception {
    Method method;
    try { method = OntologyReviewedComposition.class.getDeclaredMethod(name, types); }
    catch (NoSuchMethodException missing) { throw new AssertionError("Required frozen-endpoint data consumer is missing: " + name, missing); }
    method.setAccessible(true);
    try { return method.invoke(null, args); }
    catch (InvocationTargetException failure) { if (failure.getCause() instanceof RuntimeException runtime) throw runtime; throw failure; }
  }
  private record Fixture(ObjectNode goal, ObjectNode directory, ObjectNode provenance, ObjectNode packet, ObjectNode view, ObjectNode binding) {}
}
