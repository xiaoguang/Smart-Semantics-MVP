package org.sourceanalysis.app.analysis.knowledge;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Base64;
import java.util.HexFormat;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.sourceanalysis.app.analysis.inventory.VerifiedSourceTextDocument;
import org.sourceanalysis.app.analysis.inventory.VerifiedSourceTextSet;
import org.sourceanalysis.app.artifact.*;

/** Finite real-payload derivation; controlled source identities do not claim a live source audit. */
class OntologyReviewedCompositionTest {
  static final CanonicalJsonCodec JSON = new CanonicalJsonCodec();
  static final JsonNodeFactory N = JsonNodeFactory.instance;
  static final String AUTHOR = "SOURCE_REVIEWER";

  @Test void oneReviewedPositionProducesOneFactAndTwoDescriptionsWithoutChangingBusinessRecords() {
    Fixture f = fixture();
    ObjectNode before = f.view.deepCopy();
    ObjectNode after = project(f);
    assertThat(after.path("effectiveCatalog")).isEqualTo(before.path("effectiveCatalog"));
    JsonNode review = after.path("reviewedComposition");
    assertThat(review.path("facts")).hasSize(1);
    JsonNode fact = review.path("facts").get(0);
    assertThat(fact.path("partRef").asText()).isEqualTo("entry");
    assertThat(fact.path("wholeRef").asText()).isEqualTo("session");
    assertThat(fact.path("sourcePositions").get(0).path("pointer").asText())
        .isEqualTo("/byObject/entry/objectLinks/0");
    assertThat(fact.path("presentations")).hasSize(2);
    for (JsonNode p : fact.path("presentations"))
      assertThat(p.path("factRef")).isEqualTo(fact.path("slotRef"));
    assertThat(fact.path("conditionUse").asText())
        .isEqualTo("SOURCE_LINK_CONDITIONS_NOT_ADOPTED_AS_COMPOSITION_CONSTRAINTS");
    assertThat(f.view).isEqualTo(before);
  }

  @Test void unacceptedReverseProposalIsRetainedWithoutAutomaticFlipping() {
    Fixture f = fixture();
    ObjectNode after = project(f);
    assertThat(after.at("/reviewedComposition/facts")).hasSize(1);
    assertThat(after.at("/reviewedComposition/heldProposals")).hasSize(1);
    assertThat(after.at("/reviewedComposition/heldProposals/0/partRef").asText())
        .isEqualTo("session");
  }

  @Test void rejectsWrongRawCaptureAndWrongObjectPreimage() {
    Fixture f = fixture();
    ((ObjectNode) f.input.path("objectPreimages")).put("entry", "0".repeat(64));
    Fixture wrongPreimage = f;
    assertThatThrownBy(() -> project(wrongPreimage)).isInstanceOf(IllegalArgumentException.class);
    f = fixture();
    ObjectNode task = (ObjectNode) f.input.path("tasks").get(0);
    task.put("responseSha256", "0".repeat(64));
    Fixture changed = f;
    assertThatThrownBy(() -> project(changed)).isInstanceOf(IllegalArgumentException.class);
  }

  @Test void rejectsWrongReviewerAndUnregisteredEvidence() {
    Fixture f = fixture();
    assertThatThrownBy(() -> project(f.view, f.input, f.sources, "ANOTHER_REVIEWER"))
        .isInstanceOf(IllegalArgumentException.class);
    ((ObjectNode) f.input.path("sourceUnits").get(0)).put("sourceSha256", "0".repeat(64));
    assertThatThrownBy(() -> project(f)).isInstanceOf(IllegalArgumentException.class);
  }

  @Test void readingAndHtmlExposeTheSameFactWithoutAddingBusinessEdges() throws Exception {
    Fixture f = fixture(); ObjectNode view = project(f);
    ObjectNode catalog = N.objectNode(); catalog.set("derivedView", view);
    Class<?> type;
    try { type = Class.forName("org.sourceanalysis.app.analysis.knowledge.OntologyReviewedCompositionPresentation"); }
    catch (ClassNotFoundException e) { throw new AssertionError("Formal composition presentation is missing", e); }
    ObjectNode reading = (ObjectNode) type.getMethod("reading", ObjectNode.class).invoke(null, catalog);
    String html = (String) type.getMethod("html", ObjectNode.class).invoke(null, catalog);
    assertThat(reading.path("reviewedComposition")).isEqualTo(view.path("reviewedComposition"));
    assertThat(reading.path("relations")).isEmpty();
    assertThat(html).contains("business-view-data", "reviewed-composition-data", "会话条目属于会话", "会话包含会话条目");
    assertThat(view.path("effectiveCatalog")).isEqualTo(f.view.path("effectiveCatalog"));
  }

