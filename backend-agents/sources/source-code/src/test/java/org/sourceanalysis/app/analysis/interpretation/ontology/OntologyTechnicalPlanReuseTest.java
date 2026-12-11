package org.sourceanalysis.app.analysis.interpretation.ontology;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.fasterxml.jackson.databind.node.POJONode;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;

/** Reuse requires a private byte owner; public tree construction may contain mutable POJONodes. */
class OntologyTechnicalPlanReuseTest {
  private static final JsonNodeFactory JSON = JsonNodeFactory.instance;
  private static final CanonicalJsonCodec CODEC = new CanonicalJsonCodec();

  @Test
  void publicMapPojoValueMutationChangesTheNextTechnicalPlan() {
    var support = support();
    StringBuilder key = new StringBuilder("neutral-method-one");
    ObjectNode entry = JSON.objectNode().put("entryId", "entry:one");
    ObjectNode method = entry.putObject("java").putArray("methods").addObject().put("kind", "METHOD");
    method.set("methodKey", new POJONode(key));
    OntologyEvidenceCorpus corpus = new OntologyEvidenceCorpus(
        OntologyEvidenceCorpus.sourceKeyFor(support.basis()), Map.of("entry:one", entry));
    OntologyTaskManifest first = OntologyTaskPlanner.plan(corpus, profile(1000));
    assertThat(first.singletons().get(0).featureIds()).contains("METHOD:neutral-method-one");
    key.replace(0, key.length(), "neutral-method-two");
    OntologyTaskManifest second = OntologyTaskPlanner.plan(corpus, profile(1000));
    assertThat(second.singletons().get(0).featureIds()).contains("METHOD:neutral-method-two")
        .doesNotContain("METHOD:neutral-method-one");
    assertThat(second.canonicalJson()).isNotEqualTo(first.canonicalJson());
  }

  @Test
  void sameByteOwnerAndEqualCompleteProfileReuseIncludingSupportDerivative() {
    var support = support();
    for (boolean projected : List.of(false, true)) {
      OntologyEvidenceCorpus corpus = byteCorpus(support, "neutral", "first", projected);
      OntologyProfile profile = profile(1000);
      OntologyTaskManifest first = OntologyTaskPlanner.plan(corpus, profile);
      OntologyTaskManifest same = OntologyTaskPlanner.plan(corpus, profile(1000));
      OntologyTaskManifest withSupport = OntologyTaskPlanner.plan(corpus.withSourceSupport(support), profile(1000));
      assertThat(same).as("projected=%s", projected).isSameAs(first);
      assertThat(withSupport).as("projected=%s", projected).isSameAs(first);
      OntologyTaskManifest oracle = OntologyTaskPlanner.plan(byteCorpus(support, "neutral", "first", projected), profile(1000));
      assertThat(first.canonicalJson()).isEqualTo(oracle.canonicalJson());
      ObjectNode mutable = same.toJson(); mutable.removeAll();
      assertThat(first.canonicalJson()).isEqualTo(oracle.canonicalJson());
    }
  }

  @Test
  void sameSourceKeyDifferentByteCorpusOrCompleteProfileNeedsFreshPlan() {
    var support = support();
    OntologyEvidenceCorpus first = byteCorpus(support, "neutral-one", "first");
    OntologyEvidenceCorpus second = byteCorpus(support, "neutral-two", "second");
    assertThat(first.sourceKey()).isEqualTo(second.sourceKey());
    OntologyTaskManifest firstResult = OntologyTaskPlanner.plan(first, profile(1000));
    OntologyTaskManifest secondResult = OntologyTaskPlanner.plan(second, profile(1000));
    assertThat(secondResult).isNotSameAs(firstResult);
    assertThat(firstResult.provenance().path("variant").asText()).isEqualTo("first");
    assertThat(secondResult.provenance().path("variant").asText()).isEqualTo("second");
    assertThat(firstResult.canonicalJson()).isNotEqualTo(secondResult.canonicalJson());
    OntologyTaskManifest changed = OntologyTaskPlanner.plan(first, profile(1001));
    assertThat(changed).isNotSameAs(firstResult);
    assertThat(OntologyTaskPlanner.plan(first, profile(1001))).isSameAs(changed);
    assertThat(changed.canonicalJson()).isEqualTo(
        OntologyTaskPlanner.plan(byteCorpus(support, "neutral-one", "first"), profile(1001)).canonicalJson());
  }

