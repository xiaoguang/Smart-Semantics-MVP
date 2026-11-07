package org.sourceanalysis.app.analysis.knowledge;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HexFormat;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.sourceanalysis.app.analysis.inventory.VerifiedSourceTextDocument;
import org.sourceanalysis.app.analysis.inventory.VerifiedSourceTextSet;
import org.sourceanalysis.app.artifact.ArtifactControls;
import org.sourceanalysis.app.artifact.ArtifactId;
import org.sourceanalysis.app.artifact.ArtifactPolicyRegistryReference;
import org.sourceanalysis.app.artifact.ArtifactReference;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;
import org.sourceanalysis.app.artifact.ImmutableBytes;
import org.sourceanalysis.app.artifact.Sha256Digest;

/** S1 contract tests for the finite, typed reviewed-supplement consumer. */
class OntologyReviewedSupplementTest {

  private static final ObjectMapper JSON = new ObjectMapper();
  private static final CanonicalJsonCodec CANONICAL = new CanonicalJsonCodec();
  private static final String SUPPLEMENT =
      "org.sourceanalysis.app.analysis.knowledge.OntologyReviewedSupplement";
  private static final String RESOURCE_ROOT = "/refinement-v1/";
  private static final String SOURCE_PATH = "src/history/SourceWitnessFixture.java";
  private static final String SOURCE_BODY_REF = "history-source-body";
  private static final String SOURCE_SLICE_BODY_REF = "history-source-method-slice";
  private static final String SOURCE_UNIT_REF = "history-source-unit";
  private static final String SOURCE_BLOCK_REF = "history-source-full";
  private static final String SOURCE_TASK_REF = "history-source-task";
  private static final String READING_TASK_KEY = "supplement-reviewed-reading";
  private static final String CORRECTION_TASK_KEY = "supplement-reviewed-patch";
  private static final long RAW_RETENTION_LIMIT = 8L * 1_048_576L;

  @Test
  void validSameBasisSupplementAddsOneRecordAndPreservesOldRecordsAndRelations() throws Exception {
    Fixture fixture = fixture("valid");
    ObjectNode supplement = supplementWire(fixture, List.of(addMeasure(fixture)));

    Object supplementValue = verify(supplement, fixture);
    OntologyRefinementInput.EffectiveCatalog result = apply(supplementValue, fixture.baseline());
    ObjectNode resultWire = result.toJson();

    assertThat(record(resultWire, "measures", "supplement.measure").path("name").asText())
        .isEqualTo("补充数量");
    assertThat(resultWire.path("relations"))
        .isEqualTo(fixture.baseline().toJson().path("relations"));
    assertOldRecordsRemainByteEqual(fixture.baseline().toJson(), resultWire);
    assertThat(resultWire.path("decisions").findValuesAsText("decisionId"))
        .contains("supplement-add-measure");
    assertThat(resultWire.path("rawArtifacts"))
        .anySatisfy(
            raw -> assertThat(raw.path("taskRef").asText()).isEqualTo(READING_TASK_KEY));
  }

  @Test
  void reviewedSupplementRetainsCatalogV2ProjectionAndRejectsUnknownProjectionKey()
      throws Exception {
    Fixture v1 = fixture("catalog-v1-reviewed-supplement");
    ObjectNode v1Supplement = supplementWire(v1, List.of(addMeasure(v1)));
    Object v1Verified = verify(v1Supplement, v1);
    assertThat(v1Verified).isNotNull();
    ObjectNode v1Result = apply(v1Verified, v1.baseline()).toJson();
    assertThat(record(v1Result, "measures", "supplement.measure").path("name").asText())
        .isEqualTo("补充数量");

    Fixture seed = fixture("catalog-v2-reviewed-supplement");
    String seedTaskRef = seed.input().scope().taskRefs().get(0);
    OntologyRefinementInput versionedInput =
        OntologyRefinementInput.withPublishedStageV2(
            seed.input(), List.of(seedTaskRef), List.of(), List.of());
    ObjectNode generatedProjection =
        (ObjectNode)
            OntologyRefinementOverlay.apply(versionedInput, List.of())
                .toJson()
                .path("projectionData");
    assertThat(generatedProjection.path("taskDispositions").get(0).path("taskRef").asText())
        .isEqualTo(seedTaskRef);
    assertThat(generatedProjection.path("taskDispositions").get(0).path("answerState").asText())
        .isEqualTo("NOT_IN_STAGE");
    assertThat(generatedProjection.path("taskDispositions").get(0).has("publishedStatus"))
        .isFalse();

    ObjectNode v2BaselineWire = seed.baseline().toJson();
    v2BaselineWire.put(
        "schemaVersion", OntologyRefinementInput.EffectiveCatalog.VERSION_V2);
    v2BaselineWire.set("projectionData", generatedProjection.deepCopy());
    OntologyRefinementInput.EffectiveCatalog v2Baseline =
        new OntologyRefinementInput.EffectiveCatalog(v2BaselineWire);
    Fixture v2 =
        new Fixture(versionedInput, v2Baseline, seed.source(), seed.reading(), seed.name());
    ObjectNode reviewedMeasure = addMeasure(v2);
    ObjectNode v2Supplement = supplementWire(v2, List.of(reviewedMeasure));

    Object v2Verified = verify(v2Supplement, v2);
    assertThat(v2Verified).isNotNull();
    ObjectNode baselineWire = v2.baseline().toJson();
    ObjectNode baselineProjection = (ObjectNode) baselineWire.path("projectionData");
    ObjectNode resultWire = apply(v2Verified, v2.baseline()).toJson();

    assertThat(resultWire.path("schemaVersion"))
        .isEqualTo(baselineWire.path("schemaVersion"));
    ObjectNode resultProjection = (ObjectNode) resultWire.path("projectionData");
    for (String field : List.of("candidateRecords", "unadoptedRecords", "taskDispositions")) {
      assertThat(resultProjection.path(field)).isEqualTo(baselineProjection.path(field));
    }
    assertAcceptedDecision(resultWire, reviewedMeasure);
    ObjectNode acceptedMeasure = record(resultWire, "measures", "supplement.measure");
    assertThat(acceptedMeasure.path("sourceFacets"))
        .isEqualTo(reviewedMeasure.path("after").path("sourceFacets"));
    assertThat(acceptedMeasure.path("sourceFacets").findValuesAsText("sourceReviewState"))
        .containsOnly("SOURCE_REVIEWED");
    assertOldRecordsRemainByteEqual(v2.baseline().toJson(), resultWire);
    assertExistingRelationsRemainByteEqual(v2.baseline().toJson(), resultWire);

    assertThat(resultProjection.path("supplementReviewReceipt"))
        .isEqualTo(v2Supplement.path("receipt"));
    assertThat(resultProjection.path("supplementEvidenceIndex"))
        .isEqualTo(v2Supplement.path("verifiedSourceReceipts"));
    assertThat(resultProjection.path("supplementRelationBindings"))
        .isEqualTo(v2Supplement.path("relationBindings"));
    assertThat(resultProjection.path("supplementBusinessScopes"))
        .isEqualTo(v2Supplement.path("businessScopes"));
    assertThat(resultProjection.path("supplementDecisionLineage"))
        .isEqualTo(v2Supplement.path("decisions"));
    assertThat(resultProjection.path("supplementReadings"))
        .isEqualTo(v2Supplement.path("readings"));
    assertThat(resultProjection.path("supplementRejectedDecisions")).hasSize(0);
    assertThat(resultProjection.path("supplementRefinementMappings")).hasSize(0);
    List<String> projectionFields =
        new ArrayList<>(
            List.of(
                "candidateRecords",
                "unadoptedRecords",
                "taskDispositions",
                "supplementReviewReceipt",
                "supplementEvidenceIndex",
                "supplementRelationBindings",
                "supplementBusinessScopes",
                "supplementDecisionLineage",
                "supplementReadings",
                "supplementRejectedDecisions",
                "supplementRefinementMappings"));
    if (resultProjection.has("supplementOverlayCounts")) {
      projectionFields.add("supplementOverlayCounts");
    }
    assertThat(resultProjection.fieldNames()).toIterable()
        .containsExactlyInAnyOrderElementsOf(projectionFields);

    ObjectNode unknownProjectionKey = v2.baseline().toJson();
    ((ObjectNode) unknownProjectionKey.path("projectionData"))
        .putObject("unknownProjectionKey");
    try {
      OntologyRefinementInput.EffectiveCatalog.reopen(unknownProjectionKey);
      throw new AssertionError("catalog-v2 accepted an unknown projection key");
    } catch (IllegalArgumentException expected) {
      assertThat(expected).hasMessageContaining("projection");
    }
  }

  @Test
  void aud04ReviewedLinksAddAdoptsRelationAndPreservesLineage() throws Exception {
    Fixture fixture = reviewedLinksFixture("aud04-reviewed-links-add");
    ObjectNode linkDecision = addReviewedLink(fixture, "supplement.reviewed-link", "object-item");
    ObjectNode objectDecision =
        addObject(fixture, "supplement.independent-object", "/response/objects/0");
    ObjectNode supplement = supplementWire(fixture, List.of(linkDecision, objectDecision));

    assertThat(objectDecision.path("readingRecordPath").asText())
        .isEqualTo("/response/objects/0");
    assertThat(objectDecision.path("reviewBefore"))
        .isEqualTo(fixture.reading().reading().toJson().at("/response/objects/0"));
    assertThat(linkDecision.path("readingRecordPath").asText()).isEqualTo("/response/links/0");
    assertThat(linkDecision.path("reviewBefore"))
        .isEqualTo(fixture.reading().reading().toJson().at("/response/links/0"));

    Object verifiedSupplement = verify(supplement, fixture);
    assertThat(verifiedSupplement).isNotNull();

    ObjectNode resultWire = apply(verifiedSupplement, fixture.baseline()).toJson();
    ObjectNode relation = record(resultWire, "relations", "supplement.reviewed-link");
    assertThat(relation.path("from").asText()).isEqualTo("object-document");
    assertThat(relation.path("to").asText()).isEqualTo("object-item");
    assertThat(record(resultWire, "objects", "supplement.independent-object"))
        .isEqualTo(objectDecision.path("after"));
    assertThat(resultWire.has("links")).isFalse();
    assertOldRecordsRemainByteEqual(fixture.baseline().toJson(), resultWire);
    assertExistingRelationsRemainByteEqual(fixture.baseline().toJson(), resultWire);

    ObjectNode accepted = decision(resultWire, "supplement-add-reviewed-link");
    assertThat(accepted.path("targetKind").asText()).isEqualTo("links");
    assertThat(accepted.path("readingRecordPath").asText()).isEqualTo("/response/links/0");
    assertThat(accepted.path("reviewBefore"))
        .isEqualTo(fixture.reading().modelRecord());

    ObjectNode mapping = refinementMapping(resultWire, "supplement-add-reviewed-link");
    assertThat(mapping.path("decisionId").asText()).isEqualTo("supplement-add-reviewed-link");
    assertThat(mapping.path("originalResponsePath").asText()).isEqualTo("/response/links/0");
    assertThat(mapping.path("targetKind").asText()).isEqualTo("relations");
    assertThat(mapping.path("targetKey").asText()).isEqualTo("supplement.reviewed-link");
    assertThat(mapping.path("originalPreimageSha256").asText())
        .isEqualTo(canonicalSha256(fixture.reading().modelRecord()));
  }

