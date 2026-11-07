package org.sourceanalysis.app.runtime;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.lang.reflect.Proxy;
import java.util.List;
import java.util.function.Consumer;
import org.junit.jupiter.api.Test;
import org.sourceanalysis.app.artifact.CanonicalModuleArtifactStore;

/** Direct, neutral comparison tests for the V2 source-review replay boundary. */
class OntologyArtifactReaderV2ReplayComparisonTest {
  private static final ObjectMapper JSON = new ObjectMapper();

  @Test
  void acceptsOnlyACompletePairedHintOrderPermutationAndDoesNotMutateSavedCatalog() {
    OntologyArtifactReader reader = reader();
    ObjectNode saved = catalog();
    ObjectNode savedBefore = saved.deepCopy();
    ObjectNode replay = saved.deepCopy();
    ObjectNode location = location(replay);

    reverse(location.withArray("sourceRefs"));
    reverse(location.withArray("blockRefs"));
    reverse(location.withArray("registeredHints"));
    location.put("blockRef", location.path("blockRefs").get(0).asText());

    assertThat(reader.sameV2ReadingReplay(replay, saved))
        .as("same physical location and complete registered pairs tolerate incidental order")
        .isTrue();
    assertThat(saved).isEqualTo(savedBefore);
  }

  @Test
  void rejectsPhysicalQuoteAndRegistrationDriftWithoutChangingTheSavedCatalog() {
    OntologyArtifactReader reader = reader();
    List<Tamper> tampering =
        List.of(
            new Tamper("path", value -> location(value).put("path", "/other/verified-fixture.txt")),
            new Tamper("SHA", value -> location(value).put("sha256", "b".repeat(64))),
            new Tamper(
                "physical range",
                value -> location(value).put("startOffsetUtf16", 108)),
            new Tamper(
                "source range",
                value -> location(value).put("sourceStartOffsetUtf16", 108)),
            new Tamper(
                "projected range",
                value -> location(value).put("projectedStartOffsetUtf16", 8)),
            new Tamper("length", value -> location(value).put("lengthUtf16", 12)),
            new Tamper("quote", value -> receipt(value).put("quote", "a different neutral quote")),
            new Tamper("source key", value -> receipt(value).put("sourceKey", "source-other")),
            new Tamper(
                "missing registered hint",
                value -> location(value).withArray("registeredHints").remove(1)),
            new Tamper(
                "additional registered hint",
                value -> location(value).withArray("registeredHints").add("source-extra#block-extra")),
            new Tamper(
                "duplicate registered hint",
                value -> {
                  ArrayNode hints = location(value).withArray("registeredHints");
                  hints.set(1, hints.get(0).deepCopy());
                }),
            new Tamper(
                "crossed source and block registration",
                value -> {
                  ObjectNode location = location(value);
                  location.putArray("registeredHints")
                      .add("source-z#block-a")
                      .add("source-a#block-z");
                  location.put("originalHint", "source-z#block-a");
                }),
            new Tamper(
                "first block does not match registered block order",
                value -> location(value).put("blockRef", "block-a")),
            new Tamper(
                "unregistered first block",
                value -> location(value).put("blockRef", "block-unregistered")));

    for (Tamper mutation : tampering) {
      ObjectNode saved = catalog();
      ObjectNode savedBefore = saved.deepCopy();
      ObjectNode replay = saved.deepCopy();
      mutation.mutate().accept(replay);

      assertThat(reader.sameV2ReadingReplay(replay, saved))
          .as("substantive V2 source-review drift is rejected: %s", mutation.name())
          .isFalse();
      assertThat(saved).as("comparison does not mutate saved data for %s", mutation.name())
          .isEqualTo(savedBefore);
    }
  }