  @Test
  void publicTreeFailuresRemainUncachedAndRetryNormally() {
    var support = support();
    var counts = new Counts();
    OntologyEvidenceCorpus corpus = treeCorpus(support, counts);
    OntologyTaskManifest first = OntologyTaskPlanner.plan(corpus, profile(1000));
    counts.failNext.set(true);
    assertThatThrownBy(() -> OntologyTaskPlanner.plan(corpus, profile(1001)))
        .isInstanceOf(IllegalStateException.class).hasMessage("test read failure");
    OntologyTaskManifest retried = OntologyTaskPlanner.plan(corpus, profile(1000));
    assertThat(counts.copies.get()).isEqualTo(3);
    assertThat(retried.canonicalJson()).isEqualTo(first.canonicalJson());
    OntologyTaskPlanner.plan(corpus, profile(1001));
    OntologyTaskPlanner.plan(corpus, profile(1001));
    assertThat(counts.copies.get()).isEqualTo(5);
  }

  @Test
  void concurrentSameByteOwnerAndProfileShareSingleResult() throws Exception {
    var support = support();
    OntologyEvidenceCorpus corpus = byteCorpus(support, "neutral", "first");
    var start = new CountDownLatch(1);
    var executor = Executors.newFixedThreadPool(6);
    try {
      var futures = new ArrayList<java.util.concurrent.Future<OntologyTaskManifest>>();
      for (int i = 0; i < 6; i++) futures.add(executor.submit(() -> {
        start.await();
        return OntologyTaskPlanner.plan(corpus, profile(1000));
      }));
      start.countDown();
      OntologyTaskManifest expected = futures.get(0).get(15, TimeUnit.SECONDS);
      for (var future : futures) assertThat(future.get(15, TimeUnit.SECONDS)).isSameAs(expected);
      assertThat(expected.canonicalJson()).isEqualTo(
          OntologyTaskPlanner.plan(byteCorpus(support, "neutral", "first"), profile(1000)).canonicalJson());
    } finally {
      executor.shutdownNow();
      assertThat(executor.awaitTermination(15, TimeUnit.SECONDS)).isTrue();
    }
  }

  private static OntologySourceSupport support() {
    return OntologyUseMaterialPreparationTest.sourceSupport(
        Map.of("src/neutral/Marker.java", "class Marker {}\n"), List.of());
  }

  private static OntologyProfile profile(long outputBytes) {
    return new OntologyProfile(Set.of(), false, Set.of(), 1, 2, 1, 10, 1000, outputBytes, Set.of());
  }

  private static ObjectNode entry(String feature) {
    ObjectNode entry = JSON.objectNode().put("entryId", "entry:one");
    entry.putObject("java").putArray("methods").addObject().put("kind", "METHOD").put("methodKey", feature);
    return entry;
  }

  private static OntologyEvidenceCorpus byteCorpus(OntologySourceSupport support, String feature, String provenance) {
    return byteCorpus(support, feature, provenance, false);
  }

  private static OntologyEvidenceCorpus byteCorpus(OntologySourceSupport support, String feature, String provenance,
      boolean projected) {
    String sourceKey = OntologyEvidenceCorpus.sourceKeyFor(support.basis());
    var bytes = Map.of("entry:one", CODEC.encodeCanonical(entry(feature)));
    ObjectNode provenanceNode = JSON.objectNode().put("variant", provenance);
    return projected ? OntologyEvidenceCorpus.takeProjectedOwnership(sourceKey, bytes, provenanceNode)
        : OntologyEvidenceCorpus.takeCanonicalOwnership(sourceKey, bytes, provenanceNode);
  }

  private static OntologyEvidenceCorpus treeCorpus(OntologySourceSupport support, Counts counts) {
    var entry = new CountingEntry(counts);
    entry.setAll(entry("neutral"));
    OntologyEvidenceCorpus corpus = new OntologyEvidenceCorpus(
        OntologyEvidenceCorpus.sourceKeyFor(support.basis()), Map.of("entry:one", entry));
    counts.copies.set(0);
    return corpus;
  }

  private static final class Counts {
    private final AtomicInteger copies = new AtomicInteger();
    private final AtomicBoolean failNext = new AtomicBoolean();
  }

  private static final class CountingEntry extends ObjectNode {
    private final Counts counts;
    CountingEntry(Counts counts) { super(JSON); this.counts = counts; }
    @Override public CountingEntry deepCopy() {
      counts.copies.incrementAndGet();
      if (counts.failNext.getAndSet(false)) throw new IllegalStateException("test read failure");
      CountingEntry copy = new CountingEntry(counts);
      fields().forEachRemaining(field -> copy.set(field.getKey(), field.getValue().deepCopy()));
      return copy;
    }
  }
}
