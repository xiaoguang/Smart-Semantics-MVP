package org.sourceanalysis.app.analysis.interpretation.ontology;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;

class OntologyPlannerManifestContractTest {
  private static final JsonNodeFactory J = JsonNodeFactory.instance;

  @Test
  void roleCuesRemainSpecificAndPathCuesAreExplicitlyConfigured() {
    OntologyEvidenceCorpus corpus =
        corpus(
            entry(
                "A",
                method("role", "src/other/A.java", "SERVICE"),
                method("servicePath", "src/service/A.java", null),
                method("mapperPath", "src/mappers/A.java", null),
                method("plain", "src/web/A.java", null),
                statement("s")),
            entry(
                "B",
                method("role", "src/other/B.java", "MAPPER"),
                method("servicePath", "src/service/B.java", null),
                method("mapperPath", "src/mappers/B.java", null),
                method("plain", "src/web/B.java", null),
                statement("s")));

    var withoutPaths = OntologyTaskPlanner.plan(corpus, profile(Set.of(), Set.of())).pairs().get(0);
    assertThat(withoutPaths.specificFeatureIds())
        .contains("METHOD:role", "STATEMENT:s")
        .doesNotContain("METHOD:servicePath", "METHOD:mapperPath", "METHOD:plain");

    var withPaths =
        OntologyTaskPlanner.plan(corpus, profile(Set.of("/service/", "/mappers/"), Set.of()))
            .pairs()
            .get(0);
    assertThat(withPaths.specificFeatureIds())
        .contains("METHOD:role", "METHOD:servicePath", "METHOD:mapperPath", "STATEMENT:s")
        .doesNotContain("METHOD:plain");
  }

  @Test
  void profileCopiesMutableSpecificPathCues() {
    Set<String> cues = new LinkedHashSet<>();
    OntologyProfile profile = profile(cues, Set.of());
    cues.add("/service/");
    assertThat(profile.specificMethodPathFragments()).isEmpty();
    assertThatThrownBy(() -> profile.specificMethodPathFragments().add("/mappers/"))
        .isInstanceOf(UnsupportedOperationException.class);
  }

