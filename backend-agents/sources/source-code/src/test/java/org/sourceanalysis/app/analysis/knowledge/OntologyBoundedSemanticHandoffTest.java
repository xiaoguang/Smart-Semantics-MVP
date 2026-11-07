package org.sourceanalysis.app.analysis.knowledge;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.lang.reflect.Method;
import java.security.MessageDigest;
import java.util.HexFormat;
import org.junit.jupiter.api.Test;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;
import org.sourceanalysis.app.artifact.ImmutableBytes;

class OntologyBoundedSemanticHandoffTest {
  @Test
  void selectsOneProtectedMemberWithoutMaterializingOtherSourceTrees() throws Exception {
    CanonicalJsonCodec codec = new CanonicalJsonCodec();
    ObjectNode catalog = selectedFixture();
    ObjectNode projection = (ObjectNode) catalog.at("/semanticState/currentProjection");
    projection.withArray("protectedRecords").addObject().putObject("evidence").put("id", "unrelated:first");
    ObjectNode member = projection.withArray("protectedRecords").addObject();
    member.put("conservation", true).put("dependenciesClosed", true);
    member.putObject("evidence").put("id", "selected:relation").put("kind", "relations");
    member.putObject("record").put("key", "selected:relation").put("kind", "relations")
        .put("meaning", "the exact retained member");
    Method extract;
    try {
      extract = OntologyBoundedSemanticHandoff.class.getDeclaredMethod(
          "extractCatalog", ImmutableBytes.class, String.class);
    } catch (NoSuchMethodException missing) {
      throw new AssertionError("RED: selected protected-member extraction is missing", missing);
    }
    extract.setAccessible(true);
    Object result = extract.invoke(null, codec.encodeCanonical(catalog), "selected:relation");
    Method selected = result.getClass().getDeclaredMethod("selectedProtectedMember");
    selected.setAccessible(true);
    assertThat(selected.invoke(result)).isEqualTo(member);
    Method recordPath = result.getClass().getDeclaredMethod("selectedProtectedRecordPath");
    recordPath.setAccessible(true);
    assertThat(recordPath.invoke(result)).isEqualTo("/semanticState/currentProjection/protectedRecords/1/record");
    assertThat(resultHash(result, "stateHash")).isEqualTo(sha(codec.encodeCanonical(catalog.path("semanticState"))));
    Method sourceTrees = result.getClass().getDeclaredMethod("sourceTreesMaterialized");
    sourceTrees.setAccessible(true);
    assertThat(sourceTrees.invoke(result)).isEqualTo(0);
    Method metadata = result.getClass().getDeclaredMethod("metadataBytes");
    metadata.setAccessible(true);
    assertThat((Long) metadata.invoke(result)).isLessThan(16384L);
  }

