package org.sourceanalysis.app.analysis.knowledge;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.lang.reflect.InvocationTargetException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUsePublishedOutcome;
import org.sourceanalysis.app.artifact.*;

class OntologySelectedCanonicalOutcomeReaderTest {
  private static final CanonicalJsonCodec JSON = new CanonicalJsonCodec();
  private static final String SOURCE = "source-basis:fixture", SCOPE = "e".repeat(64);
  @TempDir Path temporary;

  @Test
  void selectsSeveralInlineLocalOutcomesAndPreservesContractInvalidResponse() throws Exception {
    try (Fixture f = install(false, d -> {})) {
      Object result = open(f, Set.of("local-a", "local-c"));
      Map<String, OntologyUsePublishedOutcome> outcomes = outcomes(result);
      assertThat(outcomes.keySet()).containsExactlyInAnyOrder("local-a", "local-c");
      assertThat(outcomes.get("local-a").contractComplete()).isFalse();
      assertThat(outcomes.get("local-a").response()).isPresent();
      assertThat(outcomes.get("local-a").sourceMap().path("sourceKey").asText()).isEqualTo(SOURCE);
      ObjectNode header = (ObjectNode) getter(result, "header");
      header.removeAll();
      assertThat(((ObjectNode) getter(result, "header")).path("recordKind").asText())
          .isEqualTo("HEADER");
      assertThatThrownBy(() -> outcomes.clear()).isInstanceOf(UnsupportedOperationException.class);
      assertThat(f.wholeReopens).isZero();
    }
  }

  @Test
  void acceptsExplicitLocalHeaderAndPreservesContractInvalidResponse() throws Exception {
    try (Fixture f = install(false, d -> d.results.get(0).withObject("/context").put("readingKind", "LOCAL"))) {
      var selected = outcomes(open(f, Set.of("local-a", "local-c")));
      assertThat(selected.keySet()).containsExactlyInAnyOrder("local-a", "local-c");
      assertThat(selected.get("local-a").contractComplete()).isFalse();
      assertThat(selected.get("local-a").response()).isPresent();
    }
  }

  @Test
  void rejectsNonLocalOrMalformedReadingKindInLocalHeader() throws Exception {
    for (String kind : List.of("REFERENCE", "COMPUTATION", "BUSINESS_BINDING", "", "local")) {
      try (Fixture f = install(false, d -> d.results.get(0).withObject("/context").put("readingKind", kind))) {
        assertThatThrownBy(() -> open(f, Set.of("local-a"))).isInstanceOf(IllegalArgumentException.class);
      }
    }
    for (boolean bool : List.of(false, true)) {
      try (Fixture f = install(false, d -> d.results.get(0).withObject("/context").put("readingKind", bool))) {
        assertThatThrownBy(() -> open(f, Set.of("local-a"))).isInstanceOf(IllegalArgumentException.class);
      }
    }
  }

  @Test
  void rejectsPrerequisitesInLocalHeader() throws Exception {
    try (Fixture f = install(false, d -> {
      d.results.get(0).withObject("/context").put("readingKind", "LOCAL");
      d.results.get(0).withObject("/context").putArray("prerequisiteRuns").add("analysis-run:" + "1".repeat(64));
    })) {
      assertThatThrownBy(() -> open(f, Set.of("local-a"))).isInstanceOf(IllegalArgumentException.class);
    }
  }

