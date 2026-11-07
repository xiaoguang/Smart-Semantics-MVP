package org.sourceanalysis.app.analysis.interpretation.ontology;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUsePersistenceP09Test.StoredScenario;
import org.sourceanalysis.app.analysis.knowledge.OntologyCatalogConsolidator;
import org.sourceanalysis.app.analysis.knowledge.OntologyCatalogPublisher;
import org.sourceanalysis.app.analysis.knowledge.OntologyCatalogRenderer;
import org.sourceanalysis.app.analysis.knowledge.OntologyPublication;
import org.sourceanalysis.app.analysis.knowledge.OntologyUseCatalogInput;
import org.sourceanalysis.app.analysis.knowledge.OntologyUseCatalogView;
import org.sourceanalysis.app.analysis.knowledge.OntologyUseCheckpoint;
import org.sourceanalysis.app.analysis.knowledge.OntologyUsePublicationContext;
import org.sourceanalysis.app.artifact.AnalysisRunId;
import org.sourceanalysis.app.artifact.CanonicalArtifactPolicyRegistry;
import org.sourceanalysis.app.artifact.CanonicalModuleArtifactStore;
import org.sourceanalysis.app.artifact.OntologyP09StorageFixture;
import org.sourceanalysis.app.artifact.RunStoreBootstrap;
import org.sourceanalysis.app.artifact.RunStoreHandle;
import org.sourceanalysis.app.runtime.ArtifactView;
import org.sourceanalysis.app.runtime.BusinessOutputArtifactKey;
import org.sourceanalysis.app.runtime.OntologyArtifactReader;

/** Finite, direct P10 consumer tests over the actual P09 scripted scenario. */
class OntologyCatalogConsumerP10Test {
  private static final ObjectMapper JSON = new ObjectMapper();
  private static final AnalysisRunId OUTPUT_RUN =
      AnalysisRunId.parse("analysis-run:" + "8".repeat(64));
  private static final String REF_SEPARATOR = "\u001f";

  @TempDir Path temporaryDirectory;

  private int scenarioNumber;

  @Test
  void defaultViewIncludesFirstRoundAndRcbCandidatesButHasNoAcceptedGraphNodes() throws Exception {
    P10Case fixture = fixture();

    JsonNode view = fixture.view().toJson();
    Set<String> expectedRefs = new LinkedHashSet<>();
    expectedRefs.addAll(referenceKeys(fixture.first().publishedOutcomes()));
    expectedRefs.addAll(referenceKeys(fixture.pairOutcomes()));

    assertThat(view.toString())
        .contains("CANDIDATE_UNREVIEWED", "WITHHELD", "P06 fixture CURRENT entity");
    assertThat(referenceKeys(view)).containsAll(expectedRefs);
    assertThat(fixture.markdown()).contains("graph LR").contains("CANDIDATE_UNREVIEWED");
    assertThat(occurrences(fixture.markdown(), "[\"")).isZero();
  }

  @Test
  void oneViewIsDefensiveAndMarkdownHtmlConsumeTheSameCandidateDetail() throws Exception {
    P10Case fixture = fixture();
    OntologyCatalogRenderer renderer = new OntologyCatalogRenderer();

    ObjectNode copy = fixture.view().toJson();
    String original = fixture.view().toJson().toString();
    copy.removeAll();

    assertThat(fixture.view().toJson().toString()).isEqualTo(original);
    assertThat(renderer.markdownUse(fixture.view())).isEqualTo(fixture.markdown());
    assertThat(renderer.htmlUse(fixture.view()))
        .contains("P06 fixture CURRENT entity", "CANDIDATE_UNREVIEWED")
        .doesNotContain("<mapper");
  }

  @Test
  void viewRetainsAllTenBusinessCategoriesAndActualSourceProvenance() throws Exception {
    P10Case fixture = fixture();

    Set<String> categories = categories(fixture.view().toJson());
    assertThat(categories)
        .contains(
            "entities",
            "identities",
            "properties",
            "relations",
            "actions",
            "rules",
            "processes",
            "dimensions",
            "measures",
            "metrics");
    assertThat(fixture.view().toJson().toString())
        .contains("sourceMap", "sourceRefs", "responseFingerprint");
  }

  @Test
  void onlyFirstRoundConcreteEntitiesEnterTheBusinessEntityDirectory() throws Exception {
    P10Case fixture = fixture();

    Set<String> firstEntities =
        referenceKeys(fixture.first().publishedOutcomes()).stream()
            .filter(value -> value.contains(REF_SEPARATOR + "entities" + REF_SEPARATOR))
            .collect(Collectors.toCollection(LinkedHashSet::new));
    Set<String> pairEntities =
        referenceKeys(fixture.pairOutcomes()).stream()
            .filter(value -> value.contains(REF_SEPARATOR + "entities" + REF_SEPARATOR))
            .collect(Collectors.toCollection(LinkedHashSet::new));

    assertThat(firstEntities).isNotEmpty();
    assertThat(pairEntities).isEmpty();
    assertThat(referenceKeys(fixture.view().toJson())).containsAll(firstEntities);
    assertThat(Collections.disjoint(referenceKeys(fixture.view().toJson()), pairEntities)).isTrue();
  }

  @Test
  void sourceSelectionKeepsCurrentSourceAndFixedBusinessOwnersSeparate() throws Exception {
    P10Case fixture = fixture();
    boolean foundSourceSelection = false;
    boolean expectedSameRef = false;
    boolean expectedDifferentRef = false;
    boolean observedSameRef = false;
    boolean observedDifferentRef = false;
    for (Map.Entry<String, ObjectNode> entry : fixture.sourceMaps().entrySet()) {
      UseTaskManifest.Task task = preparedPairTask(fixture, entry.getKey());
      if (!"SOURCE_SELECTION".equals(task.recipe().path("kindVariant").asText())) continue;
      foundSourceSelection = true;

      UseTaskManifest.Task referenceTask = task;
      if (task.kind() == OntologyUseKind.BUSINESS_BINDING) {
        referenceTask =
            fixture.stored().scenario().manifest().task(task.recipe().path("referenceTaskRef").asText());
      }
      Map<String, ExpectedSourceOwners> expectedOwners =
          expectedSourceOwners(fixture, task, referenceTask);

      ObjectNode sourceMap = entry.getValue();
      JsonNode owners = sourceMap.path("useFirstFixedOwners");
      JsonNode firstCatalog = sourceMap.path("useFirstEntityCatalog");
      assertThat(owners).isInstanceOf(ObjectNode.class);
      assertThat(firstCatalog).isInstanceOf(ObjectNode.class);
      assertThat(fieldNames(owners))
          .containsExactlyInAnyOrderElementsOf(expectedOwners.keySet());

      String ownerUse = referenceTask.recipe().path("currentOwnerUseRefs").path(0).asText();
      String selectionKey = referenceTask.recipe().path("selectionKey").asText();
      UseTaskManifest.Task localTask = localTaskForUse(fixture, ownerUse);
      OntologyUsePublishedOutcome localOutcome =
          fixture.first().publishedOutcomes().stream()
              .filter(outcome -> outcome.taskRef().equals(localTask.taskRef()))
              .findFirst()
              .orElseThrow(() -> new AssertionError("P10 source-selection owner outcome is missing"));
      JsonNode observation =
          localOutcome.response().orElseThrow().toJson().path("sourceObservations").path(selectionKey);
      assertThat(observation).isInstanceOf(ObjectNode.class);
      boolean hasActualEvidence = false;
      for (JsonNode evidence : observation.path("evidence")) {
        if (evidence.path("sourceRef").isTextual()
            && !evidence.path("sourceRef").asText().isBlank()
            && evidence.path("quote").isTextual()
            && !evidence.path("quote").asText().isBlank()) {
          hasActualEvidence = true;
        }
      }
      assertThat(hasActualEvidence)
          .as("source-selection observation must retain actual source evidence")
          .isTrue();

      var ownerEntries = ((ObjectNode) owners).fields();
      while (ownerEntries.hasNext()) {
        Map.Entry<String, JsonNode> fixedEntry = ownerEntries.next();
        JsonNode fixed = fixedEntry.getValue();
        assertThat(fieldNames(fixed)).containsExactlyInAnyOrder("CURRENT", "SOURCE");
        JsonNode sourceSlot = fixed.path("SOURCE");
        JsonNode currentSlot = fixed.path("CURRENT");
        assertThat(sourceSlot.path("ownerSlot").asText()).isEqualTo("SOURCE");
        assertThat(currentSlot.path("ownerSlot").asText()).isEqualTo("CURRENT");
        JsonNode sourceRef = sourceSlot.path("recordRef");
        JsonNode currentRef = currentSlot.path("recordRef");
        assertThat(sourceRef.path("category").asText()).isEqualTo("entities");
        assertThat(currentRef.path("category").asText()).isEqualTo("entities");
        ExpectedSourceOwners expected = expectedOwners.get(fixedEntry.getKey());
        assertThat(expected)
            .as("fixed owner key must be derived from the frozen candidate recipe")
            .isNotNull();
        assertThat(currentRef)
            .as("CURRENT must point to the first LOCAL outcome for the frozen owner use")
            .isEqualTo(expected.currentRef());
        assertThat(sourceRef)
            .as("SOURCE must point to the first LOCAL outcome for the frozen candidate use")
            .isEqualTo(expected.sourceRef());
        // CURRENT and SOURCE remain independent schema roles even when the frozen candidate
        // legitimately resolves to the same entity definition as CURRENT.
        boolean expectedSame = expected.currentRef().equals(expected.sourceRef());
        boolean observedSame = currentRef.equals(sourceRef);
        assertThat(observedSame)
            .as("role-slot ownership must follow the frozen candidate, including same-ref cases")
            .isEqualTo(expectedSame);
        if (expectedSame) expectedSameRef = true;
        else expectedDifferentRef = true;
        if (observedSame) observedSameRef = true;
        else observedDifferentRef = true;
        assertThat(referenceKeys(firstCatalog))
            .contains(referenceKey(sourceRef), referenceKey(currentRef));
      }
    }
    assertThat(foundSourceSelection).isTrue();
    assertThat(observedSameRef)
        .as("same-ref coverage must be retained when supplied by the frozen candidates")
        .isEqualTo(expectedSameRef);
    assertThat(observedDifferentRef)
        .as("differing-ref coverage must be retained when supplied by the frozen candidates")
        .isEqualTo(expectedDifferentRef);
  }

