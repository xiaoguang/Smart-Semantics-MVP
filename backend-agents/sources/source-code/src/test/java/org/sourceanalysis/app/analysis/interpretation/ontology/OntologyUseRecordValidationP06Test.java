package org.sourceanalysis.app.analysis.interpretation.ontology;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.sourceanalysis.app.artifact.ImmutableBytes;

/** P06 RED tests for typed, record-isolating validation of one prepared use request. */
class OntologyUseRecordValidationP06Test {
  private static final JsonNodeFactory J = JsonNodeFactory.instance;
  private static final OntologyResultValidator VALIDATOR = new OntologyResultValidator();

  @Test
  void malformedStrictJsonIsAReportNotAnEscapedParserException() {
    PreparedOntologyUseRequest prepared = OntologyUseP06Fixture.localPrepared();

    OntologyUseValidationReport report = validate(prepared, "{not-json");

    assertThat(report.structureValid()).isFalse();
    assertThat(report.contractComplete()).isFalse();
    assertThat(report.response()).isEmpty();
    assertThat(report.snapshot()).isEmpty();
    assertThat(report.issues())
        .anySatisfy(issue -> assertThat(issue.code()).isEqualTo("ONTOLOGY_JSON_INVALID"));
  }

  @Test
  void schemaFailureIsSeparateFromIndividualRecordFailureAndHasNoSnapshot() {
    PreparedOntologyUseRequest prepared = OntologyUseP06Fixture.localPrepared();
    ObjectNode raw = OntologyUseP06Fixture.validResponse(prepared);
    raw.remove("ontology");

    OntologyUseValidationReport report = validate(prepared, raw);

    assertThat(report.structureValid()).isFalse();
    assertThat(report.response()).isEmpty();
    assertThat(report.snapshot()).isEmpty();
    assertThat(report.issues())
        .anySatisfy(issue -> assertThat(issue.layer()).isEqualTo("schema"));
  }

  @Test
  void schemaValidPartialFailurePreservesTheWholeResponseButAdmitsOnlyValidRecords() {
    PreparedOntologyUseRequest prepared = OntologyUseP06Fixture.localPrepared();
    ObjectNode raw = OntologyUseP06Fixture.validResponse(prepared);
    String selection = OntologyUseP06Fixture.selectionKeys(prepared.packet().input()).get(0);
    ((ObjectNode)
            raw.path("sourceObservations").path(selection).path("evidence").path(0))
        .put("quote", "not present in this prepared source body");

    schemaPreflight(prepared, raw);

    OntologyUseValidationReport report = validate(prepared, raw);
    String observationPath = "/sourceObservations/" + OntologyUseP06Fixture.pointerToken(selection);

    assertThat(report.structureValid()).isTrue();
    assertThat(report.contractComplete()).isFalse();
    assertThat(report.response()).isPresent();
    assertThat(report.snapshot()).isPresent();
    assertThat(report.response().orElseThrow().toJson()).isEqualTo(raw);
    assertThat(report.validReferences())
        .extracting(OntologyRecordRef::path)
        .contains("/ontology/entities/0")
        .doesNotContain(observationPath);
    assertThat(report.snapshot().orElseThrow().validReferences())
        .extracting(OntologyRecordRef::path)
        .doesNotContain(observationPath);
    assertThat(report.issues())
        .anySatisfy(issue -> assertThat(issue.targetRef()).contains(selection));
    assertDiagnosticsDoNotDuplicateRawOrPriors(report, raw, prepared);
  }

  @Test
  void supportedSourceObservationNeedsEvidenceButKeepsConcreteEntity() {
    PreparedOntologyUseRequest prepared = OntologyUseP06Fixture.localPrepared();
    ObjectNode raw = OntologyUseP06Fixture.validResponse(prepared);
    String selection = OntologyUseP06Fixture.selectionKeys(prepared.packet().input()).get(0);
    String observationPath =
        "/sourceObservations/" + OntologyUseP06Fixture.pointerToken(selection);
    ((ObjectNode) raw.path("sourceObservations").path(selection)).withArray("evidence").removeAll();

    schemaPreflight(prepared, raw);

    OntologyUseValidationReport report = validate(prepared, raw);

    assertThat(report.structureValid()).isTrue();
    assertThat(report.validReferences())
        .extracting(OntologyRecordRef::path)
        .contains("/ontology/entities/0")
        .doesNotContain(observationPath);
    assertThat(report.issues())
        .anySatisfy(issue -> assertThat(issue.targetRef()).contains(selection));
  }

  @Test
  void unresolvedObservationWithoutGapIsSchemaInvalidBeforeRecordValidation() {
    PreparedOntologyUseRequest prepared = OntologyUseP06Fixture.localPrepared();
    String selection = OntologyUseP06Fixture.selectionKeys(prepared.packet().input()).get(0);
    String observationPath =
        "/sourceObservations/" + OntologyUseP06Fixture.pointerToken(selection);

    ObjectNode missingGap = OntologyUseP06Fixture.validResponse(prepared);
    ObjectNode unresolved = (ObjectNode) missingGap.path("sourceObservations").path(selection);
    unresolved.put("state", "UNRESOLVED");
    unresolved.withArray("gaps").removeAll();

    assertThatThrownBy(() -> OntologyUseResponse.parse(bytes(missingGap), prepared.schema()))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining(observationPath)
        .hasMessageContaining("gaps");
    OntologyUseValidationReport missingGapReport = validate(prepared, missingGap);

    assertThat(missingGapReport.structureValid()).isFalse();
    assertThat(missingGapReport.response()).isEmpty();
    assertThat(missingGapReport.snapshot()).isEmpty();
    assertThat(missingGapReport.validReferences()).isEmpty();
    assertThat(missingGapReport.issues())
        .anySatisfy(
            issue -> {
              assertThat(issue.layer()).isEqualTo("schema");
              assertThat(issue.code()).isEqualTo("ONTOLOGY_SCHEMA_INVALID");
            });
  }

  @Test
  void missingConditionEvidenceInvalidatesOnlyItsObservationAfterSchemaPreflight() {
    PreparedOntologyUseRequest prepared = OntologyUseP06Fixture.localPrepared();
    String selection = OntologyUseP06Fixture.selectionKeys(prepared.packet().input()).get(0);
    String observationPath =
        "/sourceObservations/" + OntologyUseP06Fixture.pointerToken(selection);

    ObjectNode missingConditionEvidence = OntologyUseP06Fixture.validResponse(prepared);
    ObjectNode observation =
        (ObjectNode) missingConditionEvidence.path("sourceObservations").path(selection);
    ObjectNode condition = observation.withArray("conditions").addObject();
    condition.put("expression", "P06 condition gate");
    condition.put("meaning", "P06 condition gate");
    condition.putArray("evidence");
    schemaPreflight(prepared, missingConditionEvidence);
    OntologyUseValidationReport missingConditionEvidenceReport =
        validate(prepared, missingConditionEvidence);

    assertThat(missingConditionEvidenceReport.structureValid()).isTrue();
    assertThat(missingConditionEvidenceReport.response()).isPresent();
    assertThat(missingConditionEvidenceReport.snapshot()).isPresent();
    assertThat(missingConditionEvidenceReport.validReferences())
        .extracting(OntologyRecordRef::path)
        .contains("/ontology/entities/0")
        .doesNotContain(observationPath);
    assertThat(missingConditionEvidenceReport.issues())
        .anySatisfy(
            issue -> {
              assertThat(issue.targetRef()).contains(selection);
              assertThat(issue.code()).isEqualTo("ONTOLOGY_CONDITION_EVIDENCE_REQUIRED");
            });
  }

  @Test
  void recordAddressValidationUsesActualCategoryAndPointerExistence() {
    PreparedOntologyUseRequest prepared = OntologyUseP06Fixture.sourceReferencePrepared();
    ObjectNode raw = OntologyUseP06Fixture.validResponse(prepared);
    String comparisonKey = raw.path("comparisons").fieldNames().next();
    ObjectNode reference =
        (ObjectNode) raw.path("comparisons").path(comparisonKey).path("reference");
    ObjectNode targetIdentity = reference.with("targetIdentity");
    targetIdentity.put("state", "RESOLVED");
    targetIdentity.set(
        "ref",
        J.objectNode()
            .put("taskRef", prepared.packet().task().taskRef())
            .put("category", "identities")
            .put(
                "path",
                "/comparisons/"
                    + OntologyUseP06Fixture.pointerToken(comparisonKey)
                    + "/currentDetails/identities/99"));
    targetIdentity.putNull("reason");

    schemaPreflight(prepared, raw);

    OntologyUseValidationReport report = validate(prepared, raw);

    assertThat(report.structureValid()).isTrue();
    assertThat(report.validReferences())
        .extracting(OntologyRecordRef::path)
        .doesNotContain(
            "/comparisons/"
                + OntologyUseP06Fixture.pointerToken(comparisonKey)
                + "/reference");
    assertThat(report.issues())
        .anySatisfy(issue -> assertThat(issue.targetRef()).contains("targetIdentity"));
  }

  @Test
  void quoteUsesCorrectSourceRefAndRetainedSegmentBeforeAmbiguityResolution() {
    PreparedOntologyUseRequest prepared = OntologyUseP06Fixture.projectionPrepared();
    ObjectNode raw = OntologyUseP06Fixture.validResponse(prepared);
    String selection = OntologyUseP06Fixture.selectionKeys(prepared.packet().input()).get(0);
    ObjectNode evidence =
        (ObjectNode) raw.path("sourceObservations").path(selection).path("evidence").path(0);
    String body = OntologyUseP06Fixture.firstSourceBody(prepared);
    String quote = "form   :class";
    List<Integer> occurrences = occurrences(body, quote);
    assertThat(occurrences).hasSize(2);
    int retainedOccurrence = occurrenceInsideOneProjectionSegment(prepared, occurrences, quote);
    int seamOccurrence = occurrenceOutsideOneProjectionSegment(prepared, occurrences, quote);
    assertThat(retainedOccurrence).isNotEqualTo(seamOccurrence);
    evidence
        .put("sourceRef", OntologyUseP06Fixture.firstSourceRef(prepared))
        .put("quote", quote)
        .put(
            "contextBefore",
            body.substring(Math.max(0, retainedOccurrence - 24), retainedOccurrence))
        .put(
            "contextAfter",
            body.substring(
                retainedOccurrence + quote.length(),
                Math.min(body.length(), retainedOccurrence + quote.length() + 24)));

    schemaPreflight(prepared, raw);

    OntologyUseValidationReport report = validate(prepared, raw);

    assertThat(report.structureValid()).isTrue();
    assertThat(report.validReferences())
        .extracting(OntologyRecordRef::path)
        .contains("/sourceObservations/" + OntologyUseP06Fixture.pointerToken(selection));
    assertThat(report.issues())
        .noneSatisfy(issue -> assertThat(issue.targetRef()).contains(selection));

    ObjectNode seamRaw = OntologyUseP06Fixture.validResponse(prepared);
    ObjectNode seamEvidence =
        (ObjectNode)
            seamRaw.path("sourceObservations").path(selection).path("evidence").path(0);
    seamEvidence
        .put("sourceRef", OntologyUseP06Fixture.firstSourceRef(prepared))
        .put("quote", quote)
        .put("contextBefore", body.substring(Math.max(0, seamOccurrence - 24), seamOccurrence))
        .put(
            "contextAfter",
            body.substring(
                seamOccurrence + quote.length(),
                Math.min(body.length(), seamOccurrence + quote.length() + 24)));
    schemaPreflight(prepared, seamRaw);
    OntologyUseValidationReport seamReport = validate(prepared, seamRaw);
    assertThat(seamReport.structureValid()).isTrue();
    assertThat(seamReport.validReferences())
        .extracting(OntologyRecordRef::path)
        .doesNotContain("/sourceObservations/" + OntologyUseP06Fixture.pointerToken(selection));
    assertThat(seamReport.issues())
        .anySatisfy(issue -> assertThat(issue.targetRef()).contains(selection));
  }