  @Test void retainsUnusedHistoricalReadingWithoutTreatingItAsAnObjectDefinitionOrSourceProof() {
    Fixture f = fixture(); ObjectNode task = (ObjectNode) f.input.path("tasks").get(0);
    ObjectNode request = decoded(task, "request");
    request.withObject("/input").withArray("evidence").addObject().put("ref", "prior-reading")
        .put("origin", "RAW_MODEL_RECORD").put("taskRef", "earlier-reading")
        .putObject("priorAnswer").put("meaning", "保留旧阅读，不是源码单元");
    transport(task, "request", request);
    ObjectNode after = project(f);
    assertThat(after.at("/reviewedComposition/facts")).hasSize(1);
    assertThat(after.at("/reviewedComposition/contextEvidence/0/ref").asText()).isEqualTo("prior-reading");
    assertThat(after.at("/reviewedComposition/contextEvidence/0/state").asText())
        .isEqualTo("RETAINED_HISTORICAL_CONTEXT_NOT_ADOPTED_AS_PROOF");
  }

  static ObjectNode decoded(ObjectNode row, String prefix) {
    return (ObjectNode) JSON.parseStrictJson(ImmutableBytes.copyOf(Base64.getDecoder().decode(row.path(prefix + "Utf8Base64").asText())));
  }

  @Test void aClaimCitingUnauthenticatedHistoryIsHeldRatherThanPromotedToSourceProof() {
    Fixture f = fixture(); ObjectNode task = (ObjectNode) f.input.path("tasks").get(0);
    ObjectNode request = decoded(task, "request");
    request.withObject("/input").withArray("evidence").addObject().put("ref", "prior-reading")
        .put("origin", "RAW_MODEL_RECORD").put("taskRef", "earlier-reading").putObject("priorAnswer").put("meaning", "旧阅读");
    transport(task, "request", request);
    ObjectNode response = decoded(task, "response");
    ((com.fasterxml.jackson.databind.node.ArrayNode) response.at("/byObject/entry/objectLinks/0/evidenceRefs")).add("prior-reading");
    replaceResponse(f, response);
    ObjectNode after = project(f);
    assertThat(after.at("/reviewedComposition/facts")).isEmpty();
    assertThat(after.at("/reviewedComposition/heldProposals/0/adoptionState").asText()).isEqualTo("HELD_SOURCE_PROOF");
    assertThat(after.path("effectiveCatalog")).isEqualTo(f.view.path("effectiveCatalog"));
  }

  @Test void mutuallyAcceptedDirectionsAreHeldWithoutChangingExistingBusinessObjects() {
    Fixture f = fixture(); ObjectNode task = (ObjectNode) f.input.path("tasks").get(0);
    ObjectNode review = decoded((ObjectNode) f.input.path("review"), "original");
    review.withArray("rejected").removeAll();
    review.withArray("accepted").addObject().put("taskRef", "local-review").put("objectRef", "session")
        .put("pointer", "/byObject/session/objectLinks/0").put("responseSha256", task.path("responseSha256").asText());
    transport((ObjectNode) f.input.path("review"), "original", review);
    ObjectNode after = project(f);
    assertThat(after.at("/reviewedComposition/facts")).isEmpty();
    assertThat(after.at("/reviewedComposition/heldProposals")).hasSize(1);
    assertThat(after.at("/reviewedComposition/heldProposals/0/adoptionState").asText()).isEqualTo("HELD_COMPOSITION_CONFLICT");
    assertThat(after.path("effectiveCatalog")).isEqualTo(f.view.path("effectiveCatalog"));
  }