  @Test
  void aud04UnsupportedStandalonePropertyAddIsolatedPerDecision() throws Exception {
    Fixture fixture = fixture("aud04-unsupported-standalone-property");
    String propertyKey = "supplement.unsupported-standalone-property";
    ObjectNode propertyAfter = recordTemplate(propertyKey, "独立审定属性", "PROPERTY");
    propertyAfter
        .put("ownerRef", "object-document")
        .put("meaning", "仅作为来源审定属性保留，不进入当前有效目录");
    ObjectNode propertyDecision =
        addDecision(
            fixture,
            "supplement-add-unsupported-standalone-property",
            "properties",
            propertyKey,
            propertyAfter,
            "来源审定属性待有效目录类别支持");
    propertyDecision.putNull("reviewBefore").putNull("readingRecordPath");
    ObjectNode objectDecision =
        addObject(fixture, "supplement.independent-object", "/response/objects/0");
    ObjectNode supplement = supplementWire(fixture, List.of(propertyDecision, objectDecision));

    assertThat(propertyAfter.path("kind").asText()).isEqualTo("PROPERTY");
    assertThat(propertyAfter.path("ownerRef").asText()).isEqualTo("object-document");
    assertThat(propertyAfter.path("sourceFacets").get(0).path("sourceReviewState").asText())
        .isEqualTo("SOURCE_REVIEWED");
    assertThat(propertyAfter.path("sourceFacets").get(0).path("basisRefs").get(0).asText())
        .isEqualTo("supplement-source-relation");
    assertThat(propertyDecision.path("reviewBefore").isNull()).isTrue();
    assertThat(propertyDecision.path("readingRecordPath").isNull()).isTrue();
    assertThat(objectDecision.path("readingRecordPath").asText())
        .isEqualTo("/response/objects/0");
    assertThat(objectDecision.path("reviewBefore"))
        .isEqualTo(fixture.reading().reading().toJson().at("/response/objects/0"));

    Object verifiedSupplement = verify(supplement, fixture);
    assertThat(verifiedSupplement).isNotNull();

    ObjectNode resultWire = apply(verifiedSupplement, fixture.baseline()).toJson();
    assertThat(resultWire.has("properties")).isFalse();
    assertThat(resultWire.path("decisions").findValuesAsText("decisionId"))
        .doesNotContain(propertyDecision.path("decisionId").asText());
    assertThat(record(resultWire, "objects", "supplement.independent-object"))
        .isEqualTo(objectDecision.path("after"));

    ObjectNode rejected =
        rejectedDecision(resultWire, propertyDecision.path("decisionId").asText());
    assertThat(
            resultWire
                .path("projectionData")
                .path("supplementRejectedDecisions")
                .findValuesAsText("decisionId"))
        .containsExactly(propertyDecision.path("decisionId").asText());
    assertThat(rejected.path("reasonCode").asText())
        .isEqualTo("UNREPRESENTABLE_EFFECTIVE_CATEGORY");
    assertThat(rejected.path("decision")).isEqualTo(propertyDecision);
    assertThat(rejected.path("decision").path("after")).isEqualTo(propertyAfter);

    ObjectNode isolated =
        isolatedRecord(
            resultWire,
            "supplement-rejected:" + propertyDecision.path("decisionId").asText());
    assertThat(resultWire.path("isolated").findValuesAsText("decisionId"))
        .containsExactly(propertyDecision.path("decisionId").asText());
    assertThat(isolated.path("reasonCode").asText())
        .isEqualTo("UNREPRESENTABLE_EFFECTIVE_CATEGORY");
    assertThat(isolated.path("offendingDecision")).isEqualTo(propertyDecision);
    assertThat(isolated.path("after")).isEqualTo(propertyAfter);
    assertThat(resultWire.path("projectionData").path("supplementReviewReceipt"))
        .isEqualTo(supplement.path("receipt"));
    assertThat(resultWire.path("projectionData").path("supplementDecisionLineage"))
        .isEqualTo(supplement.path("decisions"));
    assertThat(resultWire.path("projectionData").path("supplementReadings"))
        .isEqualTo(supplement.path("readings"));
    assertThat(resultWire.path("rawArtifacts"))
        .anySatisfy(
            raw -> assertThat(raw.path("taskRef").asText()).isEqualTo(READING_TASK_KEY));
    String expectedRaw =
        new String(
            CANONICAL.encodeCanonical(fixture.reading().response()).copyToByteArray(),
            StandardCharsets.UTF_8);
    assertThat(resultWire.path("rawArtifacts").findValuesAsText("rawBytes"))
        .contains(expectedRaw);
    assertOldRecordsRemainByteEqual(fixture.baseline().toJson(), resultWire);
    assertExistingRelationsRemainByteEqual(fixture.baseline().toJson(), resultWire);
  }

  @Test
  void aud04ReviewedLinksAddWithUnknownEndpointIsolatedPerDecision() throws Exception {
    Fixture fixture = reviewedLinksFixture("aud04-reviewed-links-unknown-endpoint");
    ObjectNode badLinkDecision =
        addReviewedLink(fixture, "supplement.bad-reviewed-link", "object-missing");
    ObjectNode objectDecision =
        addObject(fixture, "supplement.independent-object", "/response/objects/0");
    ObjectNode supplement = supplementWire(fixture, List.of(badLinkDecision, objectDecision));

    assertThat(objectDecision.path("readingRecordPath").asText())
        .isEqualTo("/response/objects/0");
    assertThat(objectDecision.path("reviewBefore"))
        .isEqualTo(fixture.reading().reading().toJson().at("/response/objects/0"));
    assertThat(badLinkDecision.path("readingRecordPath").asText())
        .isEqualTo("/response/links/0");
    assertThat(badLinkDecision.path("reviewBefore"))
        .isEqualTo(fixture.reading().reading().toJson().at("/response/links/0"));

    Object verifiedSupplement = verify(supplement, fixture);
    assertThat(verifiedSupplement).isNotNull();

    ObjectNode resultWire = apply(verifiedSupplement, fixture.baseline()).toJson();
    assertThat(record(resultWire, "objects", "supplement.independent-object"))
        .isEqualTo(objectDecision.path("after"));
    assertThat(recordOrNull(resultWire, "relations", "supplement.bad-reviewed-link")).isNull();
    assertThat(resultWire.has("links")).isFalse();
    assertExistingRelationsRemainByteEqual(fixture.baseline().toJson(), resultWire);

    ObjectNode rejected = rejectedDecision(resultWire, "supplement-add-reviewed-link");
    assertThat(rejected.path("reasonCode").asText()).isEqualTo("INVALID_TYPED_EDGE_REFERENCE");
    assertThat(rejected.path("decision")).isEqualTo(badLinkDecision);
    assertThat(rejected.path("decision").path("after"))
        .isEqualTo(badLinkDecision.path("after"));

    ObjectNode isolated =
        isolatedRecord(resultWire, "supplement-rejected:supplement-add-reviewed-link");
    assertThat(isolated.path("reasonCode").asText()).isEqualTo("INVALID_TYPED_EDGE_REFERENCE");
    assertThat(isolated.path("offendingDecision")).isEqualTo(badLinkDecision);
    assertThat(isolated.path("after")).isEqualTo(badLinkDecision.path("after"));
  }

  @Test
  void aud04ReviewedLinksMissingEndpointIsolatedPerDecision() throws Exception {
    Fixture fixture = reviewedLinksFixture("aud04-reviewed-links-missing-endpoint");
    ObjectNode badLinkDecision =
        addReviewedLink(fixture, "supplement.missing-endpoint-link", "object-item");
    ((ObjectNode) badLinkDecision.path("after")).remove("to");
    ObjectNode objectDecision =
        addObject(fixture, "supplement.independent-object", "/response/objects/0");
    ObjectNode supplement = supplementWire(fixture, List.of(badLinkDecision, objectDecision));

    ObjectNode originalLink =
        (ObjectNode) fixture.reading().reading().toJson().at("/response/links/0");
    assertThat(originalLink.path("from").asText()).isEqualTo("object-document");
    assertThat(originalLink.path("to").asText()).isEqualTo("object-item");
    assertThat(badLinkDecision.path("reviewBefore")).isEqualTo(originalLink);
    assertThat(badLinkDecision.path("readingRecordPath").asText())
        .isEqualTo("/response/links/0");
    assertThat(badLinkDecision.path("after").path("from").asText())
        .isEqualTo("object-document");
    assertThat(badLinkDecision.path("after").has("to")).isFalse();
    assertThat(objectDecision.path("reviewBefore"))
        .isEqualTo(fixture.reading().reading().toJson().at("/response/objects/0"));

    Object verifiedSupplement = verify(supplement, fixture);
    assertThat(verifiedSupplement).isNotNull();

    ObjectNode resultWire = apply(verifiedSupplement, fixture.baseline()).toJson();
    assertThat(record(resultWire, "objects", "supplement.independent-object"))
        .isEqualTo(objectDecision.path("after"));
    assertThat(recordOrNull(resultWire, "relations", "supplement.missing-endpoint-link"))
        .isNull();
    assertThat(
            resultWire
                .path("projectionData")
                .path("supplementRefinementMappings")
                .findValuesAsText("decisionId"))
        .doesNotContain("supplement-add-reviewed-link");
    assertThat(resultWire.has("links")).isFalse();
    assertOldRecordsRemainByteEqual(fixture.baseline().toJson(), resultWire);
    assertExistingRelationsRemainByteEqual(fixture.baseline().toJson(), resultWire);

    ObjectNode rejected = rejectedDecision(resultWire, "supplement-add-reviewed-link");
    assertThat(rejected.path("reasonCode").asText()).isEqualTo("INVALID_TYPED_EDGE_REFERENCE");
    assertThat(rejected.path("decision")).isEqualTo(badLinkDecision);
    assertThat(rejected.path("decision").path("after"))
        .isEqualTo(badLinkDecision.path("after"));

    ObjectNode isolated = isolatedRecord(resultWire, "supplement-rejected:supplement-add-reviewed-link");
    assertThat(isolated.path("reasonCode").asText()).isEqualTo("INVALID_TYPED_EDGE_REFERENCE");
    assertThat(isolated.path("offendingDecision")).isEqualTo(badLinkDecision);
    assertThat(isolated.path("after")).isEqualTo(badLinkDecision.path("after"));
  }

  @Test
  void refusesReviewBeforeSourceSliceBasisAndUnknownWireDrift() throws Exception {
    Fixture fixture = fixture("review-boundaries");
    ObjectNode valid = supplementWire(fixture, List.of(addMeasure(fixture)));

    ObjectNode wrongReviewBefore = valid.deepCopy();
    ((ObjectNode) wrongReviewBefore.path("decisions").get(0).path("reviewBefore"))
        .put("name", "changed original model record");
    assertVerifyRejected(wrongReviewBefore, fixture);

    ObjectNode changedSha = valid.deepCopy();
    ((ObjectNode) changedSha.path("verifiedSourceReceipts").get(0))
        .put("sha256", "0".repeat(64));
    assertVerifyRejected(changedSha, fixture);

    ObjectNode changedQuote = valid.deepCopy();
    ((ObjectNode) changedQuote.path("verifiedSourceReceipts").get(0))
        .put("quote", "return \"not-the-frozen-slice\";");
    assertVerifyRejected(changedQuote, fixture);

    ObjectNode changedSourceRef = valid.deepCopy();
    ObjectNode sourceReceipt =
        (ObjectNode) changedSourceRef.path("verifiedSourceReceipts").get(0);
    sourceReceipt.put(
        "sourceRef",
        SOURCE_PATH + "#" + (sourceReceipt.path("startOffsetUtf16").asInt() + 1));
    assertVerifyRejected(changedSourceRef, fixture);

    ObjectNode wrongReadingRecordIndex = valid.deepCopy();
    ((ObjectNode) wrongReadingRecordIndex.path("decisions").get(0))
        .put("readingRecordPath", "/response/objects/1");
    assertVerifyRejected(wrongReadingRecordIndex, fixture);

    ObjectNode wrongReadingRecordCategory = valid.deepCopy();
    ((ObjectNode) wrongReadingRecordCategory.path("decisions").get(0))
        .put("readingRecordPath", "/response/detailLines/0");
    assertVerifyRejected(wrongReadingRecordCategory, fixture);

    ObjectNode changedRawCapture = valid.deepCopy();
    ((ObjectNode) changedRawCapture.path("rawCaptures").get(0).path("capture"))
        .put("actualBytes", 0);
    assertVerifyRejected(changedRawCapture, fixture);

    ObjectNode changedBasis = valid.deepCopy();
    changedBasis.put("sourceBasisKey", "snapshot:" + "9".repeat(64));
    assertVerifyRejected(changedBasis, fixture);

    ObjectNode extraField = valid.deepCopy();
    extraField.put("unexpectedPackageField", true);
    assertVerifyRejected(extraField, fixture);
  }

  @Test
  void requiresNestedAfterSupportToMatchTheSentSourceBlockAndContinuousQuote() throws Exception {
    Fixture fixture = fixture("nested-source-support");
    ObjectNode valid = supplementWire(fixture, List.of(addSupportedObject(fixture)));

    OntologyRefinementInput.EffectiveCatalog result =
        apply(verify(valid, fixture), fixture.baseline());
    assertThat(record(result.toJson(), "objects", "supplement.supported-object").path("key").asText())
        .isEqualTo("supplement.supported-object");

    ObjectNode wrongSourceKey = valid.deepCopy();
    nestedAfterSupport(wrongSourceKey).put("sourceKey", "unregistered-source-menu-key");
    assertVerifyRejected(wrongSourceKey, fixture);

    ObjectNode wrongQuote = valid.deepCopy();
    nestedAfterSupport(wrongQuote).put("quote", "return \"absent-from-history-source\";");
    assertVerifyRejected(wrongQuote, fixture);
  }

  @Test
  void acceptsSupplementWhenActualReadingUsesNonzeroProjectedAndPhysicalOffsets()
      throws Exception {
    String sourceText = new String(sourceBytes(), StandardCharsets.UTF_8);
    int methodStart = sourceText.indexOf("  public String relation() {");
    int methodEnd = sourceText.indexOf("  }\n}", methodStart) + "  }".length();
    assertThat(methodStart).isGreaterThan(0);
    assertThat(methodEnd).isGreaterThan(methodStart);
    int methodLength = methodEnd - methodStart;

    Fixture fixture = fixture("nonzero-source-coordinates", methodStart, methodLength);
    ObjectNode requestInput = sentRequestInput(fixture.reading());
    ObjectNode sentBody = (ObjectNode) requestInput.path("sourceBodies").get(0);
    assertThat(sentBody.path("bodyRef").asText()).isEqualTo(SOURCE_SLICE_BODY_REF);
    assertThat(sentBody.path("originalBodyRef").asText()).isEqualTo(SOURCE_BODY_REF);
    assertThat(sentBody.path("text").asText())
        .isEqualTo(sourceText.substring(methodStart, methodEnd))
        .isNotEqualTo(sourceText)
        .startsWith("  public String relation() {");
    assertThat(sourceText.indexOf(sentBody.path("text").asText())).isEqualTo(methodStart);

    ObjectNode sourceRange =
        (ObjectNode) fixture.reading().sourceMap().path("readingBlocks").get(0).path("sourceRange");
    assertThat(sourceRange.path("projectedStartOffsetUtf16").asInt()).isEqualTo(methodStart);
    assertThat(sourceRange.path("sourceStartOffsetUtf16").asInt()).isEqualTo(methodStart);
    assertThat(sourceRange.path("lengthUtf16").asInt()).isEqualTo(methodLength);

    ObjectNode supplement = supplementWire(fixture, List.of(addMeasure(fixture)));
    ObjectNode receipt = (ObjectNode) supplement.path("verifiedSourceReceipts").get(0);
    int receiptStart = receipt.path("startOffsetUtf16").asInt();
    int receiptEnd = receiptStart + receipt.path("lengthUtf16").asInt();
    assertThat(receiptStart).isGreaterThanOrEqualTo(methodStart);
    assertThat(receiptEnd).isLessThanOrEqualTo(methodStart + methodLength);

    OntologyRefinementInput.EffectiveCatalog result =
        apply(verify(supplement, fixture), fixture.baseline());
    assertThat(record(result.toJson(), "measures", "supplement.measure").path("name").asText())
        .isEqualTo("补充数量");
  }