  @Test
  void quoteContextCannotCrossOmittedProjectionGap() {
    NeutralSourceAlignedFixture fixture = neutralSourceAlignedFixture("");
    assertNeutralSourceAlignedFixture(fixture);

    String quote = "ANCHOR_B_ONLY";
    int quoteStart = fixture.projectedBody().indexOf(quote);
    String aSuffix = fixture.a().substring(fixture.a().length() - "A_SUFFIX".length());
    String bPrefix = fixture.b().substring(0, fixture.b().indexOf(quote));
    String crossingBefore = aSuffix + bPrefix;
    String crossingAfter = "\r\nB_TAIL";
    String crossingWindow = crossingBefore + quote + crossingAfter;
    assertThat(fixture.projectedBody().substring(quoteStart - crossingBefore.length(),
        quoteStart + quote.length() + crossingAfter.length()))
        .isEqualTo(crossingWindow);
    assertThat(occurrences(fixture.projectedBody(), crossingWindow)).hasSize(1);
    assertThat(crossingBefore).contains(aSuffix, bPrefix);

    assertThat(
            OntologyResultValidator.matchesFrozenUseEvidenceTree(
                fixture.sourceSet(),
                fixture.sourceMap(),
                evidenceTree(
                    fixture.sourceRef(), quote, crossingBefore, crossingAfter)))
        .as("the current matcher wrongly accepts a window crossing omitted physical X")
        .isFalse();

    String positiveBefore = fixture.b().substring(0, fixture.b().indexOf(quote));
    String positiveAfter = "\r\nB_TAIL";
    String positiveWindow = positiveBefore + quote + positiveAfter;
    assertThat(positiveBefore).contains("\r\n", "😀");
    assertThat(occurrences(fixture.projectedBody(), positiveWindow)).hasSize(1);
    assertThat(
            OntologyResultValidator.matchesFrozenUseEvidenceTree(
                fixture.sourceSet(),
                fixture.sourceMap(),
                evidenceTree(fixture.sourceRef(), quote, positiveBefore, positiveAfter)))
        .isTrue();
  }

  @Test
  void projectionEvidenceTreeRejectsVisibleGapMarkersInQuoteOrContext() {
    String marker = "[[NON_SOURCE_GAP]]";
    NeutralSourceAlignedFixture fixture = neutralSourceAlignedFixture(marker);
    assertNeutralSourceAlignedFixture(fixture);
    int markerStart = fixture.a().length();
    int markerEnd = markerStart + marker.length();
    assertThat(markerStart).isLessThan(markerEnd);
    assertThat(projectionContainsRange(fixture.sourceMap(), fixture.bodyRef(), markerStart, markerEnd))
        .isFalse();

    assertThat(
            OntologyResultValidator.matchesFrozenUseEvidenceTree(
                fixture.sourceSet(), fixture.sourceMap(), evidenceTree(fixture.sourceRef(), marker, "", "")))
        .isFalse();

    String secondQuote = "ANCHOR_B_ONLY";
    String bPrefix = fixture.b().substring(0, fixture.b().indexOf(secondQuote));
    String markerBefore = marker + bPrefix;
    String markerWindow = markerBefore + secondQuote;
    int secondQuoteStart = fixture.projectedBody().indexOf(secondQuote);
    assertThat(fixture.projectedBody().substring(secondQuoteStart - markerBefore.length(),
        secondQuoteStart + secondQuote.length()))
        .isEqualTo(markerWindow);
    assertThat(occurrences(fixture.projectedBody(), markerWindow)).hasSize(1);
    assertThat(
            OntologyResultValidator.matchesFrozenUseEvidenceTree(
                fixture.sourceSet(),
                fixture.sourceMap(),
                evidenceTree(fixture.sourceRef(), secondQuote, markerBefore, "")))
        .as("a retained B quote must reject context containing the visible unprojected marker")
        .isFalse();
  }

  @Test
  void adjacentPhysicalProjectionSegmentsAllowCompleteEvidenceWindow() {
    NeutralSourceAlignedFixture fixture = neutralSourceAlignedFixture("");
    assertNeutralSourceAlignedFixture(fixture);

    ObjectNode sourceSet = J.objectNode();
    sourceSet.set("bodies", fixture.sourceSet().path("bodies").deepCopy());
    sourceSet.set("sourceUnits", fixture.sourceSet().path("sourceUnits").deepCopy());

    String quote = "B_ONLY";
    String contextBefore = "ANCHOR_";
    String contextAfter = "\r\nB_TAIL";
    String rawWindow = contextBefore + quote + contextAfter;
    int anchorStart = fixture.b().indexOf("ANCHOR_B_ONLY");
    int quoteStartInB = anchorStart + contextBefore.length();
    int quoteEndInB = quoteStartInB + quote.length();
    int windowStartInB = quoteStartInB - contextBefore.length();
    int windowEndInB = quoteEndInB + contextAfter.length();
    assertThat(anchorStart).isGreaterThanOrEqualTo(0);
    assertThat(fixture.b().substring(windowStartInB, windowEndInB)).isEqualTo(rawWindow);
    assertThat(fixture.b().substring(windowStartInB, windowEndInB))
        .isEqualTo("ANCHOR_B_ONLY\r\nB_TAIL");
    assertThat(occurrences(fixture.physicalBody(), rawWindow)).hasSize(1);
    assertThat(occurrences(fixture.projectedBody(), rawWindow)).hasSize(1);

    int physicalBStart = fixture.physicalBody().indexOf(fixture.b());
    int projectedBStart = fixture.projectedBody().indexOf(fixture.b());
    int physicalWindowStart = physicalBStart + windowStartInB;
    int physicalQuoteStart = physicalBStart + quoteStartInB;
    int physicalQuoteEnd = physicalBStart + quoteEndInB;
    int physicalWindowEnd = physicalBStart + windowEndInB;
    int projectedWindowStart = projectedBStart + windowStartInB;
    int projectedQuoteStart = projectedBStart + quoteStartInB;
    int projectedQuoteEnd = projectedBStart + quoteEndInB;
    int projectedWindowEnd = projectedBStart + windowEndInB;
    assertThat(windowStartInB).isGreaterThan(0);
    assertThat(windowEndInB).isLessThanOrEqualTo(fixture.b().length());
    assertUtf16Boundary(fixture.b(), windowStartInB);
    assertUtf16Boundary(fixture.b(), quoteStartInB);
    assertUtf16Boundary(fixture.b(), quoteEndInB);
    assertUtf16Boundary(fixture.b(), windowEndInB);
    assertThat(fixture.physicalBody().substring(physicalWindowStart, physicalWindowEnd))
        .isEqualTo(rawWindow);
    assertThat(fixture.projectedBody().substring(projectedWindowStart, projectedWindowEnd))
        .isEqualTo(rawWindow);
    assertUtf16Boundary(fixture.physicalBody(), physicalWindowStart);
    assertUtf16Boundary(fixture.physicalBody(), physicalQuoteStart);
    assertUtf16Boundary(fixture.physicalBody(), physicalQuoteEnd);
    assertUtf16Boundary(fixture.physicalBody(), physicalWindowEnd);
    assertUtf16Boundary(fixture.projectedBody(), projectedWindowStart);
    assertUtf16Boundary(fixture.projectedBody(), projectedQuoteStart);
    assertUtf16Boundary(fixture.projectedBody(), projectedQuoteEnd);
    assertUtf16Boundary(fixture.projectedBody(), projectedWindowEnd);

    ObjectNode evidence = evidenceTree(fixture.sourceRef(), quote, contextBefore, contextAfter);
    assertThat(
            OntologyResultValidator.matchesFrozenUseEvidenceTree(
                fixture.sourceSet(), fixture.sourceMap(), evidence))
        .as("the complete evidence window is valid before splitting the retained segment")
        .isTrue();

    ObjectNode splitSourceMap = fixture.sourceMap().deepCopy();
    ArrayNode segments = splitSourceMap.withArray("projectionSegments");
    JsonNode originalASegment = fixture.sourceMap().path("projectionSegments").path(0);
    JsonNode originalBSegment = segments.get(1);
    int sourceBStart = originalBSegment.path("sourceStartOffsetUtf16").asInt(-1);
    int projectedBStartFromMap = originalBSegment.path("projectedStartOffsetUtf16").asInt(-1);
    int bLength = originalBSegment.path("lengthUtf16").asInt(-1);
    int splitInB = anchorStart + "ANCHOR_B".length();
    assertThat(splitInB).isGreaterThan(quoteStartInB);
    assertThat(splitInB).isLessThan(quoteEndInB);
    assertUtf16Boundary(fixture.b(), splitInB);
    assertThat(fixture.b().substring(splitInB - 1, splitInB + 1)).isEqualTo("B_");

    ObjectNode b1 = originalBSegment.deepCopy();
    ObjectNode b2 = originalBSegment.deepCopy();
    b1.put("lengthUtf16", splitInB);
    b2
        .put("sourceStartOffsetUtf16", sourceBStart + splitInB)
        .put("projectedStartOffsetUtf16", projectedBStartFromMap + splitInB)
        .put("lengthUtf16", bLength - splitInB);
    segments.remove(1);
    segments.insert(1, b1);
    segments.insert(2, b2);

    assertThat(segments.get(0)).isEqualTo(originalASegment);
    assertThat(b1.path("sourceStartOffsetUtf16").asInt()).isEqualTo(sourceBStart);
    assertThat(b1.path("projectedStartOffsetUtf16").asInt())
        .isEqualTo(projectedBStartFromMap);
    assertThat(b1.path("lengthUtf16").asInt() + b2.path("lengthUtf16").asInt())
        .isEqualTo(bLength);
    assertThat(b2.path("sourceStartOffsetUtf16").asInt())
        .isEqualTo(b1.path("sourceStartOffsetUtf16").asInt() + b1.path("lengthUtf16").asInt());
    assertThat(b2.path("projectedStartOffsetUtf16").asInt())
        .isEqualTo(
            b1.path("projectedStartOffsetUtf16").asInt() + b1.path("lengthUtf16").asInt());
    for (JsonNode segment : List.of(b1, b2)) {
      assertThat(segment.path("bodyRef").asText()).isEqualTo(fixture.bodyRef());
      assertThat(segment.path("path").asText()).isEqualTo(fixture.path());
      assertThat(segment.path("sha256").asText()).isEqualTo(fixture.sha256());
    }
    assertThat(
            OntologyResultValidator.matchesFrozenUseEvidenceTree(
                sourceSet, splitSourceMap, evidence))
        .isTrue();
  }

