package org.sourceanalysis.app.analysis.interpretation.ontology;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** Rv2 review regressions for the three finite validator gaps. */
class OntologyScopedReferenceReviewRegressionTest {
  private static final JsonNodeFactory JSON = JsonNodeFactory.instance;

  @Test
  void sourceV2YesMatchWithoutEvidenceIsolatesBindingAndRetainsSibling() {
    OntologyScopedRelationRequestTest.ReferenceCase reference =
        OntologyScopedRelationRequestTest.multipleConcreteDefinitionsCase();
    PreparedOntologyUseRequest prepared =
        OntologyScopedRelationRequestTest.prepareScopedRelationUse(reference);
    ObjectNode positive = OntologyScopedReferenceValidationTest.sourceResponse(prepared);
    OntologyUseResponse parsedPositive =
        OntologyScopedReferenceValidationTest.parseV2(prepared, positive);
    OntologyUseValidationReport positiveReport =
        OntologyScopedReferenceValidationTest.validate(prepared, parsedPositive);
    assertThat(positiveReport.contractComplete())
        .as("the real two-binding source response is valid before the mutation")
        .isTrue();

    String comparisonKey = firstField(prepared.packet().input().path("fixedComparisons"));
    String base = "/comparisons/" + pointerToken(comparisonKey);
    OntologyRecordRef siblingRelation =
        record(prepared, "relations", base + "/bindings/0/relation");
    OntologyRecordRef rejectedRelation =
        record(prepared, "relations", base + "/bindings/1/relation");
    OntologyRecordRef rejectedReference =
        record(prepared, "reference", base + "/bindings/1/reference");
    OntologyRecordRef rejectedHandoff =
        record(prepared, "handoff", base + "/bindings/1/handoff");
    OntologyRecordRef rejectedSourceEffect =
        record(prepared, "sourceEffects", base + "/bindings/1/sourceEffects/0");
    String detailKey = firstField(positive.path("entityDetails"));
    OntologyRecordRef independentDetail =
        record(prepared, "properties", "/entityDetails/" + pointerToken(detailKey) + "/properties/0");

    assertThat(positiveReport.validReferences()).contains(siblingRelation);
    assertThat(positiveReport.validReferences()).contains(rejectedRelation);
    assertThat(positiveReport.validReferences()).contains(independentDetail);

    String rejectedSourceKey = positive.at(base + "/bindings/1/sourceEntityKey").asText();
    ObjectNode positiveSourceMatch =
        (ObjectNode) positive.at(base + "/sourceMatches/" + pointerToken(rejectedSourceKey));
    assertThat(positiveSourceMatch.path("matchesSelectedSource").asText()).isEqualTo("YES");
    assertThat(positiveSourceMatch.path("evidence")).isNotEmpty();

    ObjectNode corrupted = positive.deepCopy();
    ObjectNode sourceMatch =
        (ObjectNode) corrupted.at(base + "/sourceMatches/" + pointerToken(rejectedSourceKey));
    ArrayNode evidence = (ArrayNode) sourceMatch.path("evidence");
    evidence.removeAll();
    assertThat(corrupted.at(base + "/sourceMatches/" + pointerToken(rejectedSourceKey) + "/evidence"))
        .isEmpty();

    OntologyUseResponse parsedCorrupted =
        OntologyScopedReferenceValidationTest.parseV2(prepared, corrupted);
    OntologyUseValidationReport report =
        OntologyScopedReferenceValidationTest.validate(prepared, parsedCorrupted);

    assertThat(report.structureValid()).isTrue();
    assertThat(report.contractComplete()).isFalse();
    assertThat(report.validReferences()).contains(siblingRelation);
    assertThat(report.validReferences()).contains(independentDetail);
    assertThat(report.validReferences()).doesNotContain(rejectedRelation);
    assertThat(report.validReferences()).doesNotContain(rejectedReference);
    assertThat(report.validReferences()).doesNotContain(rejectedHandoff);
    assertThat(report.validReferences()).doesNotContain(rejectedSourceEffect);
    assertThat(isolatedPaths(report)).contains(rejectedRelation.path());
    assertThat(isolatedPaths(report)).contains(rejectedReference.path());
    assertThat(isolatedPaths(report)).contains(rejectedHandoff.path());
    assertThat(isolatedPaths(report)).contains(rejectedSourceEffect.path());
    assertThat(report.snapshot().orElseThrow().response().toJson()).isEqualTo(corrupted);


  }