  @Test
  void programMetricsKeepIndependentProgramIdsAndAnalysisProposalNature() throws Exception {
    P10Case fixture = fixture();
    List<JsonNode> validatedMetrics = validatedMetricCandidates(fixture);
    JsonNode catalogMetrics = fixture.view().toJson().path("programMetrics");
    assertThat(catalogMetrics.isArray()).isTrue();
    assertThat(catalogMetrics).hasSize(validatedMetrics.size());
    List<String> programIds = textValues(fixture.view().toJson(), "programId");

    if (validatedMetrics.isEmpty()) {
      assertThat(programIds)
          .as(
              "P10 positive program-metric coverage is uncovered: the frozen neutral P09 scenario "
                  + "has no validation.derivedOntology.metrics candidate")
          .isEmpty();
      return;
    }
    assertThat(programIds).isNotEmpty().allMatch(value -> value.startsWith("program-metric-"));
    assertThat(fixture.view().toJson().toString()).contains("ANALYSIS_PROPOSAL");
    for (JsonNode metric : catalogMetrics) {
      JsonNode source = metric.path("source");
      assertThat(source.path("taskRef").asText()).isNotBlank();
      assertThat(source.path("validationPointer").asText())
          .startsWith("/derivedOntology/metrics/");
      JsonNode validated =
          fixture.pairOutcomes().stream()
              .filter(outcome -> outcome.taskRef().equals(source.path("taskRef").asText()))
              .map(outcome -> outcome.validation().at(source.path("validationPointer").asText()))
              .filter(JsonNode::isObject)
              .findFirst()
              .orElseThrow(() -> new AssertionError("program metric is not backed by validation"));
      assertThat(metric.path("comparisonRef")).isEqualTo(validated.path("comparisonRef"));
      assertThat(metric.path("ownerRefs")).isEqualTo(validated.path("ownerRefs"));
      assertThat(metric.path("measureRefs")).isEqualTo(validated.path("measureRefs"));
      assertThat(metric.path("operator")).isEqualTo(validated.path("operator"));
      assertThat(metric.path("boundaries")).isEqualTo(validated.path("boundaries"));
      assertThat(referenceKeys(fixture.view().toJson()))
          .doesNotContain(metric.path("programId").asText());
    }
  }

  @Test
  void sameNameDefinitionPairsAreAProgramCandidateNotAnAutomaticMerge() throws Exception {
    P10Case fixture = fixture();

    List<JsonNode> definitionPairs = new ArrayList<>();
    fixture.sourceMaps().values().forEach(map -> collectObjects(map.path("useFirstDefinitionPairs"), definitionPairs));

    assertThat(definitionPairs).isNotEmpty();
    assertThat(definitionPairs)
        .allSatisfy(
            pair -> {
              assertThat(pair.path("leftDefinition").isObject()).isTrue();
              assertThat(pair.path("rightDefinition").isObject()).isTrue();
              assertThat(pair.path("candidateBasis").asText())
                  .isEqualTo("EXACT_NAME_LITERAL_NOT_PROOF");
              assertThat(pair.path("leftBusinessName").asText()).isNotBlank();
              assertThat(pair.path("rightBusinessName").asText()).isNotBlank();
            });
    assertThat(fixture.view().toJson().toString()).doesNotContain("AUTO_MERGED_BY_NAME");
  }

  @Test
  void reviewRejectsCatalogScopeAndActualRcbResponseSetDrift() throws Exception {
    P10Case fixture = fixture();
    for (String drift : List.of("catalogSha256", "scopeSha256")) {
      ObjectNode review = reviewedAdmission(fixture);
      review.put(drift, "0".repeat(64));
      assertThatThrownBy(() -> fixture.view(review))
          .as("%s drift must be rejected", drift)
          .isInstanceOf(RuntimeException.class);
    }

    ObjectNode responseDrift = reviewedAdmission(fixture);
    responseDrift.with("decision").put("responseSetSha256", "0".repeat(64));
    assertThatThrownBy(() -> fixture.view(responseDrift))
        .isInstanceOf(RuntimeException.class);
  }

  @Test
  void reviewBasisIsClosedAndCannotUseUnknownRefsOrExternallyFilledAdmissionSets() throws Exception {
    P10Case fixture = fixture();

    ObjectNode extra = reviewedAdmission(fixture);
    extra.with("decision").with("reviewBasis").put("unexpected", true);
    assertThatThrownBy(() -> fixture.view(extra)).isInstanceOf(RuntimeException.class);

    ObjectNode unknown = reviewedAdmission(fixture);
    ObjectNode recordDecision = unknown.with("decision").with("reviewBasis").withArray("recordDecisions").addObject();
    recordDecision.putObject("ref").put("taskRef", "unknown").put("category", "entities").put("path", "/ontology/entities/0");
    recordDecision.put("decision", "ACCEPT");
    assertThatThrownBy(() -> fixture.view(unknown)).isInstanceOf(RuntimeException.class);

    ObjectNode forgedAdmission = reviewedAdmission(fixture);
    forgedAdmission.with("decision").withArray("admittedRecordRefs").addObject().put("taskRef", "unknown");
    assertThatThrownBy(() -> fixture.view(forgedAdmission)).isInstanceOf(RuntimeException.class);
  }

  @Test
  void acceptedSetIsDerivedFromReviewAndDoesNotTreatUnreviewedCandidatesAsAccepted() throws Exception {
    P10Case fixture = fixture();
    ObjectNode review = reviewedAdmission(fixture);
    ObjectNode basis = review.with("decision").with("reviewBasis");
    OntologyUsePublishedOutcome firstSuccessful =
        fixture.first().publishedOutcomes().stream()
            .filter(value -> value.status() == OntologyUseJobOutcome.Status.SUCCEEDED)
            .findFirst()
            .orElseThrow(() -> new AssertionError("P10 fixture has no successful first-round output"));
    assertThat(firstSuccessful.response()).isPresent();
    for (JsonNode reference : firstSuccessful.validation().path("validReferenceCatalog")) {
      basis.withArray("recordDecisions").addObject().set("ref", reference.deepCopy());
    }
    for (JsonNode decision : basis.withArray("recordDecisions")) {
      ((ObjectNode) decision).put("decision", "NOT_REVIEWED");
    }

    JsonNode reviewed = fixture.view(review).toJson();
    assertThat(reviewed.toString()).contains("SOURCE_REVIEWED");
    assertThat(reviewed.toString()).doesNotContain("ACCEPTED");
  }

  @Test
  void acceptingActualLocalEntityUsesAClosedSortedAdmissionAndNonEmptyAcceptedGraph() throws Exception {
    P10Case fixture = fixture();
    ObjectNode review = reviewedAdmission(fixture);
    acceptActualRecords(fixture, review);

    JsonNode view = fixture.view(review).toJson();
    JsonNode acceptedRefs = view.path("acceptedRecordRefs");
    assertThat(acceptedRefs.isArray()).isTrue();
    assertThat(acceptedRefs).isNotEmpty();
    assertThat(acceptedRefs.toString()).contains("entities");
    assertThat(view.toString()).contains("acceptedGraph", "entities", "ACCEPTED");
    assertThat(sortedReferenceJson(acceptedRefs)).isEqualTo(referenceJson(acceptedRefs));
    assertThat(review.path("decision").path("admittedRecordRefs")).isEmpty();
  }

  @Test
  void actualSameNameCorrespondenceNeedsAcceptedUnconditionalSameAndKeepsConditionalAndConflictVisible()
      throws Exception {
    P10Case unconditional =
        fixture(
            (response, prepared) ->
                setTypeCorrespondence(response, prepared, "SAME_BUSINESS_TYPE", false));
    ObjectNode unconditionalReview = reviewedAdmission(unconditional);
    acceptActualRecords(unconditional, unconditionalReview);
    JsonNode unconditionalView = unconditional.view(unconditionalReview).toJson();

    assertThat(unconditionalView.toString())
        .contains("EXACT_NAME_LITERAL_NOT_PROOF", "leftDefinition", "rightDefinition", "SAME_BUSINESS_TYPE");
    assertThat(unconditionalView.toString()).contains("acceptedRecordRefs", "entities");

    P10Case conditional =
        fixture(
            (response, prepared) ->
                setTypeCorrespondence(response, prepared, "SAME_BUSINESS_TYPE", true));
    ObjectNode conditionalReview = reviewedAdmission(conditional);
    acceptActualRecords(conditional, conditionalReview);
    JsonNode conditionalView = conditional.view(conditionalReview).toJson();
    assertThat(conditionalView.toString()).contains("SAME_BUSINESS_TYPE", "conditions");
    assertThat(conditionalView.toString()).contains("conditional");

    Map<String, Integer> actualPairCounts = actualDefinitionPairCounts(unconditional);
    if (actualPairCounts.values().stream().noneMatch(count -> count > 1)) {
      assertThat(actualPairCounts.values())
          .as(
              "P10 contradiction coverage gap: no same unordered definition pair occurs in "
                  + "more than one actual R response")
          .noneMatch(count -> count > 1);
      return;
    }
    P10Case contradictory = fixture(contradictoryTypeCorrespondences(actualPairCounts));
    ObjectNode contradictoryReview = reviewedAdmission(contradictory);
    acceptActualRecords(contradictory, contradictoryReview);
    JsonNode contradictoryView = contradictory.view(contradictoryReview).toJson();
    assertThat(contradictoryView.toString()).contains("SAME_BUSINESS_TYPE", "DIFFERENT_BUSINESS_TYPE");
  }