  @Test
  @SuppressWarnings("unchecked")
  void bindsPairOutcomeToItsSeparateSourceMapAndCountsAllFourPayloadPasses() throws Exception {
    try (Fixture f = install(true, d -> {})) {
      Object result = open(f, Set.of("reference-c"));
      assertThat(outcomes(result).get("reference-c").sourceMap().path("selected").asText())
          .isEqualTo("c");
      assertThat(getter(result, "checkpoint")).isEqualTo(f.reference);
      assertThat((java.util.Optional<?>) getter(result, "sourceMapHeader")).isPresent();
      Object counts = getter(result, "readCounts");
      long bytes =
          ((List<ArtifactDescriptor>) getter(result, "descriptors"))
              .stream()
                  .filter(d -> d.fileName().endsWith(".jsonl"))
                  .mapToLong(ArtifactDescriptor::sizeBytes)
                  .sum();
      assertThat(getter(counts, "verifiedBytes")).isEqualTo(bytes * 2);
      assertThat(getter(counts, "streamedBytes")).isEqualTo(bytes * 2);
      assertThat(getter(counts, "selectedRowCount")).isEqualTo(2);
      assertThat(f.wholeReopens).isZero();
    }
  }

  @Test
  void acceptsTheSavedNativeMapHeaderShapeWithoutExecutionComplete() throws Exception {
    try (Fixture f = install(true, d -> {})) {
      ObjectNode context = f.data.maps.get(0).withObject("/context");
      Set<String> actualFields = new java.util.HashSet<>();
      context.fieldNames().forEachRemaining(actualFields::add);
      assertThat(actualFields)
          .containsExactlyInAnyOrder(
              "firstCheckpoint",
              "manifestSha256",
              "operation",
              "outcomeCount",
              "prerequisiteRuns",
              "readingKind",
              "scopeReceiptSha256",
              "sourceKey",
              "stageKinds",
              "stageProfile",
              "stageTaskRefsSha256");
      assertThat(f.data.results.get(0).path("context").path("executionComplete").isBoolean())
          .isTrue();
      Object selected = open(f, Set.of("reference-a"));
      assertThat(outcomes(selected).get("reference-a").response()).isPresent();
    }
  }

  @Test
  void readsIndependentComputationHeadersActuallyWrittenByPublisher() throws Exception {
    for (boolean explicit : List.of(false, true)) {
      try (Fixture f = install(true, d -> standaloneComputation(d, explicit))) {
        assertThat(outcomes(open(f, Set.of("reference-a"))).get("reference-a").kind().name())
            .isEqualTo("COMPUTATION");
      }
    }
  }

  @Test
  void rejectsReferenceRowsInIndependentComputationHeaderAndAsymmetricStageHeaders() throws Exception {
    try (Fixture f = install(true, d -> {
      d.results.get(0).withObject("/context").remove(List.of("stageKinds", "stageProfile"));
      d.maps.get(0).withObject("/context").remove(List.of("stageKinds", "stageProfile", "stageTaskRefsSha256"));
    })) {
      assertThatThrownBy(() -> open(f, Set.of("reference-a"))).isInstanceOf(IllegalArgumentException.class);
    }
    try (Fixture f = install(true, d -> d.results.get(0).withObject("/context")
        .remove(List.of("stageKinds", "stageProfile")))) {
      assertThatThrownBy(() -> open(f, Set.of("reference-a"))).isInstanceOf(IllegalArgumentException.class);
    }
  }

  private static void standaloneComputation(Data d, boolean explicit) {
    for (ObjectNode header : List.of(d.results.get(0), d.maps.get(0))) {
      ObjectNode context = header.withObject("/context");
      context.remove(List.of("stageKinds", "stageProfile", "stageTaskRefsSha256"));
      if (explicit) context.put("readingKind", "COMPUTATION");
    }
    for (int i = 1; i < d.results.size(); i++) {
      ObjectNode row = d.results.get(i), outcome = row.withObject("/outcome");
      outcome.put("kind", "COMPUTATION");
      ObjectNode response = outcome.withObject("/response");
      response.put("kind", "COMPUTATION");
      ObjectNode schema = outcome.withObject("/outputSchema");
      schema.put("$id", "urn:sourceanalysis:ontology-computation-response-v1");
      schema.withObject("/properties/kind").put("const", "COMPUTATION");
      outcome.put("responseFingerprint", hash(response));
      row.put("outcomeSha256", hash(outcome));
    }
  }