  @Test
  void refusesSameDocumentsReopenedUnderADifferentSourceSnapshot() throws Exception {
    Fixture fixture = fixture("source-snapshot-mismatch");
    ObjectNode valid = supplementWire(fixture, List.of(addMeasure(fixture)));
    VerifiedSourceTextSet sameDocumentsDifferentSnapshot =
        verifiedSourceTextSet("snapshot:" + "2".repeat(64));

    assertVerifyRejected(valid, fixture.baseline(), sameDocumentsDifferentSnapshot);
  }

  @Test
  void rejectsMissingFormulaOperandButRetainsIndependentValidAddition() throws Exception {
    Fixture fixture = fixture("formula-isolation");
    ObjectNode invalidMetric = addMetric(fixture, "supplement.metric-invalid", "missing.measure");
    ObjectNode independent = addObject(fixture, "supplement.independent");
    ObjectNode supplement = supplementWire(fixture, List.of(invalidMetric, independent));

    OntologyRefinementInput.EffectiveCatalog result =
        apply(verify(supplement, fixture), fixture.baseline());
    ObjectNode resultWire = result.toJson();

    assertThat(record(resultWire, "objects", "supplement.independent").path("name").asText())
        .isEqualTo("独立补充对象");
    assertThat(recordOrNull(resultWire, "metrics", "supplement.metric-invalid")).isNull();
    assertThat(resultWire.path("isolated").toString())
        .contains("supplement.metric-invalid", "missing.measure");
    assertThat(resultWire.path("issues").findValuesAsText("reasonCode"))
        .anyMatch(code -> code.contains("OPERAND") || code.contains("REFERENCE"));
  }

  @Test
  void aud15CurrentRuleOwnersRejectMissingReferenceButAdoptValidSibling() throws Exception {
    Fixture fixture = currentShapeFixture("aud15-current-rule-owners", "rules");
    ObjectNode invalidAfter =
        currentShapeRecord(
            "rules", "supplement.rule-invalid-owner", "无效归属规则", "missing.object");
    ObjectNode validAfter =
        currentShapeRecord(
            "rules", "supplement.rule-valid-owner", "有效归属规则", "object-document");
    ObjectNode independentAfter =
        currentShapeRecord(
            "objects",
            "supplement.rule-independent-object",
            "规则独立对象",
            "object-document");
    ObjectNode invalidDecision =
        currentReviewedAdd(
            fixture,
            "aud15-current-rule-invalid-owner",
            "rules",
            invalidAfter,
            "当前规则归属缺少对象");
    ObjectNode validDecision =
        currentReviewedAdd(
            fixture,
            "aud15-current-rule-valid-owner",
            "rules",
            validAfter,
            "当前规则归属指向对象");
    ObjectNode independentDecision =
        currentReviewedAdd(
            fixture,
            "aud15-current-rule-independent-object",
            "objects",
            independentAfter,
            "独立当前对象");
    ObjectNode supplement =
        supplementWire(fixture, List.of(invalidDecision, validDecision, independentDecision));

    assertThat(invalidDecision.path("reviewBefore").isNull()).isTrue();
    assertThat(invalidDecision.path("readingRecordPath").isNull()).isTrue();
    assertThat(validDecision.path("reviewBefore").isNull()).isTrue();
    assertThat(validDecision.path("readingRecordPath").isNull()).isTrue();
    assertThat(independentDecision.path("reviewBefore").isNull()).isTrue();
    assertThat(independentDecision.path("readingRecordPath").isNull()).isTrue();

    Object verifiedSupplement = verify(supplement, fixture);
    assertThat(verifiedSupplement).isNotNull();

    ObjectNode resultWire = apply(verifiedSupplement, fixture.baseline()).toJson();
    assertAcceptedDecision(resultWire, validDecision);
    assertAcceptedDecision(resultWire, independentDecision);
    assertThat(resultWire.path("decisions").findValuesAsText("decisionId"))
        .containsExactly(
            validDecision.path("decisionId").asText(),
            independentDecision.path("decisionId").asText());
    assertRejectedDecision(
        resultWire, invalidDecision, "INVALID_OWNER_REFERENCE", 0);
    assertReviewedPackageRetained(fixture, supplement, resultWire);
    assertBaselineRecordsAndRelationsRemain(fixture, resultWire);
    assertThat(resultWire.path("sourceBasis"))
        .isEqualTo(fixture.baseline().toJson().path("sourceBasis"));
  }

  @Test
  void aud15CurrentMetricFormulaRejectsMissingMeasureAndDefersAccurateLaterMeasure()
      throws Exception {
    Fixture fixture = currentShapeFixture("aud15-current-metric-dependency", "measures", "metrics");
    ObjectNode validMetricAfter =
        currentMetricRecord(
            "supplement.metric-valid-later-measure",
            "有效后置数量指标",
            "supplement.measure-later",
            "numerator");
    ObjectNode laterMeasureAfter =
        currentShapeRecord(
            "measures", "supplement.measure-later", "后置数量", "object-document");
    ObjectNode invalidMetricAfter =
        currentMetricRecord(
            "supplement.metric-invalid-measure",
            "无效缺量指标",
            "missing.measure",
            "numerator");
    ObjectNode independentAfter =
        currentShapeRecord(
            "objects",
            "supplement.metric-independent-object",
            "指标独立对象",
            "object-document");
    assertCurrentMetricWire(validMetricAfter);
    assertCurrentMetricWire(invalidMetricAfter);

    ObjectNode validMetricDecision =
        currentReviewedAdd(
            fixture,
            "aud15-current-metric-valid-later-measure",
            "metrics",
            validMetricAfter,
            "当前指标引用同批后置数量");
    ObjectNode laterMeasureDecision =
        currentReviewedAdd(
            fixture,
            "aud15-current-metric-later-measure",
            "measures",
            laterMeasureAfter,
            "当前数量先后置于指标之后");
    ObjectNode invalidMetricDecision =
        currentReviewedAdd(
            fixture,
            "aud15-current-metric-invalid-measure",
            "metrics",
            invalidMetricAfter,
            "当前指标引用缺失数量");
    ObjectNode independentDecision =
        currentReviewedAdd(
            fixture,
            "aud15-current-metric-independent-object",
            "objects",
            independentAfter,
            "独立当前对象");
    ObjectNode supplement =
        supplementWire(
            fixture,
            List.of(
                validMetricDecision,
                laterMeasureDecision,
                invalidMetricDecision,
                independentDecision));

    assertThat(validMetricDecision.path("reviewBefore").isNull()).isTrue();
    assertThat(validMetricDecision.path("readingRecordPath").isNull()).isTrue();
    assertThat(laterMeasureDecision.path("reviewBefore").isNull()).isTrue();
    assertThat(laterMeasureDecision.path("readingRecordPath").isNull()).isTrue();
    assertThat(invalidMetricDecision.path("reviewBefore").isNull()).isTrue();
    assertThat(invalidMetricDecision.path("readingRecordPath").isNull()).isTrue();
    assertThat(independentDecision.path("reviewBefore").isNull()).isTrue();
    assertThat(independentDecision.path("readingRecordPath").isNull()).isTrue();

    Object verifiedSupplement = verify(supplement, fixture);
    assertThat(verifiedSupplement).isNotNull();

    ObjectNode resultWire = apply(verifiedSupplement, fixture.baseline()).toJson();
    assertAcceptedDecision(resultWire, validMetricDecision);
    assertAcceptedDecision(resultWire, laterMeasureDecision);
    assertAcceptedDecision(resultWire, independentDecision);
    assertThat(resultWire.path("decisions").findValuesAsText("decisionId"))
        .containsExactly(
            validMetricDecision.path("decisionId").asText(),
            laterMeasureDecision.path("decisionId").asText(),
            independentDecision.path("decisionId").asText());
    assertRejectedDecision(
        resultWire, invalidMetricDecision, "INVALID_OPERAND_REFERENCE", 2);
    assertCurrentMetricWire(record(resultWire, "metrics", validMetricAfter.path("key").asText()));
    assertReviewedPackageRetained(fixture, supplement, resultWire);
    assertBaselineRecordsAndRelationsRemain(fixture, resultWire);
  }

  @Test
  void aud15CurrentMetricFormulaRejectsAmbiguousBareOperandAcrossCategories() throws Exception {
    Fixture fixture =
        currentShapeFixture("aud15-current-metric-ambiguous-operand", "measures", "metrics");
    ObjectNode measureQAfter =
        currentShapeRecord("measures", "q", "数量类别 q", "object-document");
    ObjectNode metricQAfter = currentMetricRecord("q", "指标类别 q", null, "constant");
    ObjectNode ambiguousMetricAfter =
        currentMetricRecord(
            "supplement.metric-ambiguous-q", "歧义 q 指标", "q", "numerator");
    ObjectNode independentAfter =
        currentShapeRecord(
            "objects",
            "supplement.ambiguous-independent-object",
            "歧义测试独立对象",
            "object-document");
    assertCurrentMetricWire(metricQAfter);
    assertThat(metricQAfter.path("formula").path("operands").size()).isZero();
    assertCurrentMetricWire(ambiguousMetricAfter);

    ObjectNode measureQDecision =
        currentReviewedAdd(
            fixture, "aud15-current-measure-q", "measures", measureQAfter, "当前数量 q");
    ObjectNode metricQDecision =
        currentReviewedAdd(
            fixture, "aud15-current-metric-q", "metrics", metricQAfter, "当前指标 q");
    ObjectNode ambiguousMetricDecision =
        currentReviewedAdd(
            fixture,
            "aud15-current-metric-ambiguous-q",
            "metrics",
            ambiguousMetricAfter,
            "当前裸操作数 q 跨类别歧义");
    ObjectNode independentDecision =
        currentReviewedAdd(
            fixture,
            "aud15-current-ambiguous-independent-object",
            "objects",
            independentAfter,
            "独立当前对象");
    assertThat(measureQDecision.path("reviewBefore").isNull()).isTrue();
    assertThat(measureQDecision.path("readingRecordPath").isNull()).isTrue();
    assertThat(metricQDecision.path("reviewBefore").isNull()).isTrue();
    assertThat(metricQDecision.path("readingRecordPath").isNull()).isTrue();
    assertThat(ambiguousMetricDecision.path("reviewBefore").isNull()).isTrue();
    assertThat(ambiguousMetricDecision.path("readingRecordPath").isNull()).isTrue();
    assertThat(independentDecision.path("reviewBefore").isNull()).isTrue();
    assertThat(independentDecision.path("readingRecordPath").isNull()).isTrue();
    ObjectNode supplement =
        supplementWire(
            fixture,
            List.of(
                measureQDecision, metricQDecision, ambiguousMetricDecision, independentDecision));

    Object verifiedSupplement = verify(supplement, fixture);
    assertThat(verifiedSupplement).isNotNull();

    ObjectNode resultWire = apply(verifiedSupplement, fixture.baseline()).toJson();
    assertAcceptedDecision(resultWire, measureQDecision);
    assertAcceptedDecision(resultWire, metricQDecision);
    assertAcceptedDecision(resultWire, independentDecision);
    assertThat(resultWire.path("decisions").findValuesAsText("decisionId"))
        .containsExactly(
            measureQDecision.path("decisionId").asText(),
            metricQDecision.path("decisionId").asText(),
            independentDecision.path("decisionId").asText());
    assertRejectedDecision(
        resultWire, ambiguousMetricDecision, "AMBIGUOUS_OPERAND_REFERENCE", 2);
    assertThat(record(resultWire, "measures", "q")).isEqualTo(measureQAfter);
    assertThat(record(resultWire, "metrics", "q")).isEqualTo(metricQAfter);
    assertThat(record(resultWire, "metrics", "q").path("formula").path("operands").size())
        .isZero();
    assertThat(recordOrNull(resultWire, "metrics", ambiguousMetricAfter.path("key").asText()))
        .isNull();
    assertReviewedPackageRetained(fixture, supplement, resultWire);
    assertBaselineRecordsAndRelationsRemain(fixture, resultWire);
  }