  @Test
  void selectedProtectedMemberRejectsMissingOrDuplicateIdentity() throws Exception {
    CanonicalJsonCodec codec = new CanonicalJsonCodec();
    Method extract;
    try {
      extract = OntologyBoundedSemanticHandoff.class.getDeclaredMethod(
          "extractCatalog", ImmutableBytes.class, String.class);
    } catch (NoSuchMethodException missing) {
      throw new AssertionError("RED: selected protected-member extraction is missing", missing);
    }
    extract.setAccessible(true);
    ObjectNode empty = selectedFixture();
    org.assertj.core.api.Assertions.assertThatThrownBy(
        () -> extract.invoke(null, codec.encodeCanonical(empty), "selected:relation"))
        .hasCauseInstanceOf(IllegalArgumentException.class);
    ObjectNode projection = (ObjectNode) empty.at("/semanticState/currentProjection");
    ObjectNode member = projection.withArray("protectedRecords").addObject();
    member.put("conservation", true).put("dependenciesClosed", true);
    member.putObject("evidence").put("id", "selected:relation");
    member.putObject("record").put("key", "selected:relation").put("kind", "relations");
    projection.withArray("protectedRecords").add(member.deepCopy());
    org.assertj.core.api.Assertions.assertThatThrownBy(
        () -> extract.invoke(null, codec.encodeCanonical(empty), "selected:relation"))
        .hasCauseInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void boundedCurrentOriginIsExposedWithoutMutableAuthority() throws Exception {
    Class<?> type = OntologyBoundedSemanticHandoff.Result.class;
    var components = type.getRecordComponents();
    Object[] arguments = new Object[components.length];
    Class<?>[] types = new Class<?>[components.length];
    ObjectNode origin = JsonNodeFactory.instance.objectNode().put("checkpoint", "exact-saved-origin");
    boolean found = false;
    for (int index = 0; index < components.length; index++) {
      types[index] = components[index].getType();
      if (types[index] == long.class) arguments[index] = 0L;
      else if (types[index] == int.class) arguments[index] = 0;
      else if ("currentOrigin".equals(components[index].getName())) { arguments[index] = origin; found = true; }
    }
    assertThat(found).as("RED: saved current origin is not available to the bounded binding factory").isTrue();
    var constructor = type.getDeclaredConstructor(types); constructor.setAccessible(true);
    Object result = constructor.newInstance(arguments);
    Method accessor = type.getDeclaredMethod("currentOrigin"); accessor.setAccessible(true);
    origin.put("checkpoint", "tampered-input");
    ObjectNode first = (ObjectNode) accessor.invoke(result);
    assertThat(first.path("checkpoint").asText()).isEqualTo("exact-saved-origin");
    first.put("checkpoint", "tampered-output");
    assertThat(((ObjectNode) accessor.invoke(result)).path("checkpoint").asText()).isEqualTo("exact-saved-origin");
  }

  private static ObjectNode selectedFixture() {
    ObjectNode catalog = JsonNodeFactory.instance.objectNode();
    catalog.put("artifactId", "fixture:selected").put("artifactType", "fixture").put("schemaVersion", "fixture-v1");
    catalog.putObject("sourceBasis").put("id", "basis");
    catalog.putObject("scope").put("id", "scope");
    ObjectNode state = catalog.putObject("semanticState").put("schemaVersion", "ontology-semantic-handoff-state-v1");
    ObjectNode projection = state.putObject("currentProjection");
    projection.putArray("archivedFieldRefs").addObject().put("pointer", "/bounded");
    projection.putArray("protectedRecords");
    projection.putArray("sourceRecords").addObject().put("unused", "x".repeat(1024 * 1024));
    state.putObject("reviewedKnowledge").put("unused", "y".repeat(1024 * 1024));
    state.putObject("sealingProvenance").put("unused", "z".repeat(1024 * 1024));
    for (String name : new String[] {"sourceRequest", "originalOutput", "sourceBasis", "scope", "currentOrigin", "reviewedBinding"})
      state.putObject(name).put("value", name);
    return catalog;
  }

  @Test
  void hashesLargeStoredTreesWithoutMaterializingThem() throws Exception {
    CanonicalJsonCodec codec = new CanonicalJsonCodec();
    ObjectNode catalog = JsonNodeFactory.instance.objectNode();
    catalog.put("artifactId", "fixture:one").put("artifactType", "fixture").put("schemaVersion", "fixture-v1");
    catalog.putObject("sourceBasis").put("id", "basis"); catalog.putObject("scope").put("id", "scope");
    ObjectNode state = catalog.putObject("semanticState").put("schemaVersion", "ontology-semantic-handoff-state-v1");
    String large = "x".repeat(1024 * 1024);
    ObjectNode projection = state.putObject("currentProjection");
    projection.putArray("sourceRecords").addObject().put("payload", large);
    projection.putArray("archivedFieldRefs").addObject().put("pointer", "/bounded");
    state.putObject("reviewedKnowledge").put("seed", large);
    state.putObject("sealingProvenance").put("archiveInventory", large);
    for (String name : new String[] {"sourceRequest", "originalOutput", "sourceBasis", "scope", "currentOrigin", "reviewedBinding"})
      state.putObject(name).put("value", name);
    ImmutableBytes bytes = codec.encodeCanonical(catalog);
    Method extract = OntologyBoundedSemanticHandoff.class.getDeclaredMethod("extractCatalog", ImmutableBytes.class);
    extract.setAccessible(true); Object result = extract.invoke(null, bytes);
    Method sourceTrees;
    try { sourceTrees = result.getClass().getDeclaredMethod("sourceTreesMaterialized"); }
    catch (NoSuchMethodException missing) { throw new AssertionError("RED: source materialization accounting is missing", missing); }
    sourceTrees.setAccessible(true);
    assertThat(sourceTrees.invoke(result)).isEqualTo(0);
    Method skipped = result.getClass().getDeclaredMethod("skippedTrees"); skipped.setAccessible(true);
    assertThat(skipped.invoke(result)).isEqualTo(3);
    Method metadata = result.getClass().getDeclaredMethod("metadataBytes"); metadata.setAccessible(true);
    assertThat((Long) metadata.invoke(result)).isLessThan(4096L);
    ObjectNode withoutEnvelope = catalog.deepCopy(); withoutEnvelope.remove(java.util.List.of("artifactId", "artifactType"));
    assertThat(resultHash(result, "catalogHash")).isEqualTo(sha(codec.encodeCanonical(withoutEnvelope)));
    assertThat(resultHash(result, "stateHash")).isEqualTo(sha(codec.encodeCanonical(state)));
    assertThat(resultHash(result, "provenanceHash")).isEqualTo(sha(codec.encodeCanonical(state.path("sealingProvenance"))));
    assertThat(resultHash(result, "archivedRefsHash")).isEqualTo(sha(codec.encodeCanonical(projection.path("archivedFieldRefs"))));
  }

  private static String resultHash(Object result, String name) throws Exception {
    Method method = result.getClass().getDeclaredMethod(name); method.setAccessible(true); return (String) method.invoke(result);
  }
  private static String sha(ImmutableBytes bytes) throws Exception {
    return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes.copyToByteArray()));
  }
}