  @Test
  void allowsHintOrderOnAnUnreviewedCandidateWithPartialReceiptsButRejectsReviewStateDrift() {
    OntologyArtifactReader reader = reader();
    ObjectNode saved = partiallyReviewedCatalog();
    ObjectNode savedBefore = saved.deepCopy();
    ObjectNode replay = saved.deepCopy();
    ObjectNode location = location(replay);
    reverse(location.withArray("sourceRefs"));
    reverse(location.withArray("blockRefs"));
    reverse(location.withArray("registeredHints"));
    location.put("blockRef", location.path("blockRefs").get(0).asText());

    assertThat(reader.sameV2ReadingReplay(replay, saved))
        .as("a partial but physically verified receipt remains stable for an UNREVIEWED candidate")
        .isTrue();
    assertThat(saved).isEqualTo(savedBefore);

    List<Tamper> stateDrift =
        List.of(
            new Tamper(
                "top-level sourceReviewState",
                value -> record(value).put("sourceReviewState", "SOURCE_REVIEWED")),
            new Tamper(
                "sourceReview state",
                value ->
                    ((ObjectNode) record(value).path("sourceReview"))
                        .put("state", "SOURCE_REVIEWED")),
            new Tamper(
                "sourceReviewed flag",
                value -> record(value).put("sourceReviewed", true)));
    for (Tamper mutation : stateDrift) {
      ObjectNode source = partiallyReviewedCatalog();
      ObjectNode before = source.deepCopy();
      ObjectNode changed = source.deepCopy();
      mutation.mutate().accept(changed);

      assertThat(reader.sameV2ReadingReplay(changed, source))
          .as("review status is semantic and remains strict: %s", mutation.name())
          .isFalse();
      assertThat(source).isEqualTo(before);
    }
  }

  @Test
  void rejectsAmbiguousFullHintConcatenationInsteadOfSplittingOnHash() {
    OntologyArtifactReader reader = reader();
    ObjectNode saved = catalog();
    receipt(saved).put("sourceKey", "a#b");
    ObjectNode location = location(saved);
    location.put("blockRef", "c").put("originalHint", "a#b#c");
    location.putArray("sourceRefs").add("a#b").add("a");
    location.putArray("blockRefs").add("c").add("b#c");
    location.putArray("registeredHints").add("a#b#c");
    ObjectNode savedBefore = saved.deepCopy();

    assertThat(reader.sameV2ReadingReplay(saved.deepCopy(), saved))
        .as("(a#b,c) and (a,b#c) cannot share one lossy registered hint")
        .isFalse();
    assertThat(saved).isEqualTo(savedBefore);
  }

  @Test
  void keepsBusinessRecordsAndOperandOrderingStrict() {
    OntologyArtifactReader reader = reader();
    ObjectNode saved = catalog();
    ObjectNode savedBefore = saved.deepCopy();
    ObjectNode replay = saved.deepCopy();
    reverse(replay.withArray("relations"));

    assertThat(reader.sameV2ReadingReplay(replay, saved))
        .as("only source-review registration metadata is order-insensitive")
        .isFalse();
    assertThat(saved).isEqualTo(savedBefore);

    replay = saved.deepCopy();
    reverse((ArrayNode) replay.at("/metrics/0/formula/operands"));
    assertThat(reader.sameV2ReadingReplay(replay, saved))
        .as("formula operands retain their semantic order")
        .isFalse();
    assertThat(saved).isEqualTo(savedBefore);
  }

  @Test
  void doesNotIgnoreHintOrderOnANonCandidateWithTheSamePhysicalPath() {
    OntologyArtifactReader reader = reader();
    ObjectNode saved = catalog();
    ObjectNode historical = saved.withArray("metrics").addObject();
    historical
        .put("key", "historical-metric")
        .put("kind", "METRIC")
        .put("name", "Neutral metric")
        .put("adoptionState", "ADOPTED")
        .put("candidate", false);
    historical.set("sourceReview", saved.at("/metrics/0/sourceReview").deepCopy());
    ObjectNode savedBefore = saved.deepCopy();
    ObjectNode replay = saved.deepCopy();
    ObjectNode historicalLocation = (ObjectNode) replay.at("/metrics/1/sourceReview/receipts/0/location");
    reverse(historicalLocation.withArray("sourceRefs"));
    reverse(historicalLocation.withArray("blockRefs"));
    reverse(historicalLocation.withArray("registeredHints"));
    historicalLocation.put("blockRef", historicalLocation.path("blockRefs").get(0).asText());

    assertThat(reader.sameV2ReadingReplay(replay, saved))
        .as("path equality alone cannot authorize hint-order relaxation for history")
        .isFalse();
    assertThat(saved).isEqualTo(savedBefore);
  }