  @Test
  void aud15CurrentMeasureRejectsContradictoryLegacyOwnerShape() throws Exception {
    Fixture fixture = currentShapeFixture("aud15-current-measure-owner-shape", "measures");
    ObjectNode mixedAfter =
        currentShapeRecord(
            "measures", "supplement.measure-mixed-owner", "混合归属数量", "object-document");
    mixedAfter.put("ownerRef", "object-item");
    ObjectNode independentAfter =
        currentShapeRecord(
            "objects", "supplement.measure-independent-object", "数量独立对象", "object-document");
    ObjectNode mixedDecision =
        currentReviewedAdd(
            fixture,
            "aud15-current-measure-mixed-owner",
            "measures",
            mixedAfter,
            "当前数量同时使用新旧归属形状");
    ObjectNode independentDecision =
        currentReviewedAdd(
            fixture,
            "aud15-current-measure-independent-object",
            "objects",
            independentAfter,
            "独立当前对象");
    ObjectNode supplement =
        supplementWire(fixture, List.of(mixedDecision, independentDecision));

    assertThat(fixture.baseline().toJson().path("objects").findValuesAsText("key"))
        .contains("object-document", "object-item");
    assertThat(textValues(mixedAfter.path("owners"))).containsExactly("object-document");
    assertThat(mixedAfter.path("ownerRef").asText()).isEqualTo("object-item");

    Object verifiedSupplement = verify(supplement, fixture);
    assertThat(verifiedSupplement).isNotNull();

    ObjectNode resultWire = apply(verifiedSupplement, fixture.baseline()).toJson();
    assertAcceptedDecision(resultWire, independentDecision);
    assertThat(resultWire.path("decisions").findValuesAsText("decisionId"))
        .containsExactly(independentDecision.path("decisionId").asText());
    assertRejectedDecision(
        resultWire, mixedDecision, "INVALID_REFERENCE_SHAPE", 0);
    assertThat(recordOrNull(resultWire, "measures", mixedAfter.path("key").asText())).isNull();
    assertReviewedPackageRetained(fixture, supplement, resultWire);
    assertBaselineRecordsAndRelationsRemain(fixture, resultWire);
  }

  @Test
  void aud15CurrentMetricRejectsContradictoryLegacyAppliesToShape() throws Exception {
    Fixture fixture = currentShapeFixture("aud15-current-metric-applies-to-shape", "metrics");
    ObjectNode mixedAfter =
        currentMetricRecord(
            "supplement.metric-mixed-applies-to", "混合适用指标", null, "constant");
    mixedAfter.putArray("appliesTo").add("object-item");
    ObjectNode independentAfter =
        currentShapeRecord(
            "objects", "supplement.metric-independent-object", "指标独立对象", "object-document");
    ObjectNode mixedDecision =
        currentReviewedAdd(
            fixture,
            "aud15-current-metric-mixed-applies-to",
            "metrics",
            mixedAfter,
            "当前指标同时使用新旧适用形状");
    ObjectNode independentDecision =
        currentReviewedAdd(
            fixture,
            "aud15-current-metric-independent-object",
            "objects",
            independentAfter,
            "独立当前对象");
    ObjectNode supplement =
        supplementWire(fixture, List.of(mixedDecision, independentDecision));

    assertCurrentMetricWire(mixedAfter);
    assertThat(textValues(mixedAfter.path("owners"))).containsExactly("object-document");
    assertThat(mixedAfter.path("formula").path("operands").size()).isZero();
    assertThat(textValues(mixedAfter.path("appliesTo"))).containsExactly("object-item");

    Object verifiedSupplement = verify(supplement, fixture);
    assertThat(verifiedSupplement).isNotNull();

    ObjectNode resultWire = apply(verifiedSupplement, fixture.baseline()).toJson();
    assertAcceptedDecision(resultWire, independentDecision);
    assertThat(resultWire.path("decisions").findValuesAsText("decisionId"))
        .containsExactly(independentDecision.path("decisionId").asText());
    assertRejectedDecision(
        resultWire, mixedDecision, "INVALID_REFERENCE_SHAPE", 0);
    assertThat(recordOrNull(resultWire, "metrics", mixedAfter.path("key").asText())).isNull();
    assertReviewedPackageRetained(fixture, supplement, resultWire);
    assertBaselineRecordsAndRelationsRemain(fixture, resultWire);
  }

  @Test
  void keepsOriginalReadingSeparateFromReviewedAfterRecord() throws Exception {
    Fixture fixture = fixture("reading-lineage");
    ObjectNode decision = addObject(fixture, "supplement.reviewed-object");
    ObjectNode supplement = supplementWire(fixture, List.of(decision));

    OntologyRefinementInput.EffectiveCatalog result =
        apply(verify(supplement, fixture), fixture.baseline());
    ObjectNode resultWire = result.toJson();
    ObjectNode savedDecision = decision(resultWire, "supplement-add-object");

    assertThat(savedDecision.path("readingTaskKey").asText()).isEqualTo(READING_TASK_KEY);
    assertThat(savedDecision.path("reviewBefore"))
        .isEqualTo(fixture.reading().modelRecord());
    assertThat(record(resultWire, "objects", "supplement.reviewed-object").path("sourceFacets"))
        .isNotEqualTo(savedDecision.path("reviewBefore"));
    assertThat(resultWire.path("rawArtifacts").findValuesAsText("taskRef"))
        .contains(READING_TASK_KEY);
  }

  @Test
  void acceptsModelLocalCorrectionOnlyWhenAfterMatchesTheModelRecord() throws Exception {
    Fixture fixture = fixture("model-authorship");
    ObjectNode supplement =
        supplementWire(fixture, List.of(addModelLocalCorrection(fixture)));

    ObjectNode after =
        (ObjectNode) supplement.path("decisions").get(0).path("after");
    ObjectNode modelRecord = fixture.reading().modelRecord();
    ObjectNode resultWire = apply(verify(supplement, fixture), fixture.baseline()).toJson();

    assertThat(record(resultWire, "objects", "supplement.model-correction"))
        .isEqualTo(after);
    assertThat(record(resultWire, "objects", "supplement.model-correction").path("meaning"))
        .isEqualTo(modelRecord.path("meaning"));

    ObjectNode changedAfterMeaning = supplement.deepCopy();
    ((ObjectNode) changedAfterMeaning.path("decisions").get(0).path("after"))
        .put("meaning", "人工改写的业务含义");
    assertVerifyRejected(changedAfterMeaning, fixture);

    ObjectNode changedFacetDefinition = supplement.deepCopy();
    ObjectNode definition =
        (ObjectNode)
            changedFacetDefinition
                .path("decisions")
                .get(0)
                .path("after")
                .path("sourceFacets")
                .get(0)
                .path("definition");
    definition.put("meaning", "与原始模型记录不同的来源面定义");
    assertVerifyRejected(changedFacetDefinition, fixture);
  }

  @Test
  void rejectsNonAddDecisionKindsEvenWhenTheDecisionPayloadLooksValid() throws Exception {
    Fixture fixture = fixture("non-add-decision");
    ObjectNode nonAdd = addMeasure(fixture);
    nonAdd.put("kind", "REPLACE_RECORD");

    assertVerifyRejected(supplementWire(fixture, List.of(nonAdd)), fixture);
  }

  @Test
  void policyAwareVerifyRejectsLockedPatchChildBeforeFormalAdoption() throws Exception {
    Fixture originalFixture = fixture("model-authorship");
    Fixture correctionFixture =
        new Fixture(
            originalFixture.input(),
            originalFixture.baseline(),
            originalFixture.source(),
            patchReadingFixture(originalFixture.reading().modelRecord()),
            "model-authorship-patch");
    ObjectNode decision = addModelLocalPatchCorrection(originalFixture, correctionFixture);
    ObjectNode supplement =
        supplementWireWithReadings(
            correctionFixture, List.of(decision), originalFixture, correctionFixture);
    OntologyRecordCorrectionPolicy policy = correctionPolicy(originalFixture);

    assertVerifyRejected(supplement, correctionFixture.baseline(), correctionFixture.source(), policy);
  }

  @Test
  void policyAwareVerifyRejectsSyntheticAfterImageLockMutationWithoutCorrectionFacet()
      throws Exception {
    // Synthetic fixture: the saved PATCH is genuine; the after-image mutation is injected here,
    // not an actual R2/R3 model error.
    Fixture originalFixture = fixture("model-authorship");
    Fixture correctionFixture =
        new Fixture(
            originalFixture.input(),
            originalFixture.baseline(),
            originalFixture.source(),
            patchReadingFixture(originalFixture.reading().modelRecord(), false),
            "model-authorship-patch-unlocked-sibling");
    ObjectNode original = originalFixture.reading().modelRecord();
    ObjectNode actualPatch = (ObjectNode) correctionFixture.reading().response().path("patch");

    assertThat(originalFixture.reading().reading().toJson().path("taskKey").asText())
        .isEqualTo(READING_TASK_KEY);
    assertThat(originalFixture.rawCapture().path("taskKey").asText()).isEqualTo(READING_TASK_KEY);
    assertThat(correctionFixture.reading().reading().toJson().path("taskKey").asText())
        .isEqualTo(CORRECTION_TASK_KEY);
    assertThat(correctionFixture.rawCapture().path("taskKey").asText())
        .isEqualTo(CORRECTION_TASK_KEY);

    // Control: the genuine PATCH preserves the protected identity/name and changes only its
    // unlocked identity/meaning sibling.
    assertThat(actualPatch.path("identity").path("name"))
        .isEqualTo(original.path("identity").path("name"));
    assertThat(actualPatch.path("identity").path("meaning").asText())
        .isNotEqualTo(original.path("identity").path("meaning").asText());

    ObjectNode patchInput = sentRequestInput(correctionFixture.reading());
    assertThat(textValues(patchInput.path("scopeTaskRefs"))).contains(READING_TASK_KEY);
    assertThat(patchInput.path("candidates").get(0).path("taskRef").asText())
        .isEqualTo(READING_TASK_KEY);
    assertThat(patchInput.path("candidates").get(0).path("record")).isEqualTo(original);
    assertThat(patchInput.path("patch").path("preimageSha256").asText())
        .isEqualTo(canonicalSha256(original));

    ObjectNode decision = addModelLocalPatchCorrection(originalFixture, correctionFixture);
    ObjectNode after = (ObjectNode) decision.path("after");
    assertThat(after.path("sourceFacets").get(0).path("sourceKind").asText())
        .isEqualTo("MODEL_LOCAL_CORRECTION");
    after.remove("sourceFacets");
    ((ObjectNode) after.path("identity"))
        .put("name", "synthetic protected name changed after adoption");
    assertThat(after.path("sourceFacets").isMissingNode()).isTrue();
    assertThat(after.path("identity").path("name").asText())
        .isNotEqualTo(original.path("identity").path("name").asText());

    ObjectNode supplement =
        supplementWireWithReadings(
            correctionFixture, List.of(decision), originalFixture, correctionFixture);
    OntologyRecordCorrectionPolicy policy = correctionPolicy(originalFixture);

    // The four-argument policy-aware seam must inspect the composed after-image, not only the
    // mechanically authenticated PATCH.
    assertVerifyRejected(
        supplement, correctionFixture.baseline(), correctionFixture.source(), policy);
  }

  @Test
  void policyAwareVerifyRejectsSyntheticAgentAddMutationOfRegisteredLockedFieldWithoutPatch()
      throws Exception {
    // Synthetic test fixture only: this Agent-reviewed ADD is derived from the synthetic BUILD
    // reading below, not from saved R2/R3 model output and not an Agent business endorsement.
    Fixture originalFixture = fixture("model-authorship");
    ObjectNode original = originalFixture.reading().modelRecord();
    String evidenceReadingTaskKey =
        originalFixture.reading().reading().toJson().path("taskKey").asText();
    assertThat(originalFixture.reading().reading().toJson().path("kind").asText())
        .isEqualTo("BUILD");

    ObjectNode after = original.deepCopy().put("key", "supplement.synthetic-agent-locked-name");
    ((ObjectNode) after.path("identity"))
        .put("name", "synthetic Agent-reviewed protected name mutation");
    after.remove("sourceFacets");

    ObjectNode decision =
        addDecision(
            originalFixture,
            "supplement-add-synthetic-agent-locked-name",
            "objects",
            after.path("key").asText(),
            after,
            "synthetic direct regression for policy-aware adoption");
    decision.put("evidenceReadingTaskKey", evidenceReadingTaskKey);
    decision.remove("correctionRecordPath");

    ObjectNode supplement =
        supplementWireWithReadings(originalFixture, List.of(decision), originalFixture);

    // Control: the historical three-argument seam accepts this otherwise valid Agent ADD; that
    // acceptance is not a business endorsement and must remain independent of policy locks.
    assertThat(supplementValue(supplement, originalFixture.baseline(), originalFixture.source()))
        .isNotNull();

    OntologyRecordCorrectionPolicy policy = correctionPolicy(originalFixture);
    assertVerifyRejected(
        supplement, originalFixture.baseline(), originalFixture.source(), policy);
  }