  private static void assertSavedOutcomeRowsAreSelectedWithoutBufferingOtherAnswers(
      OntologyUseJobOutcome selectedOutcome) {
    try {
      var codec = new org.sourceanalysis.app.artifact.CanonicalJsonCodec();
      OntologyUsePublishedOutcome outcome = OntologyUsePublishedOutcome.from(selectedOutcome);
      ObjectNode header = JSON.objectNode().put("recordKind", "HEADER");
      header.putObject("context").putArray("selectedTaskRefs").add(outcome.taskRef());
      ObjectNode selected = JSON.objectNode().put("recordKind", "OUTCOME");
      selected.set("outcome", outcome.toJson());
      int limit = codec.encodeCanonical(selected).size() + 1024;
      ObjectNode unrelated = JSON.objectNode().put("recordKind", "OUTCOME");
      unrelated.putObject("outcome").put("taskRef", "different-task").put("padding", "x".repeat(limit * 2));
      var bytes = org.sourceanalysis.app.analysis.knowledge.OntologyPublicationSupport.canonicalJsonl(
          List.of(header, unrelated, selected));
      Class<?> scanner = Class.forName("org.sourceanalysis.app.runtime.OntologyCorrectionDraftRows");
      Method locate = scanner.getMethod("locate", java.io.InputStream.class, String.class, String.class, int.class);
      Object found = locate.invoke(null, bytes.openStream(), "OUTCOME", outcome.taskRef(), limit);
      long offset = (long) found.getClass().getMethod("offset").invoke(found);
      int length = (int) found.getClass().getMethod("length").invoke(found);
      assertThat(length).isLessThanOrEqualTo(limit);
      byte[] captured = (byte[]) scanner.getMethod("capture", java.io.InputStream.class, long.class, int.class)
          .invoke(null, bytes.openStream(), offset, length);
      assertThat(codec.parseCanonical(org.sourceanalysis.app.artifact.ImmutableBytes.copyOf(captured))).isEqualTo(selected);
      ObjectNode sourceMap = JSON.objectNode().put("recordKind", "SOURCE_MAP").put("taskRef", outcome.taskRef());
      sourceMap.set("sourceMap", outcome.sourceMap());
      var sourceBytes = org.sourceanalysis.app.analysis.knowledge.OntologyPublicationSupport.canonicalJsonl(
          List.of(header, sourceMap));
      Object sourceFound = locate.invoke(null, sourceBytes.openStream(), "SOURCE_MAP", outcome.taskRef(), limit);
      long sourceOffset = (long) sourceFound.getClass().getMethod("offset").invoke(sourceFound);
      int sourceLength = (int) sourceFound.getClass().getMethod("length").invoke(sourceFound);
      byte[] sourceCaptured = (byte[]) scanner.getMethod("capture", java.io.InputStream.class, long.class, int.class)
          .invoke(null, sourceBytes.openStream(), sourceOffset, sourceLength);
      assertThat(codec.parseCanonical(org.sourceanalysis.app.artifact.ImmutableBytes.copyOf(sourceCaptured))).isEqualTo(sourceMap);
      assertThatThrownBy(() -> locate.invoke(null, bytes.openStream(), "OUTCOME", outcome.taskRef(), 1))
          .isInstanceOf(InvocationTargetException.class)
          .hasCauseInstanceOf(IllegalArgumentException.class)
          .cause().hasMessage("ONTOLOGY_CORRECTION_DRAFT_SELECTED_ROW_LIMIT");
      var duplicates = org.sourceanalysis.app.analysis.knowledge.OntologyPublicationSupport.canonicalJsonl(
          List.of(header, selected, unrelated, selected));
      assertThatThrownBy(() -> locate.invoke(null, duplicates.openStream(), "OUTCOME", outcome.taskRef(), limit))
          .isInstanceOf(InvocationTargetException.class).hasCauseInstanceOf(IllegalArgumentException.class);
    } catch (ReflectiveOperationException failure) {
      throw new AssertionError("bounded selected-row scanner is unavailable", failure);
    }
  }

  private static List<JsonNode> correctionDrafts(OntologyUseValidationReport report) {
    try {
      Class<?> type = Class.forName(
          "org.sourceanalysis.app.analysis.interpretation.ontology.OntologyCorrectionDraft");
      List<?> drafts = (List<?>) type.getMethod("fromValidation", OntologyUseValidationReport.class)
          .invoke(null, report);
      List<JsonNode> result = new ArrayList<>();
      for (Object draft : drafts) result.add((JsonNode) type.getMethod("toJson").invoke(draft));
      return result;
    } catch (ReflectiveOperationException failure) {
      throw new AssertionError("validator correction draft API is unavailable", failure);
    }
  }

