package org.sourceanalysis.app.analysis.interpretation.ontology;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.sourceanalysis.app.analysis.inventory.VerifiedSourceTextDocument;
import org.sourceanalysis.app.analysis.inventory.VerifiedSourceTextSet;
import org.sourceanalysis.app.artifact.ArtifactId;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;
import org.sourceanalysis.app.artifact.ImmutableBytes;
import org.sourceanalysis.app.artifact.Sha256Digest;
import org.sourceanalysis.app.runtime.SelectedSourceBasis;

/** Direct counterexamples for R-v3 issued evidence against the task projection and frozen text. */
class OntologySourceSupportTest {

  @Test
  void verifiesIssuedEvidenceUnitsAfterCanonicalManifestAndSourceMapRoundtrip() {
    Fixture fixture = actualGeneralLinkFixture();
    ObjectNode inMemorySourceMap = fixture.prepared().packet().sourceMap();

    OntologySourceSupport.verifyIssuedEvidenceUnits(
        fixture.reference().manifest(),
        fixture.taskRef(),
        inMemorySourceMap,
        fixture.basis(),
        fixture.sources());

    CanonicalJsonCodec codec = new CanonicalJsonCodec();
    ImmutableBytes canonicalManifest = fixture.reference().manifest().canonicalJson();
    UseTaskManifest reopenedManifest = UseTaskManifest.reopen(canonicalManifest);
    assertThat(reopenedManifest.canonicalJson()).isEqualTo(canonicalManifest);

    ImmutableBytes canonicalSourceMap = codec.encodeCanonical(inMemorySourceMap);
    ObjectNode reopenedSourceMap = (ObjectNode) codec.parseCanonical(canonicalSourceMap);
    assertThat(codec.encodeCanonical(reopenedSourceMap)).isEqualTo(canonicalSourceMap);

    String unitKey = firstUnitKey(inMemorySourceMap);
    for (String field :
        List.of(
            "projectedStartOffsetUtf16", "sourceStartOffsetUtf16", "lengthUtf16")) {
      JsonNode before = inMemorySourceMap.path("issuedEvidenceUnits").path(unitKey).path(field);
      JsonNode after = reopenedSourceMap.path("issuedEvidenceUnits").path(unitKey).path(field);
      assertThat(before.isIntegralNumber()).isTrue();
      assertThat(after.isIntegralNumber()).isTrue();
      assertThat(before.numberType()).isEqualTo(JsonParser.NumberType.LONG);
      assertThat(after.numberType()).isEqualTo(JsonParser.NumberType.INT);
      assertThat(after.asLong()).isEqualTo(before.asLong());
      assertThat(before).isNotEqualTo(after);
      assertThat(codec.encodeCanonical(before)).isEqualTo(codec.encodeCanonical(after));
    }

    assertThatCode(
            () ->
                OntologySourceSupport.verifyIssuedEvidenceUnits(
                    reopenedManifest,
                    fixture.taskRef(),
                    reopenedSourceMap,
                    fixture.basis(),
                    fixture.sources()))
        .as("canonical persistence preserves JSON integer values and must still verify frozen bytes")
        .doesNotThrowAnyException();
  }