  @Test
  void finiteP10RepresentativeResolutionIsolatesTransitiveConflictAndKeepsIndependentSame()
      throws Exception {
    P10Case fixture = fixture();
    ActualTypeCorrespondence actualPair = actualSourceMapTypeCorrespondence(fixture);
    Map<String, JsonNode> actualDefinitions = actualCurrentEntityRefs(fixture);
    assertThat(actualDefinitions)
        .as("the frozen P10 source must expose concrete original definitions")
        .hasSizeGreaterThanOrEqualTo(5);

    JsonNode a = actualPair.leftDefinition();
    JsonNode b = actualPair.rightDefinition();
    assertThat(referenceKey(a)).isNotEqualTo(referenceKey(b));
    assertThat(actualDefinitions).containsKeys(referenceKey(a), referenceKey(b));
    List<JsonNode> remaining =
        actualDefinitions.values().stream()
            .filter(value -> !referenceKey(value).equals(referenceKey(a)))
            .filter(value -> !referenceKey(value).equals(referenceKey(b)))
            .limit(3)
            .toList();
    assertThat(remaining)
        .as("A/B must have three additional actual accepted definitions for C/D/E")
        .hasSize(3);
    JsonNode c = remaining.get(0);
    JsonNode d = remaining.get(1);
    JsonNode e = remaining.get(2);

    // The actual neutral P10 records intentionally share one business label. The seam must use
    // the complete task/category/path identity, never that label or a source table name.
    assertThat(List.of(a, b, c, d, e).stream()
            .map(value -> actualEntity(fixture, value).path("businessName").asText())
            .distinct()
            .toList())
        .containsExactly("P06 fixture CURRENT entity");

    Object overlay = newPrivateP10Overlay();
    Set<Object> accepted = overlaySet(overlay, "acceptedRawRefs");
    Object aRef = newPrivateP10Ref(a);
    Object bRef = newPrivateP10Ref(b);
    Object cRef = newPrivateP10Ref(c);
    Object dRef = newPrivateP10Ref(d);
    Object eRef = newPrivateP10Ref(e);
    accepted.addAll(List.of(aRef, bRef, cRef, dRef, eRef));

    // D1 is the real response ref bound by the frozen source map. D2-D5 are explicit neutral
    // rendered-overlay refs used only because the finite P09 selection has no three-pair input.
    ObjectNode sameAbRef = actualPair.responseRef().deepCopy();
    ObjectNode sameBcRef = siblingTypeCorrespondenceRef(actualPair.responseRef(), "D2");
    ObjectNode differentAcRef = siblingTypeCorrespondenceRef(actualPair.responseRef(), "D3");
    ObjectNode sameDeRef = siblingTypeCorrespondenceRef(actualPair.responseRef(), "D4");
    ObjectNode conditionalAcRef = siblingTypeCorrespondenceRef(actualPair.responseRef(), "D5");

    List<ObjectNode> correspondences = overlayCorrespondences(overlay);
    correspondences.add(overlayCorrespondence(sameAbRef, a, b, "UNCONDITIONAL_SAME_ACCEPTED"));
    correspondences.add(overlayCorrespondence(sameBcRef, b, c, "UNCONDITIONAL_SAME_ACCEPTED"));
    correspondences.add(overlayCorrespondence(differentAcRef, a, c, "DIFFERENT_RETAINED"));
    correspondences.add(overlayCorrespondence(sameDeRef, d, e, "UNCONDITIONAL_SAME_ACCEPTED"));
    correspondences.add(overlayCorrespondence(conditionalAcRef, a, c, "CONDITIONAL_SAME_RETAINED"));

    invokeResolveRepresentatives(overlay);

    Map<Object, Object> representatives = overlayMap(overlay, "representatives");
    assertThat(representatives.keySet())
        .as("every accepted original definition must remain represented")
        .containsExactlyInAnyOrder(aRef, bRef, cRef, dRef, eRef);
    assertThat(representatives.get(aRef)).isNotEqualTo(representatives.get(bRef));
    assertThat(representatives.get(bRef)).isNotEqualTo(representatives.get(cRef));
    assertThat(representatives.get(aRef)).isNotEqualTo(representatives.get(cRef));
    assertThat(representatives.get(dRef)).isEqualTo(representatives.get(eRef));

    Set<Object> quarantined = overlaySet(overlay, "quarantined");
    assertThat(quarantined)
        .as("only the unconditional SAME edges participating in the transitive conflict isolate")
        .contains(newPrivateP10Ref(sameAbRef), newPrivateP10Ref(sameBcRef))
        .doesNotContain(
            newPrivateP10Ref(differentAcRef),
            newPrivateP10Ref(sameDeRef),
            newPrivateP10Ref(conditionalAcRef));

    // Preserve the old direct-pair conflict rendering shape: D1 remains an unconditional SAME
    // row while its exact source-map-bound ref is quarantined. Graph filtering must use that ref
    // state without dropping either concrete endpoint.
    correspondences.stream()
        .filter(value -> sameAbRef.equals(value.path("ref")))
        .findFirst()
        .orElseThrow(() -> new AssertionError("actual source-map-bound correspondence is missing"))
        .put("state", "UNCONDITIONAL_SAME_ACCEPTED");
    assertThat(
            correspondences.stream()
                .filter(value -> sameAbRef.equals(value.path("ref")))
                .findFirst()
                .orElseThrow()
                .path("state")
                .asText())
        .isEqualTo("UNCONDITIONAL_SAME_ACCEPTED");
    assertThat(quarantined).contains(newPrivateP10Ref(sameAbRef));

    ObjectNode graph = JSON.createObjectNode();
    invokeGraph(
        graph,
        newPrivateP10CatalogInputs(fixture),
        overlay,
        Set.of("entities"));

    assertThat(referenceKeys(graph.path("nodes")))
        .as("graph filtering retains every accepted concrete original")
        .containsExactlyInAnyOrder(
            referenceKey(a), referenceKey(b), referenceKey(c), referenceKey(d), referenceKey(e));
    List<JsonNode> sameEdges = new ArrayList<>();
    graph.path("edges")
        .forEach(
            edge -> {
              if ("SAME_BUSINESS_TYPE".equals(edge.path("kind").asText())) sameEdges.add(edge);
            });
    assertThat(sameEdges)
        .as("the quarantined actual D1 pair is skipped while independent D/E remains visible")
        .hasSize(1);
    assertThat(
            Set.of(
                referenceKey(sameEdges.get(0).path("from")),
                referenceKey(sameEdges.get(0).path("to"))))
        .containsExactlyInAnyOrder(referenceKey(d), referenceKey(e));
  }

  @Test
  void actualNonEntityReplacementAndWithdrawalUseP06WireAndKeepIndependentCandidatesVisible()
      throws Exception {
    for (String action : List.of("REPLACE_RECORD", "WITHDRAW_RECORD")) {
      P10Case fixture = fixture((response, prepared) -> setNonEntityCorrection(response, prepared, action));
      ArrayNode proposals = (ArrayNode) fixture.publication().catalog().path("proposalRefs");
      JsonNode proposal = correctionProposal(proposals);
      assertThat(proposal.path("path").asText()).matches("/(comparisons|linkResults)/.+/correctionRequests/[0-9]+");

      ObjectNode review = reviewedAdmission(fixture);
      addRevisionDecision(fixture, review, "ACCEPT");
      JsonNode view = fixture.view(review).toJson();
      assertThat(view.toString()).contains(action, "correctionRequests");
      if ("REPLACE_RECORD".equals(action)) {
        assertThat(view.toString()).contains("derivedContributionId");
      } else {
        assertThat(view.toString()).contains("WITHDRAW_RECORD");
      }
      assertThat(view.toString()).contains("CANDIDATE_UNREVIEWED");
    }
  }

  @Test
  void acceptedNonEntityReplacementWithNonEmptyUndeclaredQuoteIsQuarantined() throws Exception {
    P10Case fixture =
        fixture(
            (response, prepared) -> {
              OntologyUseKind kind = prepared.packet().task().kind();
              if (kind != OntologyUseKind.REFERENCE
                  && kind != OntologyUseKind.BUSINESS_BINDING) return;
              setNonEntityCorrection(response, prepared, "REPLACE_RECORD");
              requireCorrectionEvidence(
                  response,
                  OntologyUseP06Fixture.firstSourceRef(prepared),
                  "P06 quote is nonempty but absent from the declared frozen source");
            });
    JsonNode proposal = correctionProposal((ArrayNode) fixture.publication().catalog().path("proposalRefs"));
    JsonNode target = actualProposalResponse(fixture, proposal)
        .at(proposal.path("path").asText())
        .path("targetPriorRef");
    ObjectNode review = reviewedAdmission(fixture);
    addRevisionDecision(fixture, review, "ACCEPT");

    JsonNode view = fixture.view(review).toJson();
    assertThat(effectiveStates(view, target)).contains("QUARANTINED");
    assertThat(view.toString())
        .contains("correctionRequests", "QUARANTINED")
        .doesNotContain("derivedContributionId");
  }

  @Test
  void acceptedNonEntityReplacementWithActualQuoteFromAnotherTaskIsQuarantined() throws Exception {
    Map<String, SourceEvidence> localEvidenceByTask = new LinkedHashMap<>();
    P10Case fixture =
        fixture(
            (response, prepared) -> {
              OntologyUseKind kind = prepared.packet().task().kind();
              if (kind == OntologyUseKind.LOCAL) {
                localEvidenceByTask.putIfAbsent(
                    prepared.packet().task().taskRef(),
                    new SourceEvidence(
                        OntologyUseP06Fixture.firstSourceRef(prepared),
                        OntologyUseP06Fixture.firstSourceBody(prepared)));
                return;
              }
              if (kind != OntologyUseKind.REFERENCE
                  && kind != OntologyUseKind.BUSINESS_BINDING) return;
              setNonEntityCorrection(response, prepared, "REPLACE_RECORD");
              SourceEvidence evidence =
                  localEvidenceByTask.values().stream()
                      .filter(value -> !declaredSourceContains(prepared, value.quote()))
                      .findFirst()
                      .orElseThrow(
                          () ->
                              new AssertionError(
                                  "P10 fixture has no earlier local body outside the R source set"));
              requireCorrectionEvidence(
                  response, OntologyUseP06Fixture.firstSourceRef(prepared), evidence.quote());
            });
    JsonNode proposal = correctionProposal((ArrayNode) fixture.publication().catalog().path("proposalRefs"));
    JsonNode target = actualProposalResponse(fixture, proposal)
        .at(proposal.path("path").asText())
        .path("targetPriorRef");
    ObjectNode review = reviewedAdmission(fixture);
    addRevisionDecision(fixture, review, "ACCEPT");

    JsonNode view = fixture.view(review).toJson();
    assertThat(effectiveStates(view, target)).contains("QUARANTINED");
    assertThat(view.toString())
        .contains("correctionRequests", "QUARANTINED")
        .doesNotContain("derivedContributionId");
  }

  @Test
  void acceptedRevisionUsesActualIncomingPointerAndQuarantinesOnlyItsDependent() throws Exception {
    P10Case fixture = fixture(OntologyCatalogConsumerP10Test::addActualInboundReference);
    JsonNode proposal = correctionProposal((ArrayNode) fixture.publication().catalog().path("proposalRefs"));
    ObjectNode review = reviewedAdmission(fixture);
    ObjectNode incoming = actualIncomingAction(fixture, proposal);
    JsonNode sibling = independentSiblingReference(fixture, incoming.path("dependentRef"));
    addRevisionDecision(fixture, review, "ACCEPT", List.of(incoming));

    JsonNode view = fixture.view(review).toJson();
    assertThat(view.toString()).contains("incomingActions", "fieldPointer", "QUARANTINE");
    assertThat(effectiveStates(view, incoming.path("dependentRef"))).contains("QUARANTINED");
    assertThat(effectiveStates(view, sibling)).doesNotContain("QUARANTINED");
  }

  @Test
  void proposalRefsRetainActualNestedComparisonOrLinkResultPointers() throws Exception {
    P10Case fixture = fixture();
    ArrayNode proposals = (ArrayNode) fixture.publication().catalog().path("proposalRefs");
    List<JsonNode> correctionProposals = correctionProposals(proposals);

    assertThat(correctionProposals).isNotEmpty();
    assertThat(correctionProposals)
        .anySatisfy(
            proposal -> assertThat(proposal.path("path").asText()).startsWith("/comparisons/"));
    assertThat(correctionProposals)
        .anySatisfy(
            proposal -> assertThat(proposal.path("path").asText()).startsWith("/linkResults/"));
    for (JsonNode proposal : correctionProposals) {
      assertThat(fieldNames(proposal)).containsExactlyInAnyOrder("taskRef", "kind", "path", "applicationState");
      assertThat(proposal.path("kind").asText()).isNotEqualTo("correctionRequests");
      assertThat(proposal.path("path").asText())
          .matches("/(comparisons|linkResults)/.+/correctionRequests/[0-9]+");
    }
  }

  @Test
  void rejectedRevisionPreservesTheOriginalProposalAndHasNoDerivedResponseRef() throws Exception {
    P10Case fixture = fixture();
    ObjectNode review = reviewedAdmission(fixture);
    addRevisionDecision(fixture, review, "REJECT");

    JsonNode view = fixture.view(review).toJson();
    assertThat(view.toString()).contains("proposalRefs", "correctionRequests");
    assertThat(view.toString()).doesNotContain("derivedContributionId");
  }