  @Test
  void fixedCurrentSourceSlotsKeepReferenceAndHandoffSeparateAndTypeGapReviewable() {
    PreparedOntologyUseRequest prepared = OntologyUseP06Fixture.sourceReferencePrepared();
    ObjectNode raw = OntologyUseP06Fixture.validResponse(prepared);
    String comparisonKey = raw.path("comparisons").fieldNames().next();
    ObjectNode comparison = (ObjectNode) raw.path("comparisons").path(comparisonKey);
    ((ObjectNode) comparison.path("reference")).put("holderSide", "SOURCE");

    schemaPreflight(prepared, raw);

    OntologyUseValidationReport report = validate(prepared, raw);
    String referencePath = "/comparisons/" + OntologyUseP06Fixture.pointerToken(comparisonKey) + "/reference";
    String handoffPath = "/comparisons/" + OntologyUseP06Fixture.pointerToken(comparisonKey) + "/handoff";

    assertThat(fieldNames(raw.path("typeCorrespondences")))
        .containsExactlyInAnyOrderElementsOf(
            fieldNames(prepared.packet().input().path("definitionPairs")))
        .isNotEmpty();
    for (String definitionKey : fieldNames(prepared.packet().input().path("definitionPairs"))) {
      assertThat(raw.path("typeCorrespondences").path(definitionKey).path("decision").asText())
          .as("type correspondence for fixed definition pair %s", definitionKey)
          .isEqualTo("UNRESOLVED");
    }
    assertThat(report.validReferences()).extracting(OntologyRecordRef::path).contains(referencePath, handoffPath);
    assertThat(report.issues()).noneSatisfy(issue -> assertThat(issue.targetRef()).contains(referencePath));
    JsonNode response = report.response().orElseThrow().toJson();
    assertThat(response.at(referencePath).path("holderSide").asText()).isEqualTo("SOURCE");
    assertThat(response.at(handoffPath).path("state").asText())
        .isEqualTo("UNRESOLVED");
    PreparedOntologyUseRequest general = OntologyUseP06Fixture.generalReferencePrepared();
    ObjectNode generalRaw = OntologyUseP06Fixture.validResponse(general);
    schemaPreflight(general, generalRaw);
    OntologyUseValidationReport generalReport =
        validate(general, generalRaw);
    assertThat(generalReport.structureValid()).isTrue();
    assertThat(generalReport.validReferences())
        .extracting(OntologyRecordRef::category)
        .contains("linkAssessment")
        .doesNotContain("entities");
  }

  @Test
  void insertBindingRequiresMatchingTableColumnParameterAndPathAndRejectsWrongEvidenceRole() {
    PreparedOntologyUseRequest prepared = OntologyUseP06Fixture.sourceReferencePrepared();
    assertThat(prepared.packet().task().recipe().path("candidates")).isNotEmpty();
    List<JsonNode> inserts = new ArrayList<>();
    for (JsonNode binding : prepared.packet().sourceMap().path("writeBindings")) {
      if ("INSERT".equals(binding.path("operation").asText())) inserts.add(binding);
    }
    assertThat(inserts).as("actual P05 XML write-binding material").isNotEmpty();
    for (JsonNode binding : inserts) {
      assertThat(binding.path("table").asText()).isNotBlank();
      assertThat(binding.path("column").asText()).isNotBlank();
      assertThat(binding.path("propertyPath").asText()).isNotBlank();
      assertThat(binding.path("columnEvidence").path("sourceRef").asText())
          .isEqualTo(binding.path("statementRef").asText());
      assertThat(binding.path("valueEvidence").path("sourceRef").asText())
          .isEqualTo(binding.path("statementRef").asText());
      String xmlBody =
          OntologyUseP06Fixture.bodyForSourceRef(
              prepared, binding.path("statementRef").asText());
      assertThat(xmlBody).isEqualTo(OntologyUseP06Fixture.nativeInsertStatement());
      assertThat(OntologyUseP06Fixture.nativeInsertXml()).contains(xmlBody);
      assertThat(binding.path("methodKey").asText())
          .isEqualTo("neutral.NativeMapper#save(NeutralRecord)");
    }

    ObjectNode raw = OntologyUseP06Fixture.validResponse(prepared);
    String comparisonKey = raw.path("comparisons").fieldNames().next();
    JsonNode inputBinding = null;
    for (JsonNode candidate : prepared.packet().input().path("writeBindings")) {
      if ("INSERT".equals(candidate.path("operation").asText())
          && "neutral.NativeMapper#save(NeutralRecord)".equals(candidate.path("methodKey").asText())) {
        inputBinding = candidate;
        break;
      }
    }
    assertThat(inputBinding).as("model-visible short INSERT binding").isNotNull();
    String bindingKey = inputBinding.path("bindingKey").asText();
    assertThat(bindingKey).startsWith("write-");
    String privateBindingKey =
        prepared.packet().sourceMap().path("useFirstBindingKeyMap").path(bindingKey).asText();
    assertThat(privateBindingKey).isEqualTo(inserts.get(0).path("bindingKey").asText());
    String referencePath =
        "/comparisons/" + OntologyUseP06Fixture.pointerToken(comparisonKey) + "/reference";

    ObjectNode goodRaw = raw.deepCopy();
    ((ObjectNode) goodRaw.path("comparisons").path(comparisonKey).path("reference"))
        .set("writeBindingKey", resolvedRef(bindingKey));
    schemaPreflight(prepared, goodRaw);
    OntologyUseValidationReport good = validate(prepared, goodRaw);

    ObjectNode wrongPathRaw = raw.deepCopy();
    ((ObjectNode) wrongPathRaw.path("comparisons").path(comparisonKey).path("reference"))
        .set(
            "targetIdentity",
            resolvedRecordRef(
                prepared,
                "identities",
                "/comparisons/"
                    + OntologyUseP06Fixture.pointerToken(comparisonKey)
                    + "/currentDetails/identities/99"));
    schemaPreflight(prepared, wrongPathRaw);
    OntologyUseValidationReport wrongPath = validate(prepared, wrongPathRaw);

    ObjectNode unknownBindingRaw = raw.deepCopy();
    ((ObjectNode) unknownBindingRaw.path("comparisons").path(comparisonKey).path("reference"))
        .set("writeBindingKey", resolvedRef(bindingKey + "|UNKNOWN"));
    assertThatThrownBy(() -> OntologyUseResponse.parse(bytes(unknownBindingRaw), prepared.schema()))
        .isInstanceOf(RuntimeException.class);
    OntologyUseValidationReport unknownBinding = validate(prepared, unknownBindingRaw);

    assertThat(good.validReferences()).extracting(OntologyRecordRef::path).contains(referencePath);
    assertThat(wrongPath.validReferences()).extracting(OntologyRecordRef::path).doesNotContain(referencePath);
    assertThat(unknownBinding.structureValid()).isFalse();
    assertThat(unknownBinding.issues())
        .anySatisfy(issue -> assertThat(issue.layer()).isEqualTo("schema"));
  }

  @Test
  void computationValidatesAtomsIndependentlyAndKeepsGoodSiblingMethodAndCallRecords() {
    PreparedOntologyUseRequest prepared = OntologyUseP06Fixture.computationPrepared();
    ObjectNode raw = OntologyUseP06Fixture.validResponse(prepared);
    String methodKey = raw.path("methodResults").fieldNames().next();
    String siblingMethod = secondKey(raw.path("methodResults"), methodKey);
    ObjectNode badBranch = (ObjectNode) raw.path("methodResults").path(methodKey).path("branches").path(0);
    badBranch.putArray("evidence").add(actualEvidence(prepared, "branch citation absent from body"));

    schemaPreflight(prepared, raw);

    OntologyUseValidationReport report = validate(prepared, raw);
    String badBranchPath = "/methodResults/" + OntologyUseP06Fixture.pointerToken(methodKey) + "/branches/0";
    String goodCallPath = "/methodResults/" + OntologyUseP06Fixture.pointerToken(siblingMethod) + "/calls/0";

    assertThat(report.structureValid()).isTrue();
    assertThat(report.validReferences()).extracting(OntologyRecordRef::path).contains(goodCallPath);
    assertThat(report.validReferences()).extracting(OntologyRecordRef::path).doesNotContain(badBranchPath);
    assertThat(report.response().orElseThrow().toJson().at(goodCallPath).isObject()).isTrue();
    assertThat(report.issues()).anySatisfy(issue -> assertThat(issue.targetRef()).contains("branches"));
  }

  @Test
  void directComputationRecordRefFailureIsolatedToOwningCoverageAndKeepsSiblingCallAndQuery() {
    PreparedOntologyUseRequest prepared = OntologyUseP06Fixture.computationPrepared();
    ObjectNode raw = OntologyUseP06Fixture.validResponse(prepared);
    String task = prepared.packet().task().taskRef();
    String methodKey = raw.path("methodResults").fieldNames().next();
    String queryKey = raw.path("queryResults").fieldNames().next();
    String methodPath = "/methodResults/" + OntologyUseP06Fixture.pointerToken(methodKey);
    String coveragePath = methodPath + "/algorithmCoverage";
    String callPath = methodPath + "/calls/0";
    String queryPath = "/queryResults/" + OntologyUseP06Fixture.pointerToken(queryKey);
    String actualBranchPath = methodPath + "/branches/0";
    String missingBranchPath = methodPath + "/branches/99";
    ObjectNode branchRef =
        new OntologyRecordRef(task, "branches", actualBranchPath).toJson();
    branchRef.put("path", missingBranchPath);
    ((ObjectNode) raw.at(coveragePath)).putArray("branchRefs").add(branchRef);

    schemaPreflight(prepared, raw);

    OntologyUseValidationReport report = validate(prepared, raw);
    OntologyRecordRef coverageRef = new OntologyRecordRef(task, "algorithmCoverage", coveragePath);

    assertThat(report.structureValid()).isTrue();
    assertThat(report.validReferences())
        .extracting(OntologyRecordRef::path)
        .contains(callPath, queryPath)
        .doesNotContain(coveragePath);
    assertThat(report.snapshot().orElseThrow().validReferences())
        .extracting(OntologyRecordRef::path)
        .contains(callPath, queryPath)
        .doesNotContain(coveragePath);
    assertThat(report.toJson().path("isolatedRecords"))
        .anySatisfy(
            value -> {
              assertThat(value.path("taskRef").asText()).isEqualTo(coverageRef.taskRef());
              assertThat(value.path("category").asText()).isEqualTo(coverageRef.category());
              assertThat(value.path("path").asText()).isEqualTo(coverageRef.path());
            });
    assertThat(report.issues())
        .anySatisfy(issue -> assertThat(issue.targetRef()).contains("/branchRefs/0"));
  }

  @Test
  void computationSnapshotDiagnosticsCarryProgramProofsWithoutRawSourceOrPriorDuplication() {
    PreparedOntologyUseRequest prepared = OntologyUseP06Fixture.computationPrepared();
    ObjectNode raw = OntologyUseP06Fixture.validResponse(prepared);

    schemaPreflight(prepared, raw);

    OntologyUseValidationReport report = validate(prepared, raw);
    ObjectNode reportJson = report.toJson();
    ObjectNode snapshotDiagnostics = report.snapshot().orElseThrow().diagnostics();

    assertThat(snapshotDiagnostics.path("diagnostics"))
        .isEqualTo(reportJson.path("diagnostics"));
    assertThat(snapshotDiagnostics.path("algorithmCoverage"))
        .isEqualTo(reportJson.path("algorithmCoverage"));
    assertThat(snapshotDiagnostics.path("callPairs")).isEqualTo(reportJson.path("callPairs"));
    assertThat(snapshotDiagnostics.path("isolatedRecords"))
        .isEqualTo(reportJson.path("isolatedRecords"));

    String diagnostics = snapshotDiagnostics.toString();
    assertThat(diagnostics).doesNotContain(raw.toString());
    for (JsonNode body : prepared.packet().input().path("bodyStore")) {
      String text = body.path("text").asText();
      if (!text.isBlank()) assertThat(diagnostics).doesNotContain(text);
    }
    for (JsonNode prior : prepared.packet().input().path("taskPrerequisites")) {
      assertThat(diagnostics).doesNotContain(prior.path("response").toString());
      assertThat(diagnostics).doesNotContain(prior.path("diagnostics").toString());
    }
  }