  private static List<JsonNode> publishedCorrectionDrafts(OntologyUsePublishedOutcome outcome) {
    try {
      Class<?> type = Class.forName(
          "org.sourceanalysis.app.analysis.interpretation.ontology.OntologyCorrectionDraft");
      List<?> drafts = (List<?>) type.getMethod("fromPublishedOutcome", OntologyUsePublishedOutcome.class)
          .invoke(null, outcome);
      List<JsonNode> result = new ArrayList<>();
      for (Object draft : drafts) result.add((JsonNode) type.getMethod("toJson").invoke(draft));
      return result;
    } catch (ReflectiveOperationException failure) {
      throw new AssertionError("published correction draft API is unavailable", failure);
    }
  }

  @Test
  void sourceV2ResolvedReferenceTargetMustBelongToItsHolderEndpoint() {
    OntologyScopedRelationRequestTest.ReferenceCase reference =
        OntologyScopedRelationRequestTest.multipleConcreteDefinitionsCase();
    PreparedOntologyUseRequest prepared =
        OntologyScopedRelationRequestTest.prepareScopedRelationUse(reference);
    ObjectNode positive = OntologyScopedReferenceValidationTest.sourceResponse(prepared);

    String comparisonKey = firstField(prepared.packet().input().path("fixedComparisons"));
    String base = "/comparisons/" + pointerToken(comparisonKey);
    ObjectNode scene =
        (ObjectNode) prepared.packet().input().path("fixedComparisons").path(comparisonKey);
    List<String> candidateKeys = textValues(scene.path("candidateDefinitions"));
    List<String> currentKeys = textValues(scene.path("currentDefinitions"));
    assertThat(candidateKeys.size()).isGreaterThanOrEqualTo(3);
    assertThat(currentKeys.size()).isGreaterThanOrEqualTo(3);
    String unrelatedDetailKey = firstField(positive.path("entityDetails"));

    Set<String> catalogKeys = new LinkedHashSet<>();
    catalogKeys.addAll(candidateKeys);
    catalogKeys.addAll(currentKeys);
    String templateOwner = identityOwner(positive);
    List<String> targetOwners = new ArrayList<>();
    List<String> wrongOwners = new ArrayList<>();

    for (int index = 0; index < 2; index++) {
      String sourceKey = positive.at(base + "/bindings/" + index + "/sourceEntityKey").asText();
      String currentKey = positive.at(base + "/bindings/" + index + "/currentEntityKey").asText();
      String holderSide = positive.at(base + "/bindings/" + index + "/reference/holderSide").asText();
      assertThat(holderSide)
          .as("the real fixture covers both holder orientations")
          .isEqualTo(index == 0 ? "CURRENT" : "SOURCE");
      String targetKey = "CURRENT".equals(holderSide) ? sourceKey : currentKey;
      String wrongOwner = ownerOutsideBinding(catalogKeys, sourceKey, currentKey);
      targetOwners.add(targetKey);
      wrongOwners.add(wrongOwner);
      ensureIdentity(positive, targetKey, templateOwner);
      ensureIdentity(positive, wrongOwner, templateOwner);
    }

    for (int index = 0; index < 2; index++) {
      setResolvedTargetIdentity(positive, prepared, base, index, targetOwners.get(index));
    }

    OntologyUseResponse parsedPositive =
        OntologyScopedReferenceValidationTest.parseV2(prepared, positive);
    OntologyUseValidationReport positiveReport =
        OntologyScopedReferenceValidationTest.validate(prepared, parsedPositive);
    assertThat(positiveReport.contractComplete())
        .as("both exact RESOLVED identity refs exist before the wrong-owner mutations")
        .isTrue();

    for (int index = 0; index < 2; index++) {
      String sourceKey = positive.at(base + "/bindings/" + index + "/sourceEntityKey").asText();
      String currentKey = positive.at(base + "/bindings/" + index + "/currentEntityKey").asText();
      String holderSide = positive.at(base + "/bindings/" + index + "/reference/holderSide").asText();
      String targetKey = "CURRENT".equals(holderSide) ? sourceKey : currentKey;
      String wrongOwner = wrongOwners.get(index);

      OntologyRecordRef relation =
          record(prepared, "relations", base + "/bindings/" + index + "/relation");
      OntologyRecordRef referenceRecord =
          record(prepared, "reference", base + "/bindings/" + index + "/reference");
      OntologyRecordRef otherRelation =
          record(prepared, "relations", base + "/bindings/" + (1 - index) + "/relation");
      OntologyRecordRef otherReference =
          record(prepared, "reference", base + "/bindings/" + (1 - index) + "/reference");
      OntologyRecordRef targetIdentity =
          record(
              prepared,
              "identities",
              "/entityDetails/" + pointerToken(targetKey) + "/identities/0");
      OntologyRecordRef wrongIdentity =
          record(
              prepared,
              "identities",
              "/entityDetails/" + pointerToken(wrongOwner) + "/identities/0");
      OntologyRecordRef unrelatedDetail =
          record(
              prepared,
              "properties",
              "/entityDetails/" + pointerToken(unrelatedDetailKey) + "/properties/0");

      assertThat(positiveReport.validReferences())
          .as("the correct-owner target identity is valid before mutation %d", index)
          .contains(targetIdentity);
      assertThat(positiveReport.validReferences())
          .as("the reference using the correct-owner target is valid before mutation %d", index)
          .contains(referenceRecord);
      assertThat(positiveReport.validReferences()).contains(otherRelation);
      assertThat(positiveReport.validReferences()).contains(otherReference);
      assertThat(positiveReport.validReferences()).contains(wrongIdentity);
      assertThat(positiveReport.validReferences()).contains(unrelatedDetail);

      ObjectNode corrupted = positive.deepCopy();
      setResolvedTargetIdentity(corrupted, prepared, base, index, wrongOwner);
      assertThat(corrupted.at(base + "/bindings/" + index + "/reference/holderSide").asText())
          .isEqualTo(holderSide);
      assertThat(corrupted.at(base + "/bindings/" + index + "/reference/targetIdentity/ref"))
          .isEqualTo(wrongIdentity.toJson());

      OntologyUseResponse parsedCorrupted =
          OntologyScopedReferenceValidationTest.parseV2(prepared, corrupted);
      OntologyUseValidationReport report =
          OntologyScopedReferenceValidationTest.validate(prepared, parsedCorrupted);

      assertThat(report.structureValid()).isTrue();
      assertThat(report.contractComplete()).isFalse();
      assertThat(report.validReferences()).contains(relation);
      assertThat(report.validReferences()).contains(otherRelation);
      assertThat(report.validReferences()).contains(otherReference);
      assertThat(report.validReferences()).contains(targetIdentity);
      assertThat(report.validReferences()).contains(wrongIdentity);
      assertThat(report.validReferences()).doesNotContain(referenceRecord);
      assertThat(isolatedPaths(report)).contains(referenceRecord.path());
      assertThat(report.snapshot().orElseThrow().response().toJson()).isEqualTo(corrupted);

      ObjectNode corruptedIdentity = positive.deepCopy();
      String targetIdentityPath =
          "/entityDetails/" + pointerToken(targetKey) + "/identities/0";
      ObjectNode identityRecord = (ObjectNode) corruptedIdentity.at(targetIdentityPath);
      assertThat(identityRecord.isObject())
          .as("the correct-owner identity record exists at %s", targetIdentityPath)
          .isTrue();
      JsonNode identityEvidenceNode = identityRecord.path("evidence");
      assertThat(identityEvidenceNode.isArray() && !identityEvidenceNode.isEmpty())
          .as("the correct-owner identity has evidence to mutate at %s", targetIdentityPath)
          .isTrue();
      ArrayNode identityEvidence = (ArrayNode) identityEvidenceNode;
      JsonNode firstIdentityEvidenceNode = identityEvidence.path(0);
      assertThat(firstIdentityEvidenceNode.isObject())
          .as("the first correct-owner identity evidence item is an object at %s", targetIdentityPath)
          .isTrue();
      ObjectNode firstIdentityEvidence = (ObjectNode) firstIdentityEvidenceNode;
      String originalQuote = firstIdentityEvidence.path("quote").asText();
      assertThat(originalQuote)
          .as("the positive correct-owner identity evidence quote is nonempty for %d", index)
          .isNotEmpty();
      String invalidQuote = "deliberately nonmatching identity evidence for " + targetKey;
      assertThat(invalidQuote)
          .as("the identity mutation must use a distinct nonempty quote for %d", index)
          .isNotEqualTo(originalQuote);
      firstIdentityEvidence.put("quote", invalidQuote);
      ObjectNode expectedIdentityRecord =
          (ObjectNode) positive.at(targetIdentityPath).deepCopy();
      ((ObjectNode) expectedIdentityRecord.at("/evidence/0")).put("quote", invalidQuote);
      assertThat(corruptedIdentity.at(targetIdentityPath))
          .as(
              "only evidence[0].quote changes; sourceRef, context, and identity structure remain intact")
          .isEqualTo(expectedIdentityRecord);

      OntologyUseResponse parsedIdentityCorrupted =
          OntologyScopedReferenceValidationTest.parseV2(prepared, corruptedIdentity);
      OntologyUseValidationReport identityReport =
          OntologyScopedReferenceValidationTest.validate(prepared, parsedIdentityCorrupted);

      assertThat(identityReport.structureValid())
          .as("invalid identity evidence must preserve response structure for %s", holderSide)
          .isTrue();
      assertThat(identityReport.contractComplete())
          .as(
              "invalid correct-owner identity evidence must make the response incomplete for %s",
              holderSide)
          .isFalse();
      assertThat(identityReport.validReferences())
          .as("the binding relation remains valid when only target identity evidence is corrupted")
          .contains(relation);
      assertThat(identityReport.validReferences())
          .as("the other binding relation remains valid after isolated identity invalidation")
          .contains(otherRelation);
      assertThat(identityReport.validReferences())
          .as("the other binding reference remains valid after isolated identity invalidation")
          .contains(otherReference);
      assertThat(identityReport.validReferences())
          .as("an unrelated identity detail remains valid after isolated identity invalidation")
          .contains(wrongIdentity);
      assertThat(identityReport.validReferences())
          .as("an unrelated property detail remains valid after isolated identity invalidation")
          .contains(unrelatedDetail);
      assertThat(identityReport.validReferences())
          .as("the corrupted target identity must not remain valid")
          .doesNotContain(targetIdentity);
      assertThat(identityReport.validReferences())
          .as("the reference depending on the corrupted target identity must be isolated")
          .doesNotContain(referenceRecord);
      assertThat(isolatedPaths(identityReport))
          .as("identity invalidity must isolate both the identity and its associated reference")
          .contains(targetIdentity.path());
      assertThat(isolatedPaths(identityReport)).contains(referenceRecord.path());
      assertThat(identityReport.snapshot().orElseThrow().response().toJson())
          .as("the validator must preserve the complete mutated response")
          .isEqualTo(corruptedIdentity);
    }
  }