  @Test
  void reportOnlyRevisionCannotRewriteAnEntityOrCreateAnAdmittedRecord() throws Exception {
    P10Case fixture = fixture();
    ObjectNode review = reviewedAdmission(fixture);
    addRevisionDecision(fixture, review, "ACCEPT");

    JsonNode view = fixture.view(review).toJson();
    assertThat(view.toString()).contains("REPORT_ONLY", "correctionRequests");
    assertThat(view.toString()).doesNotContain("derivedContributionId", "REPLACED_RECORD");
  }

  @Test
  void invalidPriorCRecordIsReportOnlyWithoutDroppingRawDiagnosticsOrGoodRecords()
      throws Exception {
    AtomicReference<JsonNode> invalidPriorRef = new AtomicReference<>();
    P10Case fixture =
        fixtureWithoutView(
            (response, prepared) -> {
              invalidateOneComputationLeaf(response, prepared, invalidPriorRef);
              if (prepared.packet().task().kind() == OntologyUseKind.BUSINESS_BINDING
                  && invalidPriorRef.get() == null) {
                invalidPriorRef.set(firstComputationPrerequisiteRef(prepared));
              }
              addInvalidPriorReportOnlyCorrection(response, prepared, invalidPriorRef.get());
            });

    JsonNode invalidRef = invalidPriorRef.get();
    assertThat(invalidRef).as("the actual C response must expose one invalid formal leaf").isNotNull();
    OntologyUsePublishedOutcome invalidComputation =
        allOutcomes(fixture).stream()
            .filter(outcome -> outcome.taskRef().equals(invalidRef.path("taskRef").asText()))
            .findFirst()
            .orElseThrow(() -> new AssertionError("invalid C outcome was not retained"));
    assertThat(invalidComputation.validation().path("isolatedRecords")).contains(invalidRef);
    assertThat(invalidComputation.validation().path("validReferenceCatalog"))
        .doesNotContain(invalidRef);

    ArrayNode proposals = (ArrayNode) fixture.publication().catalog().path("proposalRefs");
    JsonNode correction =
        proposals.valueStream()
            .filter(
                proposal ->
                    proposal.path("path").asText().contains("/correctionRequests/")
                        &&
                    actualProposalResponse(fixture, proposal)
                        .at(proposal.path("path").asText())
                        .path("targetPriorRef")
                        .equals(invalidRef))
            .findFirst()
            .orElseThrow(
                () -> new AssertionError("P10 fixture has no proposal for the invalid prior C leaf"));
    JsonNode rawCorrection =
        actualProposalResponse(fixture, correction).at(correction.path("path").asText());
    assertThat(rawCorrection.path("suggestedAction").asText()).isEqualTo("REPORT_ONLY");
    assertThat(rawCorrection.path("targetPriorRef")).isEqualTo(invalidRef);
    assertThat(fixture.publication().catalog().path("candidateRecords")).isNotEmpty();

    assertThatCode(() -> fixture.view(fixture.publication().admission()))
        .as("an invalid prior target must isolate one proposal, not invalidate the whole view")
        .doesNotThrowAnyException();
  }

  @Test
  void reviewedPublisherUsesASeparateImmutableV2PublicationAndKeepsDefaultP09Withheld() throws Exception {
    P10Case fixture = fixture();
    ObjectNode review = reviewedAdmission(fixture);
    OntologyUseCatalogInput input = inputWithRun(fixture, AnalysisRunId.parse("analysis-run:" + "b".repeat(64)));

    OntologyPublication reviewed;
    try (RunStoreHandle handle = RunStoreBootstrap.open(fixture.stored().storeRoot())) {
      CanonicalArtifactPolicyRegistry policies = OntologyP09StorageFixture.policies();
      CanonicalModuleArtifactStore modules = OntologyP09StorageFixture.moduleStore(handle, policies);
      var steps = OntologyP09StorageFixture.stepStore(handle, policies);
      reviewed = new OntologyCatalogPublisher(modules, steps, modules, fixture.stored().controls())
          .publishUses(input, review);
    }

    assertThat(fixture.publication().admission().path("decision").path("state").asText())
        .isEqualTo("WITHHELD");
    assertThat(reviewed.admission().path("decision").path("state").asText())
        .isEqualTo("SOURCE_REVIEWED");
    assertThat(reviewed.checkpoint()).isNotEqualTo(fixture.publication().checkpoint());
  }

  @Test
  void freshV2ArtifactReaderReopensOneViewAndRendersItWithoutASecondConsumerGuess() throws Exception {
    P10Case fixture = fixture();
    ArtifactView rawCatalog;
    ArtifactView markdown;
    ArtifactView html;
    try (RunStoreHandle handle = RunStoreBootstrap.open(fixture.stored().storeRoot())) {
      CanonicalArtifactPolicyRegistry policies = OntologyP09StorageFixture.policies();
      CanonicalModuleArtifactStore modules = OntologyP09StorageFixture.moduleStore(handle, policies);
      var steps = OntologyP09StorageFixture.stepStore(handle, policies);
      OntologyArtifactReader reader = new OntologyArtifactReader(modules, steps);
      AnalysisRunId run = fixture.publication().checkpoint().address().runId();
      rawCatalog = reader.read(run, fixture.publication().checkpoint(), BusinessOutputArtifactKey.ONTOLOGY_CATALOG, 16 * 1024 * 1024);
      markdown = reader.read(run, fixture.publication().checkpoint(), BusinessOutputArtifactKey.ONTOLOGY_VIEW_MARKDOWN, 16 * 1024 * 1024);
      html = reader.read(run, fixture.publication().checkpoint(), BusinessOutputArtifactKey.ONTOLOGY_VIEW_HTML, 16 * 1024 * 1024);
    }

    JsonNode raw = JSON.readTree(rawCatalog.contentUtf8());
    assertThat(raw.path("schemaVersion").asText()).isEqualTo("ontology-use-catalog-v1");
    assertThat(raw.path("artifactType").asText()).isEqualTo("REPOSITORY_KNOWLEDGE_ONTOLOGY_CATALOG");
    assertThat(raw.path("candidateRecords")).isEqualTo(fixture.publication().catalog().path("candidateRecords"));
    assertThat(rawCatalog.schemaVersion()).isEqualTo("ontology-use-catalog-v1");
    assertThat(rawCatalog.mediaType()).isEqualTo("application/json");
    assertThat(rawCatalog.immutableReference()).isNotNull();
    assertThat(rawCatalog.contentUtf8()).doesNotContain("P06 fixture CURRENT entity");
    assertThat(markdown.schemaVersion()).isEqualTo("ontology-view-markdown-v1");
    assertThat(html.schemaVersion()).isEqualTo("ontology-view-html-v1");
    assertThat(markdown.contentUtf8()).contains("P06 fixture CURRENT entity", "CANDIDATE_UNREVIEWED");
    assertThat(html.contentUtf8()).contains("P06 fixture CURRENT entity", "CANDIDATE_UNREVIEWED");
    assertThat(markdown.contentUtf8()).doesNotContain("preparedSnapshot", "taskPrerequisites");
    assertThat(html.contentUtf8()).doesNotContain("preparedSnapshot", "taskPrerequisites");
  }

  @Test
  void sameTypedManifestAndStrictReopenedManifestProduceIdenticalViews() throws Exception {
    P10Case fixture = fixtureWithoutView(null);
    UseTaskManifest manifest = fixture.first().manifest();
    UseTaskManifest reopened = UseTaskManifest.reopen(manifest.canonicalJson());

    assertThat(reopened).isNotSameAs(manifest);
    assertThat(reopened.toJson()).isEqualTo(manifest.toJson());

    OntologyCatalogConsolidator consolidator = new OntologyCatalogConsolidator();
    OntologyUseCatalogView sameInstanceView =
        consolidator.consolidateUses(
            fixture.first(),
            manifest,
            fixture.pairOutcomes(),
            fixture.publication().catalog(),
            fixture.publication().admission());
    OntologyUseCatalogView reopenedView =
        consolidator.consolidateUses(
            fixture.first(),
            reopened,
            fixture.pairOutcomes(),
            fixture.publication().catalog(),
            fixture.publication().admission());

    assertThat(reopenedView.toJson()).isEqualTo(sameInstanceView.toJson());
  }

  @Test
  void validManifestWithChangedMaterialFingerprintIsRejected() throws Exception {
    P10Case fixture = fixtureWithoutView(null);
    UseTaskManifest original = fixture.first().manifest();
    ObjectNode persisted = original.toJson();
    String changedMaterialFingerprint =
        "0".repeat(64).equals(original.materialFingerprint()) ? "1".repeat(64) : "0".repeat(64);
    UseTaskManifest mismatched =
        new UseTaskManifest(
            persisted.path("sourceKey").asText(),
            changedMaterialFingerprint,
            persisted.path("oldManifestFingerprint").asText(),
            original.tasks(),
            expansionMap(persisted.path("singleTaskExpansions")),
            expansionMap(persisted.path("pairTaskExpansions")));

    assertThatThrownBy(
            () ->
                new OntologyCatalogConsolidator()
                    .consolidateUses(
                        fixture.first(),
                        mismatched,
                        fixture.pairOutcomes(),
                        fixture.publication().catalog(),
                        fixture.publication().admission()))
        .isInstanceOf(IllegalArgumentException.class);
  }

  private static Map<String, List<String>> expansionMap(JsonNode values) {
    Map<String, List<String>> result = new LinkedHashMap<>();
    for (JsonNode value : values) {
      List<String> taskRefs = new ArrayList<>();
      value.path("taskRefs").forEach(taskRef -> taskRefs.add(taskRef.asText()));
      result.put(value.path("oldTaskRef").asText(), taskRefs);
    }
    return result;
  }

  private P10Case fixture() throws Exception {
    return fixture(null);
  }

  private P10Case fixture(OntologyUsePersistenceP09Test.ResponseAdjustment adjustment)
      throws Exception {
    Path root = temporaryDirectory.resolve("consumer-" + scenarioNumber++);
    Files.createDirectories(root);
    StoredScenario stored =
        OntologyUsePersistenceP09Test.installSuccessfulScenarioForTests(root, adjustment);
    assertSourceSelectionOutcomesReady(stored);
    OntologyUseCheckpoint first;
    OntologyUseCatalogInput input;
    OntologyPublication publication;
    try (RunStoreHandle handle = RunStoreBootstrap.open(stored.storeRoot())) {
      CanonicalArtifactPolicyRegistry policies = OntologyP09StorageFixture.policies();
      CanonicalModuleArtifactStore modules = OntologyP09StorageFixture.moduleStore(handle, policies);
      var steps = OntologyP09StorageFixture.stepStore(handle, policies);
      first = new org.sourceanalysis.app.analysis.knowledge.OntologyCheckpointReader(modules, steps)
          .reopenUses(stored.checkpoint(), stored.step05().sourceBasis());
      input = inputWithRun(stored, first, OUTPUT_RUN);
      publication = new OntologyCatalogPublisher(modules, steps, modules, stored.controls())
          .publishUses(input);
    }

    List<OntologyUsePublishedOutcome> pairOutcomes =
        stored.scenario().pairResults().outcomes().stream()
            .map(OntologyUsePublishedOutcome::from)
            .toList();
    OntologyUseCatalogView view =
        new OntologyCatalogConsolidator()
            .consolidateUses(
                first,
                stored.scenario().manifest(),
                pairOutcomes,
                publication.catalog(),
                publication.admission());
    return new P10Case(stored, first, input, publication, pairOutcomes, view);
  }