  @Test
  void archivedB132TwoIndependentCallsSurviveBadElseCitationAndCoverageStaysUnresolved() {
    JsonNode archive = readArchive();
    PreparedOntologyUseRequest prepared = OntologyUseP06Fixture.computationPrepared();
    ObjectNode raw = OntologyUseP06Fixture.validResponse(prepared);
    String b132Body = OntologyUseP06Fixture.archivedSource(archive, "B132");
    String b383Body = OntologyUseP06Fixture.archivedSource(archive, "B383");
    String b406Body = OntologyUseP06Fixture.archivedSource(archive, "B406");
    String methodKey = candidateForSourceBody(prepared, "methodCandidates", b132Body);
    String b132SourceRef =
        prepared.packet().input().path("methodCandidates").path(methodKey).path("sourceRef").asText();
    ObjectNode method = (ObjectNode) raw.path("methodResults").path(methodKey);
    ObjectNode firstCall = (ObjectNode) method.path("calls").path(0);
    ObjectNode secondCall = firstCall.deepCopy();
    String firstQuery = candidateForSourceBody(prepared, "queryCandidates", b383Body);
    String secondQuery = candidateForSourceBody(prepared, "queryCandidates", b406Body);
    ((ObjectNode) raw.path("queryResults").path(firstQuery))
        .putArray("evidence")
        .add(archivedEvidence(prepared, OntologyUseP06Fixture.archivedSource(archive, "B383")));
    ((ObjectNode) raw.path("queryResults").path(secondQuery))
        .putArray("evidence")
        .add(archivedEvidence(prepared, OntologyUseP06Fixture.archivedSource(archive, "B406")));
    String firstCallee =
        calleeForActualMapper(
            prepared, b132SourceRef, "getLinkBillDetailMaterialSum");
    String secondCallee =
        calleeForActualMapper(
            prepared, b132SourceRef, "getBatchBillDetailMaterialSum");
    firstCall.putArray("calleeCandidates").add(firstCallee);
    configureArchivedCall(
        firstCall,
        prepared,
        b132SourceRef,
        archive.path("methodResults").path("B132").path("arguments").path(0).path("exactQuote").asText(),
        firstQuery,
        firstCallee,
        List.of("linkStr"));
    configureArchivedCall(
        secondCall,
        prepared,
        b132SourceRef,
        archive.path("methodResults").path("B132").path("arguments").path(1).path("exactQuote").asText(),
        secondQuery,
        secondCallee,
        List.of("linkStr", "linkType", "depotHead.getType()"));
    secondCall.putArray("calleeCandidates").add(secondCallee);
    method.withArray("calls").add(secondCall);
    ObjectNode branch = (ObjectNode) method.path("branches").path(0);
    branch
        .putArray("evidence")
        .add(actualEvidence(prepared, b132SourceRef, "else citation crosses removed span"));
    ObjectNode modelCoverage = method.with("algorithmCoverage");
    modelCoverage.put("declaredCoverage", "COMPLETE");
    modelCoverage
        .putArray("branchRefs")
        .add(
            new OntologyRecordRef(
                    prepared.packet().task().taskRef(),
                    "branches",
                    "/methodResults/"
                        + OntologyUseP06Fixture.pointerToken(methodKey)
                        + "/branches/0")
                .toJson());

    schemaPreflight(prepared, raw);

    OntologyUseValidationReport report = validate(prepared, raw);
    String methodPath = "/methodResults/" + OntologyUseP06Fixture.pointerToken(methodKey);
    String firstCallPath = methodPath + "/calls/0";
    String secondCallPath = methodPath + "/calls/1";
    String firstQueryPath = "/queryResults/" + OntologyUseP06Fixture.pointerToken(firstQuery);
    String secondQueryPath = "/queryResults/" + OntologyUseP06Fixture.pointerToken(secondQuery);
    String badBranchPath = methodPath + "/branches/0";
    String coveragePath = "/methodResults/" + OntologyUseP06Fixture.pointerToken(methodKey) + "/algorithmCoverage";
    String siblingMethodKey = secondKey(raw.path("methodResults"), methodKey);
    String siblingBranchPath =
        "/methodResults/"
            + OntologyUseP06Fixture.pointerToken(siblingMethodKey)
            + "/branches/0";

    assertThat(archive.path("archive").path("rawResponseObjectSha256").asText())
        .isEqualTo("0396efab9e6b98a80416e859220512cef6101d151c0a7c7635caa007eae4e1e8");
    assertThat(OntologyUseP06Fixture.archivedSource(archive, "B132"))
        .isEqualTo(archive.path("sourceFiles").path("B132").path("text").asText());
    assertThat(OntologyUseP06Fixture.archivedSourceSha256(archive, "B132")).isNotBlank();
    assertThat(report.response().orElseThrow().toJson().at(methodPath).path("calls")).hasSize(2);
    assertThat(report.response().orElseThrow().toJson().at(coveragePath).path("declaredCoverage").asText())
        .isEqualTo("COMPLETE");
    assertThat(report.validReferences())
        .extracting(OntologyRecordRef::path)
        .contains(firstCallPath, secondCallPath, firstQueryPath, secondQueryPath)
        .contains(siblingBranchPath)
        .doesNotContain(badBranchPath, coveragePath);
    JsonNode programCoverage = programCoverage(report.toJson(), methodKey);
    assertThat(programCoverage).isNotNull();
    assertThat(programCoverage.path("methodKey").asText()).isEqualTo(methodKey);
    assertThat(programCoverage.path("coverageBasis").asText())
        .isIn("NO_CHILD_INDEX", "PARTIAL_INDEX");
    assertThat(programCoverage.path("coverageVerified").asText()).isEqualTo("NOT_VERIFIED");
    assertThat(callPairPaths(report.toJson().path("callPairs")))
        .contains(firstCallPath, secondCallPath);
    assertThat(report.issues()).anySatisfy(issue -> assertThat(issue.targetRef()).contains("branches"));
  }

  @Test
  void unresolvedObservationAndCallRemainReviewableWithoutSemanticAcceptance() {
    PreparedOntologyUseRequest local = OntologyUseP06Fixture.localPrepared();
    ObjectNode localRaw = OntologyUseP06Fixture.validResponse(local);
    String selection = OntologyUseP06Fixture.selectionKeys(local.packet().input()).get(0);
    ObjectNode observation = (ObjectNode) localRaw.path("sourceObservations").path(selection);
    observation.put("state", "UNRESOLVED");
    observation.withArray("gaps").add("runtime source meaning requires review");
    schemaPreflight(local, localRaw);
    OntologyUseValidationReport localReport = validate(local, localRaw);

    PreparedOntologyUseRequest computation = OntologyUseP06Fixture.computationPrepared();
    ObjectNode computationRaw = OntologyUseP06Fixture.validResponse(computation);
    String methodKey = computationRaw.path("methodResults").fieldNames().next();
    ObjectNode call = (ObjectNode) computationRaw.path("methodResults").path(methodKey).path("calls").path(0);
    call.put("state", "UNRESOLVED").put("callKind", "UNRESOLVED");
    call.withArray("gaps").add("physical invocation identity requires review");
    schemaPreflight(computation, computationRaw);
    OntologyUseValidationReport computationReport = validate(computation, computationRaw);

    assertThat(localReport.structureValid()).isTrue();
    assertThat(localReport.validReferences()).extracting(OntologyRecordRef::path).contains(
        "/sourceObservations/" + OntologyUseP06Fixture.pointerToken(selection));
    assertThat(localReport.response().orElseThrow().toJson().at(
            "/sourceObservations/" + OntologyUseP06Fixture.pointerToken(selection)).path("state").asText())
        .isEqualTo("UNRESOLVED");
    assertThat(computationReport.structureValid()).isTrue();
    assertThat(computationReport.validReferences()).extracting(OntologyRecordRef::path).contains(
        "/methodResults/" + OntologyUseP06Fixture.pointerToken(methodKey) + "/calls/0");
    assertThat(computationReport.response().orElseThrow().toJson().at(
            "/methodResults/" + OntologyUseP06Fixture.pointerToken(methodKey) + "/calls/0")
            .path("callKind").asText())
        .isEqualTo("UNRESOLVED");
  }

  @Test
  void unresolvedComputationCallWithoutGapIsNotAdmitted() {
    PreparedOntologyUseRequest prepared = OntologyUseP06Fixture.computationPrepared();
    ObjectNode raw = OntologyUseP06Fixture.validResponse(prepared);
    String methodKey = raw.path("methodResults").fieldNames().next();
    String callPath =
        "/methodResults/"
            + OntologyUseP06Fixture.pointerToken(methodKey)
            + "/calls/0";
    ObjectNode call =
        (ObjectNode) raw.path("methodResults").path(methodKey).path("calls").path(0);
    call.put("state", "UNRESOLVED").put("callKind", "UNRESOLVED");
    call.withArray("gaps").removeAll();

    schemaPreflight(prepared, raw);
    OntologyUseValidationReport report = validate(prepared, raw);

    assertThat(report.structureValid()).isTrue();
    assertThat(report.response()).isPresent();
    assertThat(report.snapshot()).isPresent();
    assertThat(report.validReferences()).extracting(OntologyRecordRef::path).doesNotContain(callPath);
    assertThat(report.contractComplete()).isFalse();
    assertThat(report.issues())
        .anySatisfy(issue -> assertThat(issue.targetRef()).contains(callPath));
  }

  @Test
  void localValueStageOverwriteUsesNumericArrayOrder() {
    PreparedOntologyUseRequest prepared = OntologyUseP06Fixture.localPrepared();
    ObjectNode base = localResponseWithElevenValueStages(prepared);
    assertValidLocalValueStageBase(prepared, base);

    ObjectNode forward = base.deepCopy();
    String forwardStagePath = localValueStagePath(2);
    setLocalOverwrittenBy(forward, 2, localValueStageRef(prepared, 10));
    schemaPreflight(prepared, forward);
    OntologyUseValidationReport forwardReport = validate(prepared, forward);
    assertThat(forwardReport.validReferences()).contains(localValueStageRef(prepared, 2));
    assertThat(forwardReport.issues())
        .noneMatch(
            issue ->
                "ONTOLOGY_VALUE_STAGE_OVERWRITE_INVALID".equals(issue.code())
                    && (issue.targetRef().equals(forwardStagePath + "/overwrittenBy")
                        || issue.targetRef().equals(forwardStagePath)));
    assertRetainsPartialUnresolvedLocalBoundary(forwardReport, forward, 2);

    ObjectNode reverse = base.deepCopy();
    String reverseStagePath = localValueStagePath(10);
    setLocalOverwrittenBy(reverse, 10, localValueStageRef(prepared, 2));
    schemaPreflight(prepared, reverse);
    OntologyUseValidationReport reverseReport = validate(prepared, reverse);
    assertThat(reverseReport.validReferences()).doesNotContain(localValueStageRef(prepared, 10));
    assertThat(reverseReport.issues())
        .anySatisfy(
            issue -> {
              assertThat(issue.code()).isEqualTo("ONTOLOGY_VALUE_STAGE_OVERWRITE_INVALID");
              assertThat(issue.targetRef()).isEqualTo(reverseStagePath + "/overwrittenBy");
            });
    assertRetainsPartialUnresolvedLocalBoundary(reverseReport, reverse, 10);
  }