  @Test
  void policyAwareVerifyRejectsSyntheticAgentAddWhenKeyAndPathTargetsBothMatch()
      throws Exception {
    // Synthetic direct regression only: this is a two-target policy made from the existing
    // fixture helper, not the actual native three-target policy or an Agent business claim.
    Fixture originalFixture = fixture("model-authorship");
    ObjectNode original = originalFixture.reading().modelRecord();
    String evidenceReadingTaskKey =
        originalFixture.reading().reading().toJson().path("taskKey").asText();
    assertThat(originalFixture.reading().reading().toJson().path("kind").asText())
        .isEqualTo("BUILD");

    ObjectNode after = original.deepCopy().put("key", "supplement.synthetic-agent-ambiguous-name");
    ((ObjectNode) after.path("identity"))
        .put("name", "synthetic Agent-reviewed protected name mutation");
    after.remove("sourceFacets");

    ObjectNode decision =
        addDecision(
            originalFixture,
            "supplement-add-synthetic-agent-ambiguous-name",
            "objects",
            after.path("key").asText(),
            after,
            "synthetic direct regression for ambiguous policy target adoption");
    decision.put("evidenceReadingTaskKey", evidenceReadingTaskKey);
    decision.remove("correctionRecordPath");

    ObjectNode supplement =
        supplementWireWithReadings(originalFixture, List.of(decision), originalFixture);

    // Control: the historical three-argument verifier accepts this otherwise valid Agent ADD.
    assertThat(supplementValue(supplement, originalFixture.baseline(), originalFixture.source()))
        .isNotNull();

    ObjectNode policyWire = correctionPolicy(originalFixture).toJson();
    ObjectNode keyTarget = (ObjectNode) policyWire.path("targets").get(0);
    String recordPath = decision.path("readingRecordPath").asText();
    ObjectNode pathTarget = keyTarget.deepCopy();
    pathTarget.putNull("recordKey").put("recordPath", recordPath);
    pathTarget.put(
        "stableIdentity",
        OntologyRecordCorrectionPolicy.identity(
            policyWire.path("sourceBasisKey").asText(),
            pathTarget.path("originalTaskKey").asText(),
            pathTarget.path("category").asText(),
            null,
            recordPath,
            pathTarget.path("originalPreimageSha256").asText()));
    ObjectNode pathCandidate =
        (ObjectNode)
            pathTarget.path("recipes").get(0).path("taskTemplate").path("candidateMenu").get(0);
    pathCandidate.put("key", recordPath);
    policyWire.withArray("targets").add(pathTarget);

    OntologyRecordCorrectionPolicy policy = OntologyRecordCorrectionPolicy.reopen(policyWire);
    assertThat(policy.targets()).hasSize(2);
    assertThat(policy.targets().get(0).recordKey()).isEqualTo(original.path("key").asText());
    assertThat(policy.targets().get(0).recordPath()).isNull();
    assertThat(policy.targets().get(1).recordKey()).isNull();
    assertThat(policy.targets().get(1).recordPath()).isEqualTo(recordPath);
    assertThat(policy.targets().get(0).originalTaskKey())
        .isEqualTo(policy.targets().get(1).originalTaskKey())
        .isEqualTo(evidenceReadingTaskKey);
    assertThat(policy.targets().get(0).category())
        .isEqualTo(policy.targets().get(1).category())
        .isEqualTo("objects");
    assertThat(policy.targets().get(0).originalPreimageSha256())
        .isEqualTo(policy.targets().get(1).originalPreimageSha256())
        .isEqualTo(canonicalSha256(original));
    assertThat(policy.targets().get(0).lockedFields())
        .containsExactly("/identity/name");
    assertThat(policy.targets().get(1).lockedFields())
        .containsExactly("/identity/name");
    assertThat(policy.targets().get(0).allowedPatchFields()).containsExactly("identity");
    assertThat(policy.targets().get(1).allowedPatchFields()).containsExactly("identity");
    assertThat(policy.targets().get(0).stableIdentity())
        .isNotEqualTo(policy.targets().get(1).stableIdentity());

    // Both registered identities match the authenticated original BUILD decision. The
    // four-argument policy-aware verifier must reject the protected after-image rather than
    // skipping the lock check when adoption is ambiguous.
    assertVerifyRejected(
        supplement, originalFixture.baseline(), originalFixture.source(), policy);
  }

  private static Object supplementValue(
      ObjectNode packageWire,
      OntologyRefinementInput.EffectiveCatalog baseline,
      VerifiedSourceTextSet source)
      throws Exception {
    Class<?> type = loadSupplement();
    Method verify =
        type.getDeclaredMethod(
            "verify",
            ObjectNode.class,
            OntologyRefinementInput.EffectiveCatalog.class,
            VerifiedSourceTextSet.class);
    assertThat(Modifier.isPublic(verify.getModifiers())).isTrue();
    assertThat(Modifier.isStatic(verify.getModifiers())).isTrue();
    assertThat(verify.getReturnType()).isEqualTo(type);
    return invoke(verify, null, packageWire, baseline, source);
  }

  private static Object supplementValue(
      ObjectNode packageWire,
      OntologyRefinementInput.EffectiveCatalog baseline,
      VerifiedSourceTextSet source,
      OntologyRecordCorrectionPolicy policy)
      throws Exception {
    Class<?> type = loadSupplement();
    Method verify =
        type.getDeclaredMethod(
            "verify",
            ObjectNode.class,
            OntologyRefinementInput.EffectiveCatalog.class,
            VerifiedSourceTextSet.class,
            OntologyRecordCorrectionPolicy.class);
    assertThat(Modifier.isPublic(verify.getModifiers())).isTrue();
    assertThat(Modifier.isStatic(verify.getModifiers())).isTrue();
    assertThat(verify.getReturnType()).isEqualTo(type);
    return invoke(verify, null, packageWire, baseline, source, policy);
  }

  private static Object verify(ObjectNode packageWire, Fixture fixture) throws Exception {
    return supplementValue(packageWire, fixture.baseline(), fixture.source());
  }

  private static OntologyRefinementInput.EffectiveCatalog apply(
      Object supplement, OntologyRefinementInput.EffectiveCatalog baseline) throws Exception {
    Method apply = supplement.getClass().getDeclaredMethod("apply", baseline.getClass());
    assertThat(Modifier.isPublic(apply.getModifiers())).isTrue();
    assertThat(apply.getReturnType()).isEqualTo(OntologyRefinementInput.EffectiveCatalog.class);
    Object value = invoke(apply, supplement, baseline);
    assertThat(value).isInstanceOf(OntologyRefinementInput.EffectiveCatalog.class);
    return (OntologyRefinementInput.EffectiveCatalog) value;
  }

  private static void assertVerifyRejected(ObjectNode packageWire, Fixture fixture)
      throws Exception {
    assertVerifyRejected(packageWire, fixture.baseline(), fixture.source());
  }

  private static void assertVerifyRejected(
      ObjectNode packageWire,
      OntologyRefinementInput.EffectiveCatalog baseline,
      VerifiedSourceTextSet source)
      throws Exception {
    try {
      supplementValue(packageWire, baseline, source);
      throw new AssertionError("drifted reviewed supplement was accepted");
    } catch (IllegalArgumentException expected) {
      assertThat(expected).hasMessageNotContaining("ClassNotFoundException");
    }
  }

  private static void assertVerifyRejected(
      ObjectNode packageWire,
      OntologyRefinementInput.EffectiveCatalog baseline,
      VerifiedSourceTextSet source,
      OntologyRecordCorrectionPolicy policy)
      throws Exception {
    try {
      supplementValue(packageWire, baseline, source, policy);
      throw new AssertionError("policy-locked reviewed supplement was accepted");
    } catch (IllegalArgumentException expected) {
      assertThat(expected).hasMessageContaining("LOCK");
    }
  }

  private static Class<?> loadSupplement() {
    try {
      Class<?> type = Class.forName(SUPPLEMENT);
      assertThat(Modifier.isPublic(type.getModifiers())).isTrue();
      assertThat(Modifier.isFinal(type.getModifiers())).isTrue();
      return type;
    } catch (ClassNotFoundException missing) {
      throw new AssertionError("missing typed reviewed supplement seam: " + SUPPLEMENT, missing);
    }
  }

  private static Object invoke(Method method, Object target, Object... arguments) throws Exception {
    try {
      method.setAccessible(true);
      return method.invoke(target, arguments);
    } catch (InvocationTargetException failure) {
      Throwable cause = failure.getCause();
      if (cause instanceof Exception exception) {
        throw exception;
      }
      if (cause instanceof Error error) {
        throw error;
      }
      throw failure;
    }
  }

  private static ObjectNode supplementWire(Fixture fixture, List<ObjectNode> decisions)
      throws IOException {
    return supplementWireWithReadings(fixture, decisions, fixture);
  }

  private static ObjectNode supplementWireWithReadings(
      Fixture fixture, List<ObjectNode> decisions, Fixture... readingFixtures)
      throws IOException {
    ObjectNode wire = JSON.createObjectNode();
    wire.put("schemaVersion", "ontology-reviewed-supplement-v1");
    wire.put("baselineSha256", canonicalSha256(fixture.baseline().toJson()));
    wire.put("sourceBasisKey", fixture.source().snapshotId());
    ArrayNode readings = wire.putArray("readings");
    ArrayNode rawCaptures = wire.putArray("rawCaptures");
    for (Fixture readingFixture : readingFixtures) {
      readings.add(readingFixture.reading().reading().toJson());
      rawCaptures.add(readingFixture.rawCapture());
    }
    wire.set("verifiedSourceReceipts", fixture.sourceReceiptArray());
    ArrayNode decisionArray = wire.putArray("decisions");
    decisions.forEach(decisionArray::add);
    wire.putArray("businessScopes").addObject()
        .put("key", "supplement-scope")
        .put("name", "补充范围")
        .putArray("objectRefs").add("object-document");
    ArrayNode relationBindings = wire.putArray("relationBindings");
    if (decisions.stream().anyMatch(decision -> "supplement.measure".equals(decision.path("targetKey").asText()))) {
      ObjectNode binding = relationBindings.addObject().put("relationKey", "relation-document-item");
      binding.putObject("recordRefs").putArray("measures").add("supplement.measure");
      binding.with("recordRefs").putArray("metrics");
      binding.with("recordRefs").putArray("rules");
      binding.with("recordRefs").putArray("effects");
    }
    wire.putObject("receipt")
        .put("schemaVersion", "ontology-reviewed-supplement-receipt-v1")
        .put("baselineSha256", canonicalSha256(fixture.baseline().toJson()))
        .put("sourceBasisKey", fixture.source().snapshotId())
        .put("reviewState", "AGENT_REVIEWED")
        .put("decisionCount", decisions.size());
    return wire;
  }

  private static ObjectNode addMeasure(Fixture fixture) {
    ObjectNode after = recordTemplate("supplement.measure", "补充数量", "MEASURE");
    after.put("ownerRef", "object-document").put("quantityKind", "RECORD_COUNT");
    return addDecision(
        fixture,
        "supplement-add-measure",
        "measures",
        "supplement.measure",
        after,
        "新增数量由冻结原文审定");
  }

  private static ObjectNode addMetric(Fixture fixture, String key, String operand) {
    ObjectNode after = recordTemplate(key, "补充指标", "METRIC");
    after.put("operator", "ADD");
    after.putArray("operands").add(operand);
    after.putArray("operandKinds").add("measures");
    after.put("ownerRef", "object-document");
    return addDecision(fixture, "supplement-add-invalid-metric", "metrics", key, after, "保留独立审定");
  }

  private static ObjectNode currentShapeRecord(
      String category, String key, String name, String owner) throws Exception {
    ObjectNode schema =
        (ObjectNode)
            currentShapePreparedRead(category)
                .schema()
                .at("/properties/" + category + "/items");
    ObjectNode record = (ObjectNode) schemaValueNode(schema);
    record
        .put("key", key)
        .put("name", name)
        .put("meaning", "由冻结源码审定的当前形状记录");
    if (record.has("owners")) {
      record.putArray("owners").add(owner);
    }
    if (record.path("businessUnit") instanceof ObjectNode businessUnit) {
      businessUnit
          .put("name", "对象归属")
          .put("symbol", owner)
          .put("meaning", "当前形状归属对象");
    }
    record.set("sourceFacets", registeredSourceFacets(key, name));
    return record;
  }

  private static ObjectNode currentMetricRecord(
      String key, String name, String operandKey, String role) throws Exception {
    ObjectNode record = currentShapeRecord("metrics", key, name, "object-document");
    ObjectNode formula = (ObjectNode) record.path("formula");
    formula.put("expression", operandKey == null ? "0" : operandKey);
    ArrayNode operands = formula.putArray("operands");
    if (operandKey != null) {
      operands
          .addObject()
          .put("key", operandKey)
          .put("role", role)
          .putArray("support");
    }
    return record;
  }

  private static void assertCurrentMetricWire(ObjectNode metric) {
    assertThat(metric.has("operands")).isFalse();
    assertThat(metric.has("operandKinds")).isFalse();
    for (JsonNode operand : metric.path("formula").path("operands")) {
      assertThat(operand.has("category")).isFalse();
      List<String> fields = new ArrayList<>();
      operand.fieldNames().forEachRemaining(fields::add);
      assertThat(fields).containsExactlyInAnyOrder("key", "role", "support");
    }
  }

  private static ObjectNode currentReviewedAdd(
      Fixture fixture,
      String decisionId,
      String targetKind,
      ObjectNode after,
      String reason) {
    ObjectNode decision =
        addDecision(fixture, decisionId, targetKind, after.path("key").asText(), after, reason);
    decision.putNull("reviewBefore").putNull("readingRecordPath");
    return decision;
  }