  @Test
  void readsSelectedPairBesideNativeBlockedAndPreparedProviderFailedRows() throws Exception {
    try (Fixture f =
        install(
            true,
            d -> {
              failedOutcome(d, 2, "BLOCKED_BY_DEPENDENCY", true);
              failedOutcome(d, 3, "PROVIDER_FAILED", false);
            })) {
      ObjectNode blocked = (ObjectNode) f.data.results.get(2).path("outcome");
      ObjectNode failed = (ObjectNode) f.data.results.get(3).path("outcome");
      assertThat(OntologyUsePublishedOutcome.reopen(blocked, null).response()).isEmpty();
      assertThat(
              OntologyUsePublishedOutcome.reopen(
                      failed, (ObjectNode) f.data.maps.get(3).path("sourceMap"))
                  .response())
          .isEmpty();
      assertThat(outcomes(open(f, Set.of("reference-a"))).keySet()).containsExactly("reference-a");
      assertThatThrownBy(() -> open(f, Set.of("reference-b")))
          .isInstanceOf(IllegalArgumentException.class);
      assertThat(f.wholeReopens).isZero();
    }
  }

  @Test
  void rejectsInconsistentUnselectedNullMapPairsAndCrossPayloadMapDeclarations() throws Exception {
    for (Consumer<Data> mutation :
        List.<Consumer<Data>>of(
            d -> d.maps.get(2).putNull("sourceMap"),
            d -> d.maps.get(2).putNull("sourceMapSha256"),
            d -> d.results.get(2).putNull("sourceMapSha256"))) {
      try (Fixture f = install(true, mutation)) {
        assertThatThrownBy(() -> open(f, Set.of("reference-a")))
            .isInstanceOf(IllegalArgumentException.class);
      }
    }
  }

  @Test void nativeHistoryKeepsAuthenticatedFailedDispositionsWithoutInventingSourceMaps() throws Exception {
    for (boolean pair : List.of(false, true)) {
      try (Fixture f = install(pair, d -> failedOutcome(d, 2, "BLOCKED_BY_DEPENDENCY", true))) {
        String ref = pair ? "reference-b" : "local-b";
        var method = OntologySelectedCanonicalOutcomeReader.class.getMethod("openWithFailedDispositions",
            CanonicalModuleArtifactStore.class, ModulePublicationReference.class, Set.class, String.class, String.class);
        Object result = method.invoke(null, f.guard, f.reference, Set.of(ref), SOURCE, SCOPE);
        var failed = outcomes(result).get(ref);
        assertThat(failed.response()).isEmpty();
        assertThat(failed.sourceMap()).isNull();
        assertThat(failed.contractComplete()).isFalse();
        assertThat(OntologyNativeReadingHandoff.selectRecords((OntologySelectedCanonicalOutcomeReader.VerifiedSelection)result)
            .path("tasks").get(0).path("disposition").asText()).isEqualTo("NO_PARSED_RESPONSE");
        assertThatThrownBy(() -> open(f, Set.of(ref))).isInstanceOf(IllegalArgumentException.class);
      }
    }
  }

  @Test void nativeHistoryRejectsAClaimedSuccessWithoutSourceOrAnswer() throws Exception {
    try (Fixture f = install(true, d -> failedOutcome(d, 2, "SUCCEEDED", true))) {
      var method = OntologySelectedCanonicalOutcomeReader.class.getMethod("openWithFailedDispositions",
          CanonicalModuleArtifactStore.class, ModulePublicationReference.class, Set.class, String.class, String.class);
      assertThatThrownBy(() -> method.invoke(null, f.guard, f.reference, Set.of("reference-b"), SOURCE, SCOPE))
          .hasCauseInstanceOf(IllegalArgumentException.class);
    }
  }