  @Test
  void verifiesPhysicalTextWithKnownAndLegacyMissingSha() throws Exception {
    Fixture fixture = actualGeneralLinkFixture();
    ObjectNode sourceMap = fixture.prepared().packet().sourceMap();
    String unitKey = firstUnitKey(sourceMap);
    JsonNode unit = sourceMap.path("issuedEvidenceUnits").path(unitKey);
    JsonNode projectedBody = projectedBody(fixture, unit.path("bodyRef").asText());
    VerifiedSourceTextDocument document =
        sourceDocument(fixture.sources(), unit.path("path").asText());

    assertThat(fixture.basis().snapshotId().value()).isEqualTo(fixture.sources().snapshotId());
    assertThat(OntologyEvidenceCorpus.sourceKeyFor(fixture.basis()))
        .isEqualTo(fixture.reference().manifest().sourceKey());
    assertThat(fixture.reference().manifest().task(fixture.taskRef()).recipe()
            .path("sourceSet").path("bodies"))
        .as("the unit body is part of this manifest task's actual projected source set")
        .isNotEmpty();
    assertThat(unit.path("sourceTaskRef").asText()).isEqualTo(fixture.taskRef());
    assertThat(unit.path("bodyRef").asText()).isEqualTo(projectedBody.path("bodyRef").asText());
    assertThat(unit.path("sha256").asText()).isEqualTo(document.sha256().value());

    verifyIssuedEvidenceUnits(
        fixture.reference().manifest(), fixture.taskRef(), sourceMap, fixture.basis(), fixture.sources());

    ObjectNode legacyRegistration = sourceMap.deepCopy();
    JsonNode legacyUnit = legacyRegistration.path("issuedEvidenceUnits").path(unitKey);
    removeHashesForPath(legacyRegistration, legacyUnit.path("path").asText());
    assertThat(legacyRegistration.path("issuedEvidenceUnits").path(unitKey).has("sha256"))
        .isFalse();
    assertThat(hasShaForPath(legacyRegistration, legacyUnit.path("path").asText()))
        .as("the legacy registration contains no file SHA for this physical path")
        .isFalse();

    verifyIssuedEvidenceUnits(
        fixture.reference().manifest(),
        fixture.taskRef(),
        legacyRegistration,
        fixture.basis(),
        fixture.sources());

    VerifiedSourceTextSet changedPhysicalText =
        changeTextInsideUnit(fixture.sources(), legacyRegistration.path("issuedEvidenceUnits").path(unitKey));
    assertThatThrownBy(
            () ->
                verifyIssuedEvidenceUnits(
                    fixture.reference().manifest(),
                    fixture.taskRef(),
                    legacyRegistration,
                    fixture.basis(),
                    changedPhysicalText))
        .as("missing legacy SHA still requires exact frozen UTF-16 span text")
        .isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void rejectsIssuedUnitPathBasisManifestOffsetAndCrossSegmentDrift() throws Exception {
    Fixture fixture = actualGeneralLinkFixture();
    ObjectNode original = fixture.prepared().packet().sourceMap();
    verifyIssuedEvidenceUnits(
        fixture.reference().manifest(),
        fixture.taskRef(),
        original,
        fixture.basis(),
        fixture.sources());
    String unitKey = firstUnitKey(original);
    JsonNode originalUnit = original.path("issuedEvidenceUnits").path(unitKey);
    String sourceRef = originalUnit.path("sourceRef").asText();

    ObjectNode wrongPath = original.deepCopy();
    ObjectNode wrongPathUnit = issuedUnit(wrongPath, unitKey);
    String alternatePath = originalUnit.path("path").asText() + ".same-content-copy";
    wrongPathUnit.put("path", alternatePath);
    VerifiedSourceTextDocument originalDocument =
        sourceDocument(fixture.sources(), originalUnit.path("path").asText());
    VerifiedSourceTextSet sameContentAtAlternatePath =
        withAdditionalSameContentPath(fixture.sources(), originalDocument, alternatePath);
    assertRejected(
        fixture,
        wrongPath,
        fixture.taskRef(),
        fixture.basis(),
        sameContentAtAlternatePath);

    SelectedSourceBasis wrongBasis =
        new SelectedSourceBasis(
            fixture.basis().kind(),
            fixture.basis().preparedSource(),
            fixture.basis().legacyCapture(),
            fixture.basis().snapshotId(),
            Sha256Digest.parse(sha256("different-selected-source-scope")));
    assertRejected(fixture, original, fixture.taskRef(), wrongBasis, fixture.sources());

    String otherManifestTask =
        fixture.reference().manifest().tasks().stream()
            .map(UseTaskManifest.Task::taskRef)
            .filter(taskRef -> !fixture.taskRef().equals(taskRef))
            .findFirst()
            .orElseThrow(() -> new AssertionError("fixture has no other manifest task"));
    ObjectNode wrongTaskRegistration = original.deepCopy();
    issuedUnit(wrongTaskRegistration, unitKey).put("sourceTaskRef", otherManifestTask);
    assertRejected(
        fixture, wrongTaskRegistration, fixture.taskRef(), fixture.basis(), fixture.sources());

    ObjectNode wrongPhysicalOffset = original.deepCopy();
    ObjectNode shifted = issuedUnit(wrongPhysicalOffset, unitKey);
    shifted.put(
        "sourceStartOffsetUtf16",
        shifted.path("sourceStartOffsetUtf16").asInt() + 1);
    assertRejected(fixture, wrongPhysicalOffset, fixture.taskRef(), fixture.basis(), fixture.sources());

    ObjectNode wrongKnownSha = original.deepCopy();
    String falseSha = sha256("not-the-verified-file-content");
    issuedUnit(wrongKnownSha, unitKey).put("sha256", falseSha);
    for (JsonNode locator : wrongKnownSha.path("sourceLocators")) {
      if (sourceRef.equals(locator.path("unitRef").asText())) {
        replaceHashFields(locator, falseSha);
      }
    }
    for (JsonNode origin : wrongKnownSha.path("bodyOrigins")) {
      if (originalUnit.path("bodyRef").equals(origin.path("bodyRef"))) {
        replaceHashFields(origin, falseSha);
      }
    }
    for (JsonNode segment : wrongKnownSha.path("projectionSegments")) {
      if (originalUnit.path("bodyRef").equals(segment.path("bodyRef"))) {
        replaceHashFields(segment, falseSha);
      }
    }
    assertRejected(fixture, wrongKnownSha, fixture.taskRef(), fixture.basis(), fixture.sources());

    ObjectNode crossSegmentRegistration = crossingTwoPhysicalSegments(original);
    assertThat(crossSegmentRegistration)
        .as("the source-aligned fixture has separate physical spans for one projected body")
        .isNotNull();
    if (crossSegmentRegistration != null) {
      assertRejected(
          fixture,
          crossSegmentRegistration,
          fixture.taskRef(),
          fixture.basis(),
          fixture.sources());
    }
  }

  private static Fixture actualGeneralLinkFixture() {
    OntologyScopedRelationRequestTest.ReferenceCase reference =
        OntologyScopedRelationRequestTest.fixedPageGeneralLinkCase();
    PreparedOntologyUseRequest prepared =
        OntologyScopedReferenceValidationTest.prepareV3(reference);
    OntologySourceSupport support =
        reference.fixture().corpus().sourceSupport().orElseThrow();
    VerifiedSourceTextSet frozenSources =
        withOriginalFixtureSourceFacts(reference, support.sources());
    return new Fixture(
        reference, prepared, reference.task().taskRef(), support.basis(), frozenSources);
  }

  /**
   * The reference task includes the neutral entries' Java and XML source facts, while the page
   * support helper intentionally starts with only the Vue file. Add the original entry literals as
   * separate frozen documents; never derive expected source bytes from the task recipe projection.
   */
  private static VerifiedSourceTextSet withOriginalFixtureSourceFacts(
      OntologyScopedRelationRequestTest.ReferenceCase reference,
      VerifiedSourceTextSet pageSources) {
    Map<String, String> originalFiles = new LinkedHashMap<>();
    for (JsonNode entry : reference.fixture().corpus().entries().values()) {
      for (JsonNode method : entry.path("java").path("methods")) {
        addOriginalSourceFact(originalFiles, method.path("source"));
      }
      for (JsonNode support : entry.path("java").path("supportingSources")) {
        addOriginalSourceFact(originalFiles, support.path("source"));
      }
      for (JsonNode resource : entry.path("persistence").path("resources")) {
        String path = resource.path("resourcePath").asText();
        String text = resource.path("rawSource").asText();
        if (!path.isBlank() && !text.isBlank()) addOriginalSourceFact(originalFiles, path, text);
      }
    }

    List<VerifiedSourceTextDocument> documents = new ArrayList<>(pageSources.documents());
    for (Map.Entry<String, String> source : originalFiles.entrySet()) {
      VerifiedSourceTextDocument existingDocument =
          documents.stream()
              .filter(document -> source.getKey().equals(document.path()))
              .findFirst()
              .orElse(null);
      if (existingDocument != null) {
        String existing =
            new String(existingDocument.rawUtf8().copyToByteArray(), StandardCharsets.UTF_8);
        if (!source.getValue().equals(existing)) {
          throw new AssertionError("fixture source path has conflicting original contents: " + source.getKey());
        }
        continue;
      }
      byte[] bytes = source.getValue().getBytes(StandardCharsets.UTF_8);
      String sha = sha256(bytes);
      documents.add(
          new VerifiedSourceTextDocument(
              ArtifactId.parse("source-file:" + sha),
              source.getKey(),
              "100644",
              mediaType(source.getKey()),
              bytes.length,
              Sha256Digest.parse(sha),
              ImmutableBytes.copyOf(bytes)));
    }
    return new VerifiedSourceTextSet(
        pageSources.snapshotId(),
        pageSources.inventoryScopeKind(),
        pageSources.repositoryCompletionEligible(),
        pageSources.capabilityProfileRef(),
        pageSources.sourceInventoryRef(),
        pageSources.verifiedSnapshotRef(),
        pageSources.controls(),
        documents);
  }

  private static void addOriginalSourceFact(Map<String, String> files, JsonNode source) {
    String path = source.path("path").asText();
    String text = source.path("text").asText();
    String expectedSha =
        source.hasNonNull("sha256")
            ? source.path("sha256").asText()
            : source.path("sourceSha256").asText();
    if (!path.isBlank() && !text.isBlank()) {
      if (source.has("startOffsetUtf16")
          && source.path("startOffsetUtf16").asInt(-1) != 0) {
        throw new AssertionError("neutral literal source fact does not start at file offset zero: " + path);
      }
      if (source.has("lengthUtf16")
          && source.path("lengthUtf16").asInt(-1) != text.length()) {
        throw new AssertionError("neutral literal source fact is not a complete physical file: " + path);
      }
      if (!expectedSha.isBlank() && !expectedSha.equals(sha256(text))) {
        throw new AssertionError("neutral literal source hash differs from its bytes: " + path);
      }
    }
    addOriginalSourceFact(files, path, text);
  }

  private static void addOriginalSourceFact(Map<String, String> files, String path, String text) {
    if (path.isBlank() || text.isBlank()) return;
    String previous = files.putIfAbsent(path, text);
    if (previous != null && !previous.equals(text)) {
      throw new AssertionError("neutral entries disagree about source bytes at: " + path);
    }
  }

  private static String mediaType(String path) {
    if (path.endsWith(".java")) return "text/x-java-source";
    if (path.endsWith(".xml")) return "application/xml";
    if (path.endsWith(".vue")) return "text/x-vue";
    return "text/plain";
  }

  private static void verifyIssuedEvidenceUnits(
      UseTaskManifest manifest,
      String taskRef,
      ObjectNode sourceMap,
      SelectedSourceBasis basis,
      VerifiedSourceTextSet sources)
      throws Exception {
    Method method;
    try {
      method =
          OntologySourceSupport.class.getMethod(
              "verifyIssuedEvidenceUnits",
              UseTaskManifest.class,
              String.class,
              ObjectNode.class,
              SelectedSourceBasis.class,
              VerifiedSourceTextSet.class);
    } catch (NoSuchMethodException missing) {
      throw new AssertionError(
          "missing physical source verification for registered R-v3 evidence units", missing);
    }
    try {
      method.invoke(null, manifest, taskRef, sourceMap, basis, sources);
    } catch (InvocationTargetException failure) {
      Throwable cause = failure.getCause();
      if (cause instanceof Exception exception) throw exception;
      if (cause instanceof Error error) throw error;
      throw new AssertionError("issued evidence unit verification failed", cause);
    }
  }

  private static void assertRejected(
      Fixture fixture,
      ObjectNode sourceMap,
      String taskRef,
      SelectedSourceBasis basis,
      VerifiedSourceTextSet sources) {
    assertThatThrownBy(
            () ->
                verifyIssuedEvidenceUnits(
                    fixture.reference().manifest(), taskRef, sourceMap, basis, sources))
        .isInstanceOf(IllegalArgumentException.class);
  }

  private static String firstUnitKey(ObjectNode sourceMap) {
    var keys = sourceMap.path("issuedEvidenceUnits").fieldNames();
    if (!keys.hasNext()) throw new AssertionError("prepared R-v3 source map has no issued units");
    return keys.next();
  }

  private static ObjectNode issuedUnit(ObjectNode sourceMap, String unitKey) {
    JsonNode unit = sourceMap.path("issuedEvidenceUnits").path(unitKey);
    assertThat(unit.isObject()).isTrue();
    return (ObjectNode) unit;
  }

  private static JsonNode projectedBody(Fixture fixture, String bodyRef) {
    for (JsonNode body :
        fixture.reference().manifest().task(fixture.taskRef())
            .recipe().path("sourceSet").path("bodies")) {
      if (bodyRef.equals(body.path("bodyRef").asText())) return body;
    }
    throw new AssertionError("issued body is absent from the manifest task sourceSet: " + bodyRef);
  }

  private static VerifiedSourceTextDocument sourceDocument(
      VerifiedSourceTextSet sources, String path) {
    return sources.documents().stream()
        .filter(document -> path.equals(document.path()))
        .findFirst()
        .orElseThrow(() -> new AssertionError("verified frozen source file is absent: " + path));
  }

  private static void removeHashesForPath(ObjectNode sourceMap, String path) {
    for (JsonNode row : sourceMap.path("issuedEvidenceUnits")) {
      if (path.equals(row.path("path").asText())) clearHashes(row);
    }
    for (JsonNode locator : sourceMap.path("sourceLocators")) {
      if (path.equals(locator.path("path").asText())) clearHashes(locator);
    }
    for (JsonNode origin : sourceMap.path("bodyOrigins")) {
      if (path.equals(origin.path("path").asText())) clearHashes(origin);
    }
    for (JsonNode segment : sourceMap.path("projectionSegments")) {
      if (!path.equals(segment.path("path").asText())) continue;
      clearHashes(segment);
      for (JsonNode alternative : segment.path("alternatives")) {
        if (path.equals(alternative.path("path").asText())) clearHashes(alternative);
      }
    }
  }

  private static boolean hasShaForPath(ObjectNode sourceMap, String path) {
    for (JsonNode row : sourceMap.path("issuedEvidenceUnits")) {
      if (path.equals(row.path("path").asText()) && row.has("sha256")) return true;
    }
    for (JsonNode row : sourceMap.path("sourceLocators")) {
      if (path.equals(row.path("path").asText()) && row.has("sha256")) return true;
    }
    for (JsonNode row : sourceMap.path("bodyOrigins")) {
      if (path.equals(row.path("path").asText())
          && (row.has("sha256") || row.has("sourceSha256"))) return true;
    }
    for (JsonNode row : sourceMap.path("projectionSegments")) {
      if (path.equals(row.path("path").asText())
          && (row.has("sha256") || row.has("sourceSha256"))) return true;
      for (JsonNode alternative : row.path("alternatives")) {
        if (path.equals(alternative.path("path").asText())
            && (alternative.has("sha256") || alternative.has("sourceSha256"))) return true;
      }
    }
    return false;
  }

  private static void replaceHashFields(JsonNode value, String replacement) {
    if (value instanceof ObjectNode object) {
      if (object.has("sha256")) object.put("sha256", replacement);
      if (object.has("sourceSha256")) object.put("sourceSha256", replacement);
      object.elements().forEachRemaining(child -> replaceHashFields(child, replacement));
    } else if (value.isArray()) {
      value.forEach(child -> replaceHashFields(child, replacement));
    }
  }

  private static void clearHashes(JsonNode value) {
    if (value instanceof ObjectNode object) {
      object.remove(List.of("sha256", "sourceSha256"));
      JsonNode range = object.get("range");
      if (range != null) clearHashes(range);
    } else if (value.isArray()) {
      value.forEach(OntologySourceSupportTest::clearHashes);
    }
  }

  private static VerifiedSourceTextSet changeTextInsideUnit(
      VerifiedSourceTextSet original, JsonNode unit) {
    String path = unit.path("path").asText();
    int start = unit.path("sourceStartOffsetUtf16").asInt(-1);
    int length = unit.path("lengthUtf16").asInt(-1);
    VerifiedSourceTextDocument selected = sourceDocument(original, path);
    String text = new String(selected.rawUtf8().copyToByteArray(), StandardCharsets.UTF_8);
    if (start < 0 || length <= 0 || start > text.length() || length > text.length() - start) {
      throw new AssertionError("issued physical span is outside its frozen document");
    }
    StringBuilder changed = new StringBuilder(text);
    boolean replaced = false;
    for (int offset = start; offset < start + length; offset++) {
      char value = changed.charAt(offset);
      if (Character.isSurrogate(value) || value == '\r' || value == '\n') continue;
      changed.setCharAt(offset, value == 'x' ? 'y' : 'x');
      replaced = true;
      break;
    }
    if (!replaced) throw new AssertionError("issued span has no safe UTF-16 unit to alter");
    byte[] bytes = changed.toString().getBytes(StandardCharsets.UTF_8);
    String sha = sha256(bytes);
    VerifiedSourceTextDocument changedDocument =
        new VerifiedSourceTextDocument(
            ArtifactId.parse("source-file:" + sha),
            selected.path(),
            selected.gitMode(),
            selected.mediaType(),
            bytes.length,
            Sha256Digest.parse(sha),
            ImmutableBytes.copyOf(bytes));
    List<VerifiedSourceTextDocument> documents = new ArrayList<>(original.documents());
    documents.replaceAll(document -> path.equals(document.path()) ? changedDocument : document);
    return new VerifiedSourceTextSet(
        original.snapshotId(),
        original.inventoryScopeKind(),
        original.repositoryCompletionEligible(),
        original.capabilityProfileRef(),
        original.sourceInventoryRef(),
        original.verifiedSnapshotRef(),
        original.controls(),
        documents);
  }

  private static ObjectNode crossingTwoPhysicalSegments(ObjectNode sourceMap) {
    for (var fields = sourceMap.path("issuedEvidenceUnits").fields(); fields.hasNext(); ) {
      Map.Entry<String, JsonNode> entry = fields.next();
      JsonNode unit = entry.getValue();
      String bodyRef = unit.path("bodyRef").asText();
      String path = unit.path("path").asText();
      int physicalStart = unit.path("sourceStartOffsetUtf16").asInt(-1);
      int projectedStart = unit.path("projectedStartOffsetUtf16").asInt(-1);
      int currentLength = unit.path("lengthUtf16").asInt(-1);
      if (physicalStart < 0 || projectedStart < 0 || currentLength <= 0) continue;
      int physicalEnd = physicalStart + currentLength;
      int projectedEnd = projectedStart + currentLength;
      boolean matchesSegment = false;
      for (JsonNode segment : sourceMap.path("projectionSegments")) {
        if (!bodyRef.equals(segment.path("bodyRef").asText())
            || !path.equals(segment.path("path").asText())
            || segment.path("projectedStartOffsetUtf16").asInt(-1) != projectedStart
            || segment.path("lengthUtf16").asInt(-1) != currentLength) continue;
        matchesSegment = segment.path("sourceStartOffsetUtf16").asInt(-1) == physicalStart;
        for (JsonNode alternative : segment.path("alternatives")) {
          if (path.equals(alternative.path("path").asText())
              && alternative.path("sourceStartOffsetUtf16").asInt(-1) == physicalStart) {
            matchesSegment = true;
          }
        }
        if (matchesSegment) break;
      }
      if (!matchesSegment) continue;
      for (JsonNode next : sourceMap.path("projectionSegments")) {
        if (!bodyRef.equals(next.path("bodyRef").asText())
            || !path.equals(next.path("path").asText())) continue;
        int nextStart = next.path("sourceStartOffsetUtf16").asInt(-1);
        int nextProjected = next.path("projectedStartOffsetUtf16").asInt(-1);
        int nextLength = next.path("lengthUtf16").asInt(-1);
        if (nextStart <= physicalEnd
            || nextProjected <= projectedEnd
            || nextLength <= 0) continue;
        ObjectNode forged = sourceMap.deepCopy();
        issuedUnit(forged, entry.getKey())
            .put("lengthUtf16", nextStart + nextLength - physicalStart);
        return forged;
      }
    }
    return null;
  }

  private static VerifiedSourceTextSet withAdditionalSameContentPath(
      VerifiedSourceTextSet original, VerifiedSourceTextDocument selected, String alternatePath) {
    byte[] bytes = selected.rawUtf8().copyToByteArray();
    VerifiedSourceTextDocument alternate =
        new VerifiedSourceTextDocument(
            selected.fileId(),
            alternatePath,
            selected.gitMode(),
            selected.mediaType(),
            bytes.length,
            selected.sha256(),
            ImmutableBytes.copyOf(bytes));
    List<VerifiedSourceTextDocument> documents = new ArrayList<>(original.documents());
    documents.add(alternate);
    return new VerifiedSourceTextSet(
        original.snapshotId(),
        original.inventoryScopeKind(),
        original.repositoryCompletionEligible(),
        original.capabilityProfileRef(),
        original.sourceInventoryRef(),
        original.verifiedSnapshotRef(),
        original.controls(),
        documents);
  }

  private static String sha256(String value) {
    return sha256(value.getBytes(StandardCharsets.UTF_8));
  }

  private static String sha256(byte[] bytes) {
    try {
      return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
    } catch (Exception failure) {
      throw new AssertionError(failure);
    }
  }

  private record Fixture(
      OntologyScopedRelationRequestTest.ReferenceCase reference,
      PreparedOntologyUseRequest prepared,
      String taskRef,
      SelectedSourceBasis basis,
      VerifiedSourceTextSet sources) {}
}