  @Test
  void localMeasureAndMetricFormulasEnforceArityAndIsolateInvalidMeasureDependencies() {
    PreparedOntologyUseRequest legacy = OntologyUseP06Fixture.localPrepared();
    PreparedOntologyUseRequest prepared = withFirstLayerV2(legacy);
    ObjectNode raw = localResponseWithElevenValueStages(prepared);
    String task = prepared.packet().task().taskRef();
    ArrayNode measures = raw.path("ontology").withArray("measures");
    ObjectNode unaryMeasure = (ObjectNode) measures.get(0);
    ObjectNode measureBinding = (ObjectNode) unaryMeasure.path("sourceBinding").path("value");
    unaryMeasure.set("expression", formula("DIVIDE", bindingOperand(measureBinding)));

    ObjectNode binaryMeasure = localMeasure(prepared);
    ((ObjectNode) binaryMeasure.path("valueSummary"))
        .withArray("stageRefs")
        .removeAll()
        .add(
            new OntologyRecordRef(task, "valueStages", "/ontology/measures/1/valueStages/0")
                .toJson());
    ObjectNode binaryBinding = (ObjectNode) binaryMeasure.path("sourceBinding").path("value");
    binaryMeasure.set(
        "expression",
        formula("DIVIDE", bindingOperand(binaryBinding), literalOperand("2")));
    measures.add(binaryMeasure);

    ObjectNode metricDisposition =
        (ObjectNode) raw.path("categoryDisposition").path("metrics");
    metricDisposition.put("state", "PROVIDED").put("reason", "P06 formula fixture");
    ArrayNode metrics = raw.path("ontology").withArray("metrics");
    metrics.add(localMetric(prepared, formula("DIVIDE", literalOperand("2"))));
    metrics.add(
        localMetric(prepared, formula("DIVIDE", literalOperand("2"), literalOperand("1"))));
    metrics.add(localMetric(prepared, formula("IDENTITY", measureOperand(task, 0))));
    metrics.add(localMetric(prepared, formula("IDENTITY", measureOperand(task, 1))));

    schemaPreflight(prepared, raw);

    OntologyUseValidationReport report = validate(prepared, raw);
    List<OntologyRecordRef> valid = report.validReferences();
    OntologyRecordRef unaryMeasureRef =
        new OntologyRecordRef(task, "measures", "/ontology/measures/0");
    OntologyRecordRef binaryMeasureRef =
        new OntologyRecordRef(task, "measures", "/ontology/measures/1");
    OntologyRecordRef unaryMetricRef =
        new OntologyRecordRef(task, "metrics", "/ontology/metrics/0");
    OntologyRecordRef binaryMetricRef =
        new OntologyRecordRef(task, "metrics", "/ontology/metrics/1");
    OntologyRecordRef isolatedMeasureMetricRef =
        new OntologyRecordRef(task, "metrics", "/ontology/metrics/2");
    OntologyRecordRef validMeasureMetricRef =
        new OntologyRecordRef(task, "metrics", "/ontology/metrics/3");

    assertThat(report.structureValid()).isTrue();
    assertThat(valid)
        .contains(binaryMeasureRef, binaryMetricRef, validMeasureMetricRef)
        .doesNotContain(unaryMeasureRef, unaryMetricRef, isolatedMeasureMetricRef);
    assertThat(report.issues())
        .anySatisfy(
            issue ->
                assertThat(issue.code()).isEqualTo("ONTOLOGY_FORMULA_ARITY_INVALID"));
    assertThat(validate(legacy, raw).validReferences()).contains(unaryMeasureRef, unaryMetricRef);
  }

  @Test
  void computationTransformFormulasEnforceArityAndPropagateInvalidTransformDependencies() {
    PreparedOntologyUseRequest prepared = withFirstLayerV2(OntologyUseP06Fixture.computationPrepared());
    ObjectNode raw = OntologyUseP06Fixture.validResponse(prepared);
    String task = prepared.packet().task().taskRef();
    String firstMethod = raw.path("methodResults").fieldNames().next();
    String secondMethod = secondKey(raw.path("methodResults"), firstMethod);
    ArrayNode firstTransforms =
        ((ObjectNode) raw.path("methodResults").path(firstMethod)).withArray("transforms");
    ArrayNode secondTransforms =
        ((ObjectNode) raw.path("methodResults").path(secondMethod)).withArray("transforms");
    ObjectNode unaryTransform = (ObjectNode) firstTransforms.get(0);
    ObjectNode unaryBinding = (ObjectNode) unaryTransform.path("inputs").path(0);
    unaryTransform.set("expression", formula("DIVIDE", bindingOperand(unaryBinding)));
    ObjectNode binaryTransform = unaryTransform.deepCopy();
    ObjectNode secondUnaryBinding = (ObjectNode) binaryTransform.path("inputs").path(1);
    binaryTransform.set(
        "expression",
        formula(
            "DIVIDE",
            bindingOperand(unaryBinding),
            bindingOperand(secondUnaryBinding)));
    firstTransforms.add(binaryTransform);

    ObjectNode dependentTransform = (ObjectNode) secondTransforms.get(0);
    dependentTransform.set(
        "expression",
        formula(
            "IDENTITY",
            transformOperand(
                task,
                "/methodResults/"
                    + OntologyUseP06Fixture.pointerToken(firstMethod)
                    + "/transforms/0")));
    ObjectNode independentTransform = dependentTransform.deepCopy();
    ObjectNode independentFirstBinding =
        (ObjectNode) independentTransform.path("inputs").path(0);
    ObjectNode independentSecondBinding =
        (ObjectNode) independentTransform.path("inputs").path(1);
    independentTransform.set(
        "expression",
        formula(
            "DIVIDE",
            bindingOperand(independentFirstBinding),
            bindingOperand(independentSecondBinding)));
    secondTransforms.add(independentTransform);

    schemaPreflight(prepared, raw);

    OntologyUseValidationReport report = validate(prepared, raw);
    OntologyRecordRef unaryRef =
        new OntologyRecordRef(
            task,
            "transforms",
            "/methodResults/" + OntologyUseP06Fixture.pointerToken(firstMethod) + "/transforms/0");
    OntologyRecordRef binaryRef =
        new OntologyRecordRef(
            task,
            "transforms",
            "/methodResults/" + OntologyUseP06Fixture.pointerToken(firstMethod) + "/transforms/1");
    OntologyRecordRef dependentRef =
        new OntologyRecordRef(
            task,
            "transforms",
            "/methodResults/" + OntologyUseP06Fixture.pointerToken(secondMethod) + "/transforms/0");
    OntologyRecordRef independentRef =
        new OntologyRecordRef(
            task,
            "transforms",
            "/methodResults/" + OntologyUseP06Fixture.pointerToken(secondMethod) + "/transforms/1");

    assertThat(report.structureValid()).isTrue();
    assertThat(report.validReferences())
        .contains(binaryRef, independentRef)
        .doesNotContain(unaryRef, dependentRef);
    assertThat(report.validReferences())
        .anySatisfy(reference -> assertThat(reference.category()).isEqualTo("calls"))
        .anySatisfy(reference -> assertThat(reference.category()).isEqualTo("queryResults"));
  }

  @Test
  void localValueStageAndSummaryChecksAreReachedForRegisteredMeasureChildren() {
    PreparedOntologyUseRequest prepared = OntologyUseP06Fixture.localPrepared();
    ObjectNode validBase = localResponseWithElevenValueStages(prepared);
    assertValidLocalValueStageBase(prepared, validBase);

    ObjectNode contextInvalid = validBase.deepCopy();
    ObjectNode stage = localValueStage(contextInvalid, 2);
    stage.set("executionContext", localExecutionContext(prepared, "P06 mismatched context"));
    schemaPreflight(prepared, contextInvalid);
    OntologyUseValidationReport contextReport = validate(prepared, contextInvalid);
    assertThat(contextReport.validReferences()).doesNotContain(localValueStageRef(prepared, 2));
    assertThat(contextReport.issues())
        .anySatisfy(
            issue -> {
              assertThat(issue.code()).isEqualTo("ONTOLOGY_VALUE_STAGE_CONTEXT_INVALID");
              assertThat(issue.targetRef()).isEqualTo(localValueStagePath(2) + "/executionContext");
            });
    assertThat(contextReport.response().orElseThrow().toJson()).isEqualTo(contextInvalid);

    ObjectNode summaryInvalid = validBase.deepCopy();
    ArrayNode measures = ((ObjectNode) summaryInvalid.path("ontology")).withArray("measures");
    ObjectNode secondMeasure = localMeasure(prepared);
    measures.add(secondMeasure);
    OntologyRecordRef secondStageRef =
        new OntologyRecordRef(
            prepared.packet().task().taskRef(),
            "valueStages",
            "/ontology/measures/1/valueStages/0");
    ((ObjectNode) secondMeasure.path("valueSummary"))
        .withArray("stageRefs")
        .removeAll()
        .add(secondStageRef.toJson());

    ObjectNode summary = (ObjectNode) measures.path(0).path("valueSummary");
    String summaryPath = "/ontology/measures/0/valueSummary";
    summary.put("state", "COMPLETE");
    summary.withArray("stageRefs").removeAll().add(secondStageRef.toJson());
    schemaPreflight(prepared, summaryInvalid);
    OntologyUseValidationReport summaryReport = validate(prepared, summaryInvalid);
    assertThat(summaryReport.structureValid()).isTrue();
    assertThat(summaryReport.response()).isPresent();
    assertThat(summaryReport.validReferences())
        .contains(
            new OntologyRecordRef(
                prepared.packet().task().taskRef(), "measures", "/ontology/measures/1"),
            secondStageRef,
            new OntologyRecordRef(
                prepared.packet().task().taskRef(),
                "valueSummaries",
                "/ontology/measures/1/valueSummary"));
    assertThat(summaryReport.validReferences()).doesNotContain(localValueSummaryRef(prepared));
    assertThat(summaryReport.issues()).isNotEmpty();
    assertThat(summaryReport.issues().get(0).code())
        .isEqualTo("ONTOLOGY_VALUE_SUMMARY_STAGE_INVALID");
    assertThat(summaryReport.issues().get(0).targetRef()).isEqualTo(summaryPath + "/stageRefs");
    assertThat(summaryReport.response().orElseThrow().toJson()).isEqualTo(summaryInvalid);

    ObjectNode completeWithoutStages = validBase.deepCopy();
    ObjectNode firstSummary =
        (ObjectNode)
            completeWithoutStages.path("ontology").path("measures").path(0).path("valueSummary");
    firstSummary.put("state", "COMPLETE").withArray("stageRefs").removeAll();
    schemaPreflight(prepared, completeWithoutStages);
    OntologyUseValidationReport completeReport = validate(prepared, completeWithoutStages);
    assertThat(completeReport.validReferences()).doesNotContain(localValueSummaryRef(prepared));
    assertThat(completeReport.issues())
        .anySatisfy(
            issue -> {
              assertThat(issue.code()).isEqualTo("ONTOLOGY_VALUE_SUMMARY_COMPLETE_INVALID");
              assertThat(issue.targetRef()).isEqualTo(summaryPath + "/state");
            });
  }

  @Test
  void localValueStageOverwriteRejectsMismatchedBindingOnLaterStage() {
    PreparedOntologyUseRequest prepared = OntologyUseP06Fixture.localPrepared();
    ObjectNode raw = localResponseWithElevenValueStages(prepared);
    assertValidLocalValueStageBase(prepared, raw);
    localValueStage(raw, 10).with("binding").put("expression", "different-binding");
    setLocalOverwrittenBy(raw, 2, localValueStageRef(prepared, 10));

    schemaPreflight(prepared, raw);
    OntologyUseValidationReport report = validate(prepared, raw);
    assertThat(report.validReferences()).doesNotContain(localValueStageRef(prepared, 2));
    assertThat(report.issues())
        .anySatisfy(
            issue -> {
              assertThat(issue.code()).isEqualTo("ONTOLOGY_VALUE_STAGE_OVERWRITE_INVALID");
              assertThat(issue.targetRef())
                  .isEqualTo(localValueStagePath(2) + "/overwrittenBy");
            });
    assertThat(report.response().orElseThrow().toJson()).isEqualTo(raw);
  }

  private static OntologyUseValidationReport validate(
      PreparedOntologyUseRequest prepared, ObjectNode response) {
    return VALIDATOR.validate(prepared, ImmutableBytes.copyOf(response.toString().getBytes(StandardCharsets.UTF_8)));
  }

  private static OntologyUseValidationReport validate(
      PreparedOntologyUseRequest prepared, String response) {
    return VALIDATOR.validate(prepared, ImmutableBytes.copyOf(response.getBytes(StandardCharsets.UTF_8)));
  }