  @Test
  void generalV2HasBindingsWithNoLinkAssessmentIsolatesBindingAndKeepsDetails() {
    OntologyScopedRelationRequestTest.ReferenceCase reference =
        OntologyScopedRelationRequestTest.fixedPageGeneralLinkCase();
    PreparedOntologyUseRequest prepared =
        OntologyScopedRelationRequestTest.prepareScopedRelationUse(reference);
    ObjectNode positive = invokeGeneralNoLinkResponse(prepared);
    String pairKey = firstField(prepared.packet().input().path("fixedLinkPairs"));
    String base = "/linkResults/" + pointerToken(pairKey);
    ObjectNode pair =
        (ObjectNode) prepared.packet().input().path("fixedLinkPairs").path(pairKey);
    String leftKey = textValues(pair.path("leftDefinitions")).get(0);
    String rightKey = textValues(pair.path("rightDefinitions")).get(0);
    String detailKey = firstField(positive.path("entityDetails"));

    ObjectNode positiveLink = (ObjectNode) positive.at(base);
    positiveLink.put("state", "HAS_BINDINGS");
    ArrayNode bindings = positiveLink.withArray("bindings");
    ObjectNode binding = bindings.addObject();
    binding.put("leftEntityKey", leftKey);
    binding.put("rightEntityKey", rightKey);
    ObjectNode relation =
        invokeRelation(
            prepared,
            prepared.packet().input().path("entityCatalog").path(leftKey),
            prepared.packet().input().path("entityCatalog").path(rightKey),
            0);
    binding.set("relation", relation);
    ObjectNode supportedAssessment = invokeNoLinkAssessment(prepared);
    supportedAssessment.put("state", "SUPPORTED");
    ObjectNode direction = JSON.objectNode();
    direction.put("state", "KNOWN");
    direction.put("value", "UNDIRECTED");
    direction.putNull("reason");
    supportedAssessment.set("direction", direction);
    binding.set("linkAssessment", supportedAssessment);

    OntologyUseResponse parsedPositive =
        OntologyScopedReferenceValidationTest.parseV2(prepared, positive);
    OntologyUseValidationReport positiveReport =
        OntologyScopedReferenceValidationTest.validate(prepared, parsedPositive);
    OntologyRecordRef relationRecord =
        record(prepared, "relations", base + "/bindings/0/relation");
    OntologyRecordRef assessmentRecord =
        record(prepared, "linkAssessment", base + "/bindings/0/linkAssessment");
    OntologyRecordRef independentDetail =
        record(prepared, "properties", "/entityDetails/" + pointerToken(detailKey) + "/properties/0");

    assertThat(positive.at(base + "/state").asText()).isEqualTo("HAS_BINDINGS");
    assertThat(positive.at(base + "/bindings/0/linkAssessment/state").asText())
        .isEqualTo("SUPPORTED");
    assertThat(positiveReport.contractComplete())
        .as("the real GENERAL endpoint relation and supported assessment are valid")
        .isTrue();
    assertThat(positiveReport.validReferences()).contains(relationRecord);
    assertThat(positiveReport.validReferences()).contains(assessmentRecord);
    assertThat(positiveReport.validReferences()).contains(independentDetail);

    ObjectNode corrupted = positive.deepCopy();
    ObjectNode corruptedAssessment =
        (ObjectNode) corrupted.at(base + "/bindings/0/linkAssessment");
    corruptedAssessment.put("state", "NO_LINK");
    assertThat(corrupted.at(base + "/state").asText()).isEqualTo("HAS_BINDINGS");
    assertThat(corrupted.at(base + "/bindings/0/linkAssessment/state").asText())
        .isEqualTo("NO_LINK");

    OntologyUseResponse parsedCorrupted =
        OntologyScopedReferenceValidationTest.parseV2(prepared, corrupted);
    OntologyUseValidationReport report =
        OntologyScopedReferenceValidationTest.validate(prepared, parsedCorrupted);

    assertThat(report.structureValid()).isTrue();
    assertThat(report.contractComplete()).isFalse();
    assertThat(report.validReferences()).doesNotContain(relationRecord);
    assertThat(report.validReferences()).doesNotContain(assessmentRecord);
    assertThat(report.validReferences()).contains(independentDetail);
    assertThat(isolatedPaths(report)).contains(relationRecord.path());
    assertThat(isolatedPaths(report)).contains(assessmentRecord.path());
    assertThat(report.snapshot().orElseThrow().response().toJson()).isEqualTo(corrupted);

    List<JsonNode> drafts = correctionDrafts(report);
    assertThat(correctionDrafts(positiveReport)).isEmpty();
    JsonNode named = drafts.stream()
        .filter(d -> d.path("diagnostic").path("code").asText()
            .equals("ONTOLOGY_REFERENCE_V2_LINK_CONTRADICTION"))
        .findFirst().orElseThrow();
    assertThat(named.path("schemaVersion").asText())
        .isEqualTo("ontology-correction-draft-v1");
    assertThat(named.path("dispatchAllowed").asBoolean()).isFalse();
    assertThat(named.path("state").asText()).isEqualTo("NAMED_FIELD");
    assertThat(named.path("diagnostic").path("targetRef").asText())
        .isEqualTo(base + "/bindings/0/linkAssessment/state");
    assertThat(named.path("diagnostic").path("sourceRefs").isArray()).isTrue();
    assertThat(named.path("diagnostic").path("sourceRefs").size()).isZero();
    assertThat(named.path("targetRecord")).isEqualTo(assessmentRecord.toJson());
    assertThat(named.path("affectedRelation")).isEqualTo(relationRecord.toJson());
    assertThat(drafts.stream().map(d -> d.path("targetRecord")).toList())
        .doesNotContain(independentDetail.toJson());
    assertThat(named.path("sourceLocator").path("taskRef").asText())
        .isEqualTo(parsedCorrupted.taskRef());
    assertThat(named.path("sourceLocator").path("responseFingerprint").asText())
        .isEqualTo(OntologyUseJobOutcome.sha(parsedCorrupted.canonicalJson().copyToByteArray()));
    assertThat(named.path("blockers").toString()).contains("BUDGET_NOT_VERIFIED");
    assertThat(named.path("blockers").toString()).contains("ORIGIN_NOT_VERIFIED");

    OntologyUseJobOutcome selectedOutcome = new OntologyUseJobOutcome(
        parsedCorrupted.taskRef(), OntologyUseKind.REFERENCE, OntologyUseJobOutcome.Status.SUCCEEDED,
        report.structureValid(), report.contractComplete(), parsedCorrupted, report.toJson(),
        OntologyUseJobOutcome.preparedSnapshot(prepared), prepared.fingerprint(), JSON.objectNode());
    JsonNode savedDraft = publishedCorrectionDrafts(OntologyUsePublishedOutcome.from(selectedOutcome))
        .stream().filter(d -> d.path("diagnostic").path("code").asText()
            .equals("ONTOLOGY_REFERENCE_V2_LINK_CONTRADICTION")).findFirst().orElseThrow();
    assertThat(savedDraft.path("originSource").asText()).isEqualTo("SAVED_VALIDATION_DIAGNOSTIC");
    assertThat(savedDraft.path("targetRecord")).isEqualTo(assessmentRecord.toJson());
    assertThat(savedDraft.path("affectedRelation")).isEqualTo(relationRecord.toJson());
    assertSavedOutcomeRowsAreSelectedWithoutBufferingOtherAnswers(selectedOutcome);
    ObjectNode malformedReport = report.toJson();
    ((ObjectNode) malformedReport.withArray("diagnostics").get(0)).put("targetRef", 123);
    OntologyUseJobOutcome malformedOutcome = new OntologyUseJobOutcome(
        parsedCorrupted.taskRef(), OntologyUseKind.REFERENCE, OntologyUseJobOutcome.Status.SUCCEEDED,
        report.structureValid(), report.contractComplete(), parsedCorrupted, malformedReport,
        OntologyUseJobOutcome.preparedSnapshot(prepared), prepared.fingerprint(), JSON.objectNode());
    assertThatThrownBy(() -> OntologyCorrectionDraft.fromPublishedOutcome(
        OntologyUsePublishedOutcome.from(malformedOutcome)))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessage("CORRECTION_DRAFT_DIAGNOSTICS_INVALID");
    ObjectNode unknownSeverityReport = report.toJson();
    ((ObjectNode) unknownSeverityReport.withArray("diagnostics").get(0)).put("severity", "UNKNOWN");
    OntologyUseJobOutcome unknownSeverity = new OntologyUseJobOutcome(
        parsedCorrupted.taskRef(), OntologyUseKind.REFERENCE, OntologyUseJobOutcome.Status.SUCCEEDED,
        report.structureValid(), report.contractComplete(), parsedCorrupted, unknownSeverityReport,
        OntologyUseJobOutcome.preparedSnapshot(prepared), prepared.fingerprint(), JSON.objectNode());
    assertThatThrownBy(() -> OntologyCorrectionDraft.fromPublishedOutcome(
        OntologyUsePublishedOutcome.from(unknownSeverity)))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessage("CORRECTION_DRAFT_DIAGNOSTICS_INVALID");
    OntologyUsePublishedOutcome unavailable = OntologyUsePublishedOutcome.from(
        OntologyUseJobOutcome.blocked(parsedCorrupted.taskRef(), OntologyUseKind.REFERENCE,
            "ontologyEntryPair", "MISSING_PREREQUISITE"));
    assertThatThrownBy(() -> OntologyCorrectionDraft.fromPublishedOutcome(unavailable))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessage("CORRECTION_DRAFT_RESPONSE_UNAVAILABLE");

    ObjectNode ambiguous = positive.deepCopy();
    ObjectNode ambiguousRelation = (ObjectNode) ambiguous.at(base + "/bindings/0/relation");
    ambiguousRelation.set("toEntityRef", ambiguousRelation.path("fromEntityRef").deepCopy());
    OntologyUseValidationReport ambiguousReport = OntologyScopedReferenceValidationTest.validate(
        prepared, OntologyScopedReferenceValidationTest.parseV2(prepared, ambiguous));
    assertThat(ambiguousReport.validReferences()).contains(independentDetail);
    JsonNode blocked = correctionDrafts(ambiguousReport).stream()
        .filter(d -> d.path("diagnostic").path("code").asText()
            .equals("ONTOLOGY_REFERENCE_V2_BINDING_INVALID"))
        .findFirst().orElseThrow();
    assertThat(blocked.path("state").asText()).isEqualTo("BLOCKED_AMBIGUOUS_DIAGNOSTIC");
    assertThat(blocked.path("diagnostic").path("targetRef").asText())
        .isEqualTo(base + "/bindings/0");
    assertThat(blocked.path("targetRecord").isNull()).isTrue();
    assertThat(blocked.path("dispatchAllowed").asBoolean()).isFalse();

    ObjectNode indexed = positive.deepCopy();
    ArrayNode indexedBindings = (ArrayNode) indexed.at(base + "/bindings");
    for (int index = 1; index <= 10; index++) indexedBindings.add(binding.deepCopy());
    ((ObjectNode) indexed.at(base + "/bindings/10/linkAssessment")).put("state", "NO_LINK");
    OntologyUseValidationReport indexedReport = OntologyScopedReferenceValidationTest.validate(
        prepared, OntologyScopedReferenceValidationTest.parseV2(prepared, indexed));
    OntologyRecordRef relationOne = record(prepared, "relations", base + "/bindings/1/relation");
    OntologyRecordRef relationTen = record(prepared, "relations", base + "/bindings/10/relation");
    OntologyRecordRef assessmentTen = record(prepared, "linkAssessment", base + "/bindings/10/linkAssessment");
    assertThat(indexedReport.validReferences()).contains(relationOne).doesNotContain(relationTen);
    JsonNode indexedDraft = correctionDrafts(indexedReport).stream()
        .filter(d -> d.path("diagnostic").path("targetRef").asText()
            .equals(base + "/bindings/10/linkAssessment/state"))
        .findFirst().orElseThrow();
    assertThat(indexedDraft.path("targetRecord")).isEqualTo(assessmentTen.toJson());
    assertThat(indexedDraft.path("affectedRelation")).isEqualTo(relationTen.toJson());
    assertThat(indexedDraft.path("affectedRelation")).isNotEqualTo(relationOne.toJson());
  }