  private P10Case fixtureWithoutView(OntologyUsePersistenceP09Test.ResponseAdjustment adjustment)
      throws Exception {
    Path root = temporaryDirectory.resolve("consumer-" + scenarioNumber++);
    Files.createDirectories(root);
    StoredScenario stored =
        OntologyUsePersistenceP09Test.installSuccessfulScenarioForTests(root, adjustment);
    assertSourceSelectionOutcomesReady(stored);
    OntologyUseCheckpoint first;
    OntologyUseCatalogInput input;
    OntologyPublication publication;
    try (RunStoreHandle handle = RunStoreBootstrap.open(stored.storeRoot())) {
      CanonicalArtifactPolicyRegistry policies = OntologyP09StorageFixture.policies();
      CanonicalModuleArtifactStore modules = OntologyP09StorageFixture.moduleStore(handle, policies);
      var steps = OntologyP09StorageFixture.stepStore(handle, policies);
      first = new org.sourceanalysis.app.analysis.knowledge.OntologyCheckpointReader(modules, steps)
          .reopenUses(stored.checkpoint(), stored.step05().sourceBasis());
      input = inputWithRun(stored, first, OUTPUT_RUN);
      publication = new OntologyCatalogPublisher(modules, steps, modules, stored.controls())
          .publishUses(input);
    }
    List<OntologyUsePublishedOutcome> pairOutcomes =
        stored.scenario().pairResults().outcomes().stream()
            .map(OntologyUsePublishedOutcome::from)
            .toList();
    return new P10Case(stored, first, input, publication, pairOutcomes, null);
  }

  private static OntologyUseCatalogInput inputWithRun(P10Case fixture, AnalysisRunId run) {
    return inputWithRun(fixture.stored(), fixture.first(), run);
  }

  private static void assertSourceSelectionOutcomesReady(StoredScenario stored) {
    List<OntologyUseJobOutcome> sourceOutcomes =
        stored.scenario().pairResults().outcomes().stream()
            .filter(
                outcome -> {
                  UseTaskManifest.Task task = stored.scenario().manifest().task(outcome.taskRef());
                  return "SOURCE_SELECTION".equals(task.recipe().path("kindVariant").asText())
                      && (task.kind() == OntologyUseKind.REFERENCE
                          || task.kind() == OntologyUseKind.BUSINESS_BINDING);
                })
            .toList();
    Set<OntologyUseKind> kinds =
        sourceOutcomes.stream()
            .map(outcome -> stored.scenario().manifest().task(outcome.taskRef()).kind())
            .collect(Collectors.toCollection(LinkedHashSet::new));
    assertThat(kinds).contains(OntologyUseKind.REFERENCE, OntologyUseKind.BUSINESS_BINDING);
    assertThat(sourceOutcomes)
        .as("P10 SOURCE R/B prerequisites must execute successfully")
        .isNotEmpty()
        .allSatisfy(
            outcome -> {
              assertThat(outcome.status()).as("%s %s", outcome.taskRef(), outcome.validation())
                  .isEqualTo(OntologyUseJobOutcome.Status.SUCCEEDED);
              assertThat(outcome.response()).isPresent();
              assertThat(outcome.validation().path("validReferenceCatalog")).isNotEmpty();
            });
  }

  private static UseTaskManifest.Task preparedPairTask(P10Case fixture, String taskRef) {
    OntologyUseJobOutcome outcome =
        fixture.stored().scenario().pairResults().outcomes().stream()
            .filter(value -> value.taskRef().equals(taskRef))
            .findFirst()
            .orElseThrow(
                () -> new AssertionError("P10 prepared pair outcome is missing: " + taskRef));
    ObjectNode prepared = outcome.preparedSnapshot();
    assertThat(prepared).as("P10 pair outcome must retain its prepared snapshot").isNotNull();
    assertThat(prepared.path("taskRef").asText()).isEqualTo(taskRef);
    return fixture.stored().scenario().manifest().task(prepared.path("taskRef").asText());
  }

  private static Map<String, ExpectedSourceOwners> expectedSourceOwners(
      P10Case fixture, UseTaskManifest.Task task, UseTaskManifest.Task referenceTask) {
    String currentUse = soleText(referenceTask.recipe().path("currentOwnerUseRefs"));
    JsonNode currentRef = firstLocalCurrentEntityRef(fixture, localTaskForUse(fixture, currentUse));

    Map<String, String> candidateUsesByKey = new TreeMap<>();
    for (JsonNode candidate : referenceTask.recipe().path("candidates")) {
      String candidateKey = candidate.path("candidateKey").asText();
      String candidateUse = candidate.path("candidateUseRef").asText();
      assertThat(candidateKey).as("frozen SOURCE_SELECTION candidate key").isNotBlank();
      assertThat(candidateUse).as("frozen SOURCE_SELECTION candidate use").isNotBlank();
      assertThat(candidateUsesByKey.put(candidateKey, candidateUse))
          .as("frozen SOURCE_SELECTION candidate keys are unique")
          .isNull();
    }
    String selectedCandidateKey = null;
    if (task.kind() == OntologyUseKind.BUSINESS_BINDING) {
      String candidateKey = task.recipe().path("candidateKey").asText();
      String candidateUse = task.recipe().path("candidateUseRef").asText();
      assertThat(candidateUse)
          .as("binding candidate use must be the prepared reference candidate use")
          .isEqualTo(candidateUsesByKey.get(candidateKey));
      selectedCandidateKey = candidateKey;
    }

    Map<String, ExpectedSourceOwners> result = new LinkedHashMap<>();
    int comparisonNumber = 1;
    for (Map.Entry<String, String> candidate : candidateUsesByKey.entrySet()) {
      String comparisonKey = "comparison-" + comparisonNumber++;
      if (selectedCandidateKey != null && !selectedCandidateKey.equals(candidate.getKey())) continue;
      JsonNode sourceRef =
          firstLocalCurrentEntityRef(fixture, localTaskForUse(fixture, candidate.getValue()));
      result.put(
          comparisonKey, new ExpectedSourceOwners(currentRef, sourceRef));
    }
    return Map.copyOf(result);
  }

  private static UseTaskManifest.Task localTaskForUse(P10Case fixture, String useRef) {
    List<UseTaskManifest.Task> matches =
        fixture.stored().scenario().manifest().tasks().stream()
            .filter(value -> value.kind() == OntologyUseKind.LOCAL)
            .filter(value -> useRef.equals(value.recipe().path("currentUseRef").asText()))
            .toList();
    assertThat(matches).as("frozen LOCAL task for use " + useRef).hasSize(1);
    return matches.get(0);
  }

  private static JsonNode firstLocalCurrentEntityRef(
      P10Case fixture, UseTaskManifest.Task localTask) {
    List<JsonNode> refs = new ArrayList<>();
    for (OntologyUsePublishedOutcome outcome : fixture.first().publishedOutcomes()) {
      if (!outcome.taskRef().equals(localTask.taskRef())
          || outcome.kind() != OntologyUseKind.LOCAL
          || outcome.response().isEmpty()) continue;
      JsonNode response = outcome.response().orElseThrow().toJson();
      for (JsonNode ref : outcome.validation().path("validReferenceCatalog")) {
        if (!"entities".equals(ref.path("category").asText())
            || !ref.path("path").asText().startsWith("/ontology/entities/")) continue;
        JsonNode entity = response.at(ref.path("path").asText());
        String modelingKind = entity.path("modelingKind").asText();
        if ("CURRENT".equals(entity.path("role").asText())
            && ("BUSINESS_ENTITY".equals(modelingKind) || "SUBTYPE".equals(modelingKind))) {
          refs.add(ref.deepCopy());
        }
      }
    }
    assertThat(refs)
        .as("first LOCAL outcome must expose one concrete CURRENT entity ref")
        .hasSize(1);
    return refs.get(0).deepCopy();
  }

  private static String soleText(JsonNode values) {
    List<String> texts = new ArrayList<>();
    values.forEach(
        value -> {
          if (value.isTextual() && !value.asText().isBlank()) texts.add(value.asText());
        });
    assertThat(texts).as("frozen SOURCE_SELECTION owner use").hasSize(1);
    return texts.get(0);
  }

  private static List<JsonNode> validatedMetricCandidates(P10Case fixture) {
    List<JsonNode> result = new ArrayList<>();
    for (OntologyUsePublishedOutcome outcome : fixture.pairOutcomes()) {
      UseTaskManifest.Task task = fixture.stored().scenario().manifest().task(outcome.taskRef());
      if (task.kind() != OntologyUseKind.BUSINESS_BINDING
          || outcome.status() != OntologyUseJobOutcome.Status.SUCCEEDED
          || outcome.response().isEmpty()) continue;
      JsonNode metrics = outcome.validation().path("derivedOntology").path("metrics");
      if (metrics.isArray()) metrics.forEach(value -> result.add(value.deepCopy()));
    }
    return List.copyOf(result);
  }

  private static OntologyUseCatalogInput inputWithRun(
      StoredScenario stored, OntologyUseCheckpoint first, AnalysisRunId run) {
    OntologyUsePublicationContext context =
        new OntologyUsePublicationContext(
            run,
            stored.controls(),
            stored.step05().stepReference(),
            stored.checkpoint(),
            stored.step05().sourceBasis());
    Map<String, ObjectNode> sourceMaps = new LinkedHashMap<>();
    for (OntologyUseJobOutcome outcome : stored.scenario().pairResults().outcomes()) {
      ObjectNode prepared = outcome.preparedSnapshot();
      if (prepared != null && prepared.path("sourceMap").isObject()) {
        sourceMaps.put(outcome.taskRef(), (ObjectNode) prepared.path("sourceMap").deepCopy());
      }
    }
    return new OntologyUseCatalogInput(
        context,
        first,
        stored.scenario().manifest(),
        stored.scenario().pairResults(),
        sourceMaps,
        stored.scenario().catalogSelection());
  }

  private static ObjectNode reviewedAdmission(P10Case fixture) {
    ObjectNode review = fixture.publication().admission();
    ObjectNode decision = review.with("decision");
    decision.put("state", "SOURCE_REVIEWED");
    ObjectNode basis = JSON.createObjectNode().put("kind", "SOURCE_REVIEW");
    basis.putArray("recordDecisions");
    basis.putArray("programDecisions");
    basis.putArray("correspondenceDecisions");
    basis.putArray("revisionDecisions");
    decision.set("reviewBasis", basis);
    decision.withArray("admittedRecordRefs").removeAll();
    decision.withArray("admittedProgramIds").removeAll();
    return review;
  }

  private static void addRevisionDecision(P10Case fixture, ObjectNode review, String decision) {
    addRevisionDecision(fixture, review, decision, List.of());
  }