  private static Fixture currentShapeFixture(String name, String... recordKinds) throws Exception {
    return fixture(name, currentShapeReadingFixture(recordKinds));
  }

  private static ReadingFixture currentShapeReadingFixture(String... recordKinds) throws Exception {
    OntologyRefinementInput.PreparedRead prepared = currentShapePreparedRead(recordKinds);
    ObjectNode response = schemaValue(prepared.schema());
    response.put("taskKey", READING_TASK_KEY);
    ObjectNode modelRecord =
        (ObjectNode)
            schemaValueNode(
                prepared.schema().at("/properties/" + recordKinds[0] + "/items"));
    modelRecord.put("key", "model.current-shape");

    byte[] raw = CANONICAL.encodeCanonical(response).copyToByteArray();
    ObjectNode wire = JSON.createObjectNode();
    wire.put("schemaVersion", OntologyRefinementInput.ReadingResult.VERSION);
    wire.put("taskKey", READING_TASK_KEY);
    wire.put("kind", prepared.request().taskKind());
    wire.set("request", requestReceipt(prepared.request()));
    wire.putObject("rawResponse")
        .put("status", "COMPLETE")
        .put("actualBytes", raw.length)
        .put("retentionLimitBytes", RAW_RETENTION_LIMIT);
    wire.set("response", response.deepCopy());
    wire.putArray("diagnostics");
    wire.putObject("metadata").set("sourceMap", prepared.sourceMap());
    return new ReadingFixture(
        new OntologyRefinementInput.ReadingResult(wire),
        response,
        modelRecord,
        prepared.sourceMap());
  }

  private static OntologyRefinementInput.PreparedRead currentShapePreparedRead(
      String... recordKinds) throws Exception {
    byte[] sourceBytes = sourceBytes();
    String sourceText = new String(sourceBytes, StandardCharsets.UTF_8);
    ObjectNode task = historySourceTask();
    ArrayNode requestedKinds = JSON.createArrayNode();
    for (String recordKind : recordKinds) {
      requestedKinds.add(recordKind);
    }
    task.set("recordKinds", requestedKinds);
    return OntologyRefinementMaterial.prepareActual(
        historySourceInput(sourceText),
        historySourceMap(sourceText, sha256(sourceBytes)),
        new OntologyRefinementInput.Task(task));
  }

  private static ArrayNode registeredSourceFacets(String key, String name) {
    ArrayNode facets = JSON.createArrayNode();
    facets.add(recordTemplate(key, name, "CURRENT").path("sourceFacets").get(0).deepCopy());
    return facets;
  }

  private static void assertAcceptedDecision(ObjectNode resultWire, ObjectNode expectedDecision) {
    String decisionId = expectedDecision.path("decisionId").asText();
    assertThat(decision(resultWire, decisionId)).isEqualTo(expectedDecision);
    assertThat(
            record(
                resultWire,
                expectedDecision.path("targetKind").asText(),
                expectedDecision.path("targetKey").asText()))
        .isEqualTo(expectedDecision.path("after"));
  }

  private static void assertRejectedDecision(
      ObjectNode resultWire, ObjectNode expectedDecision, String reasonCode, int decisionIndex) {
    String decisionId = expectedDecision.path("decisionId").asText();
    ObjectNode rejected = rejectedDecision(resultWire, decisionId);
    assertThat(rejected.path("decisionIndex").asInt()).isEqualTo(decisionIndex);
    assertThat(rejected.path("reasonCode").asText()).isEqualTo(reasonCode);
    assertThat(rejected.path("decision")).isEqualTo(expectedDecision);
    assertThat(rejected.path("decision").path("after"))
        .isEqualTo(expectedDecision.path("after"));
    assertThat(
            resultWire
                .path("projectionData")
                .path("supplementRejectedDecisions")
                .findValuesAsText("decisionId"))
        .containsExactly(decisionId);

    ObjectNode isolated = isolatedRecord(resultWire, "supplement-rejected:" + decisionId);
    assertThat(isolated.path("reasonCode").asText()).isEqualTo(reasonCode);
    assertThat(isolated.path("offendingDecision")).isEqualTo(expectedDecision);
    assertThat(isolated.path("after")).isEqualTo(expectedDecision.path("after"));
    assertThat(resultWire.path("isolated").size()).isEqualTo(1);
    assertThat(resultWire.path("isolated").get(0).path("key").asText())
        .isEqualTo("supplement-rejected:" + decisionId);
  }

  private static void assertReviewedPackageRetained(
      Fixture fixture, ObjectNode supplement, ObjectNode resultWire) throws IOException {
    ObjectNode projection = (ObjectNode) resultWire.path("projectionData");
    assertThat(projection.path("supplementReviewReceipt"))
        .isEqualTo(supplement.path("receipt"));
    assertThat(projection.path("supplementEvidenceIndex"))
        .isEqualTo(supplement.path("verifiedSourceReceipts"));
    assertThat(projection.path("supplementDecisionLineage"))
        .isEqualTo(supplement.path("decisions"));
    assertThat(projection.path("supplementReadings")).isEqualTo(supplement.path("readings"));

    String raw =
        new String(
            CANONICAL.encodeCanonical(fixture.reading().response()).copyToByteArray(),
            StandardCharsets.UTF_8);
    assertThat(resultWire.path("rawArtifacts"))
        .anySatisfy(
            value -> {
              assertThat(value.path("taskRef").asText()).isEqualTo(READING_TASK_KEY);
              assertThat(value.path("rawBytes").asText()).isEqualTo(raw);
            });
  }

  private static void assertBaselineRecordsAndRelationsRemain(
      Fixture fixture, ObjectNode resultWire) {
    assertOldRecordsRemainByteEqual(fixture.baseline().toJson(), resultWire);
    assertExistingRelationsRemainByteEqual(fixture.baseline().toJson(), resultWire);
    assertThat(resultWire.path("relations"))
        .isEqualTo(fixture.baseline().toJson().path("relations"));
  }

  private static ObjectNode addObject(Fixture fixture, String key) {
    return addObject(fixture, key, "/response/objects/0");
  }

  private static ObjectNode addObject(Fixture fixture, String key, String readingRecordPath) {
    ObjectNode after = recordTemplate(key, "独立补充对象", "OBJECT");
    after.put("meaning", "只由具名来源审定加入的独立对象");
    return addDecision(
        fixture,
        "supplement-add-object",
        "objects",
        key,
        after,
        "独立来源审定新增",
        readingRecordPath);
  }

  private static ObjectNode addReviewedLink(Fixture fixture, String key, String to) {
    ObjectNode original = fixture.reading().modelRecord();
    ObjectNode after = original.deepCopy();
    after.put("key", key).put("name", "审定关系补充").put("meaning", "保留关系端点的审定补充");
    after.put("to", to);
    ObjectNode facetCarrier = recordTemplate(key, after.path("name").asText(), "LINK");
    after.set("sourceFacets", facetCarrier.path("sourceFacets").deepCopy());
    return addDecision(
        fixture,
        "supplement-add-reviewed-link",
        "links",
        key,
        after,
        "冻结来源审定关系补充",
        "/response/links/0");
  }

  private static ObjectNode addModelLocalCorrection(Fixture fixture) {
    ObjectNode modelRecord = fixture.reading().modelRecord();
    String key = "supplement.model-correction";
    ObjectNode after = modelRecord.deepCopy().put("key", key);
    ObjectNode template = recordTemplate(key, modelRecord.path("name").asText(), "OBJECT");
    ObjectNode facet = (ObjectNode) template.path("sourceFacets").get(0);
    facet.put("sourceKind", "MODEL_LOCAL_CORRECTION");
    facet.set("definition", modelRecord.deepCopy());
    after.set("sourceFacets", template.path("sourceFacets").deepCopy());

    ObjectNode decision =
        addDecision(
            fixture,
            "supplement-add-model-correction",
            "objects",
            key,
            after,
            "采用原始模型记录并保留其业务含义");
    decision.put("correctionRecordPath", "/response/objects/0");
    decision.put("evidenceReadingTaskKey", READING_TASK_KEY);
    return decision;
  }

  private static ObjectNode addSupportedObject(Fixture fixture) throws IOException {
    ObjectNode after = recordTemplate("supplement.supported-object", "有源码支持的对象", "OBJECT");
    after.put("meaning", "每条嵌套来源支持都绑定实际发送的源码块");
    after.putArray("support").add(sourceSupport());
    ObjectNode businessUnit = after.putObject("businessUnit");
    businessUnit
        .put("name", "源码关系")
        .put("symbol", "relation")
        .put("meaning", "冻结源码中的关系标记");
    businessUnit.putArray("support").add(sourceSupport());
    ObjectNode condition = after.putArray("conditions").addObject();
    condition.put("when", "relation").put("meaning", "关系标记存在");
    condition.putArray("support").add(sourceSupport());
    return addDecision(
        fixture,
        "supplement-add-supported-object",
        "objects",
        "supplement.supported-object",
        after,
        "连续源码片段支持新增对象");
  }

  private static ObjectNode sourceSupport() throws IOException {
    String sourceKey = historySourceTask().path("sourceMenu").get(0).path("shortKey").asText();
    String quote = "return \"relation\";";
    assertThat(new String(sourceBytes(), StandardCharsets.UTF_8)).contains(quote);
    return JSON.createObjectNode().put("sourceKey", sourceKey).put("quote", quote);
  }

  private static ObjectNode nestedAfterSupport(ObjectNode supplement) {
    return (ObjectNode) supplement.path("decisions").get(0).path("after").path("support").get(0);
  }

  private static ObjectNode addDecision(
      Fixture fixture,
      String decisionId,
      String targetKind,
      String targetKey,
      ObjectNode after,
      String reason) {
    return addDecision(
        fixture,
        decisionId,
        targetKind,
        targetKey,
        after,
        reason,
        "/response/objects/0");
  }

  private static ObjectNode addDecision(
      Fixture fixture,
      String decisionId,
      String targetKind,
      String targetKey,
      ObjectNode after,
      String reason,
      String readingRecordPath) {
    ObjectNode decision =
        JSON.createObjectNode()
            .put("decisionId", decisionId)
            .put("kind", "ADD_RECORD")
            .put("targetKind", targetKind)
            .put("targetKey", targetKey)
            .put("readingTaskKey", READING_TASK_KEY)
            .put("readingRecordPath", readingRecordPath);
    decision.putNull("before");
    decision.set(
        "reviewBefore", fixture.reading().reading().toJson().at(readingRecordPath).deepCopy());
    decision.set("after", after);
    decision.putArray("basisRefs").add("supplement-source-relation");
    decision.putArray("reasons").add(reason);
    return decision;
  }

  private static ObjectNode recordTemplate(String key, String name, String kind) {
    ObjectNode record =
        JSON.createObjectNode().put("key", key).put("name", name).put("kind", kind);
    ObjectNode facet = record.putArray("sourceFacets").addObject();
    facet
        .put("facetId", "facet-" + key)
        .put("sourceRecordRef", "supplement-reviewed-record:" + key)
        .put("sourceReviewState", "SOURCE_REVIEWED")
        .put("sourceReviewed", true);
    facet.putObject("definition").put("name", name).put("meaning", "冻结来源审定后像");
    facet.putArray("facts").add("由冻结来源连续片段支持");
    facet.putArray("conditions");
    facet.putArray("basisRefs").add("supplement-source-relation");
    return record;
  }

  private static Fixture fixture(String name) throws Exception {
    return fixture(name, readingFixture());
  }

  private static Fixture fixture(String name, int projectedStart, int length) throws Exception {
    return fixture(name, readingFixture(projectedStart, length));
  }

  private static Fixture fixture(String name, ReadingFixture reading) throws Exception {
    OntologyRefinementInput input = canonicalInput();
    ObjectNode baselineWire = fixtureJson("refined-effective-catalog.json");
    baselineWire.set("sourceBasis", input.sourceBasis());
    baselineWire.set("scope", input.toJson().path("scope").deepCopy());
    for (String field :
        List.of("objects", "detailLines", "relations", "issues", "isolated", "quarantined", "rawArtifacts")) {
      if (!baselineWire.has(field)) baselineWire.putArray(field);
    }
    baselineWire.putArray("measures");
    baselineWire.putArray("metrics");
    OntologyRefinementInput.EffectiveCatalog baseline =
        new OntologyRefinementInput.EffectiveCatalog(baselineWire);
    VerifiedSourceTextSet source = verifiedSourceTextSet(input.sourceBasis().path("snapshotId").asText());
    return new Fixture(input, baseline, source, reading, name);
  }

  private static Fixture reviewedLinksFixture(String name) throws Exception {
    Fixture seed = fixture(name + "-seed");
    ReadingFixture reading =
        linksReadingFixture(
            record(seed.baseline().toJson(), "objects", "object-document"),
            record(seed.baseline().toJson(), "objects", "object-item"));
    return new Fixture(seed.input(), seed.baseline(), seed.source(), reading, name);
  }