  private static void failedOutcome(Data d, int index, String status, boolean noPreparation) {
    ObjectNode row = d.results.get(index), outcome = (ObjectNode) row.path("outcome");
    outcome.put("status", status).put("structureValid", false).put("contractComplete", false);
    outcome.putNull("response");
    outcome.put("responseFingerprint", OntologyPublicationSupport.sha256Hex(new byte[0]));
    if (noPreparation) {
      outcome.putNull("outputSchema");
      row.putNull("sourceMapSha256");
      if (row.has("sourceMap")) row.putNull("sourceMap");
      d.maps.get(index).putNull("sourceMap").putNull("sourceMapSha256");
    }
    row.put("outcomeSha256", hash(outcome));
  }

  @Test
  void rejectsForeignScopeSourceAndMissingRequestedMember() throws Exception {
    for (Consumer<Data> mutation :
        List.<Consumer<Data>>of(
            d -> d.results.get(0).withObject("/context").put("scopeReceiptSha256", "f".repeat(64)),
            d -> d.results.get(0).withObject("/context").put("sourceKey", "another-source"),
            d -> d.results.get(0).withObject("/context").put("outcomeCount", 2),
            d ->
                d.results
                    .get(0)
                    .withObject("/context")
                    .withArray("selectedTaskRefs")
                    .add("local-a"))) {
      try (Fixture f = install(false, mutation)) {
        assertThatThrownBy(() -> open(f, Set.of("local-a")))
            .isInstanceOf(IllegalArgumentException.class);
      }
    }
    try (Fixture f = install(false, d -> {})) {
      assertThatThrownBy(() -> open(f, Set.of("foreign-task")))
          .isInstanceOf(IllegalArgumentException.class);
    }
  }

  @Test
  void rejectsDuplicateUnselectedTaskAndMixedRowVersions() throws Exception {
    for (Consumer<Data> mutation :
        List.<Consumer<Data>>of(
            d -> d.results.add(d.results.get(2).deepCopy()),
            d -> d.results.get(2).put("outcomeWireVersion", "ontology-use-published-outcome-v9"),
            d -> d.results.get(2).put("unexpected", true))) {
      try (Fixture f = install(false, mutation)) {
        assertThatThrownBy(() -> open(f, Set.of("local-a")))
            .isInstanceOf(IllegalArgumentException.class);
      }
    }
  }

  @Test
  void rejectsStoredOutcomeAndMapHashMismatchWithoutDiscardingTheAnswer() throws Exception {
    for (Consumer<Data> mutation :
        List.<Consumer<Data>>of(
            d -> d.results.get(1).put("outcomeSha256", "f".repeat(64)),
            d -> d.results.get(1).put("sourceMapSha256", "f".repeat(64)))) {
      try (Fixture f = install(false, mutation)) {
        assertThatThrownBy(() -> open(f, Set.of("local-a")))
            .isInstanceOf(IllegalArgumentException.class);
      }
    }
    try (Fixture f =
        install(
            true,
            d -> {
              ObjectNode map = d.maps.get(1).withObject("/sourceMap");
              map.put("selected", "unbound-change");
              d.maps.get(1).put("sourceMapSha256", hash(map));
            })) {
      assertThatThrownBy(() -> open(f, Set.of("reference-a")))
          .isInstanceOf(IllegalArgumentException.class);
    }
  }

  @Test
  void rejectsMismatchedMapHeaderScopeAndStageMembershipHash() throws Exception {
    for (Consumer<Data> mutation :
        List.<Consumer<Data>>of(
            d -> d.maps.get(0).withObject("/context").put("manifestSha256", "f".repeat(64)),
            d -> d.maps.get(0).withObject("/context").put("scopeReceiptSha256", "f".repeat(64)),
            d -> d.maps.get(0).withObject("/context").put("stageTaskRefsSha256", "f".repeat(64)),
            d -> d.maps.add(d.maps.get(2).deepCopy()))) {
      try (Fixture f = install(true, mutation)) {
        assertThatThrownBy(() -> open(f, Set.of("reference-a")))
            .isInstanceOf(IllegalArgumentException.class);
      }
    }
  }