  private static void addRevisionDecision(
      P10Case fixture,
      ObjectNode review,
      String decision,
      List<ObjectNode> incomingActions) {
    JsonNode proposal = correctionProposal((ArrayNode) fixture.publication().catalog().path("proposalRefs"));
    String taskRef = proposal.path("taskRef").asText();
    String path = proposal.path("path").asText();
    OntologyUsePublishedOutcome outcome =
        fixture.pairOutcomes().stream()
            .filter(value -> value.taskRef().equals(taskRef))
            .findFirst()
            .orElseThrow();
    JsonNode correction = outcome.response().orElseThrow().toJson().at(path);
    ObjectNode revision =
        review.with("decision").with("reviewBasis").withArray("revisionDecisions").addObject();
    ObjectNode proposalRef = proposal.deepCopy();
    proposalRef.remove("applicationState");
    revision.set("proposalRef", proposalRef);
    revision.put("proposalResponseFingerprint", outcome.responseFingerprint());
    revision.set("targetPriorRef", correction.path("targetPriorRef").deepCopy());
    revision.put("decision", decision);
    ArrayNode actions = revision.putArray("incomingActions");
    incomingActions.forEach(action -> actions.add(action.deepCopy()));
  }

  private static void addActualInboundReference(
      ObjectNode response, PreparedOntologyUseRequest prepared) {
    if (prepared.packet().task().kind() == OntologyUseKind.LOCAL) {
      addActualLocalIdentity(response, prepared);
      return;
    }
    if (prepared.packet().task().kind() != OntologyUseKind.REFERENCE
        || !response.path("comparisons").isObject()) return;
    JsonNode identityRef = firstPrerequisiteReference(prepared, "identities");
    if (!identityRef.isObject()) return;
    response
        .path("comparisons")
        .fields()
        .forEachRemaining(
            entry -> {
              ObjectNode comparison = (ObjectNode) entry.getValue();
              ObjectNode targetIdentity = comparison.with("reference").with("targetIdentity");
              targetIdentity.put("state", "RESOLVED");
              targetIdentity.set("ref", identityRef.deepCopy());
              targetIdentity.putNull("reason");
              for (JsonNode correction : comparison.withArray("correctionRequests")) {
                ObjectNode actualCorrection = (ObjectNode) correction;
                actualCorrection.set("targetPriorRef", identityRef.deepCopy());
                actualCorrection.put("suggestedAction", "WITHDRAW_RECORD");
                ArrayNode evidence = actualCorrection.withArray("evidence");
                if (evidence.isEmpty()) evidence.addObject();
                ObjectNode actualEvidence = (ObjectNode) evidence.get(0);
                actualEvidence.put("sourceRef", OntologyUseP06Fixture.firstSourceRef(prepared));
                actualEvidence.put("quote", OntologyUseP06Fixture.firstSourceBody(prepared));
                actualEvidence.put("contextBefore", "");
                actualEvidence.put("contextAfter", "");
              }
            });
  }

  private static void addActualLocalIdentity(
      ObjectNode response, PreparedOntologyUseRequest prepared) {
    if (!response.path("ontology").isObject()) return;
    ArrayNode identities = response.with("ontology").withArray("identities");
    if (!identities.isEmpty()) return;
    String taskRef = prepared.packet().task().taskRef();
    String sourceRef = OntologyUseP06Fixture.firstSourceRef(prepared);
    ObjectNode identity = identities.addObject();
    identity.put("nature", "BUSINESS_INTERPRETATION");
    identity.putArray("conditions");
    identity.putArray("evidence");
    identity.putArray("limitations").add("P06 actual inbound fixture");
    ObjectNode field = identity.putArray("fields").addObject();
    field.putObject("context").put("sourceRef", sourceRef).put("scopeExpression", "fixture");
    field.put("expression", "entity.id");
    identity.put("identityKind", "INTERNAL_ID");
    identity.put("scope", "P06 actual inbound fixture");
    identity.put("uniqueness", "NOT_ESTABLISHED");
    identity
        .putObject("generation")
        .put("state", "UNKNOWN")
        .putNull("value")
        .put("reason", "P06 fixture does not assert generation");
    identity.putArray("usages");
    identity
        .putObject("ownerEntityRef")
        .put("taskRef", taskRef)
        .put("category", "entities")
        .put("path", "/ontology/entities/0");
  }

  private static JsonNode firstPrerequisiteReference(
      PreparedOntologyUseRequest prepared, String category) {
    for (JsonNode snapshot : prepared.packet().input().path("taskPrerequisites")) {
      for (JsonNode reference : snapshot.path("validReferences")) {
        if (category.equals(reference.path("category").asText())) return reference;
      }
    }
    return JSON.nullNode();
  }

  private static ObjectNode actualIncomingAction(P10Case fixture, JsonNode proposal) {
    JsonNode correction = actualProposalResponse(fixture, proposal).at(proposal.path("path").asText());
    JsonNode target = correction.path("targetPriorRef");
    for (OntologyUsePublishedOutcome outcome : allOutcomes(fixture)) {
      if (outcome.response().isEmpty()) continue;
      JsonNode response = outcome.response().orElseThrow().toJson();
      for (JsonNode reference : outcome.validation().path("validReferenceCatalog")) {
        if (reference.equals(target)) continue;
        JsonNode record = response.at(reference.path("path").asText());
        if (record.isMissingNode()) continue;
        String pointer = findReferencePointer(record, target, "");
        if (pointer == null) continue;
        ObjectNode action = JSON.createObjectNode();
        action.set("dependentRef", reference.deepCopy());
        action.put("fieldPointer", pointer.isEmpty() ? "/" : pointer);
        action.put("action", "QUARANTINE");
        return action;
      }
    }
    throw new AssertionError("P10 fixture has no actual inbound reference for the proposal target");
  }

  private static JsonNode actualProposalResponse(P10Case fixture, JsonNode proposal) {
    return allOutcomes(fixture).stream()
        .filter(outcome -> outcome.taskRef().equals(proposal.path("taskRef").asText()))
        .findFirst()
        .flatMap(OntologyUsePublishedOutcome::response)
        .orElseThrow()
        .toJson();
  }

  private static JsonNode independentSiblingReference(P10Case fixture, JsonNode dependent) {
    return allOutcomes(fixture).stream()
        .flatMap(outcome -> outcome.validation().path("validReferenceCatalog").valueStream())
        .filter(reference -> !reference.equals(dependent))
        .filter(reference -> "entities".equals(reference.path("category").asText()))
        .findFirst()
        .orElseThrow(() -> new AssertionError("P10 fixture has no independent entity sibling"));
  }

  private static List<OntologyUsePublishedOutcome> allOutcomes(P10Case fixture) {
    List<OntologyUsePublishedOutcome> result = new ArrayList<>(fixture.first().publishedOutcomes());
    result.addAll(fixture.pairOutcomes());
    return result;
  }

  private static String findReferencePointer(JsonNode node, JsonNode target, String pointer) {
    if (node.equals(target)) return pointer;
    if (node.isObject()) {
      var fields = node.fields();
      while (fields.hasNext()) {
        var entry = fields.next();
        String child = pointer + "/" + entry.getKey().replace("~", "~0").replace("/", "~1");
        String found = findReferencePointer(entry.getValue(), target, child);
        if (found != null) return found;
      }
    } else if (node.isArray()) {
      for (int index = 0; index < node.size(); index++) {
        String found = findReferencePointer(node.get(index), target, pointer + "/" + index);
        if (found != null) return found;
      }
    }
    return null;
  }

  private static List<String> effectiveStates(JsonNode root, JsonNode reference) {
    List<String> result = new ArrayList<>();
    collectEffectiveStates(root, reference, result);
    return result;
  }

  private static void collectEffectiveStates(
      JsonNode node, JsonNode reference, List<String> states) {
    if (node == null) return;
    if (node.isObject()) {
      JsonNode direct = node;
      JsonNode nested = node.path("ref");
      JsonNode recordRef = node.path("recordRef");
      if ((direct.equals(reference) || nested.equals(reference) || recordRef.equals(reference))
          && node.path("effectiveState").isTextual()) {
        states.add(node.path("effectiveState").asText());
      }
      node.elements().forEachRemaining(value -> collectEffectiveStates(value, reference, states));
    } else if (node.isArray()) {
      node.elements().forEachRemaining(value -> collectEffectiveStates(value, reference, states));
    }
  }

  private static void acceptActualRecords(P10Case fixture, ObjectNode review) {
    ObjectNode basis = review.with("decision").with("reviewBasis");
    Map<String, JsonNode> references = new LinkedHashMap<>();
    fixture
        .first()
        .publishedOutcomes()
        .forEach(outcome -> collectReviewReferences(outcome.validation(), references));
    fixture
        .pairOutcomes()
        .forEach(outcome -> collectReviewReferences(outcome.validation(), references));
    List<JsonNode> sorted =
        references.values().stream()
            .sorted(
                java.util.Comparator.comparing((JsonNode ref) -> ref.path("taskRef").asText())
                    .thenComparing(ref -> ref.path("category").asText())
                    .thenComparing(ref -> ref.path("path").asText()))
            .toList();
    for (JsonNode ref : sorted) {
      ObjectNode decision =
          ("typeCorrespondences".equals(ref.path("category").asText())
                  ? basis.withArray("correspondenceDecisions")
                  : basis.withArray("recordDecisions"))
              .addObject();
      decision.set("ref", ref.deepCopy());
      decision.put("decision", "ACCEPT");
    }
  }

  private static void collectReviewReferences(JsonNode validation, Map<String, JsonNode> references) {
    for (JsonNode ref : validation.path("validReferenceCatalog")) {
      String key = ref.path("taskRef").asText() + REF_SEPARATOR + ref.path("category").asText()
          + REF_SEPARATOR + ref.path("path").asText();
      references.putIfAbsent(key, ref.deepCopy());
    }
  }

  private static JsonNode correctionProposal(ArrayNode proposals) {
    return correctionProposals(proposals).stream()
        .findFirst()
        .orElseThrow(() -> new AssertionError("P10 fixture has no actual correctionRequests proposal"));
  }

  private static List<JsonNode> correctionProposals(ArrayNode proposals) {
    List<JsonNode> result = new ArrayList<>();
    for (JsonNode proposal : proposals) {
      if (proposal.path("path").asText().matches("/(comparisons|linkResults)/.+/correctionRequests/[0-9]+")) {
        result.add(proposal);
      }
    }
    return List.copyOf(result);
  }

  private static void setTypeCorrespondence(
      ObjectNode response, PreparedOntologyUseRequest prepared, String decision, boolean conditional) {
    JsonNode values = response.path("typeCorrespondences");
    if (!values.isObject()) return;
    values.fields()
        .forEachRemaining(
            entry -> {
              ObjectNode correspondence = (ObjectNode) entry.getValue();
              correspondence.put("decision", decision);
              ArrayNode conditions = correspondence.withArray("conditions");
              conditions.removeAll();
              if (conditional) {
                conditions
                    .addObject()
                    .put("expression", "P06 fixture condition")
                    .put("meaning", "P06 fixture condition")
                    .putArray("evidence")
                    .addObject()
                    .put("sourceRef", OntologyUseP06Fixture.firstSourceRef(prepared))
                    .put("quote", OntologyUseP06Fixture.firstSourceBody(prepared))
                    .put("contextBefore", "")
                    .put("contextAfter", "");
              }
            });
  }