  private static void ensureIdentity(ObjectNode response, String ownerKey, String templateOwner) {
    ObjectNode details = (ObjectNode) response.path("entityDetails");
    assertThat(details.has(ownerKey)).as("entityDetails catalog owner %s", ownerKey).isTrue();
    ArrayNode identities = details.with(ownerKey).withArray("identities");
    if (!identities.isEmpty()) return;
    JsonNode template = details.path(templateOwner).path("identities").path(0);
    assertThat(template.isObject()).as("an existing valid identity detail template").isTrue();
    assertThat(template.path("evidence")).as("the identity template has real evidence").isNotEmpty();
    identities.add(template.deepCopy());
  }

  private static String identityOwner(ObjectNode response) {
    ObjectNode details = (ObjectNode) response.path("entityDetails");
    var fields = details.fields();
    while (fields.hasNext()) {
      java.util.Map.Entry<String, JsonNode> entry = fields.next();
      if (entry.getValue().path("identities").isArray()
          && !entry.getValue().path("identities").isEmpty()) {
        return entry.getKey();
      }
    }
    throw new AssertionError("the real source response has no identity detail template");
  }

  private static String ownerOutsideBinding(Set<String> catalogKeys, String sourceKey, String currentKey) {
    for (String catalogKey : catalogKeys) {
      if (!catalogKey.equals(sourceKey) && !catalogKey.equals(currentKey)) return catalogKey;
    }
    throw new AssertionError("the real multi-entity scene has no third catalog owner");
  }