  @Test
  void selectedPayloadDriftAndLateEofCorruptionAreRejected() throws Exception {
    try (Fixture f = install(false, d -> {})) {
      Path payload = payload(f, "ontology-single-results.jsonl");
      Files.writeString(
          payload, " ", StandardCharsets.UTF_8, java.nio.file.StandardOpenOption.APPEND);
      assertThatThrownBy(() -> open(f, Set.of("local-a")))
          .isInstanceOf(ArtifactStoreException.class);
    }
    try (Fixture f = install(false, d -> {})) {
      Path payload = payload(f, "ontology-single-results.jsonl");
      f.afterFirstVisit =
          () -> {
            try {
              Files.writeString(
                  payload, " ", StandardCharsets.UTF_8, java.nio.file.StandardOpenOption.APPEND);
            } catch (java.io.IOException failure) {
              throw new IllegalStateException(failure);
            }
          };
      assertThatThrownBy(() -> open(f, Set.of("local-a")))
          .isInstanceOf(ArtifactStoreException.class);
    }
  }

  @Test
  void doesNotReadUnselectedManifestBodyAndDefensivelyReturnsSelectionMetadata() throws Exception {
    try (Fixture f = install(false, d -> {})) {
      Path manifest = payload(f, "ontology-task-manifest.json");
      byte[] bytes = Files.readAllBytes(manifest);
      bytes[0] = 'X';
      Files.write(manifest, bytes);
      Object selected = open(f, Set.of("local-a"));
      assertThat(outcomes(selected)).hasSize(1);
      assertThatThrownBy(() -> ((Set<?>) getter(selected, "selectedTaskRefs")).clear())
          .isInstanceOf(UnsupportedOperationException.class);
      assertThatThrownBy(() -> ((List<?>) getter(selected, "descriptors")).clear())
          .isInstanceOf(UnsupportedOperationException.class);
      assertThat((java.util.Optional<?>) getter(selected, "sourceMapHeader")).isEmpty();
    }
  }

  @Test
  void rejectsAnOversizedSelectedRowInsteadOfTruncatingIt() throws Exception {
    try (Fixture f =
        install(
            false,
            d -> {
              ObjectNode map = d.results.get(1).withObject("/sourceMap");
              map.put("largeSavedBody", "x".repeat(8 * 1024 * 1024));
              d.results.get(1).put("sourceMapSha256", hash(map));
            })) {
      assertThatThrownBy(() -> open(f, Set.of("local-a")))
          .isInstanceOf(IllegalArgumentException.class)
          .hasMessage("ONTOLOGY_SELECTED_CANONICAL_ROW_LIMIT");
    }
  }

  private static Path payload(Fixture f, String name) throws Exception {
    try (var paths = Files.walk(f.directory)) {
      return paths.filter(p -> p.getFileName().toString().equals(name)).findFirst().orElseThrow();
    }
  }

  @SuppressWarnings("unchecked")
  private static Map<String, OntologyUsePublishedOutcome> outcomes(Object r) throws Exception {
    return (Map<String, OntologyUsePublishedOutcome>) getter(r, "outcomes");
  }

  private static Object getter(Object r, String method) throws Exception {
    return r.getClass().getMethod(method).invoke(r);
  }

  private static Object open(Fixture f, Set<String> tasks) throws Exception {
    Class<?> reader;
    try {
      reader =
          Class.forName(
              "org.sourceanalysis.app.analysis.knowledge.OntologySelectedCanonicalOutcomeReader");
    } catch (ClassNotFoundException missing) {
      throw new AssertionError("RED: selected canonical outcome reader is missing", missing);
    }
    try {
      return reader
          .getMethod(
              "open",
              CanonicalModuleArtifactStore.class,
              ModulePublicationReference.class,
              Set.class,
              String.class,
              String.class)
          .invoke(null, f.guard, f.reference, tasks, SOURCE, SCOPE);
    } catch (InvocationTargetException wrapped) {
      if (wrapped.getCause() instanceof Exception failure) throw failure;
      if (wrapped.getCause() instanceof Error failure) throw failure;
      throw wrapped;
    }
  }

