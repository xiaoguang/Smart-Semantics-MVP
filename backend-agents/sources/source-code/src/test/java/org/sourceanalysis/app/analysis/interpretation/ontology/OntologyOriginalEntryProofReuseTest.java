package org.sourceanalysis.app.analysis.interpretation.ontology;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;

/** RED tests for P2 exact-original-entry proof reuse. */
class OntologyOriginalEntryProofReuseTest {

  private static final JsonNodeFactory JSON = JsonNodeFactory.instance;
  private static final String SOURCE_KEY = "source-basis:synthetic";

  @Test
  void sameCorpusObjectSkipsTheSecondCompleteProof() {
    Fixture fixture = fixture();

    fixture.materials().requireExactOriginalEntries(fixture.corpus());
    assertThat(fixture.equalityCalls()).as("first complete proof").isEqualTo(2);

    fixture.materials().requireExactOriginalEntries(fixture.corpus());

    assertThat(fixture.equalityCalls())
        .as("same immutable corpus identity must reuse the successful proof")
        .isEqualTo(2);
  }

  @Test
  void sixConcurrentCallsForTheSamePairPerformOneCompleteProof() throws Exception {
    Fixture fixture = fixture();
    int callers = 6;
    ExecutorService executor = Executors.newFixedThreadPool(callers);
    CountDownLatch ready = new CountDownLatch(callers);
    CountDownLatch start = new CountDownLatch(1);
    List<Future<?>> futures = new ArrayList<>();
    try {
      for (int index = 0; index < callers; index++) {
        futures.add(
            executor.submit(
                () -> {
                  ready.countDown();
                  start.await(5, TimeUnit.SECONDS);
                  fixture.materials().requireExactOriginalEntries(fixture.corpus());
                  return null;
                }));
      }
      assertThat(ready.await(5, TimeUnit.SECONDS)).isTrue();
      start.countDown();
      for (Future<?> future : futures) future.get(5, TimeUnit.SECONDS);
    } finally {
      executor.shutdownNow();
    }

    assertThat(fixture.equalityCalls())
        .as("same material/corpus pair must have one synchronized successful proof")
        .isEqualTo(2);
  }

  @Test
  void equalContentFromAnotherCorpusObjectIsRevalidated() {
    Fixture fixture = fixture();
    OntologyEvidenceCorpus equalButDistinct = fixture.equalContentCorpus();

    fixture.materials().requireExactOriginalEntries(fixture.corpus());
    fixture.materials().requireExactOriginalEntries(equalButDistinct);

    assertThat(fixture.equalityCalls())
        .as("equal source basis content does not establish object identity")
        .isEqualTo(4);
  }

  @Test
  void successfulProofIsBoundToThisMaterialsInstanceRatherThanGlobalState() {
    Fixture fixture = fixture();
    OntologyUseMaterials secondMaterials =
        new OntologyUseMaterials(
            SOURCE_KEY,
            fixture.materials().input(),
            fixture.materials().organizationReceipt(),
            fixture.materials().sourceMap());

    fixture.materials().requireExactOriginalEntries(fixture.corpus());
    secondMaterials.requireExactOriginalEntries(fixture.corpus());

    assertThat(fixture.equalityCalls())
        .as("a new materials instance must not consume another instance's local proof")
        .isEqualTo(4);
  }

  @Test
  void invalidAlternateCorpusDoesNotPoisonAPreviouslySuccessfulPair() {
    Fixture fixture = fixture();
    OntologyEvidenceCorpus invalidAlternate = fixture.changedCorpus("entry-a", "tampered");

    fixture.materials().requireExactOriginalEntries(fixture.corpus());
    assertThatThrownBy(
            () -> fixture.materials().requireExactOriginalEntries(invalidAlternate))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageStartingWith("ORIGINAL_ENTRY_IDENTITY_MISMATCH:");
    fixture.materials().requireExactOriginalEntries(fixture.corpus());

    assertThat(fixture.equalityCalls())
        .as("failed alternate validation must not poison the successful object-identity hit")
        .isEqualTo(3);
  }

  @Test
  void initialFailedProofDoesNotMarkThePairAsVerified() {
    Fixture fixture = fixture();
    OntologyEvidenceCorpus invalid = fixture.changedCorpus("entry-a", "invalid-first-proof");

    assertThatThrownBy(() -> fixture.materials().requireExactOriginalEntries(invalid))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageStartingWith("ORIGINAL_ENTRY_IDENTITY_MISMATCH:");
    fixture.materials().requireExactOriginalEntries(fixture.corpus());

    assertThat(fixture.equalityCalls())
        .as("a first failed proof must not suppress the later complete proof")
        .isEqualTo(3);
  }

