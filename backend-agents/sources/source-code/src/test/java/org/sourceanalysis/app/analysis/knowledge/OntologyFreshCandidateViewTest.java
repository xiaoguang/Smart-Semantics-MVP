package org.sourceanalysis.app.analysis.knowledge;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.networknt.schema.SchemaRegistry;
import com.networknt.schema.SpecificationVersion;
import java.io.InputStream;
import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.sourceanalysis.app.analysis.inventory.VerifiedSourceTextSet;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyEvidenceCorpus;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyRecordRef;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyProfile;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyRequestFactory;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyResultValidator;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologySchemaFactory;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologySourceSupport;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUseKind;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUseMaterials;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUsePrerequisites;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUseResponse;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUseValidationReport;
import org.sourceanalysis.app.analysis.interpretation.ontology.PreparedOntologyUseRequest;
import org.sourceanalysis.app.analysis.interpretation.ontology.UseTaskManifest;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;
import org.sourceanalysis.app.runtime.SelectedSourceBasis;

/** Direct typed-address and graph projection counterexamples for fresh v8 candidate views. */
class OntologyFreshCandidateViewTest {
  private static final ObjectMapper JSON = new ObjectMapper();
  private static final CanonicalJsonCodec CANONICAL = new CanonicalJsonCodec();
  private static final String TASK_REF = "ontology-use-local-canonical-l";
  private static final String COMPUTATION_TASK_REF = "ontology-use-computation-candidate-view-c";
  private static final String SLOT = "slot-ticket-view";

  @Test
  void projectsTypedLocalAddressesAndCollapsesOnlyExplicitDetailLinesInTheGraph()
      throws Exception {
    ObjectNode localResponse = localResponseWithTypedLinks();
    ObjectNode localInput = localInput(TASK_REF);
    ObjectNode localSchema =
        (ObjectNode) OntologySchemaFactory.forUseTask(OntologyUseKind.LOCAL, TASK_REF, localInput);
    OntologyUseResponse parsedLocal =
        OntologyUseResponse.parse(CANONICAL.encodeCanonical(localResponse), localSchema);
    String responseFingerprint = sha256(parsedLocal.canonicalJson().copyToByteArray());
    List<OntologyRecordRef> directory =
        OntologyUsePrerequisites.completeRecordDirectory(
            TASK_REF, OntologyUseKind.LOCAL, parsedLocal.toJson());

    OntologyRefinementInput input =
        refinementInput(parsedLocal.toJson(), responseFingerprint, directory);
    ObjectNode inputBefore = input.toJson();
    String capturedRaw =
        new String(CANONICAL.encodeCanonical(localResponse).copyToByteArray(), StandardCharsets.UTF_8);
    assertThat(inputBefore.path("rawArtifacts").get(0).path("rawBytes").asText())
        .isEqualTo(capturedRaw);
    List<ObjectNode> localCandidates = input.canonicalCandidateMenu(List.of(TASK_REF));
    ObjectNode productCandidate = candidateAt(localCandidates, "/ontology/entities/0");
    ObjectNode warehouseCandidate = candidateAt(localCandidates, "/ontology/entities/2");
    assertThat(inputBefore.path("records").get(0).path("recordKeys").findValuesAsText("category"))
        .contains("entities", "identities", "properties", "relations");
    assertThat(inputBefore.path("records").get(0).path("recordKeys").findValuesAsText("path"))
        .contains("/ontology/relations/0", "/ontology/relations/1");

    PreparedFixture preparedFixture = preparedFixture(input, productCandidate, localCandidates);
    OntologyRefinementInput.PreparedRead prepared =
        OntologyRefinementMaterial.prepareActualV2(
            preparedFixture.actualInput(),
            preparedFixture.sourceMap(),
            new OntologyRefinementInput.Task(preparedFixture.task()));
    ObjectNode response = v2Response(productCandidate, warehouseCandidate);
    assertThat(
            SchemaRegistry.withDefaultDialect(SpecificationVersion.DRAFT_2020_12)
                .getSchema(prepared.schema())
                .validate(response))
        .as("the neutral fixed-slot overlay response follows the existing v2 contract")
        .isEmpty();

    OntologyRefinementInput.ReadingResult reading = readingResult(prepared, response);
    OntologyRefinementInput.EffectiveCatalog baseline =
        OntologyRefinementOverlay.apply(input, List.of());
    ObjectNode baselineWire = baseline.toJson();
    addExistingObject(baselineWire, "fixture-product", "Product");
    addExistingObject(baselineWire, "fixture-warehouse", "Warehouse");
    OntologyRefinementInput.EffectiveCatalog withExistingEndpoints =
        OntologyRefinementInput.EffectiveCatalog.reopen(baselineWire);
    OntologyRefinementInput.EffectiveCatalog effective =
        OntologyRefinementOverlay.apply(input, withExistingEndpoints, List.of(reading));
    ObjectNode effectiveWithUnselectedRelation = effective.toJson();
    effectiveWithUnselectedRelation
        .withArray("relations")
        .addObject()
        .put("key", "fixture-unselected-shared-endpoint-relation")
        .put("from", productCandidate.path("key").asText())
        .put("to", "fixture-product")
        .put("meaning", "Neutral unselected relation sharing one object endpoint.");
    effective = OntologyRefinementInput.EffectiveCatalog.reopen(effectiveWithUnselectedRelation);
    ObjectNode effectiveBefore = effective.toJson();

    ObjectNode view = OntologyFreshCandidateView.project(input, effective);
    JsonNode projected = view.path("effectiveCatalog");
    JsonNode normalizedObjects =
        view.path("presentationData").path("normalizedRecords").path("objects");
    for (JsonNode object : projected.path("objects")) {
      assertThat(directMatches(normalizedObjects, "key", object.path("key").asText()))
          .as("normalized records must include the final owner/parent fields for %s", object.path("key"))
          .containsExactly(object);
    }
    assertThat(projected.path("scenarios"))
        .as("without an explicit source scenario, projection does not invent one")
        .isEmpty();
    assertThat(projected.path("overviewGraph").path("edges").findValuesAsText("relationKey"))
        .as("the global graph contains the deliberately unselected common-endpoint relation")
        .contains("fixture-unselected-shared-endpoint-relation");
    assertThat(projected.path("scopes")).hasSize(1);
    JsonNode localScope = directMatches(projected.path("scopes"), "name", "fixture process").get(0);
    assertThat(localScope.path("key").asText())
        .isEqualTo("source-scope:" + sha256(TASK_REF.getBytes(StandardCharsets.UTF_8)));
    List<String> expectedSourceRecordKeys =
        directory.stream()
            .map(
                reference ->
                    canonicalRecordKey(
                        reference.taskRef(),
                        reference.category(),
                        reference.path(),
                        responseFingerprint))
            .toList();
    assertThat(arrayTextValues(localScope.path("records")))
        .containsExactlyElementsOf(expectedSourceRecordKeys);
    List<String> expectedSourceObjectKeys =
        directory.stream()
            .filter(reference -> "entities".equals(reference.category()))
            .map(
                reference ->
                    canonicalRecordKey(
                        reference.taskRef(),
                        reference.category(),
                        reference.path(),
                        responseFingerprint))
            .toList();
    assertThat(arrayTextValues(localScope.path("objects")))
        .containsExactlyElementsOf(expectedSourceObjectKeys);
    List<String> expectedSourceRelationKeys =
        directory.stream()
            .filter(reference -> "relations".equals(reference.category()))
            .map(
                reference ->
                    canonicalRecordKey(
                        reference.taskRef(),
                        reference.category(),
                        reference.path(),
                        responseFingerprint))
            .toList();
    assertThat(arrayTextValues(localScope.path("relationRefs")))
        .containsExactlyElementsOf(expectedSourceRelationKeys);
    JsonNode scopedGraph = localScope.at("/view/graph");
    assertThat(scopedGraph.path("nodes").findValuesAsText("key"))
        .as("a source scope owns only its exact task objects and explicit relation endpoints")
        .containsExactlyElementsOf(expectedSourceObjectKeys);
    assertThat(scopedGraph.path("edges").findValuesAsText("relationKey"))
        .as("scope graph edges follow explicit source relation membership")
        .containsExactlyElementsOf(expectedSourceRelationKeys);
    for (JsonNode edge : scopedGraph.path("edges")) {
      assertThat(expectedSourceObjectKeys)
          .contains(edge.path("from").asText(), edge.path("to").asText());
    }

    List<JsonNode> sameNameObjects =
        directMatches(projected.path("objects"), "businessName", "Shared inventory record");
    assertThat(sameNameObjects).hasSize(2);
    assertThat(sameNameObjects.get(0).path("key").asText())
        .isNotEqualTo(sameNameObjects.get(1).path("key").asText());
    assertThat(sameNameObjects).extracting(value -> value.path("responsibility").asText())
        .containsExactlyInAnyOrder(
            "First same-name entity responsibility.",
            "Second same-name entity responsibility.");

    JsonNode owner =
        directMatches(
                projected.path("objects"),
                "responsibility",
                "First same-name entity responsibility.")
            .get(0);
    String ownerKey = owner.path("key").asText();
    JsonNode property = directMatches(owner.path("properties"), "businessName", "fixture property").get(0);
    assertThat(property.path("ownerRef").asText()).isEqualTo(ownerKey);
    assertThat(property.path("meaning").asText()).isEqualTo("neutral concrete property");
    JsonNode identity = directMatches(owner.path("identities"), "identityKind", "INTERNAL_ID").get(0);
    assertThat(identity.path("ownerRef").asText()).isEqualTo(ownerKey);
    assertThat(identity.path("fields")).isNotEmpty();

    JsonNode firstCanonicalRelation =
        directMatches(projected.path("relations"), "businessName", "Canonical product-to-warehouse")
            .get(0);
    JsonNode secondCanonicalRelation =
        directMatches(projected.path("relations"), "businessName", "Canonical warehouse-to-product")
            .get(0);
    String productKey =
        directMatches(projected.path("objects"), "responsibility", "First same-name entity responsibility.")
            .get(0)
            .path("key")
            .asText();
    String secondProductKey =
        directMatches(projected.path("objects"), "responsibility", "Second same-name entity responsibility.")
            .get(0)
            .path("key")
            .asText();
    String warehouseKey =
        directMatches(projected.path("objects"), "businessName", "Warehouse entity")
            .get(0)
            .path("key")
            .asText();
    assertThat(firstCanonicalRelation.path("from").asText()).isEqualTo(productKey);
    assertThat(firstCanonicalRelation.path("to").asText()).isEqualTo(warehouseKey);
    assertThat(secondCanonicalRelation.path("from").asText()).isEqualTo(warehouseKey);
    assertThat(secondCanonicalRelation.path("to").asText()).isEqualTo(secondProductKey);

    JsonNode document =
        directMatches(projected.path("objects"), "targetSlot", SLOT).stream()
            .filter(value -> "DOCUMENT".equals(value.path("kind").asText()))
            .findFirst()
            .orElseThrow();
    JsonNode detailLine = document.path("detailLines").get(0);
    String documentKey = document.path("key").asText();
    String detailLineKey = detailLine.path("key").asText();
    assertThat(detailLine.path("kind").asText()).isEqualTo("DETAIL_LINE");
    assertThat(detailLine.path("documentRef").asText()).isEqualTo(documentKey);
    assertThat(projected.path("overviewGraph").path("nodes").findValuesAsText("key"))
        .doesNotContain(detailLineKey)
        .contains(documentKey, "fixture-product", "fixture-warehouse");
    assertThat(projected.path("records").findValuesAsText("key")).contains(detailLineKey);

    List<JsonNode> proposedRelations =
        directMatches(projected.path("relations"), "targetSlot", SLOT);
    assertThat(directTextValues(projected.path("relations"), "businessName"))
        .containsSubsequence("Canonical product-to-warehouse", "Canonical warehouse-to-product");
    assertThat(proposedRelations.stream().map(value -> value.path("meaning").asText()).toList())
        .containsExactly(
            "Document owns detail line",
            "Detail line references product",
            "Warehouse supplies detail line",
            "Parallel detail-line product relation");
    assertThat(proposedRelations).hasSize(4);
    assertThat(scopedGraph.path("edges").findValuesAsText("relationKey"))
        .as("unrelated proposed relations do not enter a source scope by sharing object endpoints")
        .doesNotContainAnyElementsOf(
            proposedRelations.stream().map(OntologyFreshCandidateViewTest::relationKey).toList());
    assertThat(scopedGraph.path("edges").findValuesAsText("relationKey"))
        .doesNotContain("fixture-unselected-shared-endpoint-relation");
    assertThat(scopedGraph.path("nodes").findValuesAsText("key"))
        .doesNotContain("fixture-product");
    assertGraphEdge(
        projected.path("overviewGraph").path("edges"),
        proposedRelations.get(1),
        documentKey,
        "fixture-product",
        detailLineKey);
    assertGraphEdge(
        projected.path("overviewGraph").path("edges"),
        proposedRelations.get(2),
        "fixture-warehouse",
        documentKey,
        detailLineKey);
    assertGraphEdge(
        projected.path("overviewGraph").path("edges"),
        proposedRelations.get(3),
        documentKey,
        "fixture-product",
        detailLineKey);
    assertGraphEdge(
        projected.path("overviewGraph").path("edges"),
        proposedRelations.get(0),
        documentKey,
        documentKey,
        detailLineKey);
    List<String> proposedRelationKeys =
        proposedRelations.stream().map(OntologyFreshCandidateViewTest::relationKey).toList();
    List<String> proposedEdgeKeys = new ArrayList<>();
    for (JsonNode edge : projected.path("overviewGraph").path("edges")) {
      if (proposedRelationKeys.contains(edge.path("relationKey").asText())) {
        proposedEdgeKeys.add(edge.path("relationKey").asText());
      }
    }
    assertThat(proposedEdgeKeys).containsExactlyElementsOf(proposedRelationKeys);
    assertThat(proposedRelations.get(1).path("connections").findValuesAsText("holderField"))
        .containsExactly("serviceTicketId", "policyId");

    JsonNode metric =
        directMatches(projected.path("records"), "name", "Repeated fixture operand metric").get(0);
    assertThat(metric.path("formula").path("operands").findValuesAsText("key"))
        .containsExactly("fixture-source-metric", "fixture-source-metric");
    assertThat(metric.path("adoptionState").asText()).isEqualTo("NOT_ADOPTED");
    assertThat(metric.path("candidateState").asText()).isEqualTo("CANDIDATE");
    assertThat(owner.path("candidateState").asText()).isEqualTo("CANDIDATE");
    assertThat(owner.path("adoptionState").asText()).isEqualTo("NOT_ADOPTED");
    assertThat(metric.path("owners").get(0).asText()).isEqualTo(productCandidate.path("key").asText());
    assertThat(metric.path("owners").get(1).asText())
        .isEqualTo(warehouseCandidate.path("key").asText());

    assertThat(effectiveBefore.path("rawArtifacts"))
        .isEqualTo(inputBefore.path("rawArtifacts"));
    assertThat(effectiveBefore.path("projectionData").path("candidateRecords").get(0)
            .path("record").path("legacyAdmission").asText())
        .isEqualTo("WITHHELD");
    assertThat(input.toJson()).isEqualTo(inputBefore);
    assertThat(effective.toJson()).isEqualTo(effectiveBefore);
    assertThat(view.toString()).doesNotContain(capturedRaw);
  }

  @Test
  void usesOnlyTheStoredBusinessQuestionAsMetricLabelAndKeepsNeutralFormulaBindings()
      throws Exception {
    ObjectNode localResponse = localResponseWithTypedLinks();
    ObjectNode localSchema =
        (ObjectNode) OntologySchemaFactory.forUseTask(OntologyUseKind.LOCAL, TASK_REF, localInput(TASK_REF));
    OntologyUseResponse parsedLocal =
        OntologyUseResponse.parse(CANONICAL.encodeCanonical(localResponse), localSchema);
    String responseFingerprint = sha256(parsedLocal.canonicalJson().copyToByteArray());
    List<OntologyRecordRef> directory =
        OntologyUsePrerequisites.completeRecordDirectory(
            TASK_REF, OntologyUseKind.LOCAL, parsedLocal.toJson());
    OntologyRefinementInput input =
        refinementInput(parsedLocal.toJson(), responseFingerprint, directory);
    OntologyRefinementInput.EffectiveCatalog baseline =
        OntologyRefinementOverlay.apply(input, List.of());
    ObjectNode effectiveWire = baseline.toJson();
    String question = "Does the fixture total change?";
    ObjectNode metric = effectiveWire.withArray("metrics").addObject();
    metric
        .put("key", "metric-neutral-question")
        .put("businessQuestion", question)
        .put("operator", "SUM")
        .put("explanation", "Neutral fixture metric explanation.");
    ObjectNode formula = metric.putObject("formula");
    formula
        .put("operator", "SUM")
        .put("explanation", "Neutral fixture formula explanation.")
        .put("expression", "sum(fixtureValue)");
    ObjectNode operand = formula.putArray("operands").addObject();
    operand.put("key", "measure-fixture-input");
    ObjectNode binding = operand.putObject("binding");
    binding.put("kind", "MEASURE").put("expression", "fixture quantity field");
    binding.putObject("context").put("scopeExpression", "Neutral fixture scope");
    ObjectNode explanationOnly = effectiveWire.withArray("metrics").addObject();
    explanationOnly
        .put("key", "metric-explanation-only")
        .put("businessQuestion", "What does the fixture explanation say?")
        .put("operator", "COUNT")
        .put("explanation", "Neutral explanation without a formula expression.");
    explanationOnly
        .putObject("formula")
        .put("operator", "COUNT")
        .put("explanation", "Neutral explanation without a formula expression.");

    OntologyRefinementInput.EffectiveCatalog withMetric =
        OntologyRefinementInput.EffectiveCatalog.reopen(effectiveWire);
    ObjectNode view = OntologyFreshCandidateView.project(input, withMetric);
    JsonNode projectedMetric =
        directMatches(view.path("effectiveCatalog").path("records"), "key", "metric-neutral-question")
            .get(0);

    assertThat(projectedMetric.path("businessQuestion").asText()).isEqualTo(question);
    assertThat(projectedMetric.path("businessName").isMissingNode()).isTrue();
    assertThat(projectedMetric.path("name").asText())
        .as("the saved question is the label; projection must not invent a metric name")
        .isEqualTo(question);
    assertThat(projectedMetric.path("formulaLabel").asText()).isEqualTo("sum(fixtureValue)");
    assertThat(projectedMetric.path("operator").asText()).isEqualTo("SUM");
    assertThat(projectedMetric.path("explanation").asText())
        .isEqualTo("Neutral fixture metric explanation.");
    assertThat(projectedMetric.at("/formula/operator").asText()).isEqualTo("SUM");
    assertThat(projectedMetric.at("/formula/explanation").asText())
        .isEqualTo("Neutral fixture formula explanation.");
    assertThat(projectedMetric.at("/formula/operands/0/binding/kind").asText())
        .isEqualTo("MEASURE");
    assertThat(projectedMetric.at("/formula/operands/0/binding/expression").asText())
        .isEqualTo("fixture quantity field");
    assertThat(projectedMetric.at("/formula/operands/0/binding/context/scopeExpression").asText())
        .isEqualTo("Neutral fixture scope");
    JsonNode explanationOnlyMetric =
        directMatches(
                view.path("effectiveCatalog").path("records"),
                "key",
                "metric-explanation-only")
            .get(0);
    assertThat(explanationOnlyMetric.path("operator").asText()).isEqualTo("COUNT");
    assertThat(explanationOnlyMetric.path("explanation").asText())
        .isEqualTo("Neutral explanation without a formula expression.");
    assertThat(explanationOnlyMetric.path("formulaLabel").isMissingNode()).isTrue();
    assertThat(explanationOnlyMetric.at("/formula/expression").isMissingNode()).isTrue();
  }

  @Test
  void technicalComputationAddressesAreNotBusinessGapsAndRealBusinessRelationIssuesRemain()
      throws Exception {
    ObjectNode computationInput =
        contractFixture(
            "computationInput", new Class<?>[] {String.class}, COMPUTATION_TASK_REF);
    ObjectNode computationResponse =
        contractFixture(
            "computationResponse",
            new Class<?>[] {String.class, boolean.class},
            COMPUTATION_TASK_REF,
            false);
    OntologyUseResponse parsedComputation =
        parseUseResponse(OntologyUseKind.COMPUTATION, COMPUTATION_TASK_REF, computationInput,
            computationResponse);
    List<OntologyRecordRef> computationDirectory =
        OntologyUsePrerequisites.completeRecordDirectory(
            COMPUTATION_TASK_REF, OntologyUseKind.COMPUTATION, parsedComputation.toJson());

    ObjectNode localResponse = localResponseWithTypedLinks();
    ((ArrayNode) localResponse.at("/ontology/relations"))
        .add(localRelation(0, 99, "Business relation with unresolved entity endpoint"));
    ObjectNode localInput = localInput(TASK_REF);
    OntologyUseResponse parsedLocal =
        parseUseResponse(OntologyUseKind.LOCAL, TASK_REF, localInput, localResponse);
    List<OntologyRecordRef> localDirectory =
        OntologyUsePrerequisites.completeRecordDirectory(
            TASK_REF, OntologyUseKind.LOCAL, parsedLocal.toJson());
    String localFingerprint = sha256(parsedLocal.canonicalJson().copyToByteArray());
    String unresolvedBusinessRelationKey =
        canonicalRecordKey(TASK_REF, "relations", "/ontology/relations/2", localFingerprint);
    String processStepKey =
        canonicalRecordKey(
            TASK_REF, "processSteps", "/ontology/processes/0/steps/0", localFingerprint);

    OntologyRefinementInput input =
        inputForOutcomes(
            List.of(
                new CanonicalOutcome(
                    COMPUTATION_TASK_REF, OntologyUseKind.COMPUTATION, parsedComputation.toJson(),
                    computationDirectory),
                new CanonicalOutcome(TASK_REF, OntologyUseKind.LOCAL, parsedLocal.toJson(),
                    localDirectory)));
    ObjectNode inputBefore = input.toJson();
    OntologyRefinementInput.EffectiveCatalog effective =
        OntologyRefinementOverlay.apply(input, List.of());
    ObjectNode effectiveBefore = effective.toJson();

    ObjectNode view = OntologyFreshCandidateView.project(input, effective);
    assertThat(computationDirectory.stream().map(OntologyRecordRef::category))
        .contains("queryResults", "calls", "branches");
    List<String> issueKeys = view.path("issues").findValuesAsText("recordRef");
    for (OntologyRecordRef technicalRecord : computationDirectory) {
      String technicalKey =
          canonicalRecordKey(
              technicalRecord.taskRef(), technicalRecord.category(), technicalRecord.path(),
              sha256(parsedComputation.canonicalJson().copyToByteArray()));
      assertThat(issueKeys)
          .as("technical COMPUTATION record %s is not a business gap", technicalRecord.category())
          .doesNotContain(technicalKey);
    }
    List<JsonNode> issues = new ArrayList<>();
    view.path("issues").forEach(issues::add);
    assertThat(issues)
        .anySatisfy(
            issue -> {
              assertThat(issue.path("recordRef").asText())
                  .isEqualTo(unresolvedBusinessRelationKey);
              assertThat(issue.path("code").asText())
                  .isEqualTo("RELATION_ENDPOINT_UNRESOLVED");
            })
        .anySatisfy(
            issue -> {
              assertThat(issue.path("recordRef").asText()).isEqualTo(processStepKey);
              assertThat(issue.path("code").asText())
                  .isEqualTo("UNPROJECTED_REGISTERED_processSteps");
            });
    assertThat(input.toJson()).isEqualTo(inputBefore);
    assertThat(effective.toJson()).isEqualTo(effectiveBefore);
  }