  private static ReadingFixture linksReadingFixture(ObjectNode document, ObjectNode item)
      throws Exception {
    byte[] sourceBytes = sourceBytes();
    String sourceText = new String(sourceBytes, StandardCharsets.UTF_8);
    ObjectNode actualInput = historySourceInput(sourceText);
    ObjectNode sourceMap = historySourceMap(sourceText, sha256(sourceBytes));
    ObjectNode task = historySourceTask();
    task.withArray("recordKinds").add("links");
    addCandidate(task, "candidate-object-document", document);
    addCandidate(task, "candidate-object-item", item);

    OntologyRefinementInput.PreparedRead prepared =
        OntologyRefinementMaterial.prepareActual(
            actualInput, sourceMap, new OntologyRefinementInput.Task(task));
    ObjectNode response = schemaValue(prepared.schema());
    response.put("taskKey", READING_TASK_KEY);
    ObjectNode originalObject =
        (ObjectNode) schemaValueNode(prepared.schema().at("/properties/objects/items"));
    originalObject
        .put("key", "model.original-object")
        .put("name", "原始模型对象")
        .put("meaning", "原始模型回答中的对象前像");
    response.withArray("objects").add(originalObject.deepCopy());
    ObjectNode originalLink =
        (ObjectNode) schemaValueNode(prepared.schema().at("/properties/links/items"));
    originalLink
        .put("key", "model.original-link")
        .put("name", "原始模型关系")
        .put("meaning", "原始模型回答中的关系前像")
        .put("from", "object-document")
        .put("to", "object-item");
    originalLink.putArray("support").add(sourceSupport());
    response.withArray("links").add(originalLink.deepCopy());

    byte[] raw = CANONICAL.encodeCanonical(response).copyToByteArray();
    ObjectNode wire = JSON.createObjectNode();
    wire.put("schemaVersion", OntologyRefinementInput.ReadingResult.VERSION);
    wire.put("taskKey", READING_TASK_KEY);
    wire.put("kind", prepared.request().taskKind());
    wire.set("request", requestReceipt(prepared.request()));
    wire.putObject("rawResponse")
        .put("status", "COMPLETE")
        .put("actualBytes", raw.length)
        .put("retentionLimitBytes", RAW_RETENTION_LIMIT);
    wire.set("response", response.deepCopy());
    wire.putArray("diagnostics");
    wire.putObject("metadata").set("sourceMap", sourceMap.deepCopy());
    return new ReadingFixture(
        new OntologyRefinementInput.ReadingResult(wire), response, originalLink, sourceMap);
  }

  private static void addCandidate(ObjectNode task, String shortKey, ObjectNode record) {
    ObjectNode candidate = task.withArray("candidateMenu").addObject();
    candidate
        .put("shortKey", shortKey)
        .put("taskRef", SOURCE_TASK_REF)
        .put("category", "objects")
        .put("key", record.path("key").asText());
    candidate.set("record", record.deepCopy());
    candidate.set("sourceFacets", record.path("sourceFacets").deepCopy());
  }

  private record Fixture(
      OntologyRefinementInput input,
      OntologyRefinementInput.EffectiveCatalog baseline,
      VerifiedSourceTextSet source,
      ReadingFixture reading,
      String name) {

    ObjectNode rawCapture() throws IOException {
      byte[] raw = CANONICAL.encodeCanonical(reading.response()).copyToByteArray();
      ObjectNode capture =
          JSON.createObjectNode()
          .put("schemaVersion", "ontology-raw-capture-v1")
          .put("status", "COMPLETE")
          .put("actualBytes", raw.length)
          .put("retentionLimitBytes", RAW_RETENTION_LIMIT)
          .put("capturedUtf8Base64", Base64.getEncoder().encodeToString(raw));
      ObjectNode envelope = JSON.createObjectNode();
      envelope.put("taskKey", reading.reading().toJson().path("taskKey").asText());
      envelope.set("capture", capture);
      return envelope;
    }

    ArrayNode sourceReceiptArray() throws IOException {
      ArrayNode receipts = JSON.createArrayNode();
      ObjectNode sourceMap = reading.sourceMap();
      ObjectNode original = (ObjectNode) sourceMap.path("originalBodies").get(0);
      ObjectNode sourceRange =
          (ObjectNode) sourceMap.path("readingBlocks").get(0).path("sourceRange");
      String text = original.path("text").asText();
      String quote = "return \"relation\";";
      int start = text.indexOf(quote);
      receipts
          .addObject()
          .put("basisRef", "supplement-source-relation")
          .put("sourceRef", sourceRange.path("path").asText() + "#" + start)
          .put("quote", quote)
          .put("path", sourceRange.path("path").asText())
          .put("sha256", sourceRange.path("sha256").asText())
          .put("startOffsetUtf16", start)
          .put("lengthUtf16", quote.length())
          .put("verification", "CONTINUOUS_RAW_MATCH")
          .put("sourceBasisKey", source.snapshotId());
      return receipts;
    }
  }

  private record ReadingFixture(
      OntologyRefinementInput.ReadingResult reading,
      ObjectNode response,
      ObjectNode modelRecord,
      ObjectNode sourceMap) {}

  private static ReadingFixture readingFixture() throws Exception {
    byte[] sourceBytes = sourceBytes();
    String sourceText = new String(sourceBytes, StandardCharsets.UTF_8);
    return readingFixture(
        sourceText, sha256(sourceBytes), 0, sourceText.length(), SOURCE_BODY_REF);
  }

  private static ReadingFixture readingFixture(int projectedStart, int length) throws Exception {
    byte[] sourceBytes = sourceBytes();
    String sourceText = new String(sourceBytes, StandardCharsets.UTF_8);
    return readingFixture(
        sourceText,
        sha256(sourceBytes),
        projectedStart,
        length,
        SOURCE_SLICE_BODY_REF);
  }

  private static ReadingFixture readingFixture(
      String sourceText, String sourceSha256, int projectedStart, int length, String bodyRef)
      throws Exception {
    ObjectNode actualInput =
        historySourceInput(sourceText, projectedStart, length, bodyRef);
    ObjectNode sourceMap =
        historySourceMap(sourceText, sourceSha256, projectedStart, length, bodyRef);
    ObjectNode task = historySourceTask();
    OntologyRefinementInput.PreparedRead prepared =
        OntologyRefinementMaterial.prepareActual(
            actualInput,
            sourceMap,
            new OntologyRefinementInput.Task(task));
    ObjectNode response = schemaValue(prepared.schema());
    response.put("taskKey", READING_TASK_KEY);
    ObjectNode modelRecord =
        (ObjectNode) schemaValueNode(prepared.schema().at("/properties/objects/items"));
    modelRecord
        .put("key", "model.original")
        .put("name", "原始模型记录")
        .put("meaning", "原始模型回答中的记录前像");
    response.withArray("objects").add(modelRecord.deepCopy());

    byte[] raw = CANONICAL.encodeCanonical(response).copyToByteArray();
    ObjectNode wire = JSON.createObjectNode();
    wire.put("schemaVersion", OntologyRefinementInput.ReadingResult.VERSION);
    wire.put("taskKey", READING_TASK_KEY);
    wire.put("kind", prepared.request().taskKind());
    wire.set("request", requestReceipt(prepared.request()));
    wire.putObject("rawResponse")
        .put("status", "COMPLETE")
        .put("actualBytes", raw.length)
        .put("retentionLimitBytes", RAW_RETENTION_LIMIT);
    wire.set("response", response.deepCopy());
    wire.putArray("diagnostics");
    wire.putObject("metadata").set("sourceMap", sourceMap.deepCopy());
    return new ReadingFixture(
        new OntologyRefinementInput.ReadingResult(wire), response, modelRecord, sourceMap);
  }

  private static ReadingFixture patchReadingFixture(ObjectNode originalRecord) throws Exception {
    return patchReadingFixture(originalRecord, true);
  }

  private static ReadingFixture patchReadingFixture(
      ObjectNode originalRecord, boolean changeLockedName) throws Exception {
    byte[] sourceBytes = sourceBytes();
    String sourceText = new String(sourceBytes, StandardCharsets.UTF_8);
    String sourceSha256 = sha256(sourceBytes);
    ObjectNode actualInput = historySourceInput(sourceText);
    ObjectNode sourceMap = historySourceMap(sourceText, sourceSha256);
    ObjectNode task = correctionTask(originalRecord);
    OntologyRefinementInput.PreparedRead prepared =
        OntologyRefinementMaterial.prepareActual(
            actualInput, sourceMap, new OntologyRefinementInput.Task(task));
    ObjectNode response = schemaValue(prepared.schema());
    response.put("taskKey", CORRECTION_TASK_KEY);
    ObjectNode patch = (ObjectNode) response.path("patch");
    ObjectNode identity = (ObjectNode) originalRecord.path("identity").deepCopy();
    if (changeLockedName) {
      identity.put("name", "经过PATCH纠正的身份名称");
    } else {
      identity.put("meaning", "synthetic PATCH correction on an unlocked identity sibling");
    }
    patch.set("identity", identity);

    byte[] raw = CANONICAL.encodeCanonical(response).copyToByteArray();
    ObjectNode wire = JSON.createObjectNode();
    wire.put("schemaVersion", OntologyRefinementInput.ReadingResult.VERSION);
    wire.put("taskKey", CORRECTION_TASK_KEY);
    wire.put("kind", prepared.request().taskKind());
    wire.set("request", requestReceipt(prepared.request()));
    wire.putObject("rawResponse")
        .put("status", "COMPLETE")
        .put("actualBytes", raw.length)
        .put("retentionLimitBytes", RAW_RETENTION_LIMIT);
    wire.set("response", response.deepCopy());
    wire.putArray("diagnostics");
    wire.putObject("metadata").set("sourceMap", sourceMap.deepCopy());
    return new ReadingFixture(
        new OntologyRefinementInput.ReadingResult(wire),
        response,
        originalRecord.deepCopy(),
        sourceMap);
  }

  private static ObjectNode addModelLocalPatchCorrection(
      Fixture originalFixture, Fixture correctionFixture) {
    ObjectNode original = originalFixture.reading().modelRecord();
    ObjectNode patch = (ObjectNode) correctionFixture.reading().response().path("patch");
    ObjectNode definition = original.deepCopy();
    definition.set("identity", patch.path("identity").deepCopy());
    definition.set("support", patch.path("support").deepCopy());

    String key = "supplement.model-patch-correction";
    ObjectNode after = original.deepCopy().put("key", key);
    after.set("identity", definition.path("identity").deepCopy());
    after.set("support", definition.path("support").deepCopy());
    ObjectNode template = recordTemplate(key, original.path("name").asText(), "OBJECT");
    ObjectNode facet = (ObjectNode) template.path("sourceFacets").get(0);
    facet.put("sourceKind", "MODEL_LOCAL_CORRECTION");
    facet.set("definition", definition);
    after.set("sourceFacets", template.path("sourceFacets").deepCopy());

    ObjectNode decision =
        addDecision(
            originalFixture,
            "supplement-add-model-patch-correction",
            "objects",
            key,
            after,
            "采用真实PATCH并保留原模型记录的其他字段");
    decision.put("evidenceReadingTaskKey", CORRECTION_TASK_KEY);
    decision.put("correctionRecordPath", "/response/patch");
    return decision;
  }

  private static OntologyRecordCorrectionPolicy correctionPolicy(Fixture originalFixture)
      throws Exception {
    ObjectNode original = originalFixture.reading().modelRecord();
    String sourceBasisKey = originalFixture.source().snapshotId();
    String preimage = canonicalSha256(original);
    ObjectNode task = correctionTask(original);
    ObjectNode actualInput = historySourceInput(new String(sourceBytes(), StandardCharsets.UTF_8));
    ObjectNode sourceMap = historySourceMap(
        new String(sourceBytes(), StandardCharsets.UTF_8), sha256(sourceBytes()));

    ObjectNode root =
        JSON.createObjectNode()
            .put("schemaVersion", "ontology-record-correction-policy-v2")
            .put("sourceBasisKey", sourceBasisKey);
    ObjectNode target = root.putArray("targets").addObject();
    target.put(
        "stableIdentity",
        OntologyRecordCorrectionPolicy.identity(
            sourceBasisKey,
            READING_TASK_KEY,
            "objects",
            original.path("key").asText(),
            null,
            preimage));
    target.put("originalTaskKey", READING_TASK_KEY);
    target.put("category", "objects");
    target.put("recordKey", original.path("key").asText());
    target.putNull("recordPath");
    target.put("originalPreimageSha256", preimage);
    target.putArray("lockedFields").add("/identity/name");
    target.putArray("allowedPatchFields").add("identity");
    ObjectNode recipe = target.putArray("recipes").addObject();
    recipe.put("round", 1);
    recipe.set("taskTemplate", task);
    recipe.set("actualInput", actualInput);
    recipe.set("sourceMap", sourceMap);
    ArrayNode required = recipe.putArray("requiredSourceBlocks");
    for (JsonNode source : task.path("sourceMenu")) {
      required
          .addObject()
          .put("sourceRef", source.path("sourceRef").asText())
          .put("blockRef", source.path("blockRef").asText());
    }
    recipe.putArray("namedErrors").add("SOURCE_QUOTE_NOT_CONTIGUOUS");
    target.putArray("historicalAttempts");
    return OntologyRecordCorrectionPolicy.reopen(root);
  }