  @Test void publicationReferencesUseTheCanonicalStoreOrderWithoutDroppingAnySource() throws Exception {
    Fixture f = fixture();
    Class<?> type = Class.forName("org.sourceanalysis.app.analysis.knowledge.OntologyReviewedComposition$Verified");
    var constructor = type.getDeclaredConstructor(ObjectNode.class, ObjectNode.class, ObjectNode.class,
        org.sourceanalysis.app.runtime.OntologyRunOutput.class, ArtifactReference.class, List.class);
    constructor.setAccessible(true);
    ArtifactReference base = ref("repository-knowledge-ontology-catalog", 'b');
    ArtifactReference privateInput = ref("ontology-model-execution-config", 'c');
    ArtifactReference source = ref("capability-profile", 'a');
    // Controlled token construction tests ordering only, never source authentication or publication.
    Object token = constructor.newInstance(f.view, f.view, f.input, null, base, List.of(source, source));
    @SuppressWarnings("unchecked")
    List<ArtifactReference> actual = (List<ArtifactReference>) type.getMethod("upstream", ArtifactReference.class)
        .invoke(token, privateInput);
    assertThat(actual).containsExactly(source, privateInput, base);
  }

  static ArtifactReference ref(String prefix, char digit) {
    String hash = String.valueOf(digit).repeat(64);
    return new ArtifactReference(ArtifactId.parse(prefix + ":" + hash), Sha256Digest.parse(hash));
  }

  static void replaceResponse(Fixture f, ObjectNode response) {
    ObjectNode task = (ObjectNode) f.input.path("tasks").get(0);
    transport(task, "response", response);
    byte[] b = JSON.encodeCanonical(response).copyToByteArray();
    ObjectNode raw = decoded(task, "rawCapture");
    raw.put("actualBytes", b.length).put("capturedBytes", b.length).put("capturedSha256", hash(b))
        .put("capturedUtf8Base64", Base64.getEncoder().encodeToString(b));
    transport(task, "rawCapture", raw);
    ObjectNode review = decoded((ObjectNode) f.input.path("review"), "original");
    for (String a : List.of("accepted", "rejected")) for (JsonNode p : review.path(a))
      if (p.has("responseSha256")) ((ObjectNode)p).put("responseSha256", hash(b));
    transport((ObjectNode) f.input.path("review"), "original", review);
  }

  static ObjectNode project(Fixture f) { return project(f.view, f.input, f.sources, AUTHOR); }
  static ObjectNode project(ObjectNode view, ObjectNode input, VerifiedSourceTextSet source, String author) {
    try {
      Class<?> type = Class.forName("org.sourceanalysis.app.analysis.knowledge.OntologyReviewedComposition");
      Method m = type.getDeclaredMethod("project", ObjectNode.class, ObjectNode.class,
          VerifiedSourceTextSet.class, String.class);
      m.setAccessible(true);
      return (ObjectNode) m.invoke(null, view, input, source, author);
    } catch (InvocationTargetException e) {
      if (e.getCause() instanceof RuntimeException r) throw r;
      throw new AssertionError(e.getCause());
    } catch (ReflectiveOperationException e) {
      throw new AssertionError("Reviewed composition production seam is missing", e);
    }
  }