  private static void schemaPreflight(
      PreparedOntologyUseRequest prepared, ObjectNode response) {
    assertThatCode(() -> OntologyUseResponse.parse(bytes(response), prepared.schema()))
        .doesNotThrowAnyException();
  }

  private static void assertDiagnosticsDoNotDuplicateRawOrPriors(
      OntologyUseValidationReport report,
      ObjectNode raw,
      PreparedOntologyUseRequest prepared) {
    String diagnostics = report.toJson().path("diagnostics").toString();
    assertThat(diagnostics).doesNotContain(raw.toString());
    for (JsonNode prior : prepared.packet().input().path("taskPrerequisites")) {
      assertThat(diagnostics).doesNotContain(prior.path("response").toString());
      assertThat(diagnostics).doesNotContain(prior.path("diagnostics").toString());
    }
  }

  private static ObjectNode resolvedRef(String ref) {
    return J.objectNode().put("state", "RESOLVED").put("ref", ref).putNull("reason");
  }

  private static ObjectNode resolvedRecordRef(
      PreparedOntologyUseRequest prepared, String category, String path) {
    return resolvedRef(
        new OntologyRecordRef(prepared.packet().task().taskRef(), category, path).toJson());
  }

  private static ObjectNode resolvedRef(JsonNode ref) {
    ObjectNode result = J.objectNode().put("state", "RESOLVED");
    result.set("ref", ref.deepCopy());
    result.putNull("reason");
    return result;
  }

  private static ObjectNode knownValue(String value) {
    return J.objectNode().put("state", "KNOWN").put("value", value).putNull("reason");
  }

  private static ObjectNode knownValue(JsonNode value) {
    ObjectNode result = J.objectNode().put("state", "KNOWN");
    result.set("value", value.deepCopy());
    result.putNull("reason");
    return result;
  }

  private static ObjectNode unknownValue(String reason) {
    return J.objectNode().put("state", "UNKNOWN").putNull("value").put("reason", reason);
  }

  private static ObjectNode notApplicableRef(String reason) {
    return J.objectNode().put("state", "NOT_APPLICABLE").putNull("ref").put("reason", reason);
  }

  private static ObjectNode knownBoolean(boolean value) {
    return J.objectNode().put("state", "KNOWN").put("value", value).putNull("reason");
  }

  private static ObjectNode localResponseWithElevenValueStages(
      PreparedOntologyUseRequest prepared) {
    ObjectNode response = OntologyUseP06Fixture.validResponse(prepared);
    ObjectNode ontology = (ObjectNode) response.path("ontology");
    ontology.withArray("measures").add(localMeasure(prepared));
    ((ObjectNode) response.path("categoryDisposition").path("measures"))
        .put("state", "PROVIDED")
        .put("reason", "P06 LOCAL mechanical fixture");
    ArrayNode stages = localStages(response);
    ObjectNode template = (ObjectNode) stages.get(0);
    for (int index = stages.size(); index < 11; index++) {
      ObjectNode stage = template.deepCopy();
      stage.withArray("overwrittenBy").removeAll();
      stages.add(stage);
    }
    return response;
  }

  private static ObjectNode localMeasure(PreparedOntologyUseRequest prepared) {
    String task = prepared.packet().task().taskRef();
    String sourceRef = OntologyUseP06Fixture.firstSourceRef(prepared);
    ObjectNode binding = localBinding(prepared, "P06 LOCAL value scope");
    ObjectNode result =
        J.objectNode()
            .put("nature", "ANALYSIS_PROPOSAL")
            .put("businessMeaning", "P06 LOCAL mechanical value")
            .put("quantityKind", "PHYSICAL_QUANTITY");
    result.putArray("conditions");
    result
        .putArray("evidence")
        .add(
            actualEvidence(
                prepared, sourceRef, OntologyUseP06Fixture.firstSourceBody(prepared)));
    result.putArray("limitations").add("value-stage dominance remains unresolved");
    result.set(
        "ownerEntityRef",
        new OntologyRecordRef(task, "entities", "/ontology/entities/0").toJson());
    result.set("family", knownValue("UI_CURRENT"));
    result.set("role", unknownValue("LOCAL role is not asserted"));
    result.set("sourceQueryRef", notApplicableRef("LOCAL has no query reference"));
    result.set("callRef", notApplicableRef("LOCAL has no call reference"));
    result.put("callState", "NOT_APPLICABLE");
    result.set("sourceBinding", knownValue(binding));
    result.set("expression", localFormula(binding));
    result.putArray("filters");
    result.putArray("joins");
    result.set("distinct", knownBoolean(false));
    result.set("grain", unknownValue("LOCAL grain is not asserted"));
    result.set("timeScope", unknownValue("LOCAL time scope is not asserted"));
    result.set("unit", unknownValue("LOCAL unit is not asserted"));
    result.putArray("conversions");
    result.set("nullPolicy", unknownValue("LOCAL null policy is not asserted"));
    result.set("default", knownValue("0"));
    result.set("rounding", unknownValue("LOCAL rounding is not asserted"));
    result.set("postProcessing", unknownValue("LOCAL post-processing is not asserted"));
    result.putArray("valueStages").add(localValueStage(prepared, binding));
    result.set(
        "valueSummary",
        localValueSummary(
            prepared,
            new OntologyRecordRef(task, "valueStages", "/ontology/measures/0/valueStages/0")));
    result.set("observationExit", unknownValue("LOCAL observation exit is not asserted"));
    result.putArray("gaps").add("guard and overwrite dominance require review");
    return result;
  }

  private static ObjectNode localValueStage(
      PreparedOntologyUseRequest prepared, ObjectNode binding) {
    String sourceRef = OntologyUseP06Fixture.firstSourceRef(prepared);
    ObjectNode result = J.objectNode();
    result.set("binding", binding.deepCopy());
    result.set("executionContext", binding.path("context").deepCopy());
    result.put("stage", "INITIALIZE");
    result.set("guard", unresolvedGuard());
    result.set("assignment", localFormula(binding));
    result.putArray("overwrittenBy");
    result.set("observationExit", unknownValue("LOCAL stage exit is not asserted"));
    result
        .putArray("evidence")
        .add(
            actualEvidence(
                prepared, sourceRef, OntologyUseP06Fixture.firstSourceBody(prepared)));
    result.putArray("gaps").add("guard and overwrite dominance require review");
    return result;
  }

  private static ObjectNode localValueSummary(
      PreparedOntologyUseRequest prepared, OntologyRecordRef stageRef) {
    ObjectNode result = J.objectNode().put("state", "PARTIAL");
    result.putArray("stageRefs").add(stageRef.toJson());
    result.put("summary", "P06 LOCAL mechanical value-stage fixture");
    result.putArray("gaps").add("full value algorithm remains unverified");
    result.putArray("runtimeUnknowns").add("runtime ordering remains outside this fixture");
    return result;
  }

  private static ObjectNode localBinding(
      PreparedOntologyUseRequest prepared, String scopeExpression) {
    ObjectNode result = J.objectNode().put("kind", "LITERAL").put("expression", "0");
    result.set("context", localExecutionContext(prepared, scopeExpression));
    return result;
  }

  private static ObjectNode localExecutionContext(
      PreparedOntologyUseRequest prepared, String scopeExpression) {
    return J.objectNode()
        .put("sourceRef", OntologyUseP06Fixture.firstSourceRef(prepared))
        .put("scopeExpression", scopeExpression);
  }

  private static ObjectNode localFormula(ObjectNode binding) {
    ObjectNode result = J.objectNode().put("operator", "IDENTITY");
    result
        .putArray("operands")
        .add(J.objectNode().put("kind", "BINDING").set("binding", binding.deepCopy()));
    result.set("sourceExpression", knownValue("value"));
    result.put("explanation", "P06 LOCAL mechanical formula");
    return result;
  }

  private static ObjectNode formula(String operator, ObjectNode... operands) {
    ObjectNode result = J.objectNode().put("operator", operator);
    ArrayNode values = result.putArray("operands");
    for (ObjectNode operand : operands) values.add(operand.deepCopy());
    result.set("sourceExpression", knownValue(operator));
    result.put("explanation", "P06 direct formula arity fixture");
    return result;
  }

  private static ObjectNode bindingOperand(JsonNode binding) {
    ObjectNode result = J.objectNode().put("kind", "BINDING");
    result.set("binding", binding.deepCopy());
    return result;
  }

  private static ObjectNode literalOperand(String expression) {
    return J.objectNode().put("kind", "LITERAL").put("expression", expression);
  }

  private static ObjectNode measureOperand(String task, int index) {
    ObjectNode result = J.objectNode().put("kind", "MEASURE");
    result.set(
        "ref",
        new OntologyRecordRef(task, "measures", "/ontology/measures/" + index).toJson());
    return result;
  }

  private static ObjectNode transformOperand(String task, String path) {
    ObjectNode result = J.objectNode().put("kind", "TRANSFORM");
    result.set("ref", new OntologyRecordRef(task, "transforms", path).toJson());
    return result;
  }

  private static ObjectNode localMetric(
      PreparedOntologyUseRequest prepared, ObjectNode formula) {
    ObjectNode result =
        J.objectNode()
            .put("nature", "ANALYSIS_PROPOSAL")
            .put("businessQuestion", "P06 local formula arity")
            .put("definitionState", "ANALYSIS_PROPOSAL")
            .put("scope", "one selected local fixture");
    result.putArray("conditions");
    result
        .putArray("evidence")
        .add(
            actualEvidence(
                prepared,
                OntologyUseP06Fixture.firstSourceRef(prepared),
                OntologyUseP06Fixture.firstSourceBody(prepared)));
    result.putArray("limitations");
    result.set("formula", formula);
    result.putArray("dimensionRefs");
    result.set("timeScope", unknownValue("P06 local time scope is not asserted"));
    result.set("grain", unknownValue("P06 local grain is not asserted"));
    result.set("unit", unknownValue("P06 local unit is not asserted"));
    result.set("boundaries", unknownBoundaries());
    result.putArray("gaps");
    return result;
  }

  private static ObjectNode unknownBoundaries() {
    ObjectNode result = J.objectNode();
    for (String rule :
        List.of(
            "zeroDenominator",
            "nullValue",
            "negativeDifference",
            "excessOverBaseline",
            "rounding",
            "incomparableUnits")) {
      result.set(
          rule,
          J.objectNode()
              .put("state", "UNKNOWN")
              .putNull("handling")
              .put("reason", "P06 boundary is not established"));
      result.with(rule).putArray("evidence");
    }
    return result;
  }

  private static PreparedOntologyUseRequest withFirstLayerV2(PreparedOntologyUseRequest request) {
    return new PreparedOntologyUseRequest(
        request.packet(), request.request(), request.fingerprint(), request.schema(),
        request.measurements(), request.executionIdentity(), OntologyRequestFactory.FIRST_LAYER_VALIDATION_V2);
  }

  private static ArrayNode localStages(ObjectNode response) {
    return ((ObjectNode) response.path("ontology").path("measures").path(0))
        .withArray("valueStages");
  }

  private static ObjectNode localValueStage(ObjectNode response, int index) {
    return (ObjectNode) localStages(response).get(index);
  }

  private static void setLocalOverwrittenBy(
      ObjectNode response, int stageIndex, OntologyRecordRef target) {
    localValueStage(response, stageIndex)
        .withArray("overwrittenBy")
        .removeAll()
        .add(target.toJson());
  }

  private static void assertValidLocalValueStageBase(
      PreparedOntologyUseRequest prepared, ObjectNode response) {
    schemaPreflight(prepared, response);
    OntologyUseValidationReport report = validate(prepared, response);
    assertThat(report.response()).isPresent();
    assertThat(report.validReferences())
        .contains(
            new OntologyRecordRef(
                prepared.packet().task().taskRef(), "measures", "/ontology/measures/0"),
            localValueStageRef(prepared, 0),
            localValueSummaryRef(prepared));
    assertRetainsPartialUnresolvedLocalBoundary(report, response, 0);
  }