  private static OntologyArtifactReader reader() {
    CanonicalModuleArtifactStore unusedModules =
        (CanonicalModuleArtifactStore)
            Proxy.newProxyInstance(
                CanonicalModuleArtifactStore.class.getClassLoader(),
                new Class<?>[] {CanonicalModuleArtifactStore.class},
                (proxy, method, arguments) -> {
                  if (method.getDeclaringClass() == Object.class) {
                    return switch (method.getName()) {
                      case "toString" -> "unused-store-for-direct-comparison";
                      case "hashCode" -> System.identityHashCode(proxy);
                      case "equals" -> proxy == arguments[0];
                      default -> throw new AssertionError(method.getName());
                    };
                  }
                  throw new AssertionError("direct comparison must not access a store");
                });
    return new OntologyArtifactReader(unusedModules);
  }

  private static ObjectNode catalog() {
    ObjectNode catalog =
        JSON.createObjectNode().put("schemaVersion", "ontology-refinement-catalog-v2");
    catalog.putArray("relations")
        .addObject().put("key", "relation-first").put("from", "object-a").put("to", "object-b")
        .put("meaning", "First neutral relation.");
    catalog.withArray("relations")
        .addObject().put("key", "relation-second").put("from", "object-b").put("to", "object-a")
        .put("meaning", "Second neutral relation.");
    ObjectNode metric = catalog.putArray("metrics").addObject();
    metric
        .put("key", "metric-neutral")
        .put("kind", "METRIC")
        .put("name", "Neutral metric")
        .put("candidateState", "CANDIDATE")
        .put("candidate", true)
        .put("adoptionState", "NOT_ADOPTED")
        .put("adopted", false)
        .put("sourceReviewState", "SOURCE_REVIEWED");
    metric.put("sourceReviewed", true).put("formalState", "NOT_FORMALLY_ADMITTED");
    ArrayNode operands = metric.putObject("formula").putArray("operands");
    operands.addObject().put("key", "operand-left").put("role", "left");
    operands.addObject().put("key", "operand-right").put("role", "right");
    ObjectNode sourceReview = metric.putObject("sourceReview").put("state", "SOURCE_REVIEWED");
    sourceReview.putArray("receipts")
        .addObject()
        .put("sourceKey", "source-z")
        .put("quote", "neutral exact fixture phrase")
        .set("location", locationFixture());
    return catalog;
  }

  private static ObjectNode locationFixture() {
    ObjectNode location = JSON.createObjectNode();
    location
        .put("path", "/verified/fixture.txt")
        .put("sha256", "a".repeat(64))
        .put("projectedStartOffsetUtf16", 7)
        .put("startOffsetUtf16", 107)
        .put("sourceStartOffsetUtf16", 107)
        .put("lengthUtf16", 28)
        .put("blockRef", "block-z")
        .put("originalHint", "source-z#block-z");
    location.putArray("sourceRefs").add("source-z").add("source-a");
    location.putArray("blockRefs").add("block-z").add("block-a");
    location
        .putArray("registeredHints")
        .add("source-z#block-z")
        .add("source-a#block-a");
    return location;
  }

  private static ObjectNode receipt(ObjectNode catalog) {
    return (ObjectNode) catalog.at("/metrics/0/sourceReview/receipts/0");
  }

  private static ObjectNode record(ObjectNode catalog) {
    return (ObjectNode) catalog.at("/metrics/0");
  }

  private static ObjectNode location(ObjectNode catalog) {
    return (ObjectNode) catalog.at("/metrics/0/sourceReview/receipts/0/location");
  }

  private static ObjectNode partiallyReviewedCatalog() {
    ObjectNode catalog = catalog();
    ObjectNode metric = record(catalog);
    metric.put("sourceReviewState", "UNREVIEWED").put("sourceReviewed", false);
    ((ObjectNode) metric.path("sourceReview")).put("state", "UNREVIEWED");
    metric
        .putArray("support")
        .addObject()
        .put("sourceKey", "source-z")
        .put("quote", "neutral exact fixture phrase");
    metric
        .withArray("support")
        .addObject()
        .put("sourceKey", "source-unsupported")
        .put("quote", "not present in the neutral source fixture");
    catalog
        .putArray("issues")
        .addObject()
        .put("recordRef", "metric-neutral")
        .put("code", "SOURCE_EVIDENCE_UNSUPPORTED");
    return catalog;
  }

  private static void reverse(ArrayNode values) {
    for (int left = 0, right = values.size() - 1; left < right; left++, right--) {
      JsonNode saved = values.get(left).deepCopy();
      values.set(left, values.get(right).deepCopy());
      values.set(right, saved);
    }
  }

  private record Tamper(String name, Consumer<ObjectNode> mutate) {}
}