  private Fixture install(boolean pair, Consumer<Data> mutation) throws Exception {
    Data d = new Data(pair);
    mutation.accept(d);
    Path directory = Files.createTempDirectory(temporary, "selected-");
    RunStoreHandle handle = RunStoreBootstrap.openForTest(directory);
    CanonicalArtifactPolicyRegistry policies = registry();
    CanonicalModuleArtifactStore store =
        new FileSystemCanonicalModuleArtifactStore(
            handle, JSON, policies, new ArtifactStoreLimits(8, 32_000_000, 96_000_000, 16));
    List<CanonicalModulePayload> payloads = new ArrayList<>();
    if (pair) {
      for (String part : List.of("admission", "catalog", "coverage"))
        payloads.add(
            OntologyPublicationSupport.standalonePayload(
                store,
                "ontology-" + part + ".json",
                "REPOSITORY_KNOWLEDGE_ONTOLOGY_" + part.toUpperCase(),
                "ontology-use-" + part + "-v2",
                object().put("schemaVersion", "ontology-use-" + part + "-v2")));
      payloads.add(
          OntologyPublicationSupport.jsonlPayload(
              store,
              "ontology-pair-results.jsonl",
              d.type,
              "ontology-use-round-result-v2",
              d.results));
      payloads.add(
          OntologyPublicationSupport.jsonlPayload(
              store,
              "ontology-source-map.jsonl",
              "REPOSITORY_KNOWLEDGE_ONTOLOGY_SOURCE_MAP",
              "ontology-use-source-map-v2",
              d.maps));
    } else {
      ObjectNode manifest = d.manifest == null ? object().put("schemaVersion", "ontology-use-task-manifest-v2") : d.manifest.deepCopy();
      if (d.manifest == null) manifest.putArray("tasks");
      payloads.add(
          OntologyPublicationSupport.standalonePayload(
              store,
              "ontology-task-manifest.json",
              "FLOW_INTERPRETATION_ONTOLOGY_TASK_MANIFEST",
              "ontology-use-task-manifest-v2",
              manifest));
      payloads.add(
          OntologyPublicationSupport.standalonePayload(
              store,
              "ontology-single-coverage.json",
              "FLOW_INTERPRETATION_ONTOLOGY_COVERAGE",
              "ontology-use-coverage-v2",
              object().put("schemaVersion", "ontology-use-coverage-v2")));
      payloads.add(
          OntologyPublicationSupport.jsonlPayload(
              store,
              "ontology-single-results.jsonl",
              d.type,
              "ontology-use-round-result-v2",
              d.results));
    }
    var address =
        new AnalysisStepModuleAddress(
            AnalysisRunId.parse("analysis-run:" + "a".repeat(64)),
            pair ? AnalysisStepKey.REPOSITORY_KNOWLEDGE : AnalysisStepKey.FLOW_INTERPRETATION,
            pair ? 6 : 12,
            pair ? "ontology-catalog-publisher" : "ontology-single-recognizer");
    var reference =
        store
            .install(
                new ModuleInstallRequest(
                    address,
                    "v4",
                    List.of(),
                    new ArtifactControls(
                        digest('a'), digest('b'), digest('c'), null, policies.reference()),
                    ModuleCompletionStatus.SUCCEEDED_WITH_GAPS,
                    List.of("fixture-unresolved"),
                    payloads.stream()
                        .sorted(Comparator.comparing(CanonicalModulePayload::fileName))
                        .toList()))
            .reference();
    return new Fixture(directory, handle, store, reference, d);
  }

  private static final class Data {
    final String type;
    final List<ObjectNode> results = new ArrayList<>(), maps = new ArrayList<>();
    ObjectNode manifest;