  private static OntologyUsePersistenceP09Test.ResponseAdjustment contradictoryTypeCorrespondences(
      Map<String, Integer> actualPairCounts) {
    Map<String, Integer> seen = new LinkedHashMap<>();
    return
        (response, prepared) ->
            setContradictoryTypeCorrespondences(response, prepared, actualPairCounts, seen);
  }

  private static void setContradictoryTypeCorrespondences(
      ObjectNode response,
      PreparedOntologyUseRequest prepared,
      Map<String, Integer> actualPairCounts,
      Map<String, Integer> seen) {
    JsonNode values = response.path("typeCorrespondences");
    if (!values.isObject()) return;
    var iterator = values.fields();
    while (iterator.hasNext()) {
      var entry = iterator.next();
      JsonNode pair = prepared.packet().input().path("definitionPairs").path(entry.getKey());
      String pairKey = unorderedDefinitionPairKey(pair);
      if (pairKey.isBlank() || actualPairCounts.getOrDefault(pairKey, 0) < 2) continue;
      int occurrence = seen.merge(pairKey, 1, Integer::sum);
      ObjectNode correspondence = (ObjectNode) entry.getValue();
      correspondence.put(
          "decision", occurrence == 1 ? "SAME_BUSINESS_TYPE" : "DIFFERENT_BUSINESS_TYPE");
      correspondence.withArray("conditions").removeAll();
    }
  }

  private static Map<String, Integer> actualDefinitionPairCounts(P10Case fixture) {
    Map<String, Integer> result = new LinkedHashMap<>();
    for (OntologyUsePublishedOutcome outcome : fixture.pairOutcomes()) {
      JsonNode pairs =
          outcome.sourceMap() == null
              ? JSON.nullNode()
              : outcome.sourceMap().path("useFirstDefinitionPairs");
      for (JsonNode pair : pairs) {
        String key = unorderedDefinitionPairKey(pair);
        if (!key.isBlank()) result.merge(key, 1, Integer::sum);
      }
    }
    return result;
  }

  private static ActualTypeCorrespondence actualSourceMapTypeCorrespondence(P10Case fixture) {
    for (OntologyUsePublishedOutcome outcome : fixture.pairOutcomes()) {
      ObjectNode sourceMap = outcome.sourceMap();
      if (sourceMap == null) continue;
      JsonNode pairs = sourceMap.path("useFirstDefinitionPairs");
      if (!pairs.isObject()) continue;
      var entries = pairs.fields();
      while (entries.hasNext()) {
        Map.Entry<String, JsonNode> entry = entries.next();
        JsonNode pair = entry.getValue();
        JsonNode responseRef =
            outcome.validation().path("validReferenceCatalog").valueStream()
                .filter(
                    value ->
                        "typeCorrespondences".equals(value.path("category").asText())
                            && ("/typeCorrespondences/" + entry.getKey())
                                .equals(value.path("path").asText()))
                .findFirst()
                .orElse(null);
        if (responseRef != null
            && pair.path("leftDefinition").isObject()
            && pair.path("rightDefinition").isObject()) {
          return new ActualTypeCorrespondence(
              responseRef.deepCopy(),
              pair.path("leftDefinition").deepCopy(),
              pair.path("rightDefinition").deepCopy());
        }
      }
    }
    throw new AssertionError("P10 fixture has no source-map-bound type correspondence");
  }

  private static Map<String, JsonNode> actualCurrentEntityRefs(P10Case fixture) {
    Map<String, JsonNode> result = new TreeMap<>();
    for (OntologyUsePublishedOutcome outcome : fixture.first().publishedOutcomes()) {
      if (outcome.response().isEmpty()) continue;
      JsonNode response = outcome.response().orElseThrow().toJson();
      for (JsonNode ref : outcome.validation().path("validReferenceCatalog")) {
        if (!"entities".equals(ref.path("category").asText())) continue;
        JsonNode entity = response.at(ref.path("path").asText());
        if ("CURRENT".equals(entity.path("role").asText())
            && "BUSINESS_ENTITY".equals(entity.path("modelingKind").asText())) {
          result.put(referenceKey(ref), ref.deepCopy());
        }
      }
    }
    return result;
  }

  private static JsonNode actualEntity(P10Case fixture, JsonNode ref) {
    for (OntologyUsePublishedOutcome outcome : fixture.first().publishedOutcomes()) {
      if (!outcome.taskRef().equals(ref.path("taskRef").asText()) || outcome.response().isEmpty()) {
        continue;
      }
      JsonNode entity = outcome.response().orElseThrow().toJson().at(ref.path("path").asText());
      if (entity.isObject()) return entity;
    }
    throw new AssertionError("P10 fixture entity record is missing: " + ref);
  }

  private static Object newPrivateP10Overlay() throws Exception {
    Class<?> type = Class.forName("org.sourceanalysis.app.analysis.knowledge.OntologyUseCatalogConsumer$Overlay");
    Constructor<?> constructor = type.getDeclaredConstructor();
    constructor.setAccessible(true);
    return constructor.newInstance();
  }

  private static Object newPrivateP10Ref(JsonNode value) throws Exception {
    return newPrivateP10Ref(
        value.path("taskRef").asText(), value.path("category").asText(), value.path("path").asText());
  }

  private static Object newPrivateP10Ref(String taskRef, String category, String path)
      throws Exception {
    Class<?> type = Class.forName("org.sourceanalysis.app.analysis.knowledge.OntologyUseCatalogConsumer$Ref");
    Constructor<?> constructor = type.getDeclaredConstructor(String.class, String.class, String.class);
    constructor.setAccessible(true);
    return constructor.newInstance(taskRef, category, path);
  }

  @SuppressWarnings("unchecked")
  private static Set<Object> overlaySet(Object overlay, String fieldName) throws Exception {
    Field field = overlay.getClass().getDeclaredField(fieldName);
    field.setAccessible(true);
    return (Set<Object>) field.get(overlay);
  }

  @SuppressWarnings("unchecked")
  private static Map<Object, Object> overlayMap(Object overlay, String fieldName) throws Exception {
    Field field = overlay.getClass().getDeclaredField(fieldName);
    field.setAccessible(true);
    return (Map<Object, Object>) field.get(overlay);
  }

  @SuppressWarnings("unchecked")
  private static List<ObjectNode> overlayCorrespondences(Object overlay) throws Exception {
    Field field = overlay.getClass().getDeclaredField("correspondences");
    field.setAccessible(true);
    return (List<ObjectNode>) field.get(overlay);
  }

  private static ObjectNode overlayCorrespondence(
      JsonNode responseRef, JsonNode leftDefinition, JsonNode rightDefinition, String state) {
    ObjectNode result = JSON.createObjectNode();
    result.set("ref", responseRef.deepCopy());
    result.set("leftDefinition", leftDefinition.deepCopy());
    result.set("rightDefinition", rightDefinition.deepCopy());
    result.put("state", state);
    return result;
  }

  private static void invokeResolveRepresentatives(Object overlay) throws Exception {
    Method method = overlay.getClass().getEnclosingClass().getDeclaredMethod("resolveRepresentatives", overlay.getClass());
    method.setAccessible(true);
    method.invoke(null, overlay);
  }

  private static Object newPrivateP10CatalogInputs(P10Case fixture) throws Exception {
    Class<?> type =
        Class.forName(
            "org.sourceanalysis.app.analysis.knowledge.OntologyUseCatalogConsumer$CatalogInputs");
    Method method =
        type.getDeclaredMethod(
            "create", OntologyUseCheckpoint.class, UseTaskManifest.class, List.class, ObjectNode.class);
    method.setAccessible(true);
    return method.invoke(
        null,
        fixture.first(),
        fixture.stored().scenario().manifest(),
        fixture.pairOutcomes(),
        fixture.publication().catalog());
  }

  private static void invokeGraph(
      ObjectNode graph, Object catalogInputs, Object overlay, Set<String> categories)
      throws Exception {
    Method method =
        catalogInputs
            .getClass()
            .getEnclosingClass()
            .getDeclaredMethod(
                "graph", ObjectNode.class, catalogInputs.getClass(), overlay.getClass(), Set.class);
    method.setAccessible(true);
    method.invoke(null, graph, catalogInputs, overlay, categories);
  }

  private static ObjectNode siblingTypeCorrespondenceRef(JsonNode actualRef, String suffix) {
    ObjectNode result = actualRef.deepCopy();
    String path = actualRef.path("path").asText();
    result.put("path", path.substring(0, path.lastIndexOf('/') + 1) + suffix);
    return result;
  }

  private static String unorderedDefinitionPairKey(JsonNode pair) {
    String left = referenceKey(pair.path("leftDefinition"));
    String right = referenceKey(pair.path("rightDefinition"));
    if (left.isBlank() || right.isBlank() || left.equals(right)) return "";
    return left.compareTo(right) < 0 ? left + REF_SEPARATOR + right : right + REF_SEPARATOR + left;
  }

  private static String referenceKey(JsonNode reference) {
    if (!reference.path("taskRef").isTextual()
        || !reference.path("category").isTextual()
        || !reference.path("path").isTextual()) return "";
    return reference.path("taskRef").asText()
        + REF_SEPARATOR
        + reference.path("category").asText()
        + REF_SEPARATOR
        + reference.path("path").asText();
  }

  private static void setNonEntityCorrection(
      ObjectNode response, PreparedOntologyUseRequest prepared, String action) {
    JsonNode target = null;
    JsonNode replacement = null;
    for (JsonNode snapshot : prepared.packet().input().path("taskPrerequisites")) {
      for (JsonNode candidate : snapshot.path("validReferences")) {
        if ("entities".equals(candidate.path("category").asText())) continue;
        JsonNode prior = snapshot.path("response").at(candidate.path("path").asText());
        if (prior.isObject()) {
          target = candidate;
          replacement = prior;
          break;
        }
      }
      if (target != null) break;
    }
    if (target == null) return;

    ObjectNode parent = null;
    if (response.path("comparisons").isObject()) {
      parent = (ObjectNode) response.path("comparisons").elements().next();
    } else if (response.path("linkResults").isObject()) {
      parent = (ObjectNode) response.path("linkResults").elements().next();
    } else if (response.path("correctionRequests").isArray()) {
      parent = response;
    }
    if (parent == null) return;
    ArrayNode corrections = parent.withArray("correctionRequests");
    ObjectNode original = corrections.isEmpty() ? null : (ObjectNode) corrections.get(0);
    corrections.removeAll();
    ObjectNode correction = corrections.addObject();
    correction.set("targetPriorRef", target.deepCopy());
    correction.put("problem", "P06 fixture non-entity correction");
    correction.put("suggestedAction", action);
    if ("REPLACE_RECORD".equals(action)) correction.set("replacement", replacement.deepCopy());
    else correction.putNull("replacement");
    if (original != null) {
      correction.set("evidence", original.path("evidence").deepCopy());
      correction.set("affectedScope", original.path("affectedScope").deepCopy());
    } else {
      correction
          .putArray("evidence")
          .addObject()
          .put("sourceRef", OntologyUseP06Fixture.firstSourceRef(prepared))
          .put("quote", OntologyUseP06Fixture.firstSourceBody(prepared))
          .put("contextBefore", "")
          .put("contextAfter", "");
      correction
          .putArray("affectedScope")
          .addObject()
          .put("kind", "TASK")
          .put("taskRef", prepared.packet().task().taskRef());
    }
  }