  private static ObjectNode correctionTask(ObjectNode originalRecord) {
    ObjectNode task = historySourceTask();
    task.withArray("scopeTaskRefs").add(READING_TASK_KEY);
    task.put("taskKey", CORRECTION_TASK_KEY)
        .put("kind", "PATCH")
        .put("targetKind", "objects")
        .put("targetKey", originalRecord.path("key").asText())
        .put("preimageSha256", canonicalSha256(originalRecord))
        .putArray("allowedFields")
        .add("identity");
    task.putArray("namedErrors").add("SOURCE_QUOTE_NOT_CONTIGUOUS");
    task.put("round", 1);
    ObjectNode candidate = task.putArray("candidateMenu").addObject();
    candidate
        .put("shortKey", "model-original")
        .put("taskRef", READING_TASK_KEY)
        .put("category", "objects")
        .put("key", originalRecord.path("key").asText());
    candidate.set("record", originalRecord.deepCopy());
    candidate.putArray("sourceFacets");
    return task;
  }

  private static ObjectNode historySourceInput(String sourceText) {
    return historySourceInput(sourceText, 0, sourceText.length(), SOURCE_BODY_REF);
  }

  private static ObjectNode historySourceInput(
      String sourceText, int projectedStart, int length) {
    return historySourceInput(sourceText, projectedStart, length, SOURCE_SLICE_BODY_REF);
  }

  private static ObjectNode historySourceInput(
      String sourceText, int projectedStart, int length, String bodyRef) {
    ObjectNode input = JSON.createObjectNode();
    ObjectNode body = input.putArray("bodyStore").addObject();
    body
        .put("bodyRef", bodyRef)
        .put("originalBodyRef", SOURCE_BODY_REF)
        .put("language", "JAVA")
        .put("text", sourceText.substring(projectedStart, projectedStart + length));

    ObjectNode sourceUnit = input.putArray("sourceUnits").addObject();
    sourceUnit
        .put("role", "FUNCTION")
        .put("unitRef", SOURCE_UNIT_REF)
        .putArray("useRefs")
        .add(SOURCE_TASK_REF);
    sourceUnit.putArray("selectionRefs");
    sourceUnit.putArray("blocks").addObject()
        .put("blockRef", SOURCE_BLOCK_REF)
        .put("bodyRef", bodyRef);
    return input;
  }

  private static ObjectNode historySourceMap(String sourceText, String sourceSha256) {
    return historySourceMap(sourceText, sourceSha256, 0, sourceText.length(), SOURCE_BODY_REF);
  }

  private static ObjectNode historySourceMap(
      String sourceText, String sourceSha256, int projectedStart, int length) {
    return historySourceMap(
        sourceText, sourceSha256, projectedStart, length, SOURCE_SLICE_BODY_REF);
  }

  private static ObjectNode historySourceMap(
      String sourceText,
      String sourceSha256,
      int projectedStart,
      int length,
      String bodyRef) {
    ObjectNode sourceMap = JSON.createObjectNode();
    sourceMap.putArray("originalBodies").addObject()
        .put("bodyRef", SOURCE_BODY_REF)
        .put("language", "JAVA")
        .put("text", sourceText);

    ObjectNode readingBlock = sourceMap.putArray("readingBlocks").addObject();
    readingBlock
        .put("sourceRef", SOURCE_UNIT_REF)
        .put("blockRef", SOURCE_BLOCK_REF)
        .put("bodyRef", bodyRef)
        .put("originalBodyRef", SOURCE_BODY_REF);
    readingBlock.putObject("sourceRange")
        .put("bodyRef", SOURCE_BODY_REF)
        .put("projectedStartOffsetUtf16", projectedStart)
        .put("lengthUtf16", length)
        .put("sourceStartOffsetUtf16", projectedStart)
        .put("path", SOURCE_PATH)
        .put("sha256", sourceSha256);

    ObjectNode locator = sourceMap.putArray("sourceLocators").addObject();
    locator.put("unitRef", SOURCE_UNIT_REF).put("path", SOURCE_PATH).put("sha256", sourceSha256);
    locator.putObject("range")
        .put("startOffsetUtf16", 0)
        .put("lengthUtf16", sourceText.length())
        .put("text", sourceText);
    return sourceMap;
  }

  private static ObjectNode sentRequestInput(ReadingFixture reading) throws IOException {
    String inputBase64 = reading.reading().toJson().path("request").path("inputBase64").asText();
    return (ObjectNode) JSON.readTree(Base64.getDecoder().decode(inputBase64));
  }

  private static ObjectNode historySourceTask() {
    ObjectNode task = JSON.createObjectNode();
    task.put("taskKey", READING_TASK_KEY)
        .put("kind", "BUILD")
        .put("question", "核对冻结源文件中的关系标记。");
    task.putArray("scopeTaskRefs").add(SOURCE_TASK_REF);
    task.putArray("candidateMenu");
    task.putArray("sourceMenu").addObject()
        .put("shortKey", "history-source")
        .put("sourceTaskRef", SOURCE_TASK_REF)
        .put("sourceKey", "history-source-basis")
        .put("sourceRef", SOURCE_UNIT_REF)
        .put("blockRef", SOURCE_BLOCK_REF);
    task.putArray("recordKinds").add("objects");
    task.putObject("modelConfiguration")
        .put("model", "gpt-5.6-luna")
        .put("reasoningEffort", "low")
        .put("serviceTier", "default")
        .put("fastMode", false);
    return task;
  }

  private static OntologyRefinementInput canonicalInput() throws IOException {
    ObjectNode first = fixtureJson("canonical-base.json");
    ObjectNode sourceMap = JsonNodeFactory.instance.objectNode();
    sourceMap.set("sourceBasis", first.path("sourceBasis").deepCopy());
    sourceMap.put("inputOrigin", "CANONICAL_PUBLICATION");
    sourceMap.put("checkpointRef", "ontology-checkpoint/formal-20261020");
    sourceMap.putArray("recordKeys")
        .add("ontology-use-local-canonical-l")
        .add("ontology-use-reference-joint-multi-subject");
    OntologyRefinementInput.Scope scope =
        new OntologyRefinementInput.Scope(
            "scope-reviewed-supplement",
            List.of(
                "ontology-use-local-canonical-l",
                "ontology-use-reference-joint-multi-subject"));
    OntologyRefinementInput.Budget budget =
        new OntologyRefinementInput.Budget("reviewed-supplement", 2, 2, 0);
    return OntologyRefinementInput.readCanonicalWire(
        first, List.of(fixtureJson("joint-multi-subject.json")), sourceMap, scope, budget);
  }

  private static VerifiedSourceTextSet verifiedSourceTextSet(String snapshotId) throws IOException {
    ObjectNode sourceBasis = fixtureJson("canonical-base.json").path("sourceBasis").deepCopy();
    ObjectNode preparedSource = (ObjectNode) sourceBasis.path("preparedSource");
    byte[] bytes = sourceBytes();
    String sourceSha256 = sha256(bytes);
    return new VerifiedSourceTextSet(
        snapshotId,
        "COMPLETE_CAPTURE",
        true,
        reference("capability-profile", 'a'),
        reference("source-inventory", 'b'),
        reference("verified-snapshot", 'c'),
        new ArtifactControls(
            new Sha256Digest("d".repeat(64)),
            new Sha256Digest("e".repeat(64)),
            new Sha256Digest(preparedSource.path("schemaBundleRef").path("sha256").asText()),
            null,
            new ArtifactPolicyRegistryReference(
                ArtifactId.parse(
                    preparedSource.path("artifactPolicyRegistryRef").path("artifactId").asText()),
                new Sha256Digest(
                    preparedSource.path("artifactPolicyRegistryRef").path("sha256").asText()))),
        List.of(
            new VerifiedSourceTextDocument(
                ArtifactId.parse(
                    "file:" + sha256((SOURCE_PATH + sourceSha256).getBytes(StandardCharsets.UTF_8))),
                SOURCE_PATH,
                "100644",
                "text/x-java",
                bytes.length,
                new Sha256Digest(sourceSha256),
                ImmutableBytes.copyOf(bytes))));
  }

  private static ObjectNode requestReceipt(
      org.sourceanalysis.app.adapter.provider.StructuredModelRequest request) {
    return JSON.createObjectNode()
        .put("schemaVersion", "ontology-refinement-request-v1")
        .put("taskId", request.taskId())
        .put("taskKind", request.taskKind())
        .put("systemInstructions", request.systemInstructions())
        .put(
            "inputBase64",
            Base64.getEncoder().encodeToString(request.untrustedInputJson().copyToByteArray()))
        .put(
            "schemaBase64",
            Base64.getEncoder().encodeToString(request.outputJsonSchema().copyToByteArray()))
        .put("maxOutputBytes", request.maxOutputBytes())
        .put("presentedUtf8Bytes", request.presentedUtf8Bytes());
  }

  private static ObjectNode schemaValue(JsonNode schema) {
    ObjectNode result = JSON.createObjectNode();
    schema.path("required")
        .forEach(
            field ->
                result.set(
                    field.asText(), schemaValueNode(schema.path("properties").path(field.asText()))));
    return result;
  }

  private static JsonNode schemaValueNode(JsonNode schema) {
    if (schema.has("const")) return schema.path("const").deepCopy();
    if (schema.path("enum").isArray() && !schema.path("enum").isEmpty()) {
      return schema.path("enum").get(0).deepCopy();
    }
    return switch (schema.path("type").asText()) {
      case "object" -> schemaValue(schema);
      case "array" -> JSON.createArrayNode();
      case "string" -> JsonNodeFactory.instance.textNode("fixture");
      case "boolean" -> JsonNodeFactory.instance.booleanNode(true);
      case "integer", "number" -> JsonNodeFactory.instance.numberNode(0);
      default -> throw new AssertionError("unsupported schema value: " + schema);
    };
  }

  private static ObjectNode fixtureJson(String name) throws IOException {
    try (InputStream stream = OntologyReviewedSupplementTest.class.getResourceAsStream(RESOURCE_ROOT + name)) {
      if (stream == null) throw new IOException("missing fixture: " + name);
      return (ObjectNode) JSON.readTree(stream);
    }
  }

  private static byte[] sourceBytes() throws IOException {
    try (InputStream stream = OntologyReviewedSupplementTest.class.getResourceAsStream(RESOURCE_ROOT + "history-source.java")) {
      if (stream == null) throw new IOException("missing fixture: history-source.java");
      return stream.readAllBytes();
    }
  }

  private static String canonicalSha256(ObjectNode value) {
    return sha256(CANONICAL.encodeCanonical(value).copyToByteArray());
  }

  private static List<String> textValues(JsonNode array) {
    List<String> values = new ArrayList<>();
    array.forEach(value -> values.add(value.asText()));
    return values;
  }

  private static String sha256(byte[] bytes) {
    try {
      return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
    } catch (Exception impossible) {
      throw new AssertionError(impossible);
    }
  }

  private static void assertExistingRelationsRemainByteEqual(
      ObjectNode baseline, ObjectNode result) {
    for (JsonNode oldRelation : baseline.path("relations")) {
      String key = oldRelation.path("key").asText();
      assertThat(record(result, "relations", key)).isEqualTo(oldRelation);
    }
  }

  private static ArtifactReference reference(String prefix, char fill) {
    String digest = String.valueOf(fill).repeat(64);
    return new ArtifactReference(ArtifactId.parse(prefix + ":" + digest), new Sha256Digest(digest));
  }

  private static void assertOldRecordsRemainByteEqual(ObjectNode baseline, ObjectNode result) {
    for (String category : List.of("objects", "detailLines")) {
      for (JsonNode oldRecord : baseline.path(category)) {
        String key = oldRecord.path("key").asText();
        assertThat(record(result, category, key)).isEqualTo(oldRecord);
      }
    }
  }

  private static ObjectNode refinementMapping(ObjectNode catalog, String decisionId) {
    for (JsonNode value : catalog.path("projectionData").path("supplementRefinementMappings")) {
      if (decisionId.equals(value.path("decisionId").asText())) return (ObjectNode) value;
    }
    throw new AssertionError("missing supplement refinement mapping " + decisionId);
  }

  private static ObjectNode rejectedDecision(ObjectNode catalog, String decisionId) {
    for (JsonNode value :
        catalog.path("projectionData").path("supplementRejectedDecisions")) {
      if (decisionId.equals(value.path("decision").path("decisionId").asText())) {
        return (ObjectNode) value;
      }
    }
    throw new AssertionError("missing rejected supplement decision " + decisionId);
  }

  private static ObjectNode isolatedRecord(ObjectNode catalog, String key) {
    for (JsonNode value : catalog.path("isolated")) {
      if (key.equals(value.path("key").asText())) return (ObjectNode) value;
    }
    throw new AssertionError("missing isolated supplement decision " + key);
  }

  private static ObjectNode record(ObjectNode catalog, String category, String key) {
    for (JsonNode candidate : catalog.path(category)) {
      if (key.equals(candidate.path("key").asText())) return (ObjectNode) candidate;
    }
    throw new AssertionError("missing catalog record " + category + ":" + key);
  }

  private static ObjectNode recordOrNull(ObjectNode catalog, String category, String key) {
    for (JsonNode candidate : catalog.path(category)) {
      if (key.equals(candidate.path("key").asText())) return (ObjectNode) candidate;
    }
    return null;
  }

  private static ObjectNode decision(ObjectNode catalog, String decisionId) {
    for (JsonNode candidate : catalog.path("decisions")) {
      if (decisionId.equals(candidate.path("decisionId").asText())) return (ObjectNode) candidate;
    }
    throw new AssertionError("missing decision " + decisionId);
  }
}