    Data(boolean pair) {
      type =
          pair
              ? "REPOSITORY_KNOWLEDGE_ONTOLOGY_PAIR_RESULTS"
              : "FLOW_INTERPRETATION_ONTOLOGY_SINGLE_RESULTS";
      ObjectNode h = header(type, "ontology-use-round-result-v2");
      ObjectNode c =
          h.putObject("context")
              .put("executionComplete", true)
              .put("manifestSha256", "b".repeat(64))
              .put("operation", pair ? "CATALOG" : "SINGLE")
              .put("outcomeCount", 3)
              .putNull("readingKind")
              .put("scopeReceiptSha256", SCOPE)
              .put("sourceKey", SOURCE);
      c.putArray("selectedTaskRefs");
      c.putArray("prerequisiteRuns");
      if (pair) {
        c.put("stageProfile", "MIXED_CATALOG");
        c.putArray("stageKinds").add("BUSINESS_BINDING").add("COMPUTATION").add("REFERENCE");
      }
      for (String suffix : List.of("a", "b", "c"))
        c.withArray("selectedTaskRefs").add((pair ? "reference-" : "local-") + suffix);
      results.add(h);
      ObjectNode mh =
          header("REPOSITORY_KNOWLEDGE_ONTOLOGY_SOURCE_MAP", "ontology-use-source-map-v2");
      ObjectNode mc = c.deepCopy();
      mc.remove(List.of("selectedTaskRefs", "executionComplete"));
      mc.putNull("firstCheckpoint");
      mc.put("stageTaskRefsSha256", hash(c.path("selectedTaskRefs")));
      mh.set("context", mc);
      maps.add(mh);
      for (String suffix : List.of("a", "b", "c")) {
        String task = (pair ? "reference-" : "local-") + suffix,
            kind = pair ? "REFERENCE" : "LOCAL";
        ObjectNode response =
            object().put("kind", kind).put("taskRef", task).put("meaning", "saved-" + suffix);
        ObjectNode schema =
            object()
                .put("$schema", "https://json-schema.org/draft/2020-12/schema")
                .put(
                    "$id",
                    "urn:sourceanalysis:ontology-"
                        + (pair ? "reference-response-v2" : "local-response-v1"))
                .put("type", "object");
        ObjectNode props = schema.putObject("properties");
        props.putObject("kind").put("const", kind);
        props.putObject("taskRef").put("const", task);
        ObjectNode outcome =
            object()
                .put("schemaVersion", OntologyUsePublishedOutcome.VERSION)
                .put("taskRef", task)
                .put("kind", kind)
                .put("status", "SUCCEEDED")
                .put("structureValid", true)
                .put("contractComplete", !suffix.equals("a"))
                .put("inputFingerprint", "c".repeat(64))
                .put("responseFingerprint", hash(response));
        outcome.set("outputSchema", schema);
        outcome.set("response", response);
        outcome.putObject("validation");
        outcome.putObject("completeMetadata");
        ObjectNode map = object().put("sourceKey", SOURCE).put("selected", suffix);
        ObjectNode row =
            header(type, "ontology-use-round-result-v2")
                .put("recordKind", "OUTCOME")
                .put("outcomeWireVersion", OntologyUsePublishedOutcome.VERSION)
                .put("outcomeSha256", hash(outcome))
                .put("sourceMapSha256", hash(map));
        row.set("outcome", outcome);
        if (!pair) row.set("sourceMap", map);
        results.add(row);
        ObjectNode mr =
            header("REPOSITORY_KNOWLEDGE_ONTOLOGY_SOURCE_MAP", "ontology-use-source-map-v2")
                .put("recordKind", "SOURCE_MAP")
                .put("taskRef", task)
                .put("sourceMapSha256", hash(map));
        mr.set("sourceMap", map);
        maps.add(mr);
      }
    }
  }