  @Test
  void callerReturnedCopiesCannotMutateTheOwnedMaterialOrCorpus() {
    Fixture fixture = fixture();
    ((ObjectNode) fixture.corpus().entries().get("entry-a")).put("value", "caller-change");
    ((ObjectNode) fixture.corpus().entry("entry-a")).put("value", "caller-change-again");
    fixture.materials().input().putArray("callerInputMutation");
    fixture.materials().organizationReceipt().put("caller", "mutation");
    ((ArrayNode) fixture.materials().sourceMap().path("originalEntries")).removeAll();

    fixture.materials().requireExactOriginalEntries(fixture.corpus());

    assertThat(fixture.corpus().entry("entry-a").path("value").asText()).isEqualTo("value-a");
    assertThat(fixture.materials().sourceMap().path("originalEntries")).hasSize(2);
    assertThat(fixture.equalityCalls()).isEqualTo(2);
  }

  @Test
  void nullAndMalformedOriginalEntryBoundariesRemainRejected() {
    Fixture fixture = fixture();
    assertThatThrownBy(() -> fixture.materials().requireExactOriginalEntries(null))
        .isInstanceOf(NullPointerException.class)
        .hasMessage("corpus");

    ObjectNode malformedMap = fixture.materials().sourceMap();
    ((ObjectNode) malformedMap.path("originalEntries").get(0)).remove("originalEvidence");
    OntologyUseMaterials malformed =
        new OntologyUseMaterials(
            SOURCE_KEY, fixture.materials().input(), fixture.materials().organizationReceipt(), malformedMap);
    assertThatThrownBy(() -> malformed.requireExactOriginalEntries(fixture.corpus()))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageStartingWith("ORIGINAL_ENTRY_IDENTITY_INVALID:");
  }

  private static Fixture fixture() {
    AtomicInteger equalityCalls = new AtomicInteger();
    Map<String, JsonNode> entries = new LinkedHashMap<>();
    entries.put("entry-a", entry(equalityCalls, "entry-a", "value-a"));
    entries.put("entry-b", entry(equalityCalls, "entry-b", "value-b"));
    OntologyEvidenceCorpus corpus = new OntologyEvidenceCorpus(SOURCE_KEY, entries);

    ObjectNode sourceMap = JSON.objectNode();
    ArrayNode originalEntries = sourceMap.putArray("originalEntries");
    for (String entryId : List.of("entry-a", "entry-b")) {
      originalEntries
          .addObject()
          .put("entryId", entryId)
          .set("originalEvidence", corpus.entry(entryId));
    }
    ObjectNode input = JSON.objectNode();
    input.putArray("bodyStore");
    input.putArray("sourceUnits");
    input.putArray("useInventory");
    input.putArray("selectionInventory");
    input.putArray("necessaryLinks");
    input.putArray("technicalGaps");
    ObjectNode receipt = JSON.objectNode().put("sourceKey", SOURCE_KEY);
    OntologyUseMaterials materials =
        new OntologyUseMaterials(SOURCE_KEY, input, receipt, sourceMap);
    return new Fixture(corpus, materials, equalityCalls);
  }

  private static CountingObjectNode entry(AtomicInteger counter, String entryId, String value) {
    CountingObjectNode result = new CountingObjectNode(counter);
    result.put("entryId", entryId).put("value", value);
    return result;
  }

  private record Fixture(
      OntologyEvidenceCorpus corpus, OntologyUseMaterials materials, AtomicInteger counter) {
    private int equalityCalls() {
      return counter.get();
    }

    private OntologyEvidenceCorpus equalContentCorpus() {
      return changedCorpus(null, null);
    }

    private OntologyEvidenceCorpus changedCorpus(String changedEntryId, String changedValue) {
      Map<String, JsonNode> entries = new LinkedHashMap<>();
      for (Map.Entry<String, JsonNode> entry : corpus.entries().entrySet()) {
        ObjectNode copy = (ObjectNode) entry.getValue();
        if (entry.getKey().equals(changedEntryId)) {
          copy.put("value", changedValue);
        }
        entries.put(entry.getKey(), copy);
      }
      return new OntologyEvidenceCorpus(SOURCE_KEY, entries);
    }
  }

  /** Keeps the equality observation in test-owned immutable synthetic corpus nodes. */
  private static final class CountingObjectNode extends ObjectNode {
    private final AtomicInteger equalityCalls;

    private CountingObjectNode(AtomicInteger equalityCalls) {
      super(JsonNodeFactory.instance);
      this.equalityCalls = equalityCalls;
    }

    @Override
    public CountingObjectNode deepCopy() {
      CountingObjectNode copy = new CountingObjectNode(equalityCalls);
      fields().forEachRemaining(entry -> copy.set(entry.getKey(), entry.getValue().deepCopy()));
      return copy;
    }

    @Override
    public boolean equals(Object other) {
      equalityCalls.incrementAndGet();
      return super.equals(other);
    }
  }
}