  @Test
  void corpusAndManifestPreserveProvenanceAndCanonicalMetadata() {
    ObjectNode provenance = J.objectNode();
    provenance.putObject("sourceBasis").put("reference", "source-basis:one");
    provenance.putArray("upstream").add("upstream:r0");
    OntologyEvidenceCorpus corpus =
        new OntologyEvidenceCorpus(
            "frozen-source",
            Map.of(
                "A",
                entry("A", method("m", "src/service/A.java", null), statement("s")).getValue(),
                "B",
                entry("B", method("m", "src/service/B.java", null), statement("s")).getValue()),
            provenance);
    ObjectNode original = provenance.deepCopy();
    provenance.put("changed", true);
    assertThat(corpus.provenance()).isEqualTo(original);

    OntologyTaskManifest manifest =
        OntologyTaskPlanner.plan(corpus, profile(Set.of("/service/"), Set.of("drop")));
    ObjectNode json = manifest.toJson();
    assertThat(json.path("schemaVersion").asText()).isEqualTo("ontology-task-manifest-v1");
    assertThat(json.path("sourceKey").asText()).isEqualTo("frozen-source");
    assertThat(json.path("sourceBasis")).isEqualTo(original.path("sourceBasis"));
    assertThat(json.path("upstream")).isEqualTo(original.path("upstream"));
    assertThat(json.path("profile").path("specificMethodPathFragments").toString())
        .isEqualTo("[\"/service/\"]");
    assertThat(json.path("singletons")).hasSize(2);
    assertThat(json.path("pairs")).hasSize(1);
    assertThat(json.path("selectedPairs")).hasSize(1);
    assertThat(json.path("involvedEntries")).hasSize(2);
    assertThat(json.path("totalCombinations").asInt()).isPositive();
    assertThat(json.path("plannedCalls").asInt()).isEqualTo(manifest.plannedCalls());
    assertThat(json.has("excludedMethodKeys")).isTrue();
    assertThat(json.has("excludedMethodReasons")).isTrue();
    assertThat(json.has("modelInputs")).isFalse();
    assertThat(json.toString()).doesNotContain("hostPath");

    CanonicalJsonCodec codec = new CanonicalJsonCodec();
    OntologyTaskManifest reopened = OntologyTaskManifest.reopen(manifest.canonicalJson());
    assertThat(reopened.toJson()).isEqualTo(json);

    ObjectNode badCalls = json.deepCopy();
    badCalls.put("plannedCalls", json.path("plannedCalls").asInt() + 1);
    assertThatThrownBy(() -> OntologyTaskManifest.reopen(codec.encodeCanonical(badCalls)))
        .isInstanceOf(IllegalArgumentException.class);
    ObjectNode badCommon = json.deepCopy();
    ((ObjectNode) badCommon.path("pairs").get(0)).put("commonCount", 999);
    assertThatThrownBy(() -> OntologyTaskManifest.reopen(codec.encodeCanonical(badCommon)))
        .isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void provenanceRejectsTopLevelReservedFieldsAllowsEntryDirectoryMetadataAndRejectsHostPaths() {
    OntologyProfile profile = profile(Set.of(), Set.of());
    OntologyTaskManifest.SingletonTask singleton =
        new OntologyTaskManifest.SingletonTask("singleton-A", "A", Set.of("METHOD:m"));

    ObjectNode topLevelReserved = J.objectNode().put("schemaVersion", "forged");
    assertThatThrownBy(
            () ->
                new OntologyTaskManifest(
                    "frozen-source", profile, List.of(singleton), List.of(), topLevelReserved, Map.of()))
        .isInstanceOf(IllegalArgumentException.class);

    ObjectNode entryDirectory = J.objectNode();
    entryDirectory.put("schemaVersion", "entry-directory-v1");
    entryDirectory.put("profile", "frozen-profile");
    entryDirectory.put("sourceKey", "frozen-source");
    ObjectNode allowed = J.objectNode().set("entryDirectory", entryDirectory);
    OntologyTaskManifest manifest =
        new OntologyTaskManifest(
            "frozen-source", profile, List.of(singleton), List.of(), allowed, Map.of());
    assertThat(manifest.provenance()).isEqualTo(allowed);

    ObjectNode hostPath = J.objectNode();
    hostPath.putObject("entryDirectory").put("hostPath", "/private/source");
    assertThatThrownBy(
            () ->
                new OntologyTaskManifest(
                    "frozen-source", profile, List.of(singleton), List.of(), hostPath, Map.of()))
        .isInstanceOf(IllegalArgumentException.class);
  }

  private static OntologyProfile profile(Set<String> paths, Set<String> excludedMethods) {
    return new OntologyProfile(
        excludedMethods, false, Set.of(), 1, 20, 1, 20, 1_000_000, 1_000_000, paths);
  }

  private static OntologyEvidenceCorpus corpus(Map.Entry<String, JsonNode>... values) {
    Map<String, JsonNode> entries = new LinkedHashMap<>();
    for (Map.Entry<String, JsonNode> value : values) entries.put(value.getKey(), value.getValue());
    return new OntologyEvidenceCorpus("frozen-source", entries);
  }

  private static Map.Entry<String, JsonNode> entry(String id, JsonNode... features) {
    ObjectNode root = J.objectNode().put("entryId", id).put("sourceKey", "frozen-source");
    var methods = root.putObject("java").putArray("methods");
    var statements = root.putObject("persistence").putArray("statements");
    for (JsonNode feature : features) {
      if ("METHOD".equals(feature.path("kind").asText())) methods.add(feature);
      if ("STATEMENT".equals(feature.path("kind").asText())) {
        statements.addObject().put("statementRef", feature.path("statementRef").asText());
      }
    }
    return Map.entry(id, root);
  }

  private static JsonNode method(String key, String path, String role) {
    ObjectNode method = J.objectNode().put("methodKey", key).put("kind", "METHOD");
    method.putObject("source").put("path", path);
    if (role != null) method.put("declaredRole", role);
    return method;
  }

  private static JsonNode statement(String ref) {
    return J.objectNode().put("kind", "STATEMENT").put("statementRef", ref);
  }
}