  private static void setResolvedTargetIdentity(
      ObjectNode response,
      PreparedOntologyUseRequest prepared,
      String comparisonBase,
      int bindingIndex,
      String ownerKey) {
    String path = comparisonBase + "/bindings/" + bindingIndex + "/reference";
    ObjectNode reference = (ObjectNode) response.at(path);
    assertThat(reference).as("reference slot at %s", path).isNotNull();
    ObjectNode targetIdentity = (ObjectNode) reference.path("targetIdentity");
    targetIdentity.put("state", "RESOLVED");
    OntologyRecordRef identity =
        record(
            prepared,
            "identities",
            "/entityDetails/" + pointerToken(ownerKey) + "/identities/0");
    targetIdentity.set("ref", identity.toJson());
    targetIdentity.putNull("reason");
  }

  private static ObjectNode invokeGeneralNoLinkResponse(PreparedOntologyUseRequest prepared) {
    return invokePrivate(
        "generalNoLinkResponse", new Class<?>[] {PreparedOntologyUseRequest.class}, prepared);
  }

  private static ObjectNode invokeRelation(
      PreparedOntologyUseRequest prepared, JsonNode from, JsonNode to, int index) {
    return invokePrivate(
        "relation",
        new Class<?>[] {PreparedOntologyUseRequest.class, JsonNode.class, JsonNode.class, int.class},
        prepared,
        from,
        to,
        index);
  }