  private static CanonicalArtifactPolicyRegistry registry() throws Exception {
    ObjectNode body = object().put("schemaVersion", "artifact-policy-registry-v2");
    var policies = body.putArray("policies");
    for (String[] spec :
        List.of(
            new String[] {"FLOW_INTERPRETATION_ONTOLOGY_COVERAGE", "ontology-use-coverage-v2"},
            new String[] {
              "FLOW_INTERPRETATION_ONTOLOGY_SINGLE_RESULTS", "ontology-use-round-result-v2"
            },
            new String[] {
              "FLOW_INTERPRETATION_ONTOLOGY_TASK_MANIFEST", "ontology-use-task-manifest-v2"
            },
            new String[] {"REPOSITORY_KNOWLEDGE_ONTOLOGY_ADMISSION", "ontology-use-admission-v2"},
            new String[] {"REPOSITORY_KNOWLEDGE_ONTOLOGY_CATALOG", "ontology-use-catalog-v2"},
            new String[] {"REPOSITORY_KNOWLEDGE_ONTOLOGY_COVERAGE", "ontology-use-coverage-v2"},
            new String[] {
              "REPOSITORY_KNOWLEDGE_ONTOLOGY_PAIR_RESULTS", "ontology-use-round-result-v2"
            },
            new String[] {
              "REPOSITORY_KNOWLEDGE_ONTOLOGY_SOURCE_MAP", "ontology-use-source-map-v2"
            })) {
      boolean rows = spec[0].endsWith("RESULTS") || spec[0].endsWith("SOURCE_MAP");
      policies
          .addObject()
          .put("artifactType", spec[0])
          .put("schemaVersion", spec[1])
          .put("artifactIdPrefix", "selected-fixture-" + policies.size())
          .put("mediaType", rows ? "application/x-ndjson" : "application/json")
          .put("envelopeKind", rows ? "CANONICAL_JSONL" : "STANDALONE_JSON")
          .put("emptyJsonlAllowed", false)
          .put("publicContentExposure", "METADATA_ONLY");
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

  private static ObjectNode object() {
    return JsonNodeFactory.instance.objectNode();
  }

  private static ObjectNode header(String type, String schema) {
    return object()
        .put("artifactType", type)
        .put("schemaVersion", schema)
        .put("recordKind", "HEADER");
  }

  private static Sha256Digest digest(char c) {
    return Sha256Digest.parse(String.valueOf(c).repeat(64));
  }

  private static String hash(JsonNode v) {
    return OntologyPublicationSupport.sha256Hex(JSON.encodeCanonical(v).copyToByteArray());
  }

  private static byte[] frame(byte[] b) {
    return ByteBuffer.allocate(8 + b.length).putLong(b.length).put(b).array();
  }

  private static final class Fixture implements AutoCloseable {
    final Path directory;
    final RunStoreHandle handle;
    final CanonicalModuleArtifactStore guard;
    final ModulePublicationReference reference;
    final Data data;
    int wholeReopens, visits;
    Runnable afterFirstVisit;

    Fixture(
        Path directory,
        RunStoreHandle handle,
        CanonicalModuleArtifactStore delegate,
        ModulePublicationReference reference,
        Data data) {
      this.directory = directory;
      this.handle = handle;
      this.reference = reference;
      this.data = data;
      guard =
          new CanonicalModuleArtifactStore() {
            public InstalledModulePublication install(ModuleInstallRequest r) {
              throw new AssertionError("read-only");
            }

            public CanonicalArtifactPolicy resolveArtifactPolicy(ArtifactPolicyKey k) {
              return delegate.resolveArtifactPolicy(k);
            }

            public ReopenedModulePublication reopen(ModulePublicationReference r) {
              wholeReopens++;
              throw new AssertionError("whole reopen forbidden");
            }

            public <T> VerifiedPayloadVisits<T> visitVerifiedPayloads(
                ModulePublicationReference r, Set<String> n, PayloadStreamVisitor<T> v) {
              VerifiedPayloadVisits<T> result = delegate.visitVerifiedPayloads(r, n, v);
              if (++visits == 1 && afterFirstVisit != null) afterFirstVisit.run();
              return result;
            }
          };
    }

    public void close() {
      handle.close();
    }
  }
}