  @Test
  void projectsResolvedLocalDetailParentIntoDetailLinesAndRemapsGraphEdges() throws Exception {
    ObjectNode localResponse = localDetailResponseWithTypedParent();
    OntologyUseResponse parsedLocal =
        parseUseResponse(OntologyUseKind.LOCAL, TASK_REF, localInput(TASK_REF), localResponse);
    String responseFingerprint = sha256(parsedLocal.canonicalJson().copyToByteArray());
    List<OntologyRecordRef> directory =
        OntologyUsePrerequisites.completeRecordDirectory(
            TASK_REF, OntologyUseKind.LOCAL, parsedLocal.toJson());
    OntologyRefinementInput input =
        refinementInput(parsedLocal.toJson(), responseFingerprint, directory);
    ObjectNode inputBefore = input.toJson();
    OntologyRefinementInput.EffectiveCatalog effective =
        OntologyRefinementOverlay.apply(input, List.of());
    ObjectNode effectiveBefore = effective.toJson();

    String parentKey =
        canonicalRecordKey(
            TASK_REF, "entities", "/ontology/entities/0", responseFingerprint);
    String detailKey =
        canonicalRecordKey(
            TASK_REF, "entities", "/ontology/entities/1", responseFingerprint);
    String warehouseKey =
        canonicalRecordKey(
            TASK_REF, "entities", "/ontology/entities/2", responseFingerprint);
    String commodityKey =
        canonicalRecordKey(
            TASK_REF, "entities", "/ontology/entities/3", responseFingerprint);

    ObjectNode legacyView = OntologyFreshCandidateView.project(input, effective);
    JsonNode legacyCatalog = legacyView.path("effectiveCatalog");
    assertThat(legacyCatalog.path("overviewGraph").path("nodes").findValuesAsText("key"))
        .as("the producer-v8 projection keeps its historical detail interpretation")
        .contains(detailKey);
    assertThat(
            directMatches(legacyCatalog.path("objects"), "key", parentKey)
                .get(0)
                .path("detailLines")
                .size())
        .isZero();

    ObjectNode view = projectWithLocalDetailContent(input, effective);
    JsonNode catalog = view.path("effectiveCatalog");
    JsonNode parent = directMatches(catalog.path("objects"), "key", parentKey).get(0);
    assertThat(parent.path("role").asText()).isEqualTo("CURRENT");
    assertThat(parent.path("modelingKind").asText()).isEqualTo("BUSINESS_ENTITY");
    assertThat(parent.path("detailLines")).hasSize(1);
    JsonNode detail = directMatches(parent.path("detailLines"), "key", detailKey).get(0);
    assertThat(detail.path("businessName").asText()).isEqualTo("Neutral receipt detail");
    assertThat(detail.path("meaning").asText())
        .isEqualTo("Neutral detail record for a receipt fixture.");
    assertThat(detail.path("responsibility").asText())
        .isEqualTo("Neutral responsibility of the receipt detail.");
    assertThat(detail.path("role").asText()).isEqualTo("DETAIL");
    assertThat(detail.path("modelingKind").asText()).isEqualTo("BUSINESS_ENTITY");
    assertThat(detail.path("parentEntity").path("state").asText()).isEqualTo("RESOLVED");
    assertThat(detail.path("parentEntity").path("ref").path("path").asText())
        .isEqualTo("/ontology/entities/0");
    assertThat(detail.path("candidateState").asText()).isEqualTo("CANDIDATE");
    assertThat(detail.path("adoptionState").asText()).isEqualTo("NOT_ADOPTED");
    assertThat(detail.path("sourceReviewState").asText()).isEqualTo("UNREVIEWED");
    assertThat(detail.path("formalState").asText()).isEqualTo("NOT_FORMALLY_ADMITTED");
    assertThat(catalog.path("overviewGraph").path("nodes").findValuesAsText("key"))
        .as("the display line is nested under its parent and is not a main graph node")
        .doesNotContain(detailKey)
        .contains(parentKey, warehouseKey, commodityKey);
    assertThat(catalog.path("records").findValuesAsText("key"))
        .as("the original detail record remains available as a source record")
        .contains(detailKey);
    JsonNode localScope = directMatches(catalog.path("scopes"), "name", "fixture process").get(0);
    assertThat(arrayTextValues(localScope.path("objects")))
        .as("source scope membership continues to use the original typed entity addresses")
        .containsExactly(
            parentKey,
            detailKey,
            warehouseKey,
            commodityKey,
            canonicalRecordKey(
                TASK_REF, "entities", "/ontology/entities/4", responseFingerprint));
    JsonNode property = detail.path("properties").get(0);
    assertThat(detail.path("properties")).hasSize(1);
    assertThat(property.path("ownerRef").asText()).isEqualTo(detailKey);
    assertThat(property.path("businessName").asText()).isEqualTo("fixture property");
    assertThat(property.path("meaning").asText()).isEqualTo("neutral concrete property");
    assertThat(property.path("field").path("expression").asText()).isEqualTo("neutral.field");
    assertThat(property.path("readConditions")).hasSize(1);
    assertThat(property.path("writeConditions")).hasSize(1);
    JsonNode identity = detail.path("identities").get(0);
    assertThat(detail.path("identities")).hasSize(1);
    assertThat(identity.path("ownerRef").asText()).isEqualTo(detailKey);
    assertThat(identity.path("identityKind").asText()).isEqualTo("INTERNAL_ID");
    assertThat(identity.path("fields")).isNotEmpty();

    JsonNode detailCommodity =
        directMatches(
                catalog.path("relations"),
                "businessName",
                "Receipt detail references commodity")
            .get(0);
    JsonNode warehouseDetail =
        directMatches(
                catalog.path("relations"),
                "businessName",
                "Warehouse supplies receipt detail")
            .get(0);
    assertGraphEdge(
        catalog.path("overviewGraph").path("edges"),
        detailCommodity,
        parentKey,
        commodityKey,
        detailKey);
    assertGraphEdge(
        catalog.path("overviewGraph").path("edges"),
        warehouseDetail,
        warehouseKey,
        parentKey,
        detailKey);

    List<JsonNode> sameNameParents =
        directMatches(catalog.path("objects"), "businessName", "Neutral receipt document");
    assertThat(sameNameParents).hasSize(2);
    assertThat(sameNameParents.get(0).path("key").asText())
        .isNotEqualTo(sameNameParents.get(1).path("key").asText());
    assertThat(sameNameParents).extracting(value -> value.path("responsibility").asText())
        .containsExactlyInAnyOrder(
            "Neutral responsibility of the receipt header.",
            "Neutral responsibility of a separate same-name entity.");

    String capturedRaw =
        new String(
            CANONICAL.encodeCanonical(parsedLocal.toJson()).copyToByteArray(),
            StandardCharsets.UTF_8);
    assertThat(inputBefore.path("rawArtifacts").get(0).path("rawBytes").asText())
        .isEqualTo(capturedRaw);
    assertThat(input.toJson()).isEqualTo(inputBefore);
    assertThat(effective.toJson()).isEqualTo(effectiveBefore);
  }

  @Test
  void retainsNestedLocalDetailRecordsUnderTheirImmediateParentWithoutChangingRawState()
      throws Exception {
    ObjectNode localResponse = localDetailChainResponse();
    ProjectedLocal projected = projectLocalResponse(localResponse);
    JsonNode catalog = projected.view().path("effectiveCatalog");
    String parentKey =
        canonicalRecordKey(
            TASK_REF, "entities", "/ontology/entities/0", projected.responseFingerprint());
    String detailKey =
        canonicalRecordKey(
            TASK_REF, "entities", "/ontology/entities/1", projected.responseFingerprint());
    String nestedDetailKey =
        canonicalRecordKey(
            TASK_REF, "entities", "/ontology/entities/5", projected.responseFingerprint());

    JsonNode parent = directMatches(catalog.path("objects"), "key", parentKey).get(0);
    JsonNode parentLine = directMatches(parent.path("detailLines"), "key", detailKey).get(0);
    assertThat(parentLine.path("detailLines")).hasSize(1);
    assertThat(parentLine.path("detailLines").get(0).path("key").asText())
        .isEqualTo(nestedDetailKey);

    JsonNode middleRecord = directMatches(catalog.path("records"), "key", detailKey).get(0);
    assertThat(middleRecord.path("detailLines"))
        .as("the flat effective record for a detail keeps its immediate nested child reachable")
        .hasSize(1);
    assertThat(middleRecord.path("detailLines").get(0).path("key").asText())
        .isEqualTo(nestedDetailKey);
    assertThat(middleRecord.path("role").asText()).isEqualTo("DETAIL");
    assertThat(middleRecord.path("modelingKind").asText()).isEqualTo("BUSINESS_ENTITY");
    assertThat(middleRecord.path("parentEntity"))
        .isEqualTo(localResponse.at("/ontology/entities/1/parentEntity"));
    assertThat(middleRecord.path("candidateState").asText()).isEqualTo("CANDIDATE");
    assertThat(middleRecord.path("adoptionState").asText()).isEqualTo("NOT_ADOPTED");
    assertThat(middleRecord.path("sourceReviewState").asText()).isEqualTo("UNREVIEWED");
    assertThat(middleRecord.path("formalState").asText()).isEqualTo("NOT_FORMALLY_ADMITTED");

    JsonNode nestedRecord = directMatches(catalog.path("records"), "key", nestedDetailKey).get(0);
    assertThat(nestedRecord.path("parentEntity"))
        .isEqualTo(localResponse.at("/ontology/entities/5/parentEntity"));
    assertThat(nestedRecord.path("role").asText()).isEqualTo("DETAIL");
    assertThat(nestedRecord.path("candidateState").asText()).isEqualTo("CANDIDATE");
    assertThat(nestedRecord.path("adoptionState").asText()).isEqualTo("NOT_ADOPTED");
    assertThat(nestedRecord.path("sourceReviewState").asText()).isEqualTo("UNREVIEWED");
    assertThat(nestedRecord.path("formalState").asText()).isEqualTo("NOT_FORMALLY_ADMITTED");
    assertThat(catalog.path("overviewGraph").path("nodes").findValuesAsText("key"))
        .doesNotContain(detailKey, nestedDetailKey)
        .contains(parentKey);

    String capturedRaw =
        new String(
            CANONICAL.encodeCanonical(localResponse).copyToByteArray(),
            StandardCharsets.UTF_8);
    assertThat(projected.input().toJson().path("rawArtifacts").get(0).path("rawBytes").asText())
        .isEqualTo(capturedRaw);
  }

  @Test
  void keepsParticipantsAndDetailsWithUnusableParentsAsIndependentGraphObjects() throws Exception {
    List<InvalidParentFixture> invalidParents = new ArrayList<>();

    ObjectNode participant = localDetailResponseWithTypedParent();
    ((ObjectNode) participant.path("ontology").path("entities").get(1))
        .put("role", "PARTICIPANT");
    invalidParents.add(new InvalidParentFixture("participant role", participant, List.of(1)));

    ObjectNode wrongCategory = localDetailResponseWithTypedParent();
    setParentEntity(wrongCategory, 1, TASK_REF, "properties", "/ontology/properties/0");
    invalidParents.add(
        new InvalidParentFixture("wrong reference category", wrongCategory, List.of(1)));

    ObjectNode missingParent = localDetailResponseWithTypedParent();
    setParentEntity(missingParent, 1, TASK_REF, "entities", "/ontology/entities/99");
    invalidParents.add(
        new InvalidParentFixture("missing parent address", missingParent, List.of(1)));

    ObjectNode selfParent = localDetailResponseWithTypedParent();
    setParentEntity(selfParent, 1, TASK_REF, "entities", "/ontology/entities/1");
    invalidParents.add(new InvalidParentFixture("self parent", selfParent, List.of(1)));

    ObjectNode cyclicParents = localDetailResponseWithTypedParent();
    ((ObjectNode) cyclicParents.path("ontology").path("entities").get(2))
        .put("role", "DETAIL")
        .put("businessName", "Neutral second detail");
    setParentEntity(cyclicParents, 1, TASK_REF, "entities", "/ontology/entities/2");
    setParentEntity(cyclicParents, 2, TASK_REF, "entities", "/ontology/entities/1");
    invalidParents.add(new InvalidParentFixture("cyclic parents", cyclicParents, List.of(1, 2)));

    ObjectNode crossTaskParent = localDetailResponseWithTypedParent();
    setParentEntity(
        crossTaskParent,
        1,
        "ontology-use-local-other-neutral-task",
        "entities",
        "/ontology/entities/0");
    invalidParents.add(new InvalidParentFixture("cross-task parent", crossTaskParent, List.of(1)));

    for (InvalidParentFixture fixture : invalidParents) {
      ProjectedLocal projected = projectLocalResponse(fixture.response());
      String fingerprint = projected.responseFingerprint();
      JsonNode catalog = projected.view().path("effectiveCatalog");
      String parentKey =
          canonicalRecordKey(TASK_REF, "entities", "/ontology/entities/0", fingerprint);
      JsonNode parent = directMatches(catalog.path("objects"), "key", parentKey).get(0);
      assertThat(parent.path("detailLines").size())
          .as(
              "invalid parent relationships must not create detail-line presentation (%s)",
              fixture.name())
          .isZero();
      for (int entityIndex : fixture.childIndexes()) {
        String childKey =
            canonicalRecordKey(
                TASK_REF,
                "entities",
                "/ontology/entities/" + entityIndex,
                fingerprint);
        JsonNode child = directMatches(catalog.path("objects"), "key", childKey).get(0);
        assertThat(child.path("parentEntity").path("state").asText())
            .as("the original parent definition remains available (%s)", fixture.name())
            .isEqualTo("RESOLVED");
        assertThat(directMatches(catalog.path("objects"), "key", childKey))
            .as("the source entity remains independent in the graph (%s)", fixture.name())
            .hasSize(1);
        assertThat(catalog.path("overviewGraph").path("nodes").findValuesAsText("key"))
            .as(
                "invalidly parented detail records remain visible as graph objects (%s)",
                fixture.name())
            .contains(childKey);
      }
    }
  }

  @Test
  void v3OverlayKeepsIssuedLocalObjectReferencesAndDeclaredObjectsWithoutAdoptingThem()
      throws Exception {
    CanonicalLocalFixture fixture = canonicalLocalFixture(localDetailResponseWithTypedParent());
    ObjectNode detailCandidate = candidateAt(fixture.localCandidates(), "/ontology/entities/1");
    ObjectNode warehouseCandidate = candidateAt(fixture.localCandidates(), "/ontology/entities/2");
    ObjectNode parentCandidate = candidateAt(fixture.localCandidates(), "/ontology/entities/0");
    PreparedFixture material = preparedFixture(fixture.input(), detailCandidate, fixture.localCandidates());
    OntologyRefinementInput.PreparedRead prepared = prepareActualV3(material);
    String detailKey = detailCandidate.path("key").asText();
    String warehouseKey = warehouseCandidate.path("key").asText();
    String parentKey = parentCandidate.path("key").asText();

    ObjectNode declaredObject =
        materialV2Helper(
            "objectRecord",
            new Class<?>[] {String.class, String.class, String.class},
            "local:declared-document",
            "DOCUMENT",
            null);
    declaredObject.put("name", "Neutral declared object");
    declaredObject.put("meaning", "Neutral object declared in this response slot.");
    ((ObjectNode) declaredObject.path("identity"))
        .put("name", "Neutral declared object")
        .put("meaning", "Neutral object declaration identity.");
    stripV3QuoteFields(declaredObject);

    ArrayNode objects = JSON.createArrayNode().add(declaredObject);
    ArrayNode links = JSON.createArrayNode();
    links.add(v3LinkRecord("issued-detail-edge", detailKey, warehouseKey, "Neutral issued link."));
    links.add(
        v3LinkRecord(
            "declared-object-edge",
            "local:declared-document",
            warehouseKey,
            "Neutral declared-object link."));
    ObjectNode response = v3Response(prepared, objects, links);
    assertV3SchemaValid(prepared, response);

    OntologyRefinementInput.EffectiveCatalog baseline =
        OntologyRefinementOverlay.apply(fixture.input(), List.of());
    assertThat(directMatches(baseline.toJson().path("objects"), "key", detailKey))
        .as("the original typed entity is available in the candidate menu, not copied into baseline objects")
        .isEmpty();
    List<JsonNode> independentTaskRecordsBefore =
        candidateRecordsForTask(baseline.toJson(), COMPUTATION_TASK_REF);
    assertThat(independentTaskRecordsBefore).isNotEmpty();

    OntologyRefinementInput.ReadingResult reading = readingResult(prepared, response);
    ObjectNode savedReading = reading.toJson();
    OntologyRefinementInput.EffectiveCatalog effective =
        OntologyRefinementOverlay.apply(fixture.input(), baseline, List.of(reading));
    assertThat(savedReading.path("response")).isEqualTo(response);
    assertThat(effective.toJson().path("rawArtifacts"))
        .isEqualTo(baseline.toJson().path("rawArtifacts"));
    assertThat(candidateRecordsForTask(effective.toJson(), COMPUTATION_TASK_REF))
        .containsExactlyElementsOf(independentTaskRecordsBefore);

    List<JsonNode> issuedRelations =
        directMatches(effective.toJson().path("relations"), "name", "Neutral issued link.");
    assertThat(issuedRelations)
        .as("the V3 issued-candidate relation must be retained by the consumer")
        .hasSize(1);
    JsonNode issuedRelation = issuedRelations.get(0);
    assertThat(issuedRelation.path("from").asText()).isEqualTo(detailKey);
    assertThat(issuedRelation.path("to").asText()).isEqualTo(warehouseKey);
    assertThat(issuedRelation.path("candidateState").asText()).isEqualTo("CANDIDATE");
    assertThat(issuedRelation.path("adoptionState").asText()).isEqualTo("NOT_ADOPTED");
    assertThat(issuedRelation.path("formalState").asText()).isEqualTo("NOT_FORMALLY_ADMITTED");
    assertThat(fieldNames(issuedRelation.path("support").get(0)))
        .containsExactly("sourceKey");
    assertThat(issuedRelation.at("/support/0/sourceKey").asText()).isEqualTo("ticket-handler");
    JsonNode unitLocation =
        findUnitLocation(issuedRelation.path("sourceReview").path("receipts"));
    assertThat(unitLocation)
        .as("the relation review stores a location receipt, not another copy of the method body")
        .isNotNull();
    JsonNode location =
        unitLocation.path("location").isObject() ? unitLocation.path("location") : unitLocation;
    assertThat(metadataText(unitLocation, location, "sourceKey")).isEqualTo("ticket-handler");
    assertThat(metadataText(unitLocation, location, "sourceTaskRef")).isEqualTo(TASK_REF);
    assertThat(metadataText(unitLocation, location, "sourceRef"))
        .isEqualTo("S-ticket-handler");
    assertThat(metadataText(unitLocation, location, "blockRef")).isEqualTo("part-1");
    assertThat(metadataText(unitLocation, location, "path"))
        .isEqualTo("src/main/java/fixture/tickets/ServiceTicket.java");
    assertThat(metadataText(unitLocation, location, "sha256"))
        .matches("[0-9a-f]{64}");
    assertThat(metadataInt(unitLocation, location, "sourceStartOffsetUtf16"))
        .isGreaterThanOrEqualTo(0);
    assertThat(metadataInt(unitLocation, location, "lengthUtf16")).isPositive();
    assertThat(location.findValue("text"))
        .as("the prepared source body is stored once in the task input")
        .isNull();

    JsonNode declared =
        directMatches(effective.toJson().path("objects"), "name", "Neutral declared object")
            .get(0);
    assertThat(declared.path("key").asText()).isNotEqualTo("local:declared-document");
    assertThat(declared.path("candidateState").asText()).isEqualTo("CANDIDATE");
    assertThat(declared.path("adoptionState").asText()).isEqualTo("NOT_ADOPTED");
    JsonNode declaredRelation =
        directMatches(effective.toJson().path("relations"), "name", "Neutral declared-object link.")
            .get(0);
    assertThat(declaredRelation.path("from").asText()).isEqualTo(declared.path("key").asText());
    assertThat(declaredRelation.path("to").asText()).isEqualTo(warehouseKey);

    ObjectNode view = projectWithLocalDetailContent(fixture.input(), effective);
    JsonNode catalog = view.path("effectiveCatalog");
    JsonNode parent = directMatches(catalog.path("objects"), "key", parentKey).get(0);
    JsonNode detail = directMatches(parent.path("detailLines"), "key", detailKey).get(0);
    assertThat(detail.path("role").asText()).isEqualTo("DETAIL");
    assertThat(detail.path("modelingKind").asText()).isEqualTo("BUSINESS_ENTITY");
    assertThat(detail.path("adoptionState").asText()).isEqualTo("NOT_ADOPTED");
    assertThat(catalog.path("overviewGraph").path("nodes").findValuesAsText("key"))
        .doesNotContain(detailKey)
        .contains(parentKey, warehouseKey);
    assertThat(catalog.path("records").findValuesAsText("key")).contains(detailKey);
    JsonNode detailProperty = detail.path("properties").get(0);
    assertThat(detail.path("properties")).hasSize(1);
    assertThat(detailProperty.path("ownerRef").asText()).isEqualTo(detailKey);
    assertThat(detailProperty.path("businessName").asText()).isEqualTo("fixture property");
    JsonNode detailIdentity = detail.path("identities").get(0);
    assertThat(detail.path("identities")).hasSize(1);
    assertThat(detailIdentity.path("ownerRef").asText()).isEqualTo(detailKey);
    assertThat(detailIdentity.path("identityKind").asText()).isEqualTo("INTERNAL_ID");
    assertThat(directMatches(catalog.path("objects"), "key", warehouseKey)).hasSize(1);
    JsonNode viewIssuedRelation =
        directMatches(catalog.path("relations"), "name", "Neutral issued link.").get(0);
    assertGraphEdge(
        catalog.path("overviewGraph").path("edges"),
        viewIssuedRelation,
        parentKey,
        warehouseKey,
        detailKey);
    JsonNode declaredEdge = graphEdgeFor(catalog.path("overviewGraph").path("edges"), declaredRelation);
    assertThat(declaredEdge.path("from").asText()).isEqualTo(declared.path("key").asText());
    assertThat(declaredEdge.path("to").asText()).isEqualTo(warehouseKey);
    assertThat(declaredEdge.path("originalFrom").asText())
        .isEqualTo(declaredRelation.path("from").asText());
    assertThat(declaredEdge.path("originalTo").asText()).isEqualTo(warehouseKey);
    assertThat(
            directMatches(
                    fixture.input().toJson().path("records"), "taskRef", TASK_REF)
                .get(0)
                .findValuesAsText("admissionState"))
        .contains("WITHHELD");
  }