  private static void assertRetainsPartialUnresolvedLocalBoundary(
      OntologyUseValidationReport report, ObjectNode response, int stageIndex) {
    assertThat(report.response().orElseThrow().toJson()).isEqualTo(response);
    assertThat(response.at("/ontology/measures/0/valueSummary/state").asText())
        .isEqualTo("PARTIAL");
    assertThat(response.at(localValueStagePath(stageIndex) + "/guard/state").asText())
        .isEqualTo("UNRESOLVED");
  }

  private static OntologyRecordRef localValueStageRef(
      PreparedOntologyUseRequest prepared, int stageIndex) {
    return new OntologyRecordRef(
        prepared.packet().task().taskRef(), "valueStages", localValueStagePath(stageIndex));
  }

  private static OntologyRecordRef localValueSummaryRef(
      PreparedOntologyUseRequest prepared) {
    return new OntologyRecordRef(
        prepared.packet().task().taskRef(),
        "valueSummaries",
        "/ontology/measures/0/valueSummary");
  }

  private static String localValueStagePath(int stageIndex) {
    return "/ontology/measures/0/valueStages/" + stageIndex;
  }

  private static void configureArchivedCall(
      ObjectNode call,
      PreparedOntologyUseRequest prepared,
      String methodSourceRef,
      String expression,
      String queryKey,
      String calleeKey,
      List<String> actualExpressions) {
    call.put("state", "UNRESOLVED");
    call.set("expression", knownValue(expression));
    call.put("callKind", "DIRECT_MAPPER");
    call.set("resolvedCallee", resolvedRef(calleeKey));
    call.set("receiver", knownReceiver(methodSourceRef));
    call.set(
        "queryRef",
        resolvedRecordRef(
            prepared,
            "queryResults",
            "/queryResults/" + OntologyUseP06Fixture.pointerToken(queryKey)));
    call.putArray("arguments");
    for (String actual : actualExpressions) {
      call.withArray("arguments").add(archivedArgument(prepared, methodSourceRef, expression, actual));
    }
    call.putArray("evidence").add(archivedEvidence(prepared, expression));
  }

  private static ObjectNode archivedArgument(
      PreparedOntologyUseRequest prepared,
      String methodSourceRef,
      String quote,
      String actualExpression) {
    ObjectNode result = J.objectNode();
    result.set("formal", knownValue(actualExpression));
    result.put("actualExpression", actualExpression);
    result.set(
        "scope",
        J.objectNode()
            .put("sourceRef", methodSourceRef)
            .put("scopeExpression", "B132 method"));
    result.set("guard", unresolvedGuard());
    result.putArray("evidence").add(archivedEvidence(prepared, quote));
    result.putArray("gaps").add("B132 invocation remains VALID_FOR_REVIEW");
    return result;
  }

  private static ObjectNode unresolvedGuard() {
    ObjectNode result = J.objectNode().put("state", "UNRESOLVED");
    result.putArray("conditions");
    return result.put("reason", "fixture call guard remains unresolved");
  }

  private static ObjectNode knownReceiver(String sourceRef) {
    ObjectNode binding =
        J.objectNode()
            .put("kind", "OBJECT_FIELD")
            .put("expression", "depotItemMapperEx");
    binding.set("context", J.objectNode().put("sourceRef", sourceRef).put("scopeExpression", "B132 method"));
    ObjectNode result = J.objectNode().put("state", "KNOWN");
    result.set("value", binding);
    result.putNull("reason");
    return result;
  }

  private static ObjectNode actualEvidence(PreparedOntologyUseRequest prepared, String quote) {
    return actualEvidence(prepared, OntologyUseP06Fixture.firstSourceRef(prepared), quote);
  }

  private static ObjectNode actualEvidence(
      PreparedOntologyUseRequest prepared, String sourceRef, String quote) {
    return J.objectNode()
        .put("sourceRef", sourceRef)
        .put("quote", quote)
        .put("contextBefore", "")
        .put("contextAfter", "");
  }

  private static ObjectNode archivedEvidence(PreparedOntologyUseRequest prepared, String quote) {
    return J.objectNode()
        .put("sourceRef", OntologyUseP06Fixture.sourceRefForQuote(prepared, quote))
        .put("quote", quote)
        .put("contextBefore", "")
        .put("contextAfter", "");
  }

  private static String candidateForSourceBody(
      PreparedOntologyUseRequest prepared, String candidateField, String expectedBody) {
    List<String> matches = new ArrayList<>();
    JsonNode candidates = prepared.packet().input().path(candidateField);
    candidates.fields()
        .forEachRemaining(
            entry -> {
              String sourceRef = entry.getValue().path("sourceRef").asText();
              if (!sourceRef.isBlank()
                  && expectedBody.equals(
                      OntologyUseP06Fixture.bodyForSourceRef(prepared, sourceRef))) {
                matches.add(entry.getKey());
              }
            });
    assertThat(matches)
        .as("one %s candidate for the archived source body", candidateField)
        .hasSize(1);
    return matches.get(0);
  }

  private static String calleeForActualMapper(
      PreparedOntologyUseRequest prepared, String callerSourceRef, String mapperMethodName) {
    List<String> matches = new ArrayList<>();
    JsonNode candidates = prepared.packet().input().path("calleeCandidates");
    candidates.fields()
        .forEachRemaining(
            entry -> {
              JsonNode candidate = entry.getValue();
              if (!callerSourceRef.equals(candidate.path("fromUnitRef").asText())) return;
              String targetRef = candidate.path("toUnitRef").asText();
              if (!targetRef.isBlank()
                  && OntologyUseP06Fixture.bodyForSourceRef(prepared, targetRef)
                      .contains(mapperMethodName)) {
                matches.add(entry.getKey());
              }
            });
    assertThat(matches)
        .as("one callee candidate for the actual mapper declaration %s", mapperMethodName)
        .hasSize(1);
    return matches.get(0);
  }

  private static List<String> fieldNames(JsonNode object) {
    List<String> result = new ArrayList<>();
    object.fieldNames().forEachRemaining(result::add);
    return result;
  }

  private static List<Integer> occurrences(String body, String quote) {
    List<Integer> result = new ArrayList<>();
    for (int start = body.indexOf(quote); start >= 0; start = body.indexOf(quote, start + 1)) {
      result.add(start);
    }
    return result;
  }

  private static int occurrenceInsideOneProjectionSegment(
      PreparedOntologyUseRequest prepared, List<Integer> occurrences, String quote) {
    for (int occurrence : occurrences) {
      if (containsOneProjectionSegment(prepared, occurrence, quote.length())) return occurrence;
    }
    throw new AssertionError("P06 projection fixture has no retained occurrence: " + quote);
  }

  private static int occurrenceOutsideOneProjectionSegment(
      PreparedOntologyUseRequest prepared, List<Integer> occurrences, String quote) {
    for (int occurrence : occurrences) {
      if (!containsOneProjectionSegment(prepared, occurrence, quote.length())) return occurrence;
    }
    throw new AssertionError("P06 projection fixture has no cross-seam occurrence: " + quote);
  }

  private static boolean containsOneProjectionSegment(
      PreparedOntologyUseRequest prepared, int occurrence, int length) {
    int matchingSegments = 0;
    for (JsonNode segment : prepared.packet().sourceMap().path("projectionSegments")) {
      int start = segment.path("projectedStartOffsetUtf16").asInt(-1);
      int end = start + segment.path("lengthUtf16").asInt(-1);
      if (start <= occurrence && occurrence + length <= end) matchingSegments++;
    }
    return matchingSegments == 1;
  }

  private static ProjectionGap firstPhysicalProjectionGap(PreparedOntologyUseRequest prepared) {
    String bodyRef = bodyRefForSourceRef(prepared, OntologyUseP06Fixture.firstSourceRef(prepared));
    List<JsonNode> segments = orderedProjectionSegments(prepared.packet().sourceMap(), bodyRef);
    for (int index = 1; index < segments.size(); index++) {
      JsonNode previous = segments.get(index - 1);
      JsonNode current = segments.get(index);
      int previousSourceEnd =
          previous.path("sourceStartOffsetUtf16").asInt(-1) + previous.path("lengthUtf16").asInt(-1);
      int currentSourceStart = current.path("sourceStartOffsetUtf16").asInt(-1);
      if (!previous.path("path").asText().equals(current.path("path").asText())
          || !previous.path("sha256").asText().equals(current.path("sha256").asText())) continue;
      if (currentSourceStart <= previousSourceEnd) continue;
      int previousProjectedEnd =
          previous.path("projectedStartOffsetUtf16").asInt(-1) + previous.path("lengthUtf16").asInt(-1);
      assertThat(current.path("projectedStartOffsetUtf16").asInt(-1)).isEqualTo(previousProjectedEnd);
      return new ProjectionGap(previous, current);
    }
    throw new AssertionError("P06 fixture has no adjacent projected segments with a physical gap");
  }

  private static List<JsonNode> orderedProjectionSegments(ObjectNode sourceMap, String bodyRef) {
    List<JsonNode> segments = new ArrayList<>();
    for (JsonNode segment : sourceMap.path("projectionSegments")) {
      if (bodyRef.equals(segment.path("bodyRef").asText())) segments.add(segment);
    }
    segments.sort(Comparator.comparingInt(value -> value.path("projectedStartOffsetUtf16").asInt(-1)));
    return segments;
  }

  private static JsonNode projectionSegmentContaining(
      PreparedOntologyUseRequest prepared, int start, int length) {
    String bodyRef = bodyRefForSourceRef(prepared, OntologyUseP06Fixture.firstSourceRef(prepared));
    for (JsonNode segment : orderedProjectionSegments(prepared.packet().sourceMap(), bodyRef)) {
      int segmentStart = segment.path("projectedStartOffsetUtf16").asInt(-1);
      int segmentEnd = segmentStart + segment.path("lengthUtf16").asInt(-1);
      if (segmentStart <= start && start + length <= segmentEnd) return segment;
    }
    throw new AssertionError("P06 fixture has no containing projection segment");
  }

  private static String bodyRefForSourceRef(PreparedOntologyUseRequest prepared, String sourceRef) {
    for (JsonNode unit : prepared.packet().input().path("sourceUnits")) {
      if (sourceRef.equals(unit.path("unitRef").asText())) return unit.path("bodyRef").asText();
    }
    throw new AssertionError("P06 source ref has no body ref: " + sourceRef);
  }

  private static String originalBody(PreparedOntologyUseRequest prepared, String bodyRef) {
    for (JsonNode body : prepared.packet().sourceMap().path("originalBodies")) {
      if (bodyRef.equals(body.path("bodyRef").asText())) return body.path("text").asText();
    }
    throw new AssertionError("P06 source map has no original body: " + bodyRef);
  }

  private static void assertProjectionSegmentMapsToOriginal(
      PreparedOntologyUseRequest prepared, JsonNode segment) {
    String bodyRef = segment.path("bodyRef").asText();
    String projected = OntologyUseP06Fixture.bodyForSourceRef(prepared, OntologyUseP06Fixture.firstSourceRef(prepared));
    String source = originalBody(prepared, bodyRef);
    int projectedStart = segment.path("projectedStartOffsetUtf16").asInt(-1);
    int sourceStart = segment.path("sourceStartOffsetUtf16").asInt(-1);
    int length = segment.path("lengthUtf16").asInt(-1);
    assertUtf16Boundary(projected, projectedStart);
    assertUtf16Boundary(projected, projectedStart + length);
    assertUtf16Boundary(source, sourceStart);
    assertUtf16Boundary(source, sourceStart + length);
    assertThat(projected.substring(projectedStart, projectedStart + length))
        .isEqualTo(source.substring(sourceStart, sourceStart + length));
  }