  private static void invalidateOneComputationLeaf(
      ObjectNode response,
      PreparedOntologyUseRequest prepared,
      AtomicReference<JsonNode> invalidPriorRef) {
    if (prepared.packet().task().kind() != OntologyUseKind.COMPUTATION) return;
    for (OntologyRecordRef reference :
        OntologyUsePrerequisites.completeRecordDirectory(
            prepared.packet().task().taskRef(), prepared.packet().task().kind(), response)) {
      if (invalidPriorRef.get() != null
          && !reference.toJson().equals(invalidPriorRef.get())) continue;
      JsonNode record = response.at(reference.path());
      if (!(record instanceof ObjectNode object) || !object.path("evidence").isArray()) continue;
      for (JsonNode evidence : object.path("evidence")) {
        if (!(evidence instanceof ObjectNode value) || value.path("quote").asText().isBlank()) continue;
        value.put("quote", value.path("quote").asText() + " [invalid prior C leaf]");
        invalidPriorRef.set(reference.toJson());
        return;
      }
    }
  }

  private static void addInvalidPriorReportOnlyCorrection(
      ObjectNode response, PreparedOntologyUseRequest prepared, JsonNode invalidPriorRef) {
    if (prepared.packet().task().kind() != OntologyUseKind.BUSINESS_BINDING) return;
    if (invalidPriorRef == null) {
      invalidPriorRef = firstComputationPrerequisiteRef(prepared);
    }
    if (invalidPriorRef == null) return;
    boolean changed = false;
    if (response.path("comparisons").isObject()) {
      var parents = response.path("comparisons").elements();
      while (parents.hasNext()) {
        JsonNode value = parents.next();
        if (!(value instanceof ObjectNode parent)) continue;
        ArrayNode corrections = parent.withArray("correctionRequests");
        for (JsonNode valueCorrection : corrections) {
          if (valueCorrection instanceof ObjectNode correction) {
            setInvalidPriorReportOnlyCorrection(correction, prepared, invalidPriorRef);
            changed = true;
          }
        }
      }
    } else if (response.path("linkResults").isObject()) {
      var parents = response.path("linkResults").elements();
      while (parents.hasNext()) {
        JsonNode value = parents.next();
        if (!(value instanceof ObjectNode parent)) continue;
        ArrayNode corrections = parent.withArray("correctionRequests");
        for (JsonNode valueCorrection : corrections) {
          if (valueCorrection instanceof ObjectNode correction) {
            setInvalidPriorReportOnlyCorrection(correction, prepared, invalidPriorRef);
            changed = true;
          }
        }
      }
    }
    if (changed) return;
    ObjectNode parent = firstCorrectionParent(response);
    if (parent == null) return;
    setInvalidPriorReportOnlyCorrection(
        parent.withArray("correctionRequests").addObject(), prepared, invalidPriorRef);
  }

  private static void setInvalidPriorReportOnlyCorrection(
      ObjectNode correction, PreparedOntologyUseRequest prepared, JsonNode invalidPriorRef) {
    correction.set("targetPriorRef", invalidPriorRef.deepCopy());
    correction.put("problem", "P10 invalid prior C leaf remains report-only");
    correction.put("suggestedAction", "REPORT_ONLY");
    correction.putNull("replacement");
    correction.withArray("evidence").removeAll();
    correction.withArray("evidence").add(actualEvidence(prepared));
    correction.withArray("affectedScope").removeAll();
    correction
        .withArray("affectedScope")
        .addObject()
        .put("kind", "TASK")
        .put("taskRef", prepared.packet().task().taskRef());
  }

  private static ObjectNode actualEvidence(PreparedOntologyUseRequest prepared) {
    ObjectNode evidence = JSON.createObjectNode();
    evidence.put("sourceRef", OntologyUseP06Fixture.firstSourceRef(prepared));
    evidence.put("quote", OntologyUseP06Fixture.firstSourceBody(prepared));
    evidence.put("contextBefore", "");
    evidence.put("contextAfter", "");
    return evidence;
  }

  private static JsonNode firstComputationPrerequisiteRef(PreparedOntologyUseRequest prepared) {
    for (JsonNode snapshot : prepared.packet().input().path("taskPrerequisites")) {
      if (!"COMPUTATION".equals(snapshot.path("kind").asText())
          || !snapshot.path("response").isObject()) continue;
      String taskRef = snapshot.path("taskRef").asText();
      ObjectNode response = (ObjectNode) snapshot.path("response");
      for (OntologyRecordRef reference :
          OntologyUsePrerequisites.completeRecordDirectory(
              taskRef, OntologyUseKind.COMPUTATION, response)) {
        JsonNode record = response.at(reference.path());
        if (!(record instanceof ObjectNode object) || !object.path("evidence").isArray()) continue;
        for (JsonNode evidence : object.path("evidence")) {
          if (evidence.path("quote").isTextual() && !evidence.path("quote").asText().isBlank()) {
            return reference.toJson();
          }
        }
      }
    }
    return null;
  }

  private static void requireCorrectionEvidence(
      ObjectNode response, String sourceRef, String quote) {
    ObjectNode parent = firstCorrectionParent(response);
    if (parent == null) throw new AssertionError("P10 fixture has no correction parent");
    ArrayNode corrections = parent.withArray("correctionRequests");
    if (corrections.isEmpty()) throw new AssertionError("P10 fixture has no correction request");
    ArrayNode evidenceValues = ((ObjectNode) corrections.get(0)).withArray("evidence");
    ObjectNode evidence = evidenceValues.isEmpty() ? evidenceValues.addObject() : (ObjectNode) evidenceValues.get(0);
    evidence.put("sourceRef", sourceRef);
    evidence.put("quote", quote);
  }

  private static boolean declaredSourceContains(
      PreparedOntologyUseRequest prepared, String quote) {
    for (JsonNode unit : prepared.packet().input().path("sourceUnits")) {
      String bodyRef = unit.path("bodyRef").asText();
      for (JsonNode body : prepared.packet().input().path("bodyStore")) {
        if (bodyRef.equals(body.path("bodyRef").asText())
            && body.path("text").asText().contains(quote)) return true;
      }
    }
    return false;
  }

  private static ObjectNode firstCorrectionParent(ObjectNode response) {
    if (response.path("comparisons").isObject()) {
      var values = response.path("comparisons").elements();
      if (values.hasNext()) return (ObjectNode) values.next();
    }
    if (response.path("linkResults").isObject()) {
      var values = response.path("linkResults").elements();
      if (values.hasNext()) return (ObjectNode) values.next();
    }
    return response.path("correctionRequests").isArray() ? response : null;
  }

  private static List<String> referenceJson(JsonNode values) {
    List<String> result = new ArrayList<>();
    values.forEach(value -> result.add(value.toString()));
    return result;
  }

  private static List<String> sortedReferenceJson(JsonNode values) {
    List<String> result = referenceJson(values);
    result.sort(String::compareTo);
    return result;
  }

  private static Set<String> referenceKeys(List<OntologyUsePublishedOutcome> outcomes) {
    Set<String> result = new LinkedHashSet<>();
    outcomes.forEach(outcome -> result.addAll(referenceKeys(outcome.validation())));
    return result;
  }

  private static Set<String> referenceKeys(JsonNode root) {
    Set<String> result = new LinkedHashSet<>();
    collectReferenceKeys(root, result);
    return result;
  }

  private static void collectReferenceKeys(JsonNode node, Set<String> result) {
    if (node == null) return;
    if (node.isObject()
        && node.path("taskRef").isTextual()
        && node.path("category").isTextual()
        && node.path("path").isTextual()) {
      result.add(
          node.path("taskRef").asText()
              + REF_SEPARATOR
              + node.path("category").asText()
              + REF_SEPARATOR
              + node.path("path").asText());
    }
    node.elements().forEachRemaining(value -> collectReferenceKeys(value, result));
  }

  private static Set<String> categories(JsonNode root) {
    Set<String> result = new LinkedHashSet<>();
    collectCategoryValues(root, result);
    return result;
  }

  private static void collectCategoryValues(JsonNode node, Set<String> result) {
    if (node == null) return;
    if (node.isObject() && node.path("category").isTextual()) {
      String category = node.path("category").asText();
      if (OntologyRecordRef.CATEGORIES.contains(category)) result.add(category);
    }
    node.elements().forEachRemaining(value -> collectCategoryValues(value, result));
  }

  private static List<String> textValues(JsonNode root, String field) {
    List<String> result = new ArrayList<>();
    collectTextValues(root, field, result);
    return result;
  }

  private static void collectTextValues(JsonNode node, String field, List<String> result) {
    if (node == null) return;
    if (node.isObject() && node.path(field).isTextual()) result.add(node.path(field).asText());
    node.elements().forEachRemaining(value -> collectTextValues(value, field, result));
  }

  private static void collectObjects(JsonNode node, List<JsonNode> result) {
    if (node == null) return;
    if (node.isObject() && node.has("candidateBasis")) result.add(node);
    node.elements().forEachRemaining(value -> collectObjects(value, result));
  }

  private static Set<String> fieldNames(JsonNode value) {
    Set<String> result = new LinkedHashSet<>();
    value.fieldNames().forEachRemaining(result::add);
    return result;
  }

  private static int occurrences(String value, String needle) {
    int count = 0;
    for (int index = 0; (index = value.indexOf(needle, index)) >= 0; index += needle.length()) {
      count++;
    }
    return count;
  }

  private record SourceEvidence(String sourceRef, String quote) {}

  private record ExpectedSourceOwners(JsonNode currentRef, JsonNode sourceRef) {}

  private record ActualTypeCorrespondence(
      JsonNode responseRef, JsonNode leftDefinition, JsonNode rightDefinition) {}

  private record P10Case(
      StoredScenario stored,
      OntologyUseCheckpoint first,
      OntologyUseCatalogInput input,
      org.sourceanalysis.app.analysis.knowledge.OntologyPublication publication,
      List<OntologyUsePublishedOutcome> pairOutcomes,
      OntologyUseCatalogView view) {
    Map<String, ObjectNode> sourceMaps() {
      Map<String, ObjectNode> result = new LinkedHashMap<>();
      pairOutcomes.forEach(
          outcome -> {
            ObjectNode sourceMap = outcome.sourceMap();
            if (sourceMap != null) result.put(outcome.taskRef(), sourceMap);
          });
      return Map.copyOf(result);
    }

    String markdown() {
      return new OntologyCatalogRenderer().markdownUse(view);
    }

    OntologyUseCatalogView view(ObjectNode admission) {
      return new OntologyCatalogConsolidator()
          .consolidateUses(
              first,
              stored.scenario().manifest(),
              pairOutcomes,
              publication.catalog(),
              admission);
    }
  }
}