  @Test
  void v3OverlayRejectsUnboundLocalAndWrongCategoryEndpointsAtTheirOwnBoundaries()
      throws Exception {
    CanonicalLocalFixture fixture = canonicalLocalFixture(localDetailResponseWithTypedParent());
    ObjectNode detailCandidate = candidateAt(fixture.localCandidates(), "/ontology/entities/1");
    ObjectNode warehouseCandidate = candidateAt(fixture.localCandidates(), "/ontology/entities/2");
    PreparedFixture material = preparedFixture(fixture.input(), detailCandidate, fixture.localCandidates());
    OntologyRefinementInput.PreparedRead prepared = prepareActualV3(material);
    String warehouseKey = warehouseCandidate.path("key").asText();

    ObjectNode wrongCategory =
        v3LinkRecord(
            "wrong-category-edge",
            "fixture-source-metric",
            warehouseKey,
            "Neutral wrong-category link.");
    ObjectNode wrongCategoryResponse =
        v3Response(prepared, JSON.createArrayNode(), JSON.createArrayNode().add(wrongCategory));
    assertThat(responseSchemaViolations(prepared, wrongCategoryResponse))
        .as("an issued but non-object category is a schema-level reply error")
        .isNotEmpty();

    ObjectNode unboundResponse =
        v3Response(
            prepared,
            JSON.createArrayNode(),
            JSON.createArrayNode()
                .add(
                    v3LinkRecord(
                        "unbound-local-edge",
                        "local:unbound-object",
                        warehouseKey,
                        "Neutral unbound local reference.")));
    assertV3SchemaValid(prepared, unboundResponse);
    OntologyRefinementInput.ReadingResult reading = readingResult(prepared, unboundResponse);
    OntologyRefinementInput.EffectiveCatalog baseline =
        OntologyRefinementOverlay.apply(fixture.input(), List.of());
    OntologyRefinementInput.EffectiveCatalog effective =
        OntologyRefinementOverlay.apply(fixture.input(), baseline, List.of(reading));
    assertThat(
            directMatches(
                effective.toJson().path("relations"), "name", "Neutral unbound local reference."))
        .isEmpty();
    assertCandidateReferenceRejected(effective, "unbound-local-edge");
  }

  @Test
  void v3MaterialAndOverlayRejectForeignScopeAndDriftedCanonicalSourceFacets() throws Exception {
    CanonicalLocalFixture fixture = canonicalLocalFixture(localDetailResponseWithTypedParent());
    ObjectNode detailCandidate = candidateAt(fixture.localCandidates(), "/ontology/entities/1");
    ObjectNode warehouseCandidate = candidateAt(fixture.localCandidates(), "/ontology/entities/2");

    PreparedFixture foreignScope =
        preparedFixture(fixture.input(), detailCandidate, fixture.localCandidates());
    ObjectNode foreignMenuCandidate =
        candidateInMenu(foreignScope.task(), detailCandidate.path("key").asText());
    foreignMenuCandidate.put("taskRef", "ontology-use-local-foreign-neutral-task");
    assertThatThrownBy(() -> prepareActualV3(foreignScope))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("outside task scope");

    PreparedFixture driftedFacet =
        preparedFixture(fixture.input(), detailCandidate, fixture.localCandidates());
    ObjectNode driftedCandidate =
        candidateInMenu(driftedFacet.task(), detailCandidate.path("key").asText());
    ((ObjectNode) driftedCandidate.path("sourceFacets").get(0))
        .put("responseFingerprint", "f".repeat(64));
    OntologyRefinementInput.PreparedRead prepared = prepareActualV3(driftedFacet);
    ObjectNode response =
        v3Response(
            prepared,
            JSON.createArrayNode(),
            JSON.createArrayNode()
                .add(
                    v3LinkRecord(
                        "drifted-facet-edge",
                        detailCandidate.path("key").asText(),
                        warehouseCandidate.path("key").asText(),
                        "Neutral drifted-facet link.")));
    assertV3SchemaValid(prepared, response);
    OntologyRefinementInput.EffectiveCatalog baseline =
        OntologyRefinementOverlay.apply(fixture.input(), List.of());
    OntologyRefinementInput.EffectiveCatalog effective =
        OntologyRefinementOverlay.apply(
            fixture.input(), baseline, List.of(readingResult(prepared, response)));
    assertThat(
            directMatches(
                effective.toJson().path("relations"), "name", "Neutral drifted-facet link."))
        .isEmpty();
    assertCandidateReferenceRejected(effective, "drifted-facet-edge");
    assertThat(fixture.input().toJson().findValuesAsText("responseFingerprint"))
        .contains(fixture.localResponseFingerprint());
  }

  @Test
  void acceptedNativeReferenceReplacesOneBuildRelationAcrossFreshViews() throws Exception {
    NativeReplacementFixture fixture = nativeReplacementFixture();
    Object proposal = nativeReferenceProposal(fixture);
    Object inputs = replacementInputs(fixture, proposal);
    Object replacement =
        invokeStaticApi(
            reviewedReplacementClass(), "verify", inputs, fixture.acceptanceWire());

    ObjectNode projected =
        (ObjectNode)
            invokeStaticApi(
                OntologyFreshCandidateView.class,
                "projectWithReviewedRelations",
                fixture.input(),
                fixture.effective(),
                List.of(replacement));

    JsonNode projectedCatalog = projected.path("effectiveCatalog");
    JsonNode beforeTarget = fixture.targetRelation();
    List<JsonNode> afterTargets =
        directMatches(projectedCatalog.path("relations"), "key", fixture.targetKey());
    assertThat(afterTargets).hasSize(1);
    JsonNode afterTarget = afterTargets.get(0);
    assertThat(projectedCatalog.path("relations")).hasSize(fixture.effective().toJson().path("relations").size());
    assertThat(afterTarget.path("key")).isEqualTo(beforeTarget.path("key"));
    assertThat(afterTarget.path("from").asText()).isEqualTo(fixture.proposedFromKey());
    assertThat(afterTarget.path("to").asText()).isEqualTo(fixture.proposedToKey());
    for (String preservedField :
        List.of("targetSlot", "targetRef", "candidateState", "adoptionState", "formalState", "sourceReviewState")) {
      assertThat(afterTarget.path(preservedField))
          .as("the reviewed ENDPOINTS facet preserves %s", preservedField)
          .isEqualTo(beforeTarget.path(preservedField));
    }
    assertThat(directMatches(projectedCatalog.path("relations"), "key", fixture.siblingKey()))
        .containsExactly(fixture.siblingRelation());
    assertThat(directTextValues(projectedCatalog.path("relations"), "key"))
        .containsExactlyElementsOf(directTextValues(fixture.effective().toJson().path("relations"), "key"));

    JsonNode graphEdge = graphEdgeFor(projectedCatalog.path("overviewGraph").path("edges"), afterTarget);
    assertThat(graphEdge.path("from").asText()).isEqualTo(fixture.proposedFromKey());
    assertThat(graphEdge.path("to").asText()).isEqualTo(fixture.proposedToKey());
    JsonNode beforeSiblingEdge =
        graphEdgeFor(
            fixture.baselineView().path("effectiveCatalog").path("overviewGraph").path("edges"),
            fixture.siblingRelation());
    JsonNode afterSiblingEdge =
        graphEdgeFor(projectedCatalog.path("overviewGraph").path("edges"), fixture.siblingRelation());
    assertThat(afterSiblingEdge).isEqualTo(beforeSiblingEdge);
    JsonNode normalizedTarget =
        directMatches(
                projected.path("presentationData").path("normalizedRecords").path("relations"),
                "key",
                fixture.targetKey())
            .stream()
            .findFirst()
            .orElseThrow(() -> new AssertionError("normalized relation projection omitted the target"));
    assertThat(normalizedTarget.path("from")).isEqualTo(afterTarget.path("from"));
    assertThat(normalizedTarget.path("to")).isEqualTo(afterTarget.path("to"));
    assertThat(
            directMatches(
                projected.path("presentationData").path("normalizedRecords").path("relations"),
                "key",
                fixture.siblingKey()))
        .isEqualTo(
            directMatches(
                fixture.baselineView().path("presentationData").path("normalizedRecords").path("relations"),
                "key",
                fixture.siblingKey()));
    assertThat(projectedCatalog.path("scopes"))
        .as("all actual source scopes are preserved; this fixture has no labeled LOCAL scope")
        .isEqualTo(fixture.baselineView().path("effectiveCatalog").path("scopes"));

    assertThat(fixture.input().toJson().path("rawArtifacts"))
        .isEqualTo(fixture.inputBefore().path("rawArtifacts"));
    assertThat(fixture.buildReading().toJson().path("response"))
        .isEqualTo(fixture.buildRaw());
    assertThat(fixture.referenceRaw()).isEqualTo(fixture.referenceRawBefore());
    assertThat(fixture.effective().toJson()).isEqualTo(fixture.effectiveBefore());
  }

  @Test
  void acceptedNativeRReplacesOneCanonicalRelationAcrossFreshViews() throws Exception {
    CanonicalReplacementFixture fixture = canonicalReplacementFixture();
    Object proposal = canonicalNativeProposal(fixture);
    Object inputs = canonicalReplacementInputs(fixture, proposal);
    Object replacement =
        invokeStaticApi(
            reviewedReplacementClass(), "verify", inputs, canonicalReplacementAcceptance(fixture));

    ObjectNode projected =
        (ObjectNode)
            invokeStaticApi(
                OntologyFreshCandidateView.class,
                "projectWithReviewedRelations",
                fixture.input(),
                fixture.effective(),
                List.of(replacement));
    JsonNode projectedCatalog = projected.path("effectiveCatalog");
    List<JsonNode> targetRows =
        directMatches(projectedCatalog.path("relations"), "key", fixture.targetKey());
    assertThat(targetRows).hasSize(1);
    JsonNode afterTarget = targetRows.get(0);
    assertThat(afterTarget.path("key")).isEqualTo(fixture.targetBefore().path("key"));
    assertThat(afterTarget.path("id")).isEqualTo(fixture.targetBefore().path("id"));
    assertThat(afterTarget.path("from").asText())
        .isEqualTo(fixture.nativeFixture().proposedFromKey());
    assertThat(afterTarget.path("to").asText())
        .isEqualTo(fixture.nativeFixture().proposedToKey());
    assertThat(afterTarget.path("fromEntityRef"))
        .isEqualTo(fixture.nativeFixture().proposedFromRef().toJson());
    assertThat(afterTarget.path("toEntityRef"))
        .isEqualTo(fixture.nativeFixture().proposedToRef().toJson());

    ObjectNode nativeBinding =
        (ObjectNode)
            fixture.nativeRaw().path("linkResults").path(fixture.pairKey()).path("bindings").get(0);
    ObjectNode otherBinding =
        (ObjectNode)
            fixture.nativeRaw().path("linkResults").path(fixture.pairKey()).path("bindings").get(1);
    assertThat(afterTarget.path("businessName"))
        .isEqualTo(nativeBinding.path("relation").path("businessName"));
    assertThat(afterTarget.path("name"))
        .isEqualTo(nativeBinding.path("relation").path("businessName"));
    assertThat(afterTarget.path("meaning"))
        .isEqualTo(nativeBinding.path("relation").path("meaning"));
    assertThat(afterTarget.path("linkAssessment"))
        .as("the native sibling facet comes from the selected R3 relation's own binding")
        .isEqualTo(nativeBinding.path("linkAssessment"))
        .isNotEqualTo(otherBinding.path("linkAssessment"));
    assertThat(afterTarget.path("linkAssessment").path("direction").path("value").asText())
        .isEqualTo("LEFT_TO_RIGHT");
    for (String protectedField :
        List.of("relationKind", "carrier", "mechanism", "optional", "cardinality", "evidence")) {
      assertThat(afterTarget.path(protectedField))
          .as("the reviewed canonical replacement retains the old %s facet", protectedField)
          .isEqualTo(fixture.targetBefore().path(protectedField));
    }
    for (String stateField :
        List.of("candidateState", "adoptionState", "sourceReviewState", "formalState")) {
      assertThat(afterTarget.path(stateField)).isEqualTo(fixture.targetBefore().path(stateField));
    }

    assertThat(projectedCatalog.path("relations").size())
        .isEqualTo(fixture.baselineView().path("effectiveCatalog").path("relations").size());
    assertThat(relationsExceptKey(projectedCatalog.path("relations"), fixture.targetKey()))
        .as("only the selected canonical relation changes in the effective relation list")
        .isEqualTo(
            relationsExceptKey(
                fixture.baselineView().path("effectiveCatalog").path("relations"),
                fixture.targetKey()));
    assertThat(directMatches(projectedCatalog.path("relations"), "key", fixture.siblingKey()))
        .containsExactly(fixture.siblingBefore());
    assertThat(directMatches(projectedCatalog.path("records"), "key", fixture.targetKey()))
        .hasSize(1);
    assertThat(
            directMatches(
                projected.path("presentationData").path("normalizedRecords").path("relations"),
                "key",
                fixture.targetKey()))
        .hasSize(1)
        .allSatisfy(
            normalized -> {
              assertThat(normalized.path("from")).isEqualTo(afterTarget.path("from"));
              assertThat(normalized.path("to")).isEqualTo(afterTarget.path("to"));
              assertThat(normalized.path("name")).isEqualTo(afterTarget.path("name"));
            });
    assertThat(
            directTextValues(projectedCatalog.path("relations"), "key"))
        .containsExactlyElementsOf(
            directTextValues(
                fixture.baselineView().path("effectiveCatalog").path("relations"), "key"));
    assertThat(
            directMatches(
                projectedCatalog.path("overviewGraph").path("edges"),
                "relationKey",
                fixture.targetKey()))
        .hasSize(1)
        .allSatisfy(
            edge -> {
              assertThat(edge.path("from")).isEqualTo(afterTarget.path("from"));
              assertThat(edge.path("to")).isEqualTo(afterTarget.path("to"));
            });
    assertThat(projectedCatalog.path("scopes"))
        .isEqualTo(fixture.baselineView().path("effectiveCatalog").path("scopes"));

    assertThat(fixture.input().toJson()).isEqualTo(fixture.inputBefore());
    assertThat(fixture.effective().toJson()).isEqualTo(fixture.effectiveBefore());
    assertThat(fixture.oldR2Raw()).isEqualTo(fixture.oldR2RawBefore());
    assertThat(fixture.oldR2Report().snapshot().orElseThrow().response().toJson())
        .isEqualTo(fixture.oldR2RawBefore());
    assertThat(fixture.nativeRaw()).isEqualTo(fixture.nativeRawBefore());
    assertThat(fixture.oldR2Report().validReferences()).contains(fixture.targetRef(), fixture.siblingRef());
    assertThat(fixture.oldResponseFingerprint())
        .isNotEqualTo(sha256(CANONICAL.encodeCanonical(fixture.nativeRaw()).copyToByteArray()));
  }

  @Test
  void acceptedNativeSourceFacetsReplaceOneCanonicalRelationAcrossFreshViews() throws Exception {
    SourceCanonicalReplacementFixture fixture = sourceCanonicalReplacementFixture();
    Object proposal = sourceCanonicalProposal(fixture);
    Object inputs = canonicalReplacementInputs(fixture.input(), fixture.effective(), proposal);
    Object replacement =
        invokeStaticApi(
            reviewedReplacementClass(),
            "verify",
            inputs,
            sourceCanonicalAcceptance(fixture));

    ObjectNode projected =
        (ObjectNode)
            invokeStaticApi(
                OntologyFreshCandidateView.class,
                "projectWithReviewedRelations",
                fixture.input(),
                fixture.effective(),
                List.of(replacement));
    JsonNode projectedCatalog = projected.path("effectiveCatalog");
    JsonNode afterTarget =
        directMatches(projectedCatalog.path("relations"), "key", fixture.targetKey())
            .stream()
            .findFirst()
            .orElseThrow(() -> new AssertionError("Fresh omitted the accepted canonical SOURCE target"));
    ObjectNode selectedBinding =
        (ObjectNode) fixture.nativeRaw().at(fixture.nativeBindingPath());
    ObjectNode otherNativeBinding =
        (ObjectNode)
            fixture.nativeRaw()
                .path("comparisons")
                .path(fixture.comparisonKey())
                .path("bindings")
                .get(1);

    assertThat(afterTarget.path("key")).isEqualTo(fixture.targetBefore().path("key"));
    assertThat(afterTarget.path("id")).isEqualTo(fixture.targetBefore().path("id"));
    assertThat(afterTarget.path("from").asText()).isEqualTo(fixture.proposedFromKey());
    assertThat(afterTarget.path("to").asText()).isEqualTo(fixture.proposedToKey());
    assertThat(afterTarget.path("fromEntityRef")).isEqualTo(fixture.proposedFromRef().toJson());
    assertThat(afterTarget.path("toEntityRef")).isEqualTo(fixture.proposedToRef().toJson());
    assertThat(afterTarget.path("businessName"))
        .isEqualTo(selectedBinding.path("relation").path("businessName"));
    assertThat(afterTarget.path("meaning"))
        .isEqualTo(selectedBinding.path("relation").path("meaning"));
    assertThat(afterTarget.path("reference"))
        .as("NATIVE_REFERENCE is copied from the same validated R3 binding as the relation")
        .isEqualTo(selectedBinding.path("reference"))
        .isNotEqualTo(otherNativeBinding.path("reference"))
        .isNotEqualTo(fixture.targetBefore().path("reference"));
    assertThat(afterTarget.path("handoff"))
        .as("NATIVE_HANDOFF is copied from that same validated R3 binding")
        .isEqualTo(selectedBinding.path("handoff"));

    for (String protectedField :
        List.of("relationKind", "carrier", "mechanism", "optional", "cardinality", "evidence")) {
      assertThat(afterTarget.path(protectedField))
          .as("SOURCE replacement retains the old canonical %s facet", protectedField)
          .isEqualTo(fixture.targetBefore().path(protectedField));
    }
    for (String stateField :
        List.of("candidateState", "adoptionState", "sourceReviewState", "formalState")) {
      assertThat(afterTarget.path(stateField)).isEqualTo(fixture.targetBefore().path(stateField));
    }
    assertThat(directMatches(projectedCatalog.path("relations"), "key", fixture.siblingKey()))
        .containsExactly(fixture.siblingBefore());
    assertThat(projectedCatalog.path("relations").size())
        .isEqualTo(fixture.baselineView().path("effectiveCatalog").path("relations").size());
    assertThat(directMatches(projectedCatalog.path("records"), "key", fixture.targetKey()))
        .hasSize(1);

    JsonNode normalizedTarget =
        directMatches(
                projected.path("presentationData").path("normalizedRecords").path("relations"),
                "key",
                fixture.targetKey())
            .stream()
            .findFirst()
            .orElseThrow(() -> new AssertionError("normalized SOURCE target is absent"));
    assertThat(normalizedTarget.path("from")).isEqualTo(afterTarget.path("from"));
    assertThat(normalizedTarget.path("to")).isEqualTo(afterTarget.path("to"));
    assertThat(normalizedTarget.path("name")).isEqualTo(afterTarget.path("name"));
    List<JsonNode> targetEdges =
        directMatches(
            projectedCatalog.path("overviewGraph").path("edges"),
            "relationKey",
            fixture.targetKey());
    assertThat(targetEdges).hasSize(1);
    JsonNode targetEdge = targetEdges.get(0);
    assertThat(targetEdge.path("from")).isEqualTo(afterTarget.path("from"));
    assertThat(targetEdge.path("to")).isEqualTo(afterTarget.path("to"));
    List<JsonNode> beforeSiblingEdges =
        directMatches(
            fixture.baselineView().path("effectiveCatalog").path("overviewGraph").path("edges"),
            "relationKey",
            fixture.siblingKey());
    List<JsonNode> afterSiblingEdges =
        directMatches(
            projectedCatalog.path("overviewGraph").path("edges"),
            "relationKey",
            fixture.siblingKey());
    assertThat(afterSiblingEdges).containsExactlyElementsOf(beforeSiblingEdges);
    assertThat(projectedCatalog.path("scopes"))
        .isEqualTo(fixture.baselineView().path("effectiveCatalog").path("scopes"));

    assertThat(fixture.input().toJson()).isEqualTo(fixture.inputBefore());
    assertThat(fixture.effective().toJson()).isEqualTo(fixture.effectiveBefore());
    assertThat(fixture.oldR2Raw()).isEqualTo(fixture.oldR2RawBefore());
    assertThat(fixture.oldR2Report().snapshot().orElseThrow().response().toJson())
        .isEqualTo(fixture.oldR2RawBefore());
    assertThat(fixture.nativeRaw()).isEqualTo(fixture.nativeRawBefore());
    assertThat(fixture.oldR2Report().validReferences())
        .contains(fixture.targetRef(), fixture.siblingRef());
  }