  private static String uniquePrefix(String body, int start, int end) {
    for (int length = end - start; length > 0; length--) {
      String candidate = body.substring(start, start + length);
      if (!candidate.isBlank() && occurrences(body, candidate).size() == 1) return candidate;
    }
    throw new AssertionError("P06 fixture has no unique quote prefix");
  }

  private static String uniqueSuffix(String body, int start, int end) {
    for (int candidateStart = start; candidateStart < end; candidateStart++) {
      String candidate = body.substring(candidateStart, end);
      if (!candidate.isBlank() && occurrences(body, candidate).size() == 1) return candidate;
    }
    throw new AssertionError("P06 fixture has no unique quote suffix");
  }

  private static MarkedProjection insertGapMarker(
      PreparedOntologyUseRequest prepared, ProjectionGap gap, String marker) {
    ObjectNode sourceSet = prepared.packet().input();
    ObjectNode sourceMap = prepared.packet().sourceMap();
    String bodyRef = gap.first().path("bodyRef").asText();
    ObjectNode body = null;
    for (JsonNode candidate : sourceSet.path("bodyStore")) {
      if (candidate instanceof ObjectNode object && bodyRef.equals(object.path("bodyRef").asText())) {
        body = object;
        break;
      }
    }
    if (body == null) throw new AssertionError("P06 source set has no body: " + bodyRef);
    int insertion = gap.second().path("projectedStartOffsetUtf16").asInt(-1);
    String original = body.path("text").asText();
    body.put("text", original.substring(0, insertion) + marker + original.substring(insertion));
    for (JsonNode segment : sourceMap.path("projectionSegments")) {
      if (!bodyRef.equals(segment.path("bodyRef").asText())) continue;
      int start = segment.path("projectedStartOffsetUtf16").asInt(-1);
      if (start >= insertion && segment instanceof ObjectNode object) {
        object.put("projectedStartOffsetUtf16", start + marker.length());
      }
    }
    return new MarkedProjection(sourceSet, sourceMap);
  }

  private static String bodyForSourceSet(ObjectNode sourceSet, String bodyRef) {
    for (JsonNode body : sourceSet.path("bodyStore")) {
      if (bodyRef.equals(body.path("bodyRef").asText())) return body.path("text").asText();
    }
    throw new AssertionError("source set has no body: " + bodyRef);
  }

  private static NeutralSourceAlignedFixture neutralSourceAlignedFixture(String marker) {
    String sourceRef = "neutral.Source#fixture";
    String bodyRef = "body-neutral-source";
    String path = "src/main/java/neutral/NeutralSource.java";
    String a = "A_HEAD\r\nA_SUFFIX";
    String omitted = "X_OMITTED\r\n";
    String b = "B_PREFIX\r\nB😀_PREFIX\r\nANCHOR_B_ONLY\r\nB_TAIL";
    String physicalBody = a + omitted + b;
    String projectedBody = a + marker + b;
    String sha256 = sha256(physicalBody);

    ObjectNode sourceSet = J.objectNode();
    sourceSet
        .putArray("bodies")
        .addObject()
        .put("bodyRef", bodyRef)
        .put("path", path)
        .put("sha256", sha256)
        .put("text", projectedBody);
    sourceSet
        .putArray("sourceUnits")
        .addObject()
        .put("unitRef", sourceRef)
        .put("bodyRef", bodyRef)
        .put("path", path)
        .put("sha256", sha256);

    ObjectNode sourceMap = J.objectNode();
    sourceMap
        .putArray("originalBodies")
        .addObject()
        .put("bodyRef", bodyRef)
        .put("path", path)
        .put("sha256", sha256)
        .put("text", physicalBody);
    ArrayNode segments = sourceMap.putArray("projectionSegments");
    addNeutralProjectionSegment(segments, bodyRef, path, sha256, 0, 0, a.length());
    addNeutralProjectionSegment(
        segments,
        bodyRef,
        path,
        sha256,
        a.length() + omitted.length(),
        a.length() + marker.length(),
        b.length());

    return new NeutralSourceAlignedFixture(
        sourceSet,
        sourceMap,
        sourceRef,
        bodyRef,
        path,
        sha256,
        a,
        omitted,
        b,
        marker,
        physicalBody,
        projectedBody);
  }

  private static void addNeutralProjectionSegment(
      ArrayNode segments,
      String bodyRef,
      String path,
      String sha256,
      int sourceStart,
      int projectedStart,
      int length) {
    segments
        .addObject()
        .put("bodyRef", bodyRef)
        .put("path", path)
        .put("sha256", sha256)
        .put("sourceStartOffsetUtf16", sourceStart)
        .put("projectedStartOffsetUtf16", projectedStart)
        .put("lengthUtf16", length);
  }

  private static void assertNeutralSourceAlignedFixture(NeutralSourceAlignedFixture fixture) {
    assertThat(fixture.a()).contains("\r\n");
    assertThat(fixture.b()).contains("\r\n", "😀");
    assertThat("😀".length()).isEqualTo(2);
    assertThat(fixture.omitted().length()).isPositive();
    assertThat(fixture.sourceSet().path("sourceUnits")).hasSize(1);
    assertThat(fixture.sourceSet().path("bodies")).hasSize(1);
    assertThat(fixture.sourceSet().path("sourceUnits").path(0).path("unitRef").asText())
        .isEqualTo(fixture.sourceRef());
    assertThat(fixture.sourceSet().path("sourceUnits").path(0).path("bodyRef").asText())
        .isEqualTo(fixture.bodyRef());
    assertThat(fixture.sourceSet().path("bodies").path(0).path("text").asText())
        .isEqualTo(fixture.projectedBody());
    assertThat(fixture.sourceMap().path("originalBodies").path(0).path("text").asText())
        .isEqualTo(fixture.physicalBody());

    ArrayNode segments = (ArrayNode) fixture.sourceMap().path("projectionSegments");
    assertThat(segments).hasSize(2);
    JsonNode first = segments.path(0);
    JsonNode second = segments.path(1);
    assertNeutralProjectionSegment(fixture, first, 0, 0, fixture.a().length(), fixture.a());
    assertNeutralProjectionSegment(
        fixture,
        second,
        fixture.a().length() + fixture.omitted().length(),
        fixture.a().length() + fixture.marker().length(),
        fixture.b().length(),
        fixture.b());
    assertThat(fixture.physicalBody().substring(fixture.a().length(),
        fixture.a().length() + fixture.omitted().length()))
        .isEqualTo(fixture.omitted());
    assertThat(second.path("sourceStartOffsetUtf16").asInt())
        .isGreaterThan(first.path("sourceStartOffsetUtf16").asInt()
            + first.path("lengthUtf16").asInt());
  }

  private static void assertNeutralProjectionSegment(
      NeutralSourceAlignedFixture fixture,
      JsonNode segment,
      int sourceStart,
      int projectedStart,
      int length,
      String expectedText) {
    assertThat(segment.path("bodyRef").asText()).isEqualTo(fixture.bodyRef());
    assertThat(segment.path("path").asText()).isEqualTo(fixture.path());
    assertThat(segment.path("sha256").asText()).isEqualTo(fixture.sha256());
    assertThat(segment.path("sourceStartOffsetUtf16").asInt()).isEqualTo(sourceStart);
    assertThat(segment.path("projectedStartOffsetUtf16").asInt()).isEqualTo(projectedStart);
    assertThat(segment.path("lengthUtf16").asInt()).isEqualTo(length);
    assertUtf16Boundary(fixture.physicalBody(), sourceStart);
    assertUtf16Boundary(fixture.physicalBody(), sourceStart + length);
    assertUtf16Boundary(fixture.projectedBody(), projectedStart);
    assertUtf16Boundary(fixture.projectedBody(), projectedStart + length);
    assertThat(
            fixture.projectedBody().substring(projectedStart, projectedStart + length))
        .isEqualTo(expectedText);
    assertThat(fixture.physicalBody().substring(sourceStart, sourceStart + length))
        .isEqualTo(expectedText);
  }

  private static boolean projectionContainsRange(
      ObjectNode sourceMap, String bodyRef, int start, int end) {
    for (JsonNode segment : sourceMap.path("projectionSegments")) {
      if (!bodyRef.equals(segment.path("bodyRef").asText())) continue;
      int segmentStart = segment.path("projectedStartOffsetUtf16").asInt(-1);
      int segmentEnd = segmentStart + segment.path("lengthUtf16").asInt(-1);
      if (segmentStart < end && start < segmentEnd) return true;
    }
    return false;
  }

  private static String sha256(String value) {
    try {
      byte[] digest =
          MessageDigest.getInstance("SHA-256")
              .digest(value.getBytes(StandardCharsets.UTF_8));
      StringBuilder result = new StringBuilder(digest.length * 2);
      for (byte current : digest) {
        result.append(String.format("%02x", current & 0xff));
      }
      return result.toString();
    } catch (NoSuchAlgorithmException exception) {
      throw new AssertionError("JVM has no SHA-256 implementation", exception);
    }
  }

  private static ObjectNode evidenceTree(
      String sourceRef, String quote, String contextBefore, String contextAfter) {
    ObjectNode candidate = J.objectNode();
    candidate
        .putArray("evidence")
        .add(
            J.objectNode()
                .put("sourceRef", sourceRef)
                .put("quote", quote)
                .put("contextBefore", contextBefore)
                .put("contextAfter", contextAfter));
    return candidate;
  }

  private static void assertUtf16Boundary(String text, int offset) {
    assertThat(offset).isBetween(0, text.length());
    if (offset <= 0 || offset >= text.length()) return;
    assertThat(Character.isHighSurrogate(text.charAt(offset - 1))
            && Character.isLowSurrogate(text.charAt(offset)))
        .as("P06 UTF-16 range must not split an emoji surrogate pair")
        .isFalse();
  }

  private record ProjectionGap(JsonNode first, JsonNode second) {}

  private record MarkedProjection(ObjectNode sourceSet, ObjectNode sourceMap) {}

  private record NeutralSourceAlignedFixture(
      ObjectNode sourceSet,
      ObjectNode sourceMap,
      String sourceRef,
      String bodyRef,
      String path,
      String sha256,
      String a,
      String omitted,
      String b,
      String marker,
      String physicalBody,
      String projectedBody) {}

  private static JsonNode programCoverage(JsonNode report, String methodKey) {
    for (JsonNode value : report.path("algorithmCoverage")) {
      if (methodKey.equals(value.path("methodKey").asText())) return value;
    }
    return null;
  }

  private static List<String> callPairPaths(JsonNode callPairs) {
    List<String> result = new ArrayList<>();
    for (JsonNode pair : callPairs) result.add(pair.path("callRef").path("path").asText());
    return result;
  }

  private static ImmutableBytes bytes(ObjectNode value) {
    return ImmutableBytes.copyOf(value.toString().getBytes(StandardCharsets.UTF_8));
  }

  private static String secondKey(JsonNode object, String first) {
    var fields = object.fieldNames();
    while (fields.hasNext()) {
      String candidate = fields.next();
      if (!candidate.equals(first)) return candidate;
    }
    throw new AssertionError("P06 fixture requires two sibling keys");
  }

  private static JsonNode readArchive() {
    try (java.io.InputStream stream =
        OntologyUseRecordValidationP06Test.class.getResourceAsStream(
            "/evidence-ontology/p06/b132-c-shared-regression.json")) {
      if (stream == null) throw new java.io.IOException("missing P06 archive fixture");
      return new com.fasterxml.jackson.databind.ObjectMapper().readTree(stream);
    } catch (java.io.IOException exception) {
      throw new AssertionError("cannot read durable P06 archive fixture", exception);
    }
  }
}