  static Fixture fixture() {
    ObjectNode view = N.objectNode();
    view.put("schemaVersion", "ontology-derived-view-v1");
    var objects = view.putObject("effectiveCatalog").putArray("objects");
    objects.addObject().put("id", "entry").put("name", "会话条目").put("contentParent", "session");
    objects.addObject().put("id", "session").put("name", "会话");
    view.withObject("/effectiveCatalog").putArray("records");
    view.withObject("/effectiveCatalog").putArray("relations");
    String code = "entry.setSessionId(session.getId());\n";
    String snapshot = "snapshot:" + "a".repeat(64);
    var digest = Sha256Digest.parse("b".repeat(64));
    var ref = new ArtifactReference(ArtifactId.parse("source-ref:" + "b".repeat(64)), digest);
    var controls = new ArtifactControls(digest, digest, digest, null,
        new ArtifactPolicyRegistryReference(ArtifactId.parse("artifact-policy-registry:" + "b".repeat(64)), digest));
    var document = new VerifiedSourceTextDocument(ArtifactId.parse("source-file:" + hash(code)),
        "src/SessionEntries.java", "100644", "text/x-java-source", bytes(code).length,
        Sha256Digest.parse(hash(code)), ImmutableBytes.copyOf(bytes(code)));
    var sources = new VerifiedSourceTextSet(snapshot, "COMPLETE_CAPTURE", true, ref, ref, ref, controls, List.of(document));
    ObjectNode input = N.objectNode().put("schemaVersion", "ontology-reviewed-composition-input-v1")
        .put("sourceSnapshotId", snapshot);
    ObjectNode preimages = input.putObject("objectPreimages");
    for (JsonNode o : objects) preimages.put(o.path("id").asText(), canonicalHash(o));
    input.putArray("sourceUnits").addObject().put("id", "source-1")
        .put("relativePath", document.path()).put("sourceSha256", hash(code))
        .put("lineStart", 1).put("lineEnd", 1).put("bodySha256", hash(code.stripTrailing()));
    input.putArray("questions");
    ObjectNode request = N.objectNode();
    ObjectNode in = request.putObject("input").put("taskRef", "local-review").put("scopeRef", "session-work");
    in.putArray("objects").addObject().put("objectRef", "entry");
    in.withArray("objects").addObject().put("objectRef", "session");
    in.putArray("evidence").addObject().put("ref", "source-1").put("text", code.stripTrailing());
    in.putArray("conditionClaims").addObject().put("ref", "link/condition/0")
        .put("origin", "HISTORICAL_IMPORTED_DEFINITION").put("text", "只查看启用会话");
    ObjectNode response = N.objectNode().put("schemaVersion", "ontology-object-boundary-review-v1")
        .put("taskRef", "local-review").put("scopeRef", "session-work");
    ObjectNode by = response.putObject("byObject");
    for (String id : List.of("entry", "session")) {
      ObjectNode link = by.putObject(id).putArray("objectLinks").addObject()
          .put("kind", "PART_OF").put("otherObjectRef", id.equals("entry") ? "session" : "entry")
          .put("reason", "原答提出的组成主张");
      link.putArray("evidenceRefs").add("source-1");
      link.putArray("conditionRefs").add("link/condition/0");
    }
    byte[] responseBytes = JSON.encodeCanonical(response).copyToByteArray();
    ObjectNode raw = N.objectNode().put("schemaVersion", "ontology-thin-model-call-raw-v1")
        .put("status", "COMPLETE").put("actualBytes", responseBytes.length).put("capturedBytes", responseBytes.length)
        .put("capturedSha256", hash(responseBytes)).put("capturedUtf8Base64", Base64.getEncoder().encodeToString(responseBytes))
        .put("retentionLimitBytes", 8388608);
    ObjectNode task = input.putArray("tasks").addObject().put("taskRef", "local-review");
    transport(task, "request", request); transport(task, "response", response); transport(task, "rawCapture", raw);
    ObjectNode review = N.objectNode().put("schemaVersion", "object-boundary-source-review-v1").put("reviewer", AUTHOR);
    review.putArray("accepted").addObject().put("taskRef", "local-review").put("objectRef", "entry")
        .put("pointer", "/byObject/entry").put("responseSha256", hash(responseBytes));
    review.putArray("rejected").addObject().put("taskRef", "local-review").put("objectRef", "session")
        .put("pointer", "/byObject/session/objectLinks/0").put("responseSha256", hash(responseBytes))
        .put("reasonCode", "REVERSED_PART_OF");
    transport(input.putObject("review"), "original", review);
    return new Fixture(view, input, sources);
  }

  static void transport(ObjectNode target, String name, JsonNode value) {
    byte[] b = JSON.encodeCanonical(value).copyToByteArray();
    target.put(name + "Sha256", hash(b)).put(name + "Utf8Base64", Base64.getEncoder().encodeToString(b));
  }
  static String canonicalHash(JsonNode n) { return hash(JSON.encodeCanonical(n).copyToByteArray()); }
  static String hash(String s) { return hash(bytes(s)); }
  static byte[] bytes(String s) { return s.getBytes(StandardCharsets.UTF_8); }
  static String hash(byte[] b) {
    try { return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(b)); }
    catch (Exception e) { throw new AssertionError(e); }
  }
  record Fixture(ObjectNode view, ObjectNode input, VerifiedSourceTextSet sources) {}
}