  @Test
  void canonicalSourceReplacementRejectsStaleOrUnsupportedNativeFacets() throws Exception {
    SourceCanonicalReplacementFixture fixture = sourceCanonicalReplacementFixture();
    Object proposal = sourceCanonicalProposal(fixture);
    Object inputs = canonicalReplacementInputs(fixture.input(), fixture.effective(), proposal);
    ObjectNode acceptance = sourceCanonicalAcceptance(fixture);

    ObjectNode staleNativeFields = acceptance.deepCopy();
    ArrayNode staleFacets = (ArrayNode) staleNativeFields.path("allowedFacets");
    for (int index = staleFacets.size() - 1; index >= 0; index--) {
      if ("NATIVE_REFERENCE".equals(staleFacets.get(index).asText())
          || "NATIVE_HANDOFF".equals(staleFacets.get(index).asText())) {
        staleFacets.remove(index);
      }
    }
    assertThatThrownBy(
            () -> invokeStaticApi(reviewedReplacementClass(), "verify", inputs, staleNativeFields))
        .as("a direction change cannot retain contradictory old SOURCE reference/handoff facets")
        .isInstanceOf(IllegalArgumentException.class);

    ObjectNode unsupportedConnections = acceptance.deepCopy();
    ((ArrayNode) unsupportedConnections.path("allowedFacets")).add("CONNECTIONS");
    assertThatThrownBy(
            () -> invokeStaticApi(reviewedReplacementClass(), "verify", inputs, unsupportedConnections))
        .as("a native SOURCE relation does not authorize synthetic refinement CONNECTIONS")
        .isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void canonicalReplacementRejectsIdentityDriftAndUnsupportedNativeFacets() throws Exception {
    CanonicalReplacementFixture fixture = canonicalReplacementFixture();
    Object proposal = canonicalNativeProposal(fixture);
    Object inputs = canonicalReplacementInputs(fixture, proposal);
    ObjectNode wire = canonicalReplacementAcceptance(fixture);

    ObjectNode wrongFingerprint = wire.deepCopy();
    ((ObjectNode) wrongFingerprint.path("target")).put("responseFingerprint", "f".repeat(64));
    assertThatThrownBy(
            () -> invokeStaticApi(reviewedReplacementClass(), "verify", inputs, wrongFingerprint))
        .as("the canonical target is tied to the exact old R2 response identity")
        .isInstanceOf(IllegalArgumentException.class);

    ObjectNode wrongPath = wire.deepCopy();
    ((ObjectNode) wrongPath.path("target")).put("path", fixture.siblingPath());
    assertThatThrownBy(
            () -> invokeStaticApi(reviewedReplacementClass(), "verify", inputs, wrongPath))
        .as("a valid sibling record path cannot be substituted for the target path")
        .isInstanceOf(IllegalArgumentException.class);

    ObjectNode wrongPreimage = wire.deepCopy();
    ((ObjectNode) wrongPreimage.path("target")).put("beforeSha256", "e".repeat(64));
    assertThatThrownBy(
            () -> invokeStaticApi(reviewedReplacementClass(), "verify", inputs, wrongPreimage))
        .as("the canonical display preimage is bound to the exact old Fresh row")
        .isInstanceOf(IllegalArgumentException.class);

    ObjectNode connections = wire.deepCopy();
    ((ArrayNode) connections.path("allowedFacets")).add("CONNECTIONS");
    assertThatThrownBy(
            () -> invokeStaticApi(reviewedReplacementClass(), "verify", inputs, connections))
        .as("native R does not authorize synthesizing a refinement CONNECTIONS facet")
        .isInstanceOf(IllegalArgumentException.class);

    ObjectNode staleAssessment = wire.deepCopy();
    ArrayNode staleFacets = (ArrayNode) staleAssessment.path("allowedFacets");
    for (int index = staleFacets.size() - 1; index >= 0; index--) {
      if ("NATIVE_LINK_ASSESSMENT".equals(staleFacets.get(index).asText())) {
        staleFacets.remove(index);
      }
    }
    assertThatThrownBy(
            () -> invokeStaticApi(reviewedReplacementClass(), "verify", inputs, staleAssessment))
        .as("the old reverse link assessment cannot remain after an endpoint reversal")
        .isInstanceOf(IllegalArgumentException.class);

    ObjectNode rejectedWire = wire.deepCopy().put("decision", "REJECTED");
    Object rejected = invokeStaticApi(reviewedReplacementClass(), "verify", inputs, rejectedWire);
    ObjectNode rejectedView =
        (ObjectNode)
            invokeStaticApi(
                OntologyFreshCandidateView.class,
                "projectWithReviewedRelations",
                fixture.input(),
                fixture.effective(),
                List.of(rejected));
    assertThat(
            directMatches(
                rejectedView.path("effectiveCatalog").path("relations"),
                "key",
                fixture.targetKey()))
        .containsExactly(fixture.targetBefore());
    assertThat(rejectedView.path("effectiveCatalog").path("overviewGraph"))
        .isEqualTo(fixture.baselineView().path("effectiveCatalog").path("overviewGraph"));

    ObjectNode unissuedEndpoint = fixture.nativeRaw().deepCopy();
    ObjectNode responseBinding =
        (ObjectNode)
            unissuedEndpoint
                .path("linkResults")
                .path(fixture.pairKey())
                .path("bindings")
                .get(0);
    responseBinding.put("leftEntityKey", "unissued-alias-with-no-record-address");
    assertThatThrownBy(
            () ->
                invokeStaticApi(
                    reviewedReplacementClass(),
                    "forNativeReference",
                    fixture.nativeFixture().manifest(),
                    fixture.nativeFixture().referencePrepared(),
                    unissuedEndpoint,
                    fixture.nativeFixture().prerequisites(),
                    fixture.nativeFixture().sourceBasis(),
                    fixture.nativeFixture().sourceTexts()))
        .as("an unissued endpoint alias cannot be filled by a matching display name")
        .isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void endpointOnlyNativeReplacementRejectsRetainedKnownDirectionsAndConnections()
      throws Exception {
    NativeReplacementFixture fixture = nativeReplacementFixture(false);
    ArrayNode targetLinks =
        (ArrayNode) fixture.buildRaw().path("byTarget").path(SLOT).path("records").path("links");
    ObjectNode targetRaw =
        (ObjectNode) directMatches(targetLinks, "key", "product-edge-1").get(0);
    assertThat(targetRaw.path("referenceDirection").path("fromRef").asText())
        .isEqualTo(targetRaw.path("from").asText());
    assertThat(targetRaw.path("referenceDirection").path("toRef").asText())
        .isEqualTo(targetRaw.path("to").asText());
    assertThat(targetRaw.path("businessDirection").path("fromRef").asText())
        .isEqualTo(targetRaw.path("to").asText());
    assertThat(targetRaw.path("businessDirection").path("toRef").asText())
        .isEqualTo(targetRaw.path("from").asText());
    assertThat(targetRaw.path("connections")).isNotEmpty();
    assertThat(List.of(fixture.proposedFromKey(), fixture.proposedToKey()))
        .isNotEqualTo(List.of(targetRaw.path("from").asText(), targetRaw.path("to").asText()));

    Object proposal = nativeReferenceProposal(fixture);
    Object inputs = replacementInputs(fixture, proposal);
    assertThatThrownBy(
            () ->
                invokeStaticApi(
                    reviewedReplacementClass(), "verify", inputs, fixture.acceptanceWire()))
        .as("ENDPOINTS-only acceptance cannot preserve known direction/connection fields to old endpoints")
        .isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void reviewedNativeReferenceRejectsDecisionPreimageAndUnsupportedFacet() throws Exception {
    NativeReplacementFixture fixture = nativeReplacementFixture();
    Object proposal = nativeReferenceProposal(fixture);
    Object inputs = replacementInputs(fixture, proposal);

    ObjectNode rejectedWire = fixture.acceptanceWire().deepCopy().put("decision", "REJECTED");
    Object rejected = invokeStaticApi(reviewedReplacementClass(), "verify", inputs, rejectedWire);
    ObjectNode rejectedView =
        (ObjectNode)
            invokeStaticApi(
                OntologyFreshCandidateView.class,
                "projectWithReviewedRelations",
                fixture.input(),
                fixture.effective(),
                List.of(rejected));
    assertThat(rejectedView.path("effectiveCatalog").path("relations"))
        .isEqualTo(fixture.effective().toJson().path("relations"));
    assertThat(rejectedView.path("effectiveCatalog").path("overviewGraph"))
        .isEqualTo(fixture.baselineView().path("effectiveCatalog").path("overviewGraph"));

    ObjectNode driftedPreimage = fixture.acceptanceWire().deepCopy();
    ((ObjectNode) driftedPreimage.path("target")).put("beforeSha256", "f".repeat(64));
    assertThatThrownBy(
            () -> invokeStaticApi(reviewedReplacementClass(), "verify", inputs, driftedPreimage))
        .as("the old BUILD relation preimage is part of the named acceptance")
        .isInstanceOf(IllegalArgumentException.class);

    ObjectNode unsupportedFacet = fixture.acceptanceWire().deepCopy();
    ((ArrayNode) unsupportedFacet.path("allowedFacets")).add("CONNECTIONS");
    assertThatThrownBy(
            () -> invokeStaticApi(reviewedReplacementClass(), "verify", inputs, unsupportedFacet))
        .as("native R direction and connection fields are not synthesized as BUILD facets")
        .isInstanceOf(IllegalArgumentException.class);
  }

  private static NativeReplacementFixture nativeReplacementFixture() throws Exception {
    return nativeReplacementFixture(true);
  }

  private static NativeReplacementFixture nativeReplacementFixture(
      boolean neutralizeTargetDirections) throws Exception {
    Object sourceFixture =
        invokeTestHelper(
            "org.sourceanalysis.app.analysis.interpretation.ontology.OntologySourceSupportTest",
            "actualGeneralLinkFixture");
    Object referenceCase = recordValue(sourceFixture, "reference");
    PreparedOntologyUseRequest referencePrepared =
        (PreparedOntologyUseRequest) recordValue(sourceFixture, "prepared");
    SelectedSourceBasis sourceBasis = (SelectedSourceBasis) recordValue(sourceFixture, "basis");
    VerifiedSourceTextSet sourceTexts =
        (VerifiedSourceTextSet) recordValue(sourceFixture, "sources");
    UseTaskManifest manifest = (UseTaskManifest) recordValue(referenceCase, "manifest");
    OntologyUsePrerequisites prerequisites =
        (OntologyUsePrerequisites) recordValue(referenceCase, "prerequisites");
    ObjectNode referenceRaw = generalLinkResponseV3(referencePrepared);
    ObjectNode referenceSourceMap = referencePrepared.packet().sourceMap();
    OntologyUseValidationReport referenceReport =
        new OntologyResultValidator()
            .validate(referencePrepared, CANONICAL.encodeCanonical(referenceRaw));
    assertThat(referenceReport.contractComplete())
        .as("the real neutral R-v3 response passes the actual validator before replacement")
        .isTrue();
    OntologyUseResponse parsedReference = referenceReport.response().orElseThrow();
    OntologySourceSupport.verifyIssuedEvidenceUnits(
        manifest,
        referencePrepared.packet().task().taskRef(),
        referenceSourceMap,
        sourceBasis,
        sourceTexts);
    Object resolution =
        invokeTestHelper(
            "org.sourceanalysis.app.analysis.interpretation.ontology.OntologyScopedReferenceValidationTest",
            "resolveReferenceV3",
            parsedReference,
            referenceSourceMap);

    List<CanonicalOutcome> outcomes = new ArrayList<>();
    List<String> localTaskRefs = new ArrayList<>();
    Map<String, String> fingerprints = new java.util.LinkedHashMap<>();
    for (OntologyUsePrerequisites.Snapshot snapshot : prerequisites.snapshots()) {
      ObjectNode payload = snapshot.response().toJson();
      String fingerprint = sha256(CANONICAL.encodeCanonical(payload).copyToByteArray());
      fingerprints.put(snapshot.taskRef(), fingerprint);
      localTaskRefs.add(snapshot.taskRef());
      outcomes.add(
          new CanonicalOutcome(
              snapshot.taskRef(),
              snapshot.kind(),
              payload,
              OntologyUsePrerequisites.completeRecordDirectory(
                  snapshot.taskRef(), snapshot.kind(), payload)));
    }
    OntologyRefinementInput input =
        inputForOutcomes(
            outcomes,
            OntologyPublicationSupport.metadataNode(sourceBasis),
            manifest.sourceKey());
    ObjectNode inputBefore = input.toJson();
    List<ObjectNode> canonicalCandidates = input.canonicalCandidateMenu(localTaskRefs);
    List<ObjectNode> canonicalObjects =
        canonicalCandidates.stream()
            .filter(candidate -> "objects".equals(candidate.path("category").asText()))
            .toList();
    assertThat(canonicalObjects)
        .as("both actual R prerequisites contribute typed canonical object candidates")
        .hasSizeGreaterThanOrEqualTo(2);
    ObjectNode targetCandidate = canonicalObjects.get(0);
    ObjectNode secondCandidate = canonicalObjects.get(1);
    PreparedFixture buildFixture = preparedFixture(input, targetCandidate, canonicalCandidates);
    alignTaskScopeWithActualMenus(buildFixture.task());
    OntologyRefinementInput.PreparedRead buildPrepared =
        OntologyRefinementMaterial.prepareActualV2(
            buildFixture.actualInput(),
            buildFixture.sourceMap(),
            new OntologyRefinementInput.Task(buildFixture.task()));
    ObjectNode buildRaw = v2Response(targetCandidate, secondCandidate);
    ArrayNode rawLinks =
        (ArrayNode) buildRaw.path("byTarget").path(SLOT).path("records").path("links");
    ObjectNode neutralTarget =
        (ObjectNode) directMatches(rawLinks, "key", "product-edge-1").get(0);
    if (neutralizeTargetDirections) {
      // This v2 response schema admits null for the nullable reference-pair fields; it does not
      // admit the newer state/value/reason UNKNOWN shape. The neutral target therefore asserts no
      // direction, while the sibling keeps its actual known pairs and connection rows.
      neutralTarget.putNull("referenceDirection");
      neutralTarget.putNull("businessDirection");
      neutralTarget.withArray("connections").removeAll();
      assertThat(neutralTarget.path("referenceDirection").isNull()).isTrue();
      assertThat(neutralTarget.path("businessDirection").isNull()).isTrue();
      assertThat(neutralTarget.path("connections")).isEmpty();
      ObjectNode sibling =
          (ObjectNode) directMatches(rawLinks, "key", "product-edge-2").get(0);
      assertThat(sibling.path("referenceDirection").isObject()).isTrue();
      assertThat(sibling.path("businessDirection").isObject()).isTrue();
      assertThat(sibling.path("connections")).isNotEmpty();
    } else {
      assertThat(neutralTarget.path("referenceDirection").isObject()).isTrue();
      assertThat(neutralTarget.path("businessDirection").isObject()).isTrue();
      assertThat(neutralTarget.path("connections")).isNotEmpty();
    }
    assertThat(
            SchemaRegistry.withDefaultDialect(SpecificationVersion.DRAFT_2020_12)
                .getSchema(buildPrepared.schema())
                .validate(buildRaw))
        .as("the old neutral BUILD-by-target response is schema-valid")
        .isEmpty();
    OntologyRefinementInput.ReadingResult buildReading =
        readingResultWithCanonicalResponse(buildPrepared, buildRaw);
    assertThat(buildReading.toJson().path("response")).isEqualTo(buildRaw);
    assertThat(buildReading.toJson().path("rawResponse")).isEqualTo(buildRaw);
    assertThat(buildReading.toJson().path("metadata").path("fixture").asText())
        .isEqualTo("neutral canonical response fixture; no provider transport bytes");

    OntologyRefinementInput.EffectiveCatalog emptyBaseline =
        OntologyRefinementOverlay.apply(input, List.of());
    ObjectNode baselineWire = emptyBaseline.toJson();
    addExistingObject(baselineWire, "fixture-product", "Product");
    addExistingObject(baselineWire, "fixture-warehouse", "Warehouse");
    OntologyRefinementInput.EffectiveCatalog withExistingEndpoints =
        OntologyRefinementInput.EffectiveCatalog.reopen(baselineWire);
    OntologyRefinementInput.EffectiveCatalog effective =
        OntologyRefinementOverlay.apply(input, withExistingEndpoints, List.of(buildReading));
    ObjectNode effectiveBefore = effective.toJson();
    ObjectNode baselineView = OntologyFreshCandidateView.project(input, effective);

    ArrayNode buildLinks =
        (ArrayNode) buildRaw.path("byTarget").path(SLOT).path("records").path("links");
    List<Integer> parallelLinkIndexes = parallelEndpointRelationIndexes(buildLinks);
    int targetIndex = parallelLinkIndexes.get(0);
    int siblingIndex = parallelLinkIndexes.get(1);
    String targetLocalKey = buildLinks.get(targetIndex).path("key").asText();
    String siblingLocalKey = buildLinks.get(siblingIndex).path("key").asText();
    ObjectNode targetRelation =
        effectiveResponseRelation(
            effective, buildPrepared.request().taskId(), SLOT, targetLocalKey);
    ObjectNode siblingRelation =
        effectiveResponseRelation(
            effective, buildPrepared.request().taskId(), SLOT, siblingLocalKey);

    OntologyRecordRef proposalRelation =
        referenceReport.validReferences().stream()
            .filter(reference -> "relations".equals(reference.category()))
            .filter(reference -> referenceRaw.at(reference.path()).isObject())
            .filter(reference -> referenceRaw.at(reference.path()).path("evidence").isArray())
            .findFirst()
            .orElseThrow(() -> new AssertionError("R-v3 fixture has no validated evidenced relation"));
    String relationPath = proposalRelation.path();
    JsonNode relationEvidence = referenceRaw.at(relationPath).path("evidence").path(0);
    assertThat(relationEvidence.path("unitKey").asText())
        .as("the exact R-v3 relation witness is a registered model-visible unit key")
        .isNotBlank();
    String unitKey = relationEvidence.path("unitKey").asText();
    OntologyRecordRef resolvedFrom =
        (OntologyRecordRef) invokeInstanceApi(resolution, "fromEntityRef", relationPath);
    OntologyRecordRef resolvedTo =
        (OntologyRecordRef) invokeInstanceApi(resolution, "toEntityRef", relationPath);
    String proposedFromKey = canonicalObjectKey(input, resolvedFrom, fingerprints);
    String proposedToKey = canonicalObjectKey(input, resolvedTo, fingerprints);

    ObjectNode acceptanceWire =
        reviewedReplacementAcceptance(
            buildPrepared,
            buildRaw,
            targetRelation,
            "/byTarget/" + SLOT + "/records/links/" + targetIndex,
            referencePrepared,
            referenceRaw,
            relationPath,
            unitKey);
    return new NativeReplacementFixture(
        input,
        inputBefore,
        effective,
        effectiveBefore,
        baselineView,
        buildPrepared,
        buildReading,
        buildRaw,
        targetRelation,
        siblingRelation,
        targetRelation.path("key").asText(),
        siblingRelation.path("key").asText(),
        referencePrepared,
        referenceRaw,
        referenceRaw.deepCopy(),
        prerequisites,
        manifest,
        sourceBasis,
        sourceTexts,
        relationPath,
        resolvedFrom,
        resolvedTo,
        proposedFromKey,
        proposedToKey,
        acceptanceWire);
  }

  private static CanonicalReplacementFixture canonicalReplacementFixture() throws Exception {
    NativeReplacementFixture nativeFixture = nativeReplacementFixture();
    Object sourceFixture =
        invokeTestHelper(
            "org.sourceanalysis.app.analysis.interpretation.ontology.OntologySourceSupportTest",
            "actualGeneralLinkFixture");
    Object referenceCase = recordValue(sourceFixture, "reference");
    PreparedOntologyUseRequest oldR2Prepared =
        (PreparedOntologyUseRequest)
            invokeTestHelper(
                "org.sourceanalysis.app.analysis.interpretation.ontology.OntologyScopedRelationRequestTest",
                "prepareScopedRelationUse",
                referenceCase);
    assertThat(oldR2Prepared.packet().task().taskRef())
        .isEqualTo(nativeFixture.referencePrepared().packet().task().taskRef());
    assertThat(oldR2Prepared.packet().input().path("taskPrerequisites"))
        .as("old R2 and new R3 use the same actual LOCAL prerequisite snapshots")
        .isEqualTo(nativeFixture.referencePrepared().packet().input().path("taskPrerequisites"));
    assertThat(oldR2Prepared.schema().path("$id").asText())
        .isEqualTo("urn:sourceanalysis:ontology-reference-response-v2");
    assertThat(nativeFixture.referencePrepared().schema().path("$id").asText())
        .isEqualTo("urn:sourceanalysis:ontology-reference-response-v3");
    ObjectNode oldR2Raw = neutralOldR2GeneralLinkResponse(oldR2Prepared);
    ObjectNode oldR2RawBefore = oldR2Raw.deepCopy();
    OntologyUseValidationReport oldR2Report =
        new OntologyResultValidator()
            .validate(oldR2Prepared, CANONICAL.encodeCanonical(oldR2Raw));
    assertThat(oldR2Report.contractComplete())
        .as("the old protocol fixture is a complete schema-valid R2 answer")
        .isTrue();
    OntologyUseResponse oldR2Parsed = oldR2Report.response().orElseThrow();
    assertThat(oldR2Parsed.toJson()).isEqualTo(oldR2Raw);
    String oldResponseFingerprint =
        sha256(CANONICAL.encodeCanonical(oldR2Raw).copyToByteArray());
    List<OntologyRecordRef> oldDirectory =
        OntologyUsePrerequisites.completeRecordDirectory(
            oldR2Prepared.packet().task().taskRef(), OntologyUseKind.REFERENCE, oldR2Raw);
    OntologyRecordRef targetRef =
        oldDirectory.stream()
            .filter(record -> "relations".equals(record.category()))
            .filter(record -> record.path().endsWith("/bindings/0/relation"))
            .findFirst()
            .orElseThrow(() -> new AssertionError("neutral old R2 response has no target relation"));
    OntologyRecordRef siblingRef =
        oldDirectory.stream()
            .filter(record -> "relations".equals(record.category()))
            .filter(record -> record.path().endsWith("/bindings/1/relation"))
            .findFirst()
            .orElseThrow(() -> new AssertionError("neutral old R2 response has no sibling relation"));
    assertThat(oldR2Report.validReferences()).contains(targetRef, siblingRef);

    List<CanonicalOutcome> outcomes = new ArrayList<>();
    List<String> localTaskRefs = new ArrayList<>();
    for (OntologyUsePrerequisites.Snapshot snapshot : nativeFixture.prerequisites().snapshots()) {
      assertThat(snapshot.kind()).isEqualTo(OntologyUseKind.LOCAL);
      ObjectNode payload = snapshot.response().toJson();
      localTaskRefs.add(snapshot.taskRef());
      outcomes.add(
          new CanonicalOutcome(
              snapshot.taskRef(),
              OntologyUseKind.LOCAL,
              payload,
              OntologyUsePrerequisites.completeRecordDirectory(
                  snapshot.taskRef(), OntologyUseKind.LOCAL, payload)));
    }
    outcomes.add(new CanonicalOutcome(
        oldR2Prepared.packet().task().taskRef(),
        OntologyUseKind.REFERENCE,
        oldR2Raw,
        oldDirectory));
    OntologyRefinementInput input =
        inputForOutcomes(
            outcomes,
            OntologyPublicationSupport.metadataNode(nativeFixture.sourceBasis()),
            nativeFixture.manifest().sourceKey());
    ObjectNode inputBefore = input.toJson();
    OntologyRefinementInput.EffectiveCatalog effective =
        OntologyRefinementOverlay.apply(input, List.of());
    ObjectNode effectiveBefore = effective.toJson();
    ObjectNode baselineView = OntologyFreshCandidateView.project(input, effective);
    String targetKey =
        canonicalRecordKey(
            targetRef.taskRef(), targetRef.category(), targetRef.path(), oldResponseFingerprint);
    String siblingKey =
        canonicalRecordKey(
            siblingRef.taskRef(), siblingRef.category(), siblingRef.path(), oldResponseFingerprint);
    List<JsonNode> targetRows =
        directMatches(baselineView.path("effectiveCatalog").path("relations"), "key", targetKey);
    List<JsonNode> siblingRows =
        directMatches(baselineView.path("effectiveCatalog").path("relations"), "key", siblingKey);
    assertThat(targetRows).as("the old R2 canonical relation is projected into the baseline view").hasSize(1);
    assertThat(siblingRows).as("the independent parallel R2 relation is projected into the baseline view").hasSize(1);

    ObjectNode nativeRaw = nativeReferenceWithDistinctBindingAssessment(nativeFixture);
    ObjectNode nativeRawBefore = nativeRaw.deepCopy();
    OntologyUseValidationReport nativeReport =
        new OntologyResultValidator()
            .validate(nativeFixture.referencePrepared(), CANONICAL.encodeCanonical(nativeRaw));
    assertThat(nativeReport.contractComplete())
        .as("the neutral R3 proposal and its differentiated sibling binding validate")
        .isTrue();
    String nativePairKey = fieldNames(nativeRaw.path("linkResults")).get(0);
    String nativeSiblingPath =
        nativeReport.validReferences().stream()
            .filter(record -> "relations".equals(record.category()))
            .filter(record -> record.path().endsWith("/bindings/1/relation"))
            .map(OntologyRecordRef::path)
            .findFirst()
            .orElseThrow(() -> new AssertionError("neutral R3 response has no second binding relation"));
    ObjectNode targetBefore = (ObjectNode) targetRows.get(0).deepCopy();
    ObjectNode siblingBefore = (ObjectNode) siblingRows.get(0).deepCopy();
    assertThat(targetBefore.path("from").asText())
        .isEqualTo(nativeFixture.proposedToKey());
    assertThat(targetBefore.path("to").asText())
        .isEqualTo(nativeFixture.proposedFromKey());
    assertThat(targetBefore.path("linkAssessment").path("direction").path("value").asText())
        .isEqualTo("RIGHT_TO_LEFT");
    return new CanonicalReplacementFixture(
        nativeFixture,
        input,
        inputBefore,
        effective,
        effectiveBefore,
        baselineView,
        oldR2Prepared,
        oldR2Raw,
        oldR2RawBefore,
        oldR2Report,
        oldResponseFingerprint,
        targetRef,
        siblingRef,
        targetRef.path(),
        siblingRef.path(),
        targetKey,
        siblingKey,
        targetBefore,
        siblingBefore,
        nativeRaw,
        nativeRawBefore,
        nativeFixture.relationPath(),
        nativeSiblingPath,
        nativePairKey);
  }

  private static Object actualSourceSelectionCaseWithMultipleDefinitions() throws Exception {
    String requestTest =
        "org.sourceanalysis.app.analysis.interpretation.ontology.OntologyScopedRelationRequestTest";
    Object originalCase = invokeTestHelper(requestTest, "sourceSelectionCase", false);
    Object originalFixture = recordValue(originalCase, "fixture");
    OntologyEvidenceCorpus originalCorpus =
        (OntologyEvidenceCorpus) recordValue(originalFixture, "corpus");
    String[] physicalSource = exactOriginalFrontendSource(originalCorpus);
    OntologySourceSupport sourceSupport =
        (OntologySourceSupport)
            invokeTestHelper(
                "org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUseMaterialPreparationTest",
                "sourceSupport",
                Map.of(physicalSource[0], physicalSource[1]),
                List.of());
    String sourceKey = OntologyEvidenceCorpus.sourceKeyFor(sourceSupport.basis());
    Map<String, JsonNode> sourceBoundEntries = new LinkedHashMap<>();
    originalCorpus
        .entries()
        .forEach(
            (entryId, original) -> {
              ObjectNode copy = (ObjectNode) original.deepCopy();
              copy.put("sourceKey", sourceKey);
              ObjectNode withOriginalKey = copy.deepCopy();
              withOriginalKey.put("sourceKey", original.path("sourceKey").asText());
              assertThat(withOriginalKey).isEqualTo(original);
              sourceBoundEntries.put(entryId, copy);
            });
    OntologyEvidenceCorpus sourceSupportedCorpus =
        new OntologyEvidenceCorpus(
                sourceKey, sourceBoundEntries, originalCorpus.provenance())
            .withSourceSupport(sourceSupport);

    OntologyUseMaterials materials =
        (OntologyUseMaterials)
            invokeTestHelper(
                "org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUseTaskPlannerTest",
                "materials",
                sourceSupportedCorpus);
    Object profile =
        invokeTestHelper(
            "org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUseTaskPlannerTest",
            "profile");
    Object taskPlan =
        invokeTestHelper(
            "org.sourceanalysis.app.analysis.interpretation.ontology.OntologyTaskPlanner",
            "plan",
            sourceSupportedCorpus,
            profile);
    Constructor<?> fixtureConstructor = originalFixture.getClass().getDeclaredConstructors()[0];
    fixtureConstructor.setAccessible(true);
    Object fixture = fixtureConstructor.newInstance(sourceSupportedCorpus, materials, taskPlan);
    UseTaskManifest manifest =
        (UseTaskManifest)
            invokeTestHelper(
                "org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUseTaskPlannerTest",
                "planForTests",
                fixture);

    UseTaskManifest.Task task =
        manifest.tasks().stream()
            .filter(candidate -> candidate.kind() == OntologyUseKind.REFERENCE)
            .filter(
                candidate ->
                    "SOURCE_SELECTION"
                        .equals(candidate.recipe().path("kindVariant").asText()))
            .filter(candidate -> candidate.recipe().path("candidates").isArray())
            .filter(candidate -> !candidate.recipe().path("candidates").isEmpty())
            .findFirst()
            .orElseThrow(
                () ->
                    new AssertionError(
                        "source-supported P03 fixture has no SOURCE_SELECTION task"));
    String ownerUse = task.recipe().path("currentOwnerUseRefs").path(0).asText();
    Set<String> expandedUses = new LinkedHashSet<>();
    expandedUses.add(ownerUse);
    for (JsonNode candidate : task.recipe().path("candidates")) {
      expandedUses.add(candidate.path("candidateUseRef").asText());
    }
    String candidateUse = task.recipe().path("candidates").path(0).path("candidateUseRef").asText();
    OntologyUsePrerequisites initialPrerequisites =
        (OntologyUsePrerequisites)
            invokeTestHelper(
                requestTest,
                "localPrerequisites",
                fixture,
                manifest,
                task,
                candidateUse,
                false);
    OntologyRequestFactory factory = new OntologyRequestFactory();
    OntologyProfile typedProfile = (OntologyProfile) profile;
    ObjectNode executionIdentity =
        (ObjectNode)
            invokeTestHelper(
                "org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUseTestFixture",
                "executionIdentity");
    List<OntologyUsePrerequisites.Snapshot> snapshots = new ArrayList<>();
    for (OntologyUsePrerequisites.Snapshot snapshot : initialPrerequisites.snapshots()) {
      UseTaskManifest.Task localTask = manifest.task(snapshot.taskRef());
      ObjectNode response = snapshot.response().toJson();
      String localUse = localTask.recipe().path("currentUseRef").asText();
      if (expandedUses.contains(localUse)) {
        invokeTestHelper(requestTest, "addMultipleConcreteEntities", response, localUse);
      }
      PreparedOntologyUseRequest preparedLocal =
          factory.prepareUse(
              manifest,
              snapshot.taskRef(),
              sourceSupportedCorpus,
              materials,
              OntologyUsePrerequisites.none(),
              typedProfile,
              executionIdentity);
      OntologyUseResponse parsedLocal =
          OntologyUseResponse.parse(CANONICAL.encodeCanonical(response), preparedLocal.schema());
      snapshots.add(
          new OntologyUsePrerequisites.Snapshot(
              snapshot.taskRef(),
              OntologyUseKind.LOCAL,
              parsedLocal,
              snapshot.diagnostics(),
              OntologyUsePrerequisites.completeRecordDirectory(
                  snapshot.taskRef(), OntologyUseKind.LOCAL, parsedLocal.toJson())));
    }
    OntologyUsePrerequisites prerequisites = OntologyUsePrerequisites.of(snapshots);
    Constructor<?> referenceConstructor = originalCase.getClass().getDeclaredConstructors()[0];
    referenceConstructor.setAccessible(true);
    return referenceConstructor.newInstance(fixture, manifest, task, prerequisites);
  }

  private static String[] exactOriginalFrontendSource(OntologyEvidenceCorpus corpus) {
    String sourcePath = null;
    String expectedSha256 = null;
    Map<Integer, String> spans = new java.util.TreeMap<>();
    for (JsonNode entry : corpus.entries().values()) {
      for (JsonNode unit : entry.path("frontend").path("units")) {
        String path = unit.path("path").asText();
        String hash = unit.path("sourceSha256").asText();
        if (sourcePath == null) {
          sourcePath = path;
          expectedSha256 = hash;
        }
        if (!sourcePath.equals(path)) continue;
        assertThat(hash).isEqualTo(expectedSha256);
        int start = unit.path("sourceUnitRange").path("startOffsetUtf16").asInt(-1);
        String text = unit.path("text").asText();
        assertThat(start).isGreaterThanOrEqualTo(0);
        assertThat(spans.putIfAbsent(start, text)).isNull();
      }
    }
    assertThat(sourcePath).isNotBlank();
    StringBuilder fullText = new StringBuilder();
    for (Map.Entry<Integer, String> span : spans.entrySet()) {
      assertThat(span.getKey())
          .as("fixture source snippets are contiguous slices of their original file")
          .isEqualTo(fullText.length());
      fullText.append(span.getValue());
    }
    String actualText = fullText.toString();
    assertThat(sha256(actualText.getBytes(StandardCharsets.UTF_8))).isEqualTo(expectedSha256);
    return new String[] {sourcePath, actualText};
  }

  private static SourceCanonicalReplacementFixture sourceCanonicalReplacementFixture()
      throws Exception {
    Object referenceCase = actualSourceSelectionCaseWithMultipleDefinitions();
    PreparedOntologyUseRequest oldR2Prepared =
        (PreparedOntologyUseRequest)
            invokeTestHelper(
                "org.sourceanalysis.app.analysis.interpretation.ontology.OntologyScopedRelationRequestTest",
                "prepareScopedRelationUse",
                referenceCase);
    PreparedOntologyUseRequest nativePrepared =
        (PreparedOntologyUseRequest)
            invokeTestHelper(
                "org.sourceanalysis.app.analysis.interpretation.ontology.OntologyScopedReferenceValidationTest",
                "prepareV3",
                referenceCase);
    assertThat(nativePrepared.packet().task().taskRef())
        .isEqualTo(oldR2Prepared.packet().task().taskRef());
    assertThat(nativePrepared.packet().input().path("taskPrerequisites"))
        .as("R2 and R3 use the same actual LOCAL prerequisite snapshots")
        .isEqualTo(oldR2Prepared.packet().input().path("taskPrerequisites"));

    ObjectNode oldR2Raw =
        (ObjectNode)
            invokeTestHelper(
                "org.sourceanalysis.app.analysis.interpretation.ontology.OntologyScopedReferenceValidationTest",
                "sourceResponse",
                oldR2Prepared);
    ObjectNode oldR2RawBefore = oldR2Raw.deepCopy();
    OntologyUseValidationReport oldR2Report =
        new OntologyResultValidator()
            .validate(oldR2Prepared, CANONICAL.encodeCanonical(oldR2Raw));
    assertThat(oldR2Report.contractComplete())
        .as("the old canonical SOURCE binding is an actual schema-valid R2 response")
        .isTrue();
    String comparisonKey = fieldNames(oldR2Prepared.packet().input().path("fixedComparisons")).get(0);
    String targetPath =
        "/comparisons/" + pointerToken(comparisonKey) + "/bindings/1/relation";
    String siblingPath =
        "/comparisons/" + pointerToken(comparisonKey) + "/bindings/0/relation";
    String oldResponseFingerprint =
        sha256(CANONICAL.encodeCanonical(oldR2Raw).copyToByteArray());
    List<OntologyRecordRef> oldDirectory =
        OntologyUsePrerequisites.completeRecordDirectory(
            oldR2Prepared.packet().task().taskRef(), OntologyUseKind.REFERENCE, oldR2Raw);
    OntologyRecordRef targetRef =
        oldDirectory.stream()
            .filter(record -> record.path().equals(targetPath))
            .findFirst()
            .orElseThrow(() -> new AssertionError("old R2 SOURCE response has no second binding relation"));
    OntologyRecordRef siblingRef =
        oldDirectory.stream()
            .filter(record -> record.path().equals(siblingPath))
            .findFirst()
            .orElseThrow(() -> new AssertionError("old R2 SOURCE response has no first binding relation"));
    assertThat(oldR2Report.validReferences()).contains(targetRef, siblingRef);

    ObjectNode nativeRaw =
        (ObjectNode)
            invokeTestHelper(
                "org.sourceanalysis.app.analysis.interpretation.ontology.OntologyScopedReferenceValidationTest",
                "sourceResponseV3",
                nativePrepared);
    ObjectNode nativeRawBefore = nativeRaw.deepCopy();
    OntologyUseValidationReport nativeReport =
        new OntologyResultValidator()
            .validate(nativePrepared, CANONICAL.encodeCanonical(nativeRaw));
    assertThat(nativeReport.contractComplete())
        .as("the new SOURCE proposal has a schema-valid, complete R3 response")
        .isTrue();
    String nativeRelationPath =
        "/comparisons/" + pointerToken(comparisonKey) + "/bindings/0/relation";
    String nativeBindingPath = nativeRelationPath.substring(0, nativeRelationPath.length() - "/relation".length());
    List<OntologyRecordRef> nativeDirectory =
        OntologyUsePrerequisites.completeRecordDirectory(
            nativePrepared.packet().task().taskRef(), OntologyUseKind.REFERENCE, nativeRaw);
    OntologyRecordRef nativeRelationRef =
        nativeDirectory.stream()
            .filter(record -> record.path().equals(nativeRelationPath))
            .findFirst()
            .orElseThrow(() -> new AssertionError("new R3 SOURCE response has no first binding relation"));
    assertThat(nativeReport.validReferences()).contains(nativeRelationRef);
    for (String facetCategory : List.of("reference", "handoff")) {
      String facetPath = nativeBindingPath + "/" + facetCategory;
      OntologyRecordRef facet =
          nativeDirectory.stream()
              .filter(record -> record.category().equals(facetCategory))
              .filter(record -> record.path().equals(facetPath))
              .findFirst()
              .orElseThrow(() -> new AssertionError("new R3 SOURCE response has no " + facetCategory));
      assertThat(nativeReport.validReferences())
          .as("the selected R3 binding's %s facet is independently validated", facetCategory)
          .contains(facet);
    }
    ObjectNode selectedBinding = (ObjectNode) nativeRaw.at(nativeBindingPath);
    String selectedSourceAlias = selectedBinding.path("sourceEntityKey").asText();
    JsonNode selectedSourceMatch =
        nativeRaw
            .path("comparisons")
            .path(comparisonKey)
            .path("sourceMatches")
            .path(selectedSourceAlias);
    assertThat(selectedSourceMatch.path("matchesSelectedSource").asText()).isEqualTo("YES");
    assertThat(selectedSourceMatch.path("evidence")).isNotEmpty();

    Object fixture = recordValue(referenceCase, "fixture");
    Object corpus = recordValue(fixture, "corpus");
    Object sourceSupportOptional = invokeInstanceApi(corpus, "sourceSupport");
    assertThat(sourceSupportOptional).isInstanceOf(java.util.Optional.class);
    OntologySourceSupport sourceSupport =
        (OntologySourceSupport)
            ((java.util.Optional<?>) sourceSupportOptional)
                .orElseThrow(() -> new AssertionError("neutral SOURCE fixture has no selected source basis"));
    SelectedSourceBasis sourceBasis = sourceSupport.basis();
    VerifiedSourceTextSet sourceTexts =
        (VerifiedSourceTextSet)
            invokeTestHelper(
                "org.sourceanalysis.app.analysis.interpretation.ontology.OntologySourceSupportTest",
                "withOriginalFixtureSourceFacts",
                referenceCase,
                sourceSupport.sources());
    OntologySourceSupport.verifyIssuedEvidenceUnits(
        (UseTaskManifest) recordValue(referenceCase, "manifest"),
        nativePrepared.packet().task().taskRef(),
        nativePrepared.packet().sourceMap(),
        sourceBasis,
        sourceTexts);

    UseTaskManifest manifest = (UseTaskManifest) recordValue(referenceCase, "manifest");
    OntologyUsePrerequisites prerequisites =
        (OntologyUsePrerequisites) recordValue(referenceCase, "prerequisites");
    List<CanonicalOutcome> outcomes = new ArrayList<>();
    Map<String, String> localFingerprints = new java.util.LinkedHashMap<>();
    for (OntologyUsePrerequisites.Snapshot snapshot : prerequisites.snapshots()) {
      assertThat(snapshot.kind()).isEqualTo(OntologyUseKind.LOCAL);
      ObjectNode payload = snapshot.response().toJson();
      String fingerprint = sha256(snapshot.response().canonicalJson().copyToByteArray());
      localFingerprints.put(snapshot.taskRef(), fingerprint);
      outcomes.add(
          new CanonicalOutcome(
              snapshot.taskRef(),
              OntologyUseKind.LOCAL,
              payload,
              OntologyUsePrerequisites.completeRecordDirectory(
                  snapshot.taskRef(), OntologyUseKind.LOCAL, payload)));
    }
    outcomes.add(
        new CanonicalOutcome(
            oldR2Prepared.packet().task().taskRef(),
            OntologyUseKind.REFERENCE,
            oldR2Raw,
            oldDirectory));
    OntologyRefinementInput input =
        inputForOutcomes(
            outcomes,
            OntologyPublicationSupport.metadataNode(sourceBasis),
            manifest.sourceKey());
    ObjectNode inputBefore = input.toJson();
    OntologyRefinementInput.EffectiveCatalog effective =
        OntologyRefinementOverlay.apply(input, List.of());
    ObjectNode effectiveBefore = effective.toJson();
    ObjectNode baselineView = OntologyFreshCandidateView.project(input, effective);
    String targetKey =
        canonicalRecordKey(
            targetRef.taskRef(), targetRef.category(), targetRef.path(), oldResponseFingerprint);
    String siblingKey =
        canonicalRecordKey(
            siblingRef.taskRef(), siblingRef.category(), siblingRef.path(), oldResponseFingerprint);
    List<JsonNode> targetRows =
        directMatches(baselineView.path("effectiveCatalog").path("relations"), "key", targetKey);
    List<JsonNode> siblingRows =
        directMatches(baselineView.path("effectiveCatalog").path("relations"), "key", siblingKey);
    assertThat(targetRows).as("the valid old SOURCE relation appears in Fresh").hasSize(1);
    assertThat(siblingRows).as("the unaffected old SOURCE sibling appears in Fresh").hasSize(1);
    ObjectNode targetBefore = (ObjectNode) targetRows.get(0).deepCopy();
    ObjectNode siblingBefore = (ObjectNode) siblingRows.get(0).deepCopy();
    String oldTargetBindingPath =
        "/comparisons/" + pointerToken(comparisonKey) + "/bindings/1";
    assertThat(targetBefore.path("reference"))
        .isEqualTo(oldR2Raw.at(oldTargetBindingPath + "/reference"));

    Object resolution =
        invokeTestHelper(
            "org.sourceanalysis.app.analysis.interpretation.ontology.OntologyScopedReferenceValidationTest",
            "resolveReferenceV3",
            nativeReport.response().orElseThrow(),
            nativePrepared.packet().sourceMap());
    OntologyRecordRef proposedFromRef =
        (OntologyRecordRef) invokeInstanceApi(resolution, "fromEntityRef", nativeRelationPath);
    OntologyRecordRef proposedToRef =
        (OntologyRecordRef) invokeInstanceApi(resolution, "toEntityRef", nativeRelationPath);
    String proposedFromKey = canonicalObjectKey(input, proposedFromRef, localFingerprints);
    String proposedToKey = canonicalObjectKey(input, proposedToRef, localFingerprints);
    assertThat(targetBefore.path("from").asText()).isNotEqualTo(proposedFromKey);
    assertThat(targetBefore.path("to").asText()).isNotEqualTo(proposedToKey);

    return new SourceCanonicalReplacementFixture(
        input,
        inputBefore,
        effective,
        effectiveBefore,
        baselineView,
        oldR2Raw,
        oldR2RawBefore,
        oldR2Report,
        oldResponseFingerprint,
        targetRef,
        siblingRef,
        targetPath,
        siblingPath,
        targetKey,
        siblingKey,
        targetBefore,
        siblingBefore,
        nativePrepared,
        nativeRaw,
        nativeRawBefore,
        manifest,
        prerequisites,
        sourceBasis,
        sourceTexts,
        comparisonKey,
        nativeRelationPath,
        nativeBindingPath,
        proposedFromRef,
        proposedToRef,
        proposedFromKey,
        proposedToKey);
  }

  private static ObjectNode neutralOldR2GeneralLinkResponse(
      PreparedOntologyUseRequest prepared) throws Exception {
    ObjectNode raw =
        (ObjectNode)
            invokeTestHelper(
                "org.sourceanalysis.app.analysis.interpretation.ontology.OntologyScopedReferenceValidationTest",
                "generalNoLinkResponse",
                prepared);
    String pairKey = fieldNames(raw.path("linkResults")).get(0);
    JsonNode pair = prepared.packet().input().path("fixedLinkPairs").path(pairKey);
    String leftKey = pair.path("leftDefinitions").path(0).asText();
    String rightKey = pair.path("rightDefinitions").path(0).asText();
    JsonNode left = prepared.packet().input().path("entityCatalog").path(leftKey);
    JsonNode right = prepared.packet().input().path("entityCatalog").path(rightKey);
    assertThat(left.isObject()).isTrue();
    assertThat(right.isObject()).isTrue();
    ObjectNode link = (ObjectNode) raw.path("linkResults").path(pairKey);
    link.put("state", "HAS_BINDINGS");
    link.withArray("gaps").removeAll();
    for (int index = 0; index < 2; index++) {
      ObjectNode binding = link.withArray("bindings").addObject();
      binding.put("leftEntityKey", leftKey).put("rightEntityKey", rightKey);
      ObjectNode relation =
          (ObjectNode)
              invokeTestHelper(
                  "org.sourceanalysis.app.analysis.interpretation.ontology.OntologyScopedReferenceValidationTest",
                  "relation",
                  prepared,
                  left,
                  right,
                  index == 0 ? 1 : 0);
      relation
          .put("businessName", index == 0 ? "Neutral old reverse relation" : "Neutral preserved sibling")
          .put("meaning", index == 0 ? "Neutral old R2 endpoint direction." : "Neutral parallel sibling remains.");
      binding.set("relation", relation);
      ObjectNode assessment =
          (ObjectNode)
              invokeTestHelper(
                  "org.sourceanalysis.app.analysis.interpretation.ontology.OntologyScopedReferenceValidationTest",
                  "noLinkAssessment",
                  prepared);
      assessment.put("state", "SUPPORTED");
      assessment
          .putObject("direction")
          .put("state", "KNOWN")
          .put("value", index == 0 ? "RIGHT_TO_LEFT" : "LEFT_TO_RIGHT")
          .putNull("reason");
      assessment.withArray("gaps").removeAll();
      binding.set("linkAssessment", assessment);
    }
    return raw;
  }

  private static ObjectNode nativeReferenceWithDistinctBindingAssessment(
      NativeReplacementFixture fixture) {
    ObjectNode raw = fixture.referenceRaw().deepCopy();
    String pairKey = fieldNames(raw.path("linkResults")).get(0);
    ArrayNode bindings =
        (ArrayNode) raw.path("linkResults").path(pairKey).path("bindings");
    assertThat(bindings).hasSize(1);
    ObjectNode other = ((ObjectNode) bindings.get(0)).deepCopy();
    ObjectNode relation = (ObjectNode) other.path("relation");
    relation
        .put("direction", "SECOND_TO_FIRST")
        .put("businessName", "Neutral R3 sibling relation")
        .put("meaning", "Neutral alternate binding evidence.");
    ObjectNode otherAssessment = (ObjectNode) other.path("linkAssessment");
    ((ObjectNode) otherAssessment.path("direction")).put("value", "RIGHT_TO_LEFT");
    bindings.add(other);
    return raw;
  }

  private static Object canonicalNativeProposal(CanonicalReplacementFixture fixture)
      throws Exception {
    NativeReplacementFixture nativeFixture = fixture.nativeFixture();
    return invokeStaticApi(
        reviewedReplacementClass(),
        "forNativeReference",
        nativeFixture.manifest(),
        nativeFixture.referencePrepared(),
        fixture.nativeRaw(),
        nativeFixture.prerequisites(),
        nativeFixture.sourceBasis(),
        nativeFixture.sourceTexts());
  }

  private static Object canonicalReplacementInputs(
      CanonicalReplacementFixture fixture, Object proposal) throws Exception {
    return canonicalReplacementInputs(fixture.input(), fixture.effective(), proposal);
  }

  private static Object canonicalReplacementInputs(
      OntologyRefinementInput input,
      OntologyRefinementInput.EffectiveCatalog effective,
      Object proposal)
      throws Exception {
    return invokeStaticApi(
        verifiedReplacementInputsClass(),
        "forCanonicalRecord",
        input,
        effective,
        proposal);
  }

  private static Object sourceCanonicalProposal(SourceCanonicalReplacementFixture fixture)
      throws Exception {
    return invokeStaticApi(
        reviewedReplacementClass(),
        "forNativeReference",
        fixture.manifest(),
        fixture.nativePrepared(),
        fixture.nativeRaw(),
        fixture.prerequisites(),
        fixture.sourceBasis(),
        fixture.sourceTexts());
  }

  private static ObjectNode sourceCanonicalAcceptance(SourceCanonicalReplacementFixture fixture) {
    ObjectNode wire =
        JSON.createObjectNode()
            .put("schemaVersion", "ontology-reviewed-relation-replacement-v1")
            .put("decisionId", "neutral-source-canonical-review-1")
            .put("decision", "ACCEPTED")
            .put("author", "Neutral test reviewer")
            .put("reason", "The R3 SOURCE binding supports replacing this canonical relation.");
    String oldHash = fixture.oldResponseFingerprint();
    wire.putObject("target")
        .put("originKind", "CANONICAL_RECORD")
        .put("taskRef", fixture.targetRef().taskRef())
        .put("category", fixture.targetRef().category())
        .put("path", fixture.targetPath())
        .put("responseFingerprint", oldHash)
        .put("canonicalResponseSha256", oldHash)
        .put("effectiveKey", fixture.targetKey())
        .put(
            "beforeSha256",
            sha256(CANONICAL.encodeCanonical(fixture.targetBefore()).copyToByteArray()));
    String nativeHash = sha256(CANONICAL.encodeCanonical(fixture.nativeRaw()).copyToByteArray());
    wire.putObject("proposal")
        .put("kind", "NATIVE_REFERENCE_V3")
        .put("taskRef", fixture.nativePrepared().packet().task().taskRef())
        .put("responseFingerprint", nativeHash)
        .put("canonicalResponseSha256", nativeHash)
        .put("inputFingerprint", fixture.nativePrepared().fingerprint())
        .put(
            "sourceMapSha256",
            sha256(
                CANONICAL
                    .encodeCanonical(fixture.nativePrepared().packet().sourceMap())
                    .copyToByteArray()))
        .put("recordPath", fixture.nativeRelationPath());
    wire.putArray("allowedFacets")
        .add("ENDPOINTS")
        .add("NAME")
        .add("MEANING")
        .add("NATIVE_REFERENCE")
        .add("NATIVE_HANDOFF");
    String unitKey =
        fixture.nativeRaw()
            .at(fixture.nativeRelationPath())
            .path("evidence")
            .path(0)
            .path("unitKey")
            .asText();
    wire.putArray("witnesses")
        .addObject()
        .put("proposalEvidencePointer", fixture.nativeRelationPath() + "/evidence/0")
        .put("unitKey", unitKey);
    return wire;
  }

  private static ObjectNode canonicalReplacementAcceptance(CanonicalReplacementFixture fixture) {
    ObjectNode wire =
        JSON.createObjectNode()
            .put("schemaVersion", "ontology-reviewed-relation-replacement-v1")
            .put("decisionId", "neutral-canonical-review-decision-1")
            .put("decision", "ACCEPTED")
            .put("author", "Neutral test reviewer")
            .put("reason", "The new R3 evidence supports this canonical relation update.");
    String oldHash = fixture.oldResponseFingerprint();
    ObjectNode target =
        wire.putObject("target")
            .put("originKind", "CANONICAL_RECORD")
            .put("taskRef", fixture.targetRef().taskRef())
            .put("category", fixture.targetRef().category())
            .put("path", fixture.targetPath())
            .put("responseFingerprint", oldHash)
            .put("canonicalResponseSha256", oldHash)
            .put("effectiveKey", fixture.targetKey())
            .put(
                "beforeSha256",
                sha256(CANONICAL.encodeCanonical(fixture.targetBefore()).copyToByteArray()));
    String nativeHash = sha256(CANONICAL.encodeCanonical(fixture.nativeRaw()).copyToByteArray());
    NativeReplacementFixture nativeFixture = fixture.nativeFixture();
    ObjectNode proposal =
        wire.putObject("proposal")
            .put("kind", "NATIVE_REFERENCE_V3")
            .put("taskRef", nativeFixture.referencePrepared().packet().task().taskRef())
            .put("responseFingerprint", nativeHash)
            .put("canonicalResponseSha256", nativeHash)
            .put("inputFingerprint", nativeFixture.referencePrepared().fingerprint())
            .put(
                "sourceMapSha256",
                sha256(
                    CANONICAL
                        .encodeCanonical(nativeFixture.referencePrepared().packet().sourceMap())
                        .copyToByteArray()))
            .put("recordPath", fixture.nativeRelationPath());
    wire.putArray("allowedFacets")
        .add("ENDPOINTS")
        .add("NAME")
        .add("MEANING")
        .add("NATIVE_LINK_ASSESSMENT");
    String unitKey =
        fixture.nativeRaw().at(fixture.nativeRelationPath()).path("evidence").path(0).path("unitKey").asText();
    wire.putArray("witnesses")
        .addObject()
        .put("proposalEvidencePointer", fixture.nativeRelationPath() + "/evidence/0")
        .put("unitKey", unitKey);
    return wire;
  }

  /** Builds a neutral R-v3 positive response for the actual fixed GENERAL_LINK fixture. */
  private static ObjectNode generalLinkResponseV3(PreparedOntologyUseRequest prepared)
      throws Exception {
    ObjectNode input = prepared.packet().input();
    assertThat(input.path("task").path("kindVariant").asText()).isEqualTo("GENERAL_LINK");

    ObjectNode raw =
        (ObjectNode)
            invokeTestHelper(
                "org.sourceanalysis.app.analysis.interpretation.ontology.OntologyScopedReferenceValidationTest",
                "generalNoLinkResponse",
                prepared);
    var pairKeys = raw.path("linkResults").fieldNames();
    assertThat(pairKeys.hasNext()).as("the actual GENERAL_LINK request has a fixed pair").isTrue();
    String pairKey = pairKeys.next();
    JsonNode pair = input.path("fixedLinkPairs").path(pairKey);
    String leftKey = pair.path("leftDefinitions").path(0).asText();
    String rightKey = pair.path("rightDefinitions").path(0).asText();
    JsonNode left = input.path("entityCatalog").path(leftKey);
    JsonNode right = input.path("entityCatalog").path(rightKey);
    assertThat(left.isObject()).isTrue();
    assertThat(right.isObject()).isTrue();

    ObjectNode link = (ObjectNode) raw.path("linkResults").path(pairKey);
    assertThat(link.path("state").asText()).isEqualTo("NO_LINK");
    link.put("state", "HAS_BINDINGS");
    ObjectNode binding = link.putArray("bindings").addObject();
    binding.put("leftEntityKey", leftKey).put("rightEntityKey", rightKey);
    ObjectNode relation =
        (ObjectNode)
            invokeTestHelper(
                "org.sourceanalysis.app.analysis.interpretation.ontology.OntologyScopedReferenceValidationTest",
                "relation",
                prepared,
                left,
                right,
                0);
    assertThat(relation.path("fromEntityRef")).isEqualTo(left);
    assertThat(relation.path("toEntityRef")).isEqualTo(right);
    relation.remove(List.of("fromEntityRef", "toEntityRef"));
    relation.put("direction", "FIRST_TO_SECOND");
    binding.set("relation", relation);

    ObjectNode assessment =
        (ObjectNode)
            invokeTestHelper(
                "org.sourceanalysis.app.analysis.interpretation.ontology.OntologyScopedReferenceValidationTest",
                "noLinkAssessment",
                prepared);
    assessment.put("state", "SUPPORTED");
    ((ObjectNode) assessment.path("direction"))
        .put("state", "KNOWN")
        .put("value", "LEFT_TO_RIGHT")
        .putNull("reason");
    assessment.withArray("gaps").removeAll();
    binding.set("linkAssessment", assessment);

    String sourceRef =
        (String)
            invokeTestHelper(
                "org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUseP06Fixture",
                "firstSourceRef",
                prepared);
    String unitKey = null;
    for (JsonNode unit : input.path("referenceEvidenceUnits")) {
      if (sourceRef.equals(unit.path("sourceRef").asText())) {
        unitKey = unit.path("unitKey").asText();
        break;
      }
    }
    assertThat(unitKey).as("the neutral response cites an actually issued R-v3 source unit").isNotBlank();
    invokeTestHelper(
        "org.sourceanalysis.app.analysis.interpretation.ontology.OntologyScopedReferenceValidationTest",
        "replaceQuotedEvidence",
        raw,
        unitKey);
    return raw;
  }

  private static String canonicalObjectKey(
      OntologyRefinementInput input,
      OntologyRecordRef address,
      Map<String, String> responseFingerprints) {
    assertThat(address.category()).isEqualTo("entities");
    String fingerprint = responseFingerprints.get(address.taskRef());
    assertThat(fingerprint).as("resolved typed endpoint task is in the exact LOCAL baseline").isNotNull();
    String key = canonicalRecordKey(address.taskRef(), address.category(), address.path(), fingerprint);
    assertThat(input.canonicalCandidateMenu(List.of(address.taskRef())))
        .as("the exact task/category/path endpoint is an issued canonical object candidate")
        .anySatisfy(
            candidate -> {
              assertThat(candidate.path("category").asText()).isEqualTo("objects");
              assertThat(candidate.path("key").asText()).isEqualTo(key);
              assertThat(candidate.path("sourceFacets").get(0).path("taskRef").asText())
                  .isEqualTo(address.taskRef());
              assertThat(candidate.path("sourceFacets").get(0).path("category").asText())
                  .isEqualTo(address.category());
              assertThat(candidate.path("sourceFacets").get(0).path("path").asText())
                  .isEqualTo(address.path());
            });
    return key;
  }

  private static ObjectNode reviewedReplacementAcceptance(
      OntologyRefinementInput.PreparedRead buildPrepared,
      ObjectNode buildRaw,
      ObjectNode targetRelation,
      String targetPath,
      PreparedOntologyUseRequest referencePrepared,
      ObjectNode referenceRaw,
      String proposalPath,
      String unitKey) {
    ObjectNode wire =
        JSON.createObjectNode()
            .put("schemaVersion", "ontology-reviewed-relation-replacement-v1")
            .put("decisionId", "neutral-review-decision-1")
            .put("decision", "ACCEPTED")
            .put("author", "Neutral test reviewer")
            .put("reason", "The exact validated R-v3 evidence supports this endpoint replacement.");
    String buildResponseSha = sha256(CANONICAL.encodeCanonical(buildRaw).copyToByteArray());
    ObjectNode target =
        wire.putObject("target")
            .put("originKind", "BUILD_BY_TARGET")
            .put("taskKey", buildPrepared.request().taskId())
            .put("responseFingerprint", buildResponseSha)
            .put("canonicalResponseSha256", buildResponseSha)
            .put("recordPath", targetPath)
            .put("targetSlot", targetRelation.path("targetSlot").asText())
            .put("effectiveKey", targetRelation.path("key").asText())
            .put("beforeSha256", sha256(CANONICAL.encodeCanonical(targetRelation).copyToByteArray()));
    target.set("targetRef", targetRelation.path("targetRef").deepCopy());

    String referenceResponseSha = sha256(CANONICAL.encodeCanonical(referenceRaw).copyToByteArray());
    ObjectNode proposal =
        wire.putObject("proposal")
            .put("kind", "NATIVE_REFERENCE_V3")
            .put("taskRef", referencePrepared.packet().task().taskRef())
            .put("responseFingerprint", referenceResponseSha)
            .put("canonicalResponseSha256", referenceResponseSha)
            .put("inputFingerprint", referencePrepared.fingerprint())
            .put(
                "sourceMapSha256",
                sha256(
                    CANONICAL
                        .encodeCanonical(referencePrepared.packet().sourceMap())
                        .copyToByteArray()))
            .put("recordPath", proposalPath);
    wire.putArray("allowedFacets").add("ENDPOINTS");
    wire.putArray("witnesses")
        .addObject()
        .put("proposalEvidencePointer", proposalPath + "/evidence/0")
        .put("unitKey", unitKey);
    return wire;
  }

  private static Object nativeReferenceProposal(NativeReplacementFixture fixture) throws Exception {
    return invokeStaticApi(
        reviewedReplacementClass(),
        "forNativeReference",
        fixture.manifest(),
        fixture.referencePrepared(),
        fixture.referenceRaw(),
        fixture.prerequisites(),
        fixture.sourceBasis(),
        fixture.sourceTexts());
  }

  private static Object replacementInputs(
      NativeReplacementFixture fixture, Object proposal) throws Exception {
    Class<?> inputs = verifiedReplacementInputsClass();
    return invokeStaticApi(
        inputs,
        "fromActual",
        fixture.input(),
        fixture.effective(),
        fixture.buildPrepared(),
        fixture.buildReading(),
        proposal);
  }

  private static Class<?> reviewedReplacementClass() {
    try {
      return Class.forName("org.sourceanalysis.app.analysis.knowledge.OntologyReviewedRelationReplacement");
    } catch (ClassNotFoundException missing) {
      throw new AssertionError(
          "missing core API OntologyReviewedRelationReplacement.verify(VerifiedReplacementInputs, acceptanceWire)",
          missing);
    }
  }

  private static Class<?> verifiedReplacementInputsClass() {
    try {
      return Class.forName("org.sourceanalysis.app.analysis.knowledge.VerifiedReplacementInputs");
    } catch (ClassNotFoundException missingTopLevel) {
      for (Class<?> nested : reviewedReplacementClass().getDeclaredClasses()) {
        if ("VerifiedReplacementInputs".equals(nested.getSimpleName())) return nested;
      }
      throw new AssertionError(
          "missing trusted VerifiedReplacementInputs.fromActual(input, effective, prepared, reading, proposal)",
          missingTopLevel);
    }
  }

  private static Object invokeStaticApi(Class<?> owner, String name, Object... arguments)
      throws Exception {
    Method method = matchingMethod(owner, name, arguments, true);
    if (method == null) {
      throw new AssertionError(
          "missing proposed reviewed-relation core API " + owner.getName() + "." + name
              + " with " + arguments.length + " typed arguments");
    }
    method.setAccessible(true);
    return invokeMethod(method, null, arguments);
  }

  private static Object invokeInstanceApi(Object receiver, String name, Object... arguments)
      throws Exception {
    Method method = matchingMethod(receiver.getClass(), name, arguments, false);
    if (method == null) {
      throw new AssertionError(
          "missing typed reviewed-relation accessor " + receiver.getClass().getName() + "." + name);
    }
    method.setAccessible(true);
    return invokeMethod(method, receiver, arguments);
  }

  private static Method matchingMethod(
      Class<?> owner, String name, Object[] arguments, boolean requireStatic) {
    for (Method method : owner.getDeclaredMethods()) {
      if (!name.equals(method.getName())
          || method.getParameterCount() != arguments.length
          || requireStatic != java.lang.reflect.Modifier.isStatic(method.getModifiers())) continue;
      Class<?>[] parameterTypes = method.getParameterTypes();
      boolean match = true;
      for (int index = 0; index < arguments.length; index++) {
        Object argument = arguments[index];
        Class<?> parameterType = parameterTypes[index];
        if (argument == null && parameterType.isPrimitive()) {
          match = false;
          break;
        }
        if (argument != null && !boxedType(parameterType).isAssignableFrom(argument.getClass())) {
          match = false;
          break;
        }
      }
      if (match) return method;
    }
    return null;
  }

  private static Class<?> boxedType(Class<?> type) {
    if (!type.isPrimitive()) return type;
    if (type == boolean.class) return Boolean.class;
    if (type == byte.class) return Byte.class;
    if (type == short.class) return Short.class;
    if (type == int.class) return Integer.class;
    if (type == long.class) return Long.class;
    if (type == float.class) return Float.class;
    if (type == double.class) return Double.class;
    if (type == char.class) return Character.class;
    return Void.class;
  }

  private static Object invokeTestHelper(String className, String name, Object... arguments)
      throws Exception {
    Class<?> owner = Class.forName(className);
    Method method = matchingMethod(owner, name, arguments, true);
    if (method == null) {
      throw new AssertionError("missing existing neutral fixture helper " + className + "." + name);
    }
    method.setAccessible(true);
    return invokeMethod(method, null, arguments);
  }

  private static Object invokeMethod(Method method, Object receiver, Object... arguments)
      throws Exception {
    try {
      return method.invoke(receiver, arguments);
    } catch (InvocationTargetException failure) {
      Throwable cause = failure.getCause();
      if (cause instanceof Exception exception) throw exception;
      if (cause instanceof Error error) throw error;
      throw new AssertionError("reviewed-relation API invocation failed", cause);
    }
  }

  private static Object recordValue(Object record, String component) throws Exception {
    Method accessor = record.getClass().getDeclaredMethod(component);
    accessor.setAccessible(true);
    return invokeMethod(accessor, record);
  }

  private static CanonicalLocalFixture canonicalLocalFixture(ObjectNode localResponse)
      throws Exception {
    ObjectNode localInput = localInput(TASK_REF);
    OntologyUseResponse parsedLocal =
        parseUseResponse(OntologyUseKind.LOCAL, TASK_REF, localInput, localResponse);
    List<OntologyRecordRef> localDirectory =
        OntologyUsePrerequisites.completeRecordDirectory(
            TASK_REF, OntologyUseKind.LOCAL, parsedLocal.toJson());

    ObjectNode computationInput =
        contractFixture("computationInput", new Class<?>[] {String.class}, COMPUTATION_TASK_REF);
    ObjectNode computationResponse =
        contractFixture(
            "computationResponse",
            new Class<?>[] {String.class, boolean.class},
            COMPUTATION_TASK_REF,
            false);
    OntologyUseResponse parsedComputation =
        parseUseResponse(
            OntologyUseKind.COMPUTATION,
            COMPUTATION_TASK_REF,
            computationInput,
            computationResponse);
    List<OntologyRecordRef> computationDirectory =
        OntologyUsePrerequisites.completeRecordDirectory(
            COMPUTATION_TASK_REF, OntologyUseKind.COMPUTATION, parsedComputation.toJson());

    OntologyRefinementInput input =
        inputForOutcomes(
            List.of(
                new CanonicalOutcome(
                    COMPUTATION_TASK_REF,
                    OntologyUseKind.COMPUTATION,
                    parsedComputation.toJson(),
                    computationDirectory),
                new CanonicalOutcome(
                    TASK_REF, OntologyUseKind.LOCAL, parsedLocal.toJson(), localDirectory)));
    String responseFingerprint =
        sha256(CANONICAL.encodeCanonical(parsedLocal.toJson()).copyToByteArray());
    return new CanonicalLocalFixture(
        input,
        input.canonicalCandidateMenu(List.of(TASK_REF)),
        responseFingerprint);
  }

  private static OntologyRefinementInput.PreparedRead prepareActualV3(PreparedFixture fixture) {
    return OntologyRefinementMaterial.prepareActualV3(
        fixture.actualInput(),
        fixture.sourceMap(),
        new OntologyRefinementInput.Task(fixture.task()));
  }

  private static ObjectNode v3Response(
      OntologyRefinementInput.PreparedRead prepared, ArrayNode objects, ArrayNode links) {
    ObjectNode response = JSON.createObjectNode();
    response.put("schemaVersion", "ontology-refinement-response-v3");
    response.put("taskKey", prepared.request().taskId());
    ObjectNode slot = response.putObject("byTarget").putObject(SLOT);
    slot.put("status", "PROPOSED");
    ObjectNode records = slot.putObject("records");
    for (JsonNode requested : prepared.input().path("targetSlots").path(SLOT).path("requestedKinds")) {
      String kind = requested.asText();
      if ("objects".equals(kind)) records.set(kind, objects.deepCopy());
      else if ("links".equals(kind)) records.set(kind, links.deepCopy());
      else records.set(kind, JSON.createArrayNode());
    }
    response.putArray("readRequests");
    response.putArray("issues");
    return response;
  }

  private static void assertV3SchemaValid(
      OntologyRefinementInput.PreparedRead prepared, ObjectNode response) {
    assertThat(
            SchemaRegistry.withDefaultDialect(SpecificationVersion.DRAFT_2020_12)
                .getSchema(prepared.schema())
                .validate(response))
        .isEmpty();
  }

  private static List<?> responseSchemaViolations(
      OntologyRefinementInput.PreparedRead prepared, ObjectNode response) {
    return SchemaRegistry.withDefaultDialect(SpecificationVersion.DRAFT_2020_12)
        .getSchema(prepared.schema())
        .validate(response);
  }

  private static void assertCandidateReferenceRejected(
      OntologyRefinementInput.EffectiveCatalog effective, String recordKey) {
    List<JsonNode> issues = directMatches(effective.toJson().path("issues"), "targetKey", recordKey);
    assertThat(issues).isNotEmpty();
    List<String> reasonCodes = new ArrayList<>();
    issues.forEach(issue -> reasonCodes.add(issue.path("reasonCode").asText()));
    assertThat(reasonCodes)
        .doesNotContain(
            "RESPONSE_ROOT_IDENTITY_MISMATCH", "ONTOLOGY_REFINEMENT_RESPONSE_SCHEMA_INVALID");
  }

  private static ObjectNode v3LinkRecord(String key, String from, String to, String meaning)
      throws Exception {
    ObjectNode link =
        materialV2Helper(
            "linkRecord",
            new Class<?>[] {String.class, String.class, String.class},
            key,
            from,
            to);
    link.put("name", meaning);
    link.put("meaning", meaning);
    for (JsonNode value : link.path("connections")) {
      ObjectNode connection = (ObjectNode) value;
      connection.put("holderRef", from);
      connection.put("targetRef", to);
      connection.put("holderField", "neutralHolderField");
      connection.put("targetIdentityField", "neutralIdentityField");
    }
    stripV3QuoteFields(link);
    return link;
  }

  private static void stripV3QuoteFields(JsonNode value) {
    if (value instanceof ObjectNode object) {
      object.remove("quote");
      List<JsonNode> children = new ArrayList<>();
      object.elements().forEachRemaining(children::add);
      children.forEach(OntologyFreshCandidateViewTest::stripV3QuoteFields);
    } else if (value instanceof ArrayNode array) {
      array.forEach(OntologyFreshCandidateViewTest::stripV3QuoteFields);
    }
  }

  private static ObjectNode candidateInMenu(ObjectNode task, String key) {
    List<JsonNode> candidates = directMatches(task.path("candidateMenu"), "key", key);
    assertThat(candidates).hasSize(1);
    return (ObjectNode) candidates.get(0);
  }

  private static List<JsonNode> candidateRecordsForTask(JsonNode effective, String taskRef) {
    List<JsonNode> matching = new ArrayList<>();
    for (JsonNode candidate : effective.path("projectionData").path("candidateRecords")) {
      if (taskRef.equals(candidate.path("identity").path("taskRef").asText())) {
        matching.add(candidate.deepCopy());
      }
    }
    return List.copyOf(matching);
  }

  private static JsonNode findObjectWithText(JsonNode value, String field, String expected) {
    if (value instanceof ObjectNode object) {
      if (expected.equals(object.path(field).asText())) return object;
      var children = object.elements();
      while (children.hasNext()) {
        JsonNode found = findObjectWithText(children.next(), field, expected);
        if (found != null) return found;
      }
    } else if (value instanceof ArrayNode array) {
      for (JsonNode child : array) {
        JsonNode found = findObjectWithText(child, field, expected);
        if (found != null) return found;
      }
    }
    return null;
  }

  private static JsonNode findUnitLocation(JsonNode value) {
    if (value instanceof ObjectNode object) {
      if ("ontology-source-unit-location-v1".equals(object.path("schemaVersion").asText())) {
        return object;
      }
      JsonNode location = object.path("location");
      if (location.isObject()
          && location.has("sourceRef")
          && location.has("path")
          && location.has("sha256")
          && location.has("sourceStartOffsetUtf16")
          && location.has("lengthUtf16")) {
        return object;
      }
      var children = object.elements();
      while (children.hasNext()) {
        JsonNode found = findUnitLocation(children.next());
        if (found != null) return found;
      }
    } else if (value instanceof ArrayNode array) {
      for (JsonNode child : array) {
        JsonNode found = findUnitLocation(child);
        if (found != null) return found;
      }
    }
    return null;
  }

  private static String metadataText(JsonNode receipt, JsonNode location, String field) {
    JsonNode value = receipt.has(field) ? receipt.path(field) : location.path(field);
    return value.asText();
  }

  private static int metadataInt(JsonNode receipt, JsonNode location, String field) {
    JsonNode value = receipt.has(field) ? receipt.path(field) : location.path(field);
    return value.asInt(-1);
  }

  private static JsonNode graphEdgeFor(JsonNode edges, JsonNode relation) {
    String key = relationKey(relation);
    for (JsonNode edge : edges) if (key.equals(edge.path("relationKey").asText())) return edge;
    throw new AssertionError("missing projected edge for relation " + key);
  }

  private static List<String> fieldNames(JsonNode value) {
    List<String> names = new ArrayList<>();
    value.fieldNames().forEachRemaining(names::add);
    return List.copyOf(names);
  }

  private static String pointerToken(String value) {
    return value.replace("~", "~0").replace("/", "~1");
  }

  private static ObjectNode localResponseWithTypedLinks() throws Exception {
    ObjectNode response = fixtureObject("localResponseWithIdentityAndProperty", TASK_REF);
    ArrayNode entities = (ArrayNode) response.path("ontology").path("entities");
    ObjectNode second = ((ObjectNode) entities.get(0)).deepCopy();
    second.put("businessName", "Shared inventory record");
    second.put("meaning", "Second address with the same display name.");
    second.put("responsibility", "Second same-name entity responsibility.");
    entities.add(second);
    ObjectNode warehouse = ((ObjectNode) entities.get(0)).deepCopy();
    warehouse.put("businessName", "Warehouse entity");
    warehouse.put("meaning", "A third independently addressed source entity.");
    warehouse.put("responsibility", "Warehouse location responsibility.");
    entities.add(warehouse);
    ((ObjectNode) entities.get(0)).put("businessName", "Shared inventory record");
    ((ObjectNode) entities.get(0)).put("responsibility", "First same-name entity responsibility.");

    ArrayNode relations = (ArrayNode) response.path("ontology").path("relations");
    relations.add(localRelation(0, 2, "Canonical product-to-warehouse"));
    relations.add(localRelation(2, 1, "Canonical warehouse-to-product"));
    ((ObjectNode) response.path("categoryDisposition").path("relations"))
        .put("state", "PROVIDED");
    response.with("ontology")
        .withArray("processes")
        .add(localProcess(TASK_REF, List.of(localRef(0))));
    ((ObjectNode) response.path("categoryDisposition").path("processes"))
        .put("state", "PROVIDED");
    return response;
  }

  private static ObjectNode localDetailResponseWithTypedParent() throws Exception {
    ObjectNode response = localResponseWithTypedLinks();
    ArrayNode entities = (ArrayNode) response.path("ontology").path("entities");
    ObjectNode parent = (ObjectNode) entities.get(0);
    parent
        .put("businessName", "Neutral receipt document")
        .put("meaning", "Neutral parent record for a receipt fixture.")
        .put("responsibility", "Neutral responsibility of the receipt header.");

    ObjectNode detail = (ObjectNode) entities.get(1);
    detail
        .put("businessName", "Neutral receipt detail")
        .put("meaning", "Neutral detail record for a receipt fixture.")
        .put("responsibility", "Neutral responsibility of the receipt detail.")
        .put("role", "DETAIL")
        .put("modelingKind", "BUSINESS_ENTITY");
    setParentEntity(response, 1, TASK_REF, "entities", "/ontology/entities/0");

    ObjectNode warehouse = (ObjectNode) entities.get(2);
    warehouse
        .put("businessName", "Neutral warehouse entity")
        .put("meaning", "Neutral independently addressed warehouse fixture.")
        .put("responsibility", "Neutral warehouse responsibility.");

    ObjectNode commodity = parent.deepCopy();
    commodity
        .put("businessName", "Neutral commodity entity")
        .put("meaning", "Neutral independently addressed commodity fixture.")
        .put("responsibility", "Neutral commodity responsibility.");
    entities.add(commodity);

    ObjectNode sameName = parent.deepCopy();
    sameName
        .put("meaning", "A separate neutral entity with the same display name.")
        .put("responsibility", "Neutral responsibility of a separate same-name entity.");
    entities.add(sameName);

    ArrayNode relations = (ArrayNode) response.path("ontology").path("relations");
    ((ObjectNode) relations.get(0)).put("businessName", "Receipt references warehouse");
    ((ObjectNode) relations.get(1)).put("businessName", "Warehouse supplies receipt detail");
    relations.add(localRelation(1, 3, "Receipt detail references commodity"));

    for (String category : List.of("identities", "properties")) {
      ((ObjectNode) response.path("ontology").path(category).get(0))
          .with("ownerEntityRef")
          .put("path", "/ontology/entities/1");
    }
    return response;
  }

  private static ObjectNode localDetailChainResponse() throws Exception {
    ObjectNode response = localDetailResponseWithTypedParent();
    ArrayNode entities = (ArrayNode) response.path("ontology").path("entities");
    ObjectNode nestedDetail = ((ObjectNode) entities.get(1)).deepCopy();
    nestedDetail
        .put("businessName", "Neutral nested receipt detail")
        .put("meaning", "Neutral child detail within a receipt detail fixture.")
        .put("responsibility", "Neutral responsibility of the nested receipt detail.");
    entities.add(nestedDetail);
    setParentEntity(response, 5, TASK_REF, "entities", "/ontology/entities/1");
    return response;
  }

  private static void setParentEntity(
      ObjectNode response, int childIndex, String taskRef, String category, String path) {
    ObjectNode reference = JSON.createObjectNode();
    reference.put("taskRef", taskRef).put("category", category).put("path", path);
    ObjectNode parent = JSON.createObjectNode().put("state", "RESOLVED").putNull("reason");
    parent.set("ref", reference);
    ((ObjectNode) response.path("ontology").path("entities").get(childIndex))
        .set("parentEntity", parent);
  }

  private static ProjectedLocal projectLocalResponse(ObjectNode response) throws Exception {
    ObjectNode capturedResponse = response.deepCopy();
    String responseFingerprint =
        sha256(CANONICAL.encodeCanonical(capturedResponse).copyToByteArray());
    List<OntologyRecordRef> directory =
        OntologyUsePrerequisites.completeRecordDirectory(
            TASK_REF, OntologyUseKind.LOCAL, capturedResponse);
    OntologyRefinementInput input =
        refinementInput(capturedResponse, responseFingerprint, directory);
    OntologyRefinementInput.EffectiveCatalog effective =
        OntologyRefinementOverlay.apply(input, List.of());
    ObjectNode view = projectWithLocalDetailContent(input, effective);
    return new ProjectedLocal(input, effective, view, responseFingerprint);
  }

  private static ObjectNode projectWithLocalDetailContent(
      OntologyRefinementInput input, OntologyRefinementInput.EffectiveCatalog effective)
      throws Exception {
    Method projection;
    try {
      projection =
          OntologyFreshCandidateView.class.getDeclaredMethod(
              "projectWithLocalDetailContent",
              OntologyRefinementInput.class,
              OntologyRefinementInput.EffectiveCatalog.class);
    } catch (NoSuchMethodException missingProjection) {
      return OntologyFreshCandidateView.project(input, effective);
    }
    projection.setAccessible(true);
    return (ObjectNode) projection.invoke(null, input, effective);
  }

  private static ObjectNode localRelation(int from, int to, String name) {
    ObjectNode relation = JSON.createObjectNode();
    relation.put("nature", "BUSINESS_INTERPRETATION");
    relation.putArray("conditions");
    relation
        .putArray("evidence")
        .addObject()
        .put("sourceRef", "unit-1")
        .put("quote", "neutral frozen body")
        .put("contextBefore", "")
        .put("contextAfter", "");
    relation.putArray("limitations").add("neutral fixture only");
    relation.put("businessName", name);
    relation.put("meaning", "typed local endpoint fixture");
    relation.set("fromEntityRef", localRef(from));
    relation.set("toEntityRef", localRef(to));
    relation.put("relationKind", "REFERENCE");
    relation.set("carrier", knownValue(fieldPath()));
    relation.put("mechanism", "neutral typed local relationship");
    relation.set("optional", unknownValue("optional status is not asserted"));
    ObjectNode cardinality = relation.putObject("cardinality");
    cardinality.set("from", multiplicity());
    cardinality.set("to", multiplicity());
    return relation;
  }

  private static ObjectNode localRef(int entityIndex) {
    return JSON.createObjectNode()
        .put("taskRef", TASK_REF)
        .put("category", "entities")
        .put("path", "/ontology/entities/" + entityIndex);
  }

  private static ObjectNode multiplicity() {
    ObjectNode maximum = JSON.createObjectNode().put("kind", "UNBOUNDED");
    ObjectNode result = JSON.createObjectNode();
    result.set("minimum", knownValue(0));
    result.set("maximum", knownValue(maximum));
    result.put("scope", "neutral fixture scope");
    return result;
  }

  private static ObjectNode fieldPath() {
    ObjectNode context =
        JSON.createObjectNode().put("sourceRef", "unit-1").put("scopeExpression", "neutral scope");
    ObjectNode result = JSON.createObjectNode();
    result.set("context", context);
    result.put("expression", "neutral.field");
    return result;
  }

  private static ObjectNode knownValue(Object value) {
    ObjectNode result = JSON.createObjectNode().put("state", "KNOWN");
    if (value instanceof JsonNode json) result.set("value", json.deepCopy());
    else if (value instanceof Integer integer) result.put("value", integer);
    else result.put("value", String.valueOf(value));
    return result.putNull("reason");
  }

  private static ObjectNode unknownValue(String reason) {
    return JSON.createObjectNode()
        .put("state", "UNKNOWN")
        .putNull("value")
        .put("reason", reason);
  }

  private static ObjectNode localInput(String taskRef) throws Exception {
    Class<?> fixture =
        Class.forName("org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUseContractTest");
    Method method = fixture.getDeclaredMethod("localInput", String.class, Set.class);
    method.setAccessible(true);
    return (ObjectNode) method.invoke(null, taskRef, Set.of("K1"));
  }

  private static ObjectNode fixtureObject(String methodName, String taskRef) throws Exception {
    Class<?> fixture =
        Class.forName("org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUseContractTest");
    Method method = fixture.getDeclaredMethod(methodName, String.class);
    method.setAccessible(true);
    return (ObjectNode) method.invoke(null, taskRef);
  }

  @SuppressWarnings("unchecked")
  private static ObjectNode localProcess(String taskRef, List<ObjectNode> entityRefs)
      throws Exception {
    Class<?> fixture =
        Class.forName("org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUseContractTest");
    Method method = fixture.getDeclaredMethod("localProcess", String.class, List.class);
    method.setAccessible(true);
    return (ObjectNode) method.invoke(null, taskRef, entityRefs);
  }

  private static OntologyRefinementInput refinementInput(
      ObjectNode response, String fingerprint, List<OntologyRecordRef> directory) throws Exception {
    ObjectNode first = fixtureJson("canonical-base.json");
    first.putArray("records");
    ObjectNode sourceMap = JSON.createObjectNode();
    sourceMap.set("sourceBasis", first.path("sourceBasis").deepCopy());
    sourceMap.put("inputOrigin", "CANONICAL_PUBLICATION");
    sourceMap.put("checkpointRef", "ontology-checkpoint/fresh-candidate-view-test");
    sourceMap.putArray("recordKeys").add(TASK_REF);

    ObjectNode outcome = JSON.createObjectNode();
    outcome.put("schemaVersion", "ontology-use-published-outcome-v1");
    outcome.put("fixtureKind", "SYNTHETIC_VERIFIED_TYPED_PROJECTION");
    outcome.put("inputOrigin", "CANONICAL_PUBLICATION");
    outcome.put("taskRef", TASK_REF);
    outcome.put("kind", "LOCAL");
    outcome.put("status", "SUCCEEDED");
    ArrayNode keys = outcome.putArray("recordKeys");
    directory.forEach(reference -> keys.add(reference.toJson()));
    outcome
        .putObject("legacyValidation")
        .put("contractComplete", true)
        .put("validReferences", true)
        .put("admissionState", "WITHHELD");
    outcome.set("payload", response.deepCopy());

    OntologyRefinementInput synthetic =
        OntologyRefinementInput.readCanonicalWire(
            first,
            List.of(outcome),
            sourceMap,
            new OntologyRefinementInput.Scope("fresh-candidate-view-scope", List.of(TASK_REF)),
            new OntologyRefinementInput.Budget("fresh-candidate-view-plan", 1, 1, 0));
    ObjectNode wire = synthetic.toJson();
    ObjectNode record = (ObjectNode) wire.path("records").get(0);
    record.put("responseFingerprint", fingerprint);
    for (JsonNode value : record.path("recordKeys")) {
      ((ObjectNode) value).put("responseFingerprint", fingerprint);
    }
    wire.putArray("rawArtifacts")
        .addObject()
        .put("taskRef", TASK_REF)
        .put("rawBytes", new String(CANONICAL.encodeCanonical(response).copyToByteArray(), StandardCharsets.UTF_8))
        .put("diagnostic", "ACTUAL_MODEL_RESPONSE_CAPTURED");
    return OntologyRefinementInput.reopen(wire);
  }

  private static OntologyRefinementInput inputForOutcomes(List<CanonicalOutcome> outcomes)
      throws Exception {
    return inputForOutcomes(outcomes, null, null);
  }

  private static OntologyRefinementInput inputForOutcomes(
      List<CanonicalOutcome> outcomes, ObjectNode sourceBasis, String sourceKey)
      throws Exception {
    ObjectNode first = fixtureJson("canonical-base.json");
    if (sourceBasis != null) first.set("sourceBasis", sourceBasis.deepCopy());
    if (sourceKey != null) ((ObjectNode) first.path("checkpoint")).put("sourceKey", sourceKey);
    first.putArray("records");
    ObjectNode sourceMap = JSON.createObjectNode();
    sourceMap.set("sourceBasis", first.path("sourceBasis").deepCopy());
    sourceMap.put("inputOrigin", "CANONICAL_PUBLICATION");
    sourceMap.put("checkpointRef", "ontology-checkpoint/fresh-computation-view-test");
    ArrayNode sourceMapRecordKeys = sourceMap.putArray("recordKeys");
    outcomes.forEach(outcome -> sourceMapRecordKeys.add(outcome.taskRef()));

    List<ObjectNode> outcomeRows = new ArrayList<>();
    for (CanonicalOutcome outcome : outcomes) {
      ObjectNode row = JSON.createObjectNode();
      row.put("schemaVersion", "ontology-use-published-outcome-v1");
      row.put("fixtureKind", "SYNTHETIC_VERIFIED_TYPED_PROJECTION");
      row.put("inputOrigin", "CANONICAL_PUBLICATION");
      row.put("taskRef", outcome.taskRef());
      row.put("kind", outcome.kind().name());
      row.put("status", "SUCCEEDED");
      ArrayNode recordKeys = row.putArray("recordKeys");
      outcome.directory().forEach(reference -> recordKeys.add(reference.toJson()));
      row.putObject("legacyValidation")
          .put("contractComplete", true)
          .put("validReferences", true)
          .put("admissionState", "WITHHELD");
      row.set("payload", outcome.payload().deepCopy());
      outcomeRows.add(row);
    }

    List<String> taskRefs = outcomes.stream().map(CanonicalOutcome::taskRef).toList();
    OntologyRefinementInput synthetic =
        OntologyRefinementInput.readCanonicalWire(
            first,
            outcomeRows,
            sourceMap,
            new OntologyRefinementInput.Scope(
                "fresh-computation-view-scope", taskRefs),
            new OntologyRefinementInput.Budget("fresh-computation-view-plan", 1, 1, 0));
    ObjectNode wire = synthetic.toJson();
    for (JsonNode value : wire.path("records")) {
      ObjectNode record = (ObjectNode) value;
      String fingerprint =
          sha256(CANONICAL.encodeCanonical(record.path("payload")).copyToByteArray());
      record.put("responseFingerprint", fingerprint);
      for (JsonNode reference : record.path("recordKeys")) {
        ((ObjectNode) reference).put("responseFingerprint", fingerprint);
      }
    }
    ArrayNode rawArtifacts = wire.putArray("rawArtifacts");
    for (CanonicalOutcome outcome : outcomes) {
      rawArtifacts
          .addObject()
          .put("taskRef", outcome.taskRef())
          .put(
              "rawBytes",
              new String(
                  CANONICAL.encodeCanonical(outcome.payload()).copyToByteArray(),
                  StandardCharsets.UTF_8))
          .put("diagnostic", "ACTUAL_MODEL_RESPONSE_CAPTURED");
    }
    return OntologyRefinementInput.reopen(wire);
  }

  private static OntologyUseResponse parseUseResponse(
      OntologyUseKind kind, String taskRef, ObjectNode input, ObjectNode response) {
    ObjectNode schema = (ObjectNode) OntologySchemaFactory.forUseTask(kind, taskRef, input);
    return OntologyUseResponse.parse(CANONICAL.encodeCanonical(response), schema);
  }

  private static ObjectNode contractFixture(
      String methodName, Class<?>[] parameterTypes, Object... arguments) throws Exception {
    Class<?> fixture =
        Class.forName("org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUseContractTest");
    Method method = fixture.getDeclaredMethod(methodName, parameterTypes);
    method.setAccessible(true);
    return (ObjectNode) method.invoke(null, arguments);
  }

  private record CanonicalOutcome(
      String taskRef,
      OntologyUseKind kind,
      ObjectNode payload,
      List<OntologyRecordRef> directory) {}

  private record CanonicalLocalFixture(
      OntologyRefinementInput input,
      List<ObjectNode> localCandidates,
      String localResponseFingerprint) {}

  private static PreparedFixture preparedFixture(
      OntologyRefinementInput input, ObjectNode targetCandidate, List<ObjectNode> localCandidates)
      throws Exception {
    Class<?> fixture =
        Class.forName("org.sourceanalysis.app.analysis.knowledge.OntologyRefinementMaterialV2Test");
    Method factory = fixture.getDeclaredMethod("fixture");
    factory.setAccessible(true);
    Object material = factory.invoke(null);
    ObjectNode actualInput = (ObjectNode) recordField(material, "actualInput");
    ObjectNode sourceMap = (ObjectNode) recordField(material, "sourceMap");
    ObjectNode task = (ObjectNode) recordField(material, "task");

    ArrayNode menu = (ArrayNode) task.path("candidateMenu");
    ObjectNode product = materialCandidate("fixture-product", "fixture-product", "objects");
    ObjectNode warehouse = materialCandidate("fixture-warehouse", "fixture-warehouse", "objects");
    ObjectNode sourceMetric =
        materialCandidate("fixture-source-metric", "fixture-source-metric", "metrics");
    menu.add(product);
    menu.add(warehouse);
    menu.add(sourceMetric);
    for (ObjectNode candidate : localCandidates) {
      if ("objects".equals(candidate.path("category").asText())) menu.add(candidate.deepCopy());
    }

    ArrayNode recordKinds = (ArrayNode) task.path("recordKinds");
    if (!containsText(recordKinds, "metrics")) recordKinds.add("metrics");
    ObjectNode slot = (ObjectNode) actualInput.path("targetSlots").path(SLOT);
    slot.set("targetRef", targetCandidate.path("sourceFacets").get(0).deepCopy());
    slot.set("facet", targetCandidate.path("record").deepCopy());
    slot.withArray("requestedKinds").add("metrics");
    ObjectNode preparedMapSlots = sourceMap.with("targetSlots");
    preparedMapSlots.set(SLOT, slot.deepCopy());
    return new PreparedFixture(actualInput, sourceMap, task);
  }

  private static void alignTaskScopeWithActualMenus(ObjectNode task) {
    java.util.SortedSet<String> scopedTaskRefs = new java.util.TreeSet<>();
    for (JsonNode candidate : task.path("candidateMenu")) {
      String taskRef = candidate.path("taskRef").asText();
      assertThat(taskRef).as("each actual candidate-menu entry has an owner task").isNotBlank();
      scopedTaskRefs.add(taskRef);
    }
    for (JsonNode source : task.path("sourceMenu")) {
      String taskRef = source.path("sourceTaskRef").asText();
      assertThat(taskRef).as("each actual source-menu entry has an owner task").isNotBlank();
      scopedTaskRefs.add(taskRef);
    }
    assertThat(scopedTaskRefs).isNotEmpty();
    ArrayNode scope = task.putArray("scopeTaskRefs");
    scopedTaskRefs.forEach(scope::add);
  }

  private static ObjectNode materialCandidate(String shortKey, String key, String category) {
    ObjectNode candidate = JSON.createObjectNode();
    candidate.put("shortKey", shortKey);
    candidate.put("taskRef", TASK_REF);
    candidate.put("category", category);
    candidate.put("key", key);
    ObjectNode record = candidate.putObject("record");
    record.put("key", key);
    record.put("kind", category.equals("objects") ? "BUSINESS_ENTITY" : "METRIC");
    record.put("name", key);
    record.put("meaning", "Neutral typed endpoint fixture.");
    candidate.putArray("sourceFacets");
    return candidate;
  }

  private static ObjectNode v2Response(ObjectNode productCandidate, ObjectNode warehouseCandidate)
      throws Exception {
    ObjectNode response = materialV2Helper("validV2Response");
    ObjectNode records = (ObjectNode) response.at("/byTarget/slot-ticket-view/records");
    ArrayNode links = (ArrayNode) records.path("links");
    links.remove(1); // Remove the existing deliberate unknown-endpoint response for this fixture.
    links.set(0, materialLink("owner-edge", "proposed-ticket-document", "proposed-ticket-line",
        "Document owns detail line"));
    links.add(materialLink("product-edge-1", "proposed-ticket-line", "fixture-product",
        "Detail line references product"));
    links.add(materialLink("warehouse-edge", "fixture-warehouse", "proposed-ticket-line",
        "Warehouse supplies detail line"));
    links.add(materialLink("product-edge-2", "proposed-ticket-line", "fixture-product",
        "Parallel detail-line product relation"));
    ObjectNode metric = records.withArray("metrics").addObject();
    metric.put("key", "repeated-operand-metric");
    metric.put("name", "Repeated fixture operand metric");
    metric.put("meaning", "Neutral repeated operand fixture.");
    metric
        .putArray("owners")
        .add(productCandidate.path("key").asText())
        .add(warehouseCandidate.path("key").asText());
    ObjectNode formula = metric.putObject("formula");
    formula.put("expression", "sourceMetric + sourceMetric");
    ArrayNode operands = formula.putArray("operands");
    for (int index = 0; index < 2; index++) {
      operands.addObject()
          .put("key", "fixture-source-metric")
          .put("role", "repeated source operand " + index)
          .putArray("support")
          .addObject()
          .put("sourceKey", "ticket-handler")
          .put("quote", "parentFor");
    }
    formula.putArray("support").addObject().put("sourceKey", "ticket-handler").put("quote", "parentFor");
    ObjectNode unit = metric.putObject("businessUnit");
    unit.put("name", "fixture unit").put("symbol", "u").put("meaning", "Neutral unit.");
    unit.putArray("support").addObject().put("sourceKey", "ticket-handler").put("quote", "parentFor");
    metric.putArray("support").addObject().put("sourceKey", "ticket-handler").put("quote", "parentFor");
    return response;
  }

  private static ObjectNode materialLink(String key, String from, String to, String meaning)
      throws Exception {
    ObjectNode link =
        materialV2Helper(
            "linkRecord",
            new Class<?>[] {String.class, String.class, String.class},
            key,
            from,
            to);
    link.put("meaning", meaning);
    link.put("name", meaning);
    return link;
  }

  private static OntologyRefinementInput.ReadingResult readingResult(
      OntologyRefinementInput.PreparedRead prepared, ObjectNode response) {
    var request = prepared.request();
    ObjectNode result = JSON.createObjectNode();
    result.put("schemaVersion", OntologyRefinementInput.ReadingResult.VERSION);
    result.put("taskKey", request.taskId());
    result.put("kind", request.taskKind());
    ObjectNode requestReceipt = result.putObject("request");
    requestReceipt.put("schemaVersion", "ontology-refinement-request-v1");
    requestReceipt.put("taskId", request.taskId());
    requestReceipt.put("taskKind", request.taskKind());
    requestReceipt.put("systemInstructions", request.systemInstructions());
    requestReceipt.put(
        "inputBase64",
        Base64.getEncoder().encodeToString(request.untrustedInputJson().copyToByteArray()));
    requestReceipt.put(
        "schemaBase64",
        Base64.getEncoder().encodeToString(request.outputJsonSchema().copyToByteArray()));
    requestReceipt.put("maxOutputBytes", request.maxOutputBytes());
    requestReceipt.put("presentedUtf8Bytes", request.presentedUtf8Bytes());
    result.putObject("rawResponse").put("status", "ACTUAL");
    result.set("response", response.deepCopy());
    result.putArray("diagnostics");
    result.putObject("metadata").set("sourceMap", prepared.sourceMap());
    return OntologyRefinementInput.ReadingResult.reopen(result);
  }

  private static OntologyRefinementInput.ReadingResult readingResultWithCanonicalResponse(
      OntologyRefinementInput.PreparedRead prepared, ObjectNode response) {
    ObjectNode result = readingResult(prepared, response).toJson();
    result.set("rawResponse", response.deepCopy());
    result.with("metadata")
        .put("fixture", "neutral canonical response fixture; no provider transport bytes");
    return OntologyRefinementInput.ReadingResult.reopen(result);
  }

  private static void addExistingObject(ObjectNode catalog, String key, String name) {
    ObjectNode object = catalog.withArray("objects").addObject();
    object.put("key", key);
    object.put("name", name);
    object.put("businessName", name);
    object.put("meaning", "Neutral existing graph endpoint.");
    object.put("kind", "BUSINESS_ENTITY");
    object.put("candidateState", "CURRENT");
    object.put("adoptionState", "ADOPTED");
    object.put("formalState", "FORMALLY_ADMITTED");
  }

  private static void assertGraphEdge(
      JsonNode edges, JsonNode relation, String from, String to, String originalLine) {
    String relationKey = relationKey(relation);
    JsonNode edge = null;
    for (JsonNode candidate : edges) {
      if (relationKey.equals(candidate.path("relationKey").asText())) edge = candidate;
    }
    assertThat(edge).isNotNull();
    assertThat(edge.path("from").asText()).isEqualTo(from);
    assertThat(edge.path("to").asText()).isEqualTo(to);
    assertThat(edge.path("lineRef").asText()).isEqualTo(originalLine);
    assertThat(edge.path("originalFrom").asText()).isEqualTo(relation.path("from").asText());
    assertThat(edge.path("originalTo").asText()).isEqualTo(relation.path("to").asText());
  }

  private static String relationKey(JsonNode relation) {
    return relation.path("key").asText();
  }

  private static ObjectNode candidateAt(List<ObjectNode> candidates, String path) {
    return candidates.stream()
        .filter(candidate -> candidate.path("sourceFacets").get(0).path("path").asText().equals(path))
        .findFirst()
        .orElseThrow();
  }

  private static List<JsonNode> directMatches(JsonNode array, String field, String expected) {
    List<JsonNode> matches = new ArrayList<>();
    for (JsonNode value : array) if (expected.equals(value.path(field).asText())) matches.add(value);
    return matches;
  }

  private static List<JsonNode> relationsExceptKey(JsonNode relations, String excludedKey) {
    List<JsonNode> retained = new ArrayList<>();
    for (JsonNode relation : relations) {
      if (!excludedKey.equals(relation.path("key").asText())) retained.add(relation);
    }
    return retained;
  }

  private static List<Integer> parallelEndpointRelationIndexes(ArrayNode links) {
    Map<List<String>, List<Integer>> indexesByEndpoints = new java.util.LinkedHashMap<>();
    for (int index = 0; index < links.size(); index++) {
      JsonNode link = links.get(index);
      indexesByEndpoints
          .computeIfAbsent(
              List.of(link.path("from").asText(), link.path("to").asText()),
              ignored -> new ArrayList<>())
          .add(index);
    }
    List<List<Integer>> parallel =
        indexesByEndpoints.values().stream().filter(indexes -> indexes.size() > 1).toList();
    assertThat(parallel)
        .as("the neutral BUILD response has one pair of parallel typed-endpoint relations")
        .hasSize(1);
    assertThat(parallel.get(0)).hasSize(2);
    return parallel.get(0);
  }

  private static ObjectNode effectiveResponseRelation(
      OntologyRefinementInput.EffectiveCatalog effective,
      String requestTaskId,
      String slotKey,
      String responseLocalKey) {
    ObjectNode catalog = effective.toJson();
    String responseTaskKey = requestTaskId + ":" + slotKey;
    List<JsonNode> origins =
        directMatches(
                catalog.path("metadata").path("responseLocalKeyOrigins"),
                "localKey",
                responseLocalKey)
            .stream()
            .filter(origin -> responseTaskKey.equals(origin.path("taskKey").asText()))
            .filter(origin -> "relations".equals(origin.path("category").asText()))
            .toList();
    assertThat(origins)
        .as(
            "Overlay origin receipt for response-local key %s; effective catalog diagnostics: %s",
            responseLocalKey,
            catalog.toPrettyString())
        .hasSize(1);
    String address = origins.get(0).path("address").asText();
    assertThat(address).isNotBlank();
    List<JsonNode> relations = directMatches(catalog.path("relations"), "key", address);
    assertThat(relations)
        .as(
            "Overlay materializes the response-local address recorded for %s; effective catalog diagnostics: %s",
            responseLocalKey,
            catalog.toPrettyString())
        .hasSize(1);
    ObjectNode relation = (ObjectNode) relations.get(0).deepCopy();
    assertThat(relation.path("targetSlot").asText()).isEqualTo(slotKey);
    return relation;
  }

  private static List<String> directTextValues(JsonNode array, String field) {
    List<String> values = new ArrayList<>();
    for (JsonNode value : array) if (value.path(field).isTextual()) values.add(value.path(field).asText());
    return values;
  }

  private static List<String> arrayTextValues(JsonNode array) {
    List<String> values = new ArrayList<>();
    for (JsonNode value : array) values.add(value.asText());
    return values;
  }

  private static ObjectNode recordField(Object record, String field) throws Exception {
    Method accessor = record.getClass().getDeclaredMethod(field);
    accessor.setAccessible(true);
    return (ObjectNode) accessor.invoke(record);
  }

  private static ObjectNode materialV2Helper(String methodName) throws Exception {
    return materialV2Helper(methodName, new Class<?>[0]);
  }

  private static ObjectNode materialV2Helper(
      String methodName, Class<?>[] parameterTypes, Object... arguments) throws Exception {
    Class<?> test =
        Class.forName("org.sourceanalysis.app.analysis.knowledge.OntologyRefinementMaterialV2Test");
    Method method = test.getDeclaredMethod(methodName, parameterTypes);
    method.setAccessible(true);
    return (ObjectNode) method.invoke(null, arguments);
  }

  private static boolean containsText(ArrayNode values, String expected) {
    for (JsonNode value : values) if (expected.equals(value.asText())) return true;
    return false;
  }

  private static ObjectNode fixtureJson(String name) throws Exception {
    try (InputStream input =
        OntologyFreshCandidateViewTest.class.getResourceAsStream("/refinement-v1/" + name)) {
      if (input == null) throw new IllegalStateException("missing neutral fixture " + name);
      return (ObjectNode) JSON.readTree(input);
    }
  }

  private static String sha256(byte[] bytes) {
    try {
      return HexFormat.of()
          .formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
    } catch (Exception unavailable) {
      throw new IllegalStateException(unavailable);
    }
  }

  private static String canonicalRecordKey(
      String taskRef, String category, String path, String responseFingerprint) {
    ObjectNode identity =
        JSON.createObjectNode()
            .put("sourceKind", "CURRENT_CANONICAL_RECORD_V1")
            .put("taskRef", taskRef)
            .put("category", category)
            .put("path", path)
            .put("responseFingerprint", responseFingerprint);
    return "raw-record-v1-" + sha256(CANONICAL.encodeCanonical(identity).copyToByteArray());
  }

  private record InvalidParentFixture(
      String name, ObjectNode response, List<Integer> childIndexes) {}

  private record ProjectedLocal(
      OntologyRefinementInput input,
      OntologyRefinementInput.EffectiveCatalog effective,
      ObjectNode view,
      String responseFingerprint) {}

  private record PreparedFixture(ObjectNode actualInput, ObjectNode sourceMap, ObjectNode task) {}

  private record NativeReplacementFixture(
      OntologyRefinementInput input,
      ObjectNode inputBefore,
      OntologyRefinementInput.EffectiveCatalog effective,
      ObjectNode effectiveBefore,
      ObjectNode baselineView,
      OntologyRefinementInput.PreparedRead buildPrepared,
      OntologyRefinementInput.ReadingResult buildReading,
      ObjectNode buildRaw,
      ObjectNode targetRelation,
      ObjectNode siblingRelation,
      String targetKey,
      String siblingKey,
      PreparedOntologyUseRequest referencePrepared,
      ObjectNode referenceRaw,
      ObjectNode referenceRawBefore,
      OntologyUsePrerequisites prerequisites,
      UseTaskManifest manifest,
      SelectedSourceBasis sourceBasis,
      VerifiedSourceTextSet sourceTexts,
      String relationPath,
      OntologyRecordRef proposedFromRef,
      OntologyRecordRef proposedToRef,
      String proposedFromKey,
      String proposedToKey,
      ObjectNode acceptanceWire) {}

  private record CanonicalReplacementFixture(
      NativeReplacementFixture nativeFixture,
      OntologyRefinementInput input,
      ObjectNode inputBefore,
      OntologyRefinementInput.EffectiveCatalog effective,
      ObjectNode effectiveBefore,
      ObjectNode baselineView,
      PreparedOntologyUseRequest oldR2Prepared,
      ObjectNode oldR2Raw,
      ObjectNode oldR2RawBefore,
      OntologyUseValidationReport oldR2Report,
      String oldResponseFingerprint,
      OntologyRecordRef targetRef,
      OntologyRecordRef siblingRef,
      String targetPath,
      String siblingPath,
      String targetKey,
      String siblingKey,
      ObjectNode targetBefore,
      ObjectNode siblingBefore,
      ObjectNode nativeRaw,
      ObjectNode nativeRawBefore,
      String nativeRelationPath,
      String nativeSiblingRelationPath,
      String pairKey) {}

  private record SourceCanonicalReplacementFixture(
      OntologyRefinementInput input,
      ObjectNode inputBefore,
      OntologyRefinementInput.EffectiveCatalog effective,
      ObjectNode effectiveBefore,
      ObjectNode baselineView,
      ObjectNode oldR2Raw,
      ObjectNode oldR2RawBefore,
      OntologyUseValidationReport oldR2Report,
      String oldResponseFingerprint,
      OntologyRecordRef targetRef,
      OntologyRecordRef siblingRef,
      String targetPath,
      String siblingPath,
      String targetKey,
      String siblingKey,
      ObjectNode targetBefore,
      ObjectNode siblingBefore,
      PreparedOntologyUseRequest nativePrepared,
      ObjectNode nativeRaw,
      ObjectNode nativeRawBefore,
      UseTaskManifest manifest,
      OntologyUsePrerequisites prerequisites,
      SelectedSourceBasis sourceBasis,
      VerifiedSourceTextSet sourceTexts,
      String comparisonKey,
      String nativeRelationPath,
      String nativeBindingPath,
      OntologyRecordRef proposedFromRef,
      OntologyRecordRef proposedToRef,
      String proposedFromKey,
      String proposedToKey) {}
}