  private static ObjectNode invokeNoLinkAssessment(PreparedOntologyUseRequest prepared) {
    return invokePrivate(
        "noLinkAssessment", new Class<?>[] {PreparedOntologyUseRequest.class}, prepared);
  }

  private static ObjectNode invokePrivate(
      String methodName, Class<?>[] parameterTypes, Object... arguments) {
    try {
      Method method =
          OntologyScopedReferenceValidationTest.class.getDeclaredMethod(methodName, parameterTypes);
      method.setAccessible(true);
      Object result = method.invoke(null, arguments);
      if (result instanceof ObjectNode object) return object;
      throw new AssertionError("private helper did not return an ObjectNode: " + methodName);
    } catch (InvocationTargetException failure) {
      throw new AssertionError("private helper failed: " + methodName, failure.getCause());
    } catch (ReflectiveOperationException failure) {
      throw new AssertionError("private helper is unavailable: " + methodName, failure);
    }
  }

  private static OntologyRecordRef record(
      PreparedOntologyUseRequest prepared, String category, String path) {
    return new OntologyRecordRef(prepared.packet().task().taskRef(), category, path);
  }

  private static List<String> isolatedPaths(OntologyUseValidationReport report) {
    List<String> result = new ArrayList<>();
    report.toJson().path("isolatedRecords").forEach(value -> result.add(value.path("path").asText()));
    return result;
  }

  private static String firstField(JsonNode object) {
    Iterator<String> fields = object.fieldNames();
    if (!fields.hasNext()) throw new AssertionError("expected a non-empty fixed map");
    return fields.next();
  }

  private static List<String> textValues(JsonNode values) {
    if (!values.isArray() || values.isEmpty()) {
      throw new AssertionError("expected a non-empty text array: " + values);
    }
    List<String> result = new ArrayList<>();
    values.forEach(
        value -> {
          if (!value.isTextual()) throw new AssertionError("expected a text catalog key: " + value);
          result.add(value.asText());
        });
    return result;
  }

  private static String pointerToken(String value) {
    return value.replace("~", "~0").replace("/", "~1");
  }
}
