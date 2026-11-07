package org.sourceanalysis.app.analysis.knowledge;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import org.junit.jupiter.api.Test;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;

/** Direct contract for conservative business-view derivation, using a typed verified snapshot. */
class OntologyBusinessViewDerivationTest {

  private static final ObjectMapper JSON = new ObjectMapper();
  private static final String DERIVER =
      "org.sourceanalysis.app.analysis.knowledge.OntologyBusinessViewDerivation";
  private static final String E_FIXTURE = "/evidence-ontology/e-business-view-alias-sample.json";

  @Test
  void foldsExactPayloadExceptIdAndKeepsEveryOrderedOccurrence() throws Exception {
    ObjectNode canonical = subscriptionUsage("usage-current", false);
    ObjectNode duplicate = subscriptionUsage("usage-copy", true);
    ObjectNode catalog = emptyCatalog();
    catalog.withArray("records").add(canonical.deepCopy()).add(duplicate.deepCopy());
    findById(catalog.path("objects"), "service-entry")
        .putArray("properties")
        .add(canonical.deepCopy())
        .add(duplicate.deepCopy());
    ObjectNode scope = catalog.withArray("scopes").addObject().put("id", "active-period");
    scope.putArray("records").add("usage-copy").add("usage-current").add("usage-copy");
    scope.putObject("view").putArray("recordRefs").add("usage-copy").add("usage-current");

    ObjectNode metric = catalog.withArray("metrics").addObject().put("id", "usage-delta");
    metric.putObject("formula").put("expression", "current - previous");
    metric
        .with("formula")
        .putArray("operands")
        .add("usage-copy")
        .add("previous-reading")
        .add("usage-current")
        .add("usage-copy");
    metric
        .putArray("path")
        .add("subscription-start")
        .add("service-entry")
        .add("subscription-period")
        .add("subscription-start");
    metric
        .putArray("intermediateRefs")
        .add("service-entry")
        .add("subscription-period")
        .add("service-entry");
    metric.put("displayNote", "The source text mentions usage-copy by name.");
    ArrayNode pathBefore = metric.path("path").deepCopy();
    ArrayNode intermediateBefore = metric.path("intermediateRefs").deepCopy();
    ObjectNode original = catalog.deepCopy();

    ObjectNode view = derive(catalog, List.of(verified(canonical), verified(duplicate)));
    ObjectNode effective = (ObjectNode) view.path("effectiveCatalog");

    assertThat(aliasMembers(view, "properties", "usage-current"))
        .containsExactly("usage-current", "usage-copy");
    assertThat(ids(effective.path("records"))).containsExactly("usage-current");
    assertThat(ids(findById(effective.path("objects"), "service-entry").path("properties")))
        .containsExactly("usage-current");
    assertThat(ids(effective.path("scopes").get(0).path("records")))
        .containsExactly("usage-current");
    assertThat(ids(effective.path("scopes").get(0).path("view").path("recordRefs")))
        .containsExactly("usage-current");
    assertThat(ids(effective.path("metrics").get(0).path("formula").path("operands")))
        .containsExactly("usage-current", "previous-reading", "usage-current", "usage-current");
    assertThat(effective.path("metrics").get(0).path("path")).isEqualTo(pathBefore);
    assertThat(effective.path("metrics").get(0).path("intermediateRefs"))
        .isEqualTo(intermediateBefore);
    assertThat(effective.path("metrics").get(0).path("displayNote").asText())
        .isEqualTo("The source text mentions usage-copy by name.");

    JsonNode originalMember = memberEvidence(view, "usage-copy");
    assertThat(originalMember.path("rawRecord").path("key").asText()).isEqualTo("usage-copy");
    assertThat(originalMember.path("rawRecord").path("authorKind").asText())
        .isEqualTo("REAL_MODEL_ANSWER");
    assertThat(originalMember.path("rawRecord").path("review").path("status").asText())
        .isEqualTo("REVIEWED_CANDIDATE");
    assertThat(originalMember.path("facet").path("status").asText()).isEqualTo("VERIFIED");
    assertThat(originalMember.path("provenance").path("responsePath").asText())
        .isEqualTo("fixture/usage-copy/response.json");
    assertThat(catalog).isEqualTo(original);
  }

  @Test
  void keepsEachVerifiedLifecycleBooleanAsAnIndependentFoldGuard() throws Exception {
    List<String> flags = List.of("candidate", "adopted", "sourceReviewed", "formallyAdmitted");
    List<ObjectNode> records = new ArrayList<>();
    List<ObjectNode> evidence = new ArrayList<>();

    ObjectNode canonical = subscriptionUsage("lifecycle-canonical", false);
    records.add(canonical);
    ObjectNode canonicalEvidence = verified(canonical);
    setLifecycleFlags(canonicalEvidence, flags, null);
    evidence.add(canonicalEvidence);

    for (String differentFlag : flags) {
      ObjectNode member = subscriptionUsage("lifecycle-" + differentFlag, false);
      records.add(member);
      ObjectNode memberEvidence = verified(member);
      setLifecycleFlags(memberEvidence, flags, differentFlag);
      evidence.add(memberEvidence);
      assertThat(memberEvidence.path("rawRecord").path(differentFlag).asBoolean())
          .as("the %s distinction is present in the verified raw member", differentFlag)
          .isNotEqualTo(canonicalEvidence.path("rawRecord").path(differentFlag).asBoolean());
    }
    ObjectNode catalog = emptyCatalog();
    catalog.withArray("records").addAll(records);

    ObjectNode view = derive(catalog, evidence);

    assertThat(view.path("aliases")).isEmpty();
    assertThat(ids(view.path("effectiveCatalog").path("records")))
        .containsExactly(
            "lifecycle-canonical",
            "lifecycle-candidate",
            "lifecycle-adopted",
            "lifecycle-sourceReviewed",
            "lifecycle-formallyAdmitted");
  }

  @Test
  void retainsVerifiedLineageForAPropertyWithNoAliasPartner() throws Exception {
    ObjectNode property = subscriptionUsage("singleton-usage", false);
    ObjectNode catalog = emptyCatalog();
    catalog.withArray("records").add(property.deepCopy());

    ObjectNode view = derive(catalog, List.of(verified(property)));

    assertThat(view.path("aliases")).isEmpty();
    JsonNode retained = memberEvidence(view, "singleton-usage");
    assertThat(retained.path("rawRecord").path("key").asText()).isEqualTo("singleton-usage");
    assertThat(retained.path("sourceBasis").path("sourceVersionId").asText())
        .isEqualTo("snapshot:synthetic-service-source");
    assertThat(retained.path("provenance").path("responsePath").asText())
        .isEqualTo("fixture/singleton-usage/response.json");
    assertThat(retained.path("witnesses")).hasSize(1);
  }

  @Test
  void rewritesEveryAliasedPropertyReferenceInScopeGraphPathsWithoutCollapsingLoops()
      throws Exception {
    ObjectNode canonical = subscriptionUsage("usage-current", false);
    ObjectNode duplicate = subscriptionUsage("usage-copy", true);
    ObjectNode catalog = emptyCatalog();
    catalog.withArray("records").add(canonical.deepCopy()).add(duplicate.deepCopy());
    ObjectNode view = catalog.withArray("scopes").addObject().put("id", "active-period");
    ObjectNode graph = view.putObject("view").putObject("graph");
    graph
        .putArray("path")
        .add("service-entry")
        .add("usage-copy")
        .add("subscription-period")
        .add("usage-current")
        .add("usage-copy");
    graph
        .putArray("intermediateRefs")
        .add("usage-copy")
        .add("service-entry")
        .add("usage-copy")
        .add("usage-current");

    ObjectNode derived = derive(catalog, List.of(verified(canonical), verified(duplicate)));
    JsonNode effectiveGraph =
        derived.path("effectiveCatalog").path("scopes").get(0).path("view").path("graph");

    assertThat(aliasMembers(derived, "properties", "usage-current"))
        .containsExactly("usage-current", "usage-copy");
    assertThat(ids(effectiveGraph.path("path")))
        .containsExactly(
            "service-entry",
            "usage-current",
            "subscription-period",
            "usage-current",
            "usage-current");
    assertThat(ids(effectiveGraph.path("intermediateRefs")))
        .containsExactly("usage-current", "service-entry", "usage-current", "usage-current");
    assertThat(ids(derived.path("effectiveCatalog").path("records")))
        .containsExactly("usage-current");
  }

  @Test
  void keepsTheBoundedActualEAliasesAndReviewBoundaries() throws Exception {
    ObjectNode fixture = readFixture(E_FIXTURE);
    ObjectNode catalog = catalogFromFixture(fixture);
    ObjectNode original = catalog.deepCopy();
    List<ObjectNode> evidence = evidenceFromFixture(fixture);

    ObjectNode view = derive(catalog, evidence);

    assertThat(aliasMembers(view, "properties", "p194")).containsExactly("p194", "p489");
    assertThat(aliasMembers(view, "properties", "p1")).containsExactly("p1", "p16");
    assertThat(aliasContaining(view, "p522")).isEmpty();
    assertThat(aliasContaining(view, "dim50")).isEmpty();
    assertThat(aliasContaining(view, "dim68")).isEmpty();
    assertThat(aliasContaining(view, "dim137")).isEmpty();
    assertThat(aliasContaining(view, "dim207")).isEmpty();

    assertThat(
            memberEvidence(view, "p522").path("rawRecord").path("review").path("status").asText())
        .isEqualTo("NOT_CONFIRMED");
    assertThat(memberEvidence(view, "p522").path("facet").path("status").asText())
        .isEqualTo("VERIFIED");
    assertThat(ids(memberEvidence(view, "dim50").path("facet").path("ownerRefs")))
        .containsExactly("o86");
    assertThat(memberEvidence(view, "p194").path("provenance").path("originalKey").asText())
        .isEqualTo("p11");
    assertThat(catalog).isEqualTo(original);
  }

  @Test
  void doesNotFoldSamePayloadWhenAnyExternalGuardFieldDiffers() throws Exception {
    List<GuardDifference> differences =
        List.of(
            new GuardDifference(
                "review-status",
                evidence -> evidence.path("rawRecord").path("review").isObject(),
                evidence ->
                    ((ObjectNode) evidence.path("rawRecord"))
                        .with("review")
                        .put("status", "NOT_CONFIRMED")),
            new GuardDifference(
                "accepted-review",
                ignored -> true,
                evidence -> ((ObjectNode) evidence.path("rawRecord")).put("acceptedReview", true)),
            new GuardDifference(
                "raw-experiment-state",
                ignored -> true,
                evidence ->
                    ((ObjectNode) evidence.path("rawRecord"))
                        .with("experiment")
                        .put("evidenceStatus", "EVIDENCE_PENDING")),
            new GuardDifference(
                "quarantine-state",
                ignored -> true,
                evidence -> ((ObjectNode) evidence.path("rawRecord")).put("quarantined", true)),
            new GuardDifference(
                "raw-evidence-state",
                ignored -> true,
                evidence ->
                    ((ObjectNode) evidence.path("rawRecord")).put("evidenceStatus", "PENDING")),
            new GuardDifference(
                "source-review-state",
                ignored -> true,
                evidence ->
                    ((ObjectNode) evidence.path("rawRecord")).put("sourceReviewState", "REOPENED")),
            new GuardDifference(
                "facet-assessment",
                ignored -> true,
                evidence ->
                    ((ObjectNode) evidence.path("facet"))
                        .put("originalAssessment", "NEEDS_REVIEW")),
            new GuardDifference(
                "facet-error-state",
                ignored -> true,
                evidence -> ((ObjectNode) evidence.path("facet")).put("confirmedError", true)),
            new GuardDifference(
                "missing-evidence-classification",
                ignored -> true,
                evidence ->
                    ((ObjectNode) evidence.path("facet"))
                        .with("missingEvidence")
                        .put("classification", "UNRESOLVED")),
            new GuardDifference(
                "historical-citation-state",
                ignored -> true,
                evidence ->
                    ((ObjectNode) evidence.path("facet"))
                        .with("historicalCitation")
                        .put("status", "CONFIRMED_CITATION_PROBLEM")),
            new GuardDifference(
                "source-version",
                ignored -> true,
                evidence ->
                    ((ObjectNode) evidence.path("sourceBasis"))
                        .put("sourceVersionId", "snapshot:other")),
            new GuardDifference(
                "manifest-digest",
                ignored -> true,
                evidence ->
                    ((ObjectNode) evidence.path("sourceBasis"))
                        .put("manifestSHA", "c".repeat(64))));

    for (GuardDifference difference : differences) {
      ObjectNode first = subscriptionUsage("guard-a", false);
      ObjectNode second = subscriptionUsage("guard-b", false);
      ObjectNode secondEvidence = verified(second);
      assertThat(difference.precondition().test(secondEvidence))
          .as("test fixture for %s is shaped as expected", difference.name())
          .isTrue();
      difference.mutation().accept(secondEvidence);
      synchronizeCompleteOriginalState(secondEvidence);
      ObjectNode catalog = emptyCatalog();
      catalog.withArray("records").add(first).add(second);

      ObjectNode view = derive(catalog, List.of(verified(first), secondEvidence));

      assertThat(view.path("aliases"))
          .as("a %s difference is part of the full external guard", difference.name())
          .isEmpty();
      assertThat(ids(view.path("effectiveCatalog").path("records")))
          .containsExactly("guard-a", "guard-b");
    }
  }

  @Test
  void requiresVerifiedFacetAndCompleteOwnerRefsForMultiOwnerDefinitions() throws Exception {
    ObjectNode unverifiedA = subscriptionUsage("unverified-a", false);
    ObjectNode unverifiedB = subscriptionUsage("unverified-b", false);
    ObjectNode catalog = emptyCatalog();
    catalog.withArray("records").add(unverifiedA).add(unverifiedB);
    ObjectNode evidenceA = verified(unverifiedA);
    ObjectNode evidenceB = verified(unverifiedB);
    ((ObjectNode) evidenceA.path("facet")).put("status", "NOT_CONFIRMED");
    ((ObjectNode) evidenceB.path("facet")).put("status", "NOT_CONFIRMED");

    ObjectNode view = derive(catalog, List.of(evidenceA, evidenceB));

    assertThat(view.path("aliases")).isEmpty();
    assertThat(ids(view.path("effectiveCatalog").path("records")))
        .containsExactly("unverified-a", "unverified-b");

    ObjectNode multiOwnerA = subscriptionUsage("multi-owner-a", false);
    ObjectNode multiOwnerB = subscriptionUsage("multi-owner-b", false);
    multiOwnerA.putArray("owners").add("workspace-owner").add("team-owner");
    multiOwnerB.putArray("owners").add("workspace-owner").add("team-owner");
    ObjectNode multiOwnerCatalog = emptyCatalog();
    multiOwnerCatalog.withArray("records").add(multiOwnerA).add(multiOwnerB);
    multiOwnerCatalog
        .withArray("objects")
        .addObject()
        .put("id", "workspace-owner")
        .put("name", "Workspace owner");
    multiOwnerCatalog
        .withArray("objects")
        .addObject()
        .put("id", "team-owner")
        .put("name", "Team owner");
    ObjectNode completeOwnerEvidence = verified(multiOwnerA);
    ((ObjectNode) completeOwnerEvidence.path("facet")).remove("ownerRef");
    ((ObjectNode) completeOwnerEvidence.path("facet")).remove("effectiveOwnerRef");
    ((ObjectNode) completeOwnerEvidence.path("facet"))
        .putArray("ownerRefs")
        .add("workspace-owner")
        .add("team-owner");
    ((ObjectNode) completeOwnerEvidence.path("facet"))
        .putArray("effectiveOwnerRefs")
        .add("workspace-owner")
        .add("team-owner");
    ObjectNode incompleteOwnerEvidence = verified(multiOwnerB);
    ((ObjectNode) incompleteOwnerEvidence.path("facet")).remove("ownerRef");
    ((ObjectNode) incompleteOwnerEvidence.path("facet")).remove("effectiveOwnerRef");
    ((ObjectNode) incompleteOwnerEvidence.path("facet")).remove("ownerRefs");
    ((ObjectNode) incompleteOwnerEvidence.path("facet")).remove("effectiveOwnerRefs");

    ObjectNode multiOwnerView =
        derive(multiOwnerCatalog, List.of(completeOwnerEvidence, incompleteOwnerEvidence));

    assertThat(multiOwnerView.path("aliases")).isEmpty();
    assertThat(ids(multiOwnerView.path("effectiveCatalog").path("records")))
        .containsExactly("multi-owner-a", "multi-owner-b");
  }

  @Test
  void anUnregisteredReferencePreventsFoldingWithoutRewritingItsValue() throws Exception {
    ObjectNode first = subscriptionUsage("usage-main", false);
    ObjectNode duplicate = subscriptionUsage("usage-copy", false);
    ObjectNode catalog = emptyCatalog();
    catalog.withArray("records").add(first).add(duplicate);
    catalog
        .withArray("scenarios")
        .addObject()
        .put("id", "unmapped-scenario")
        .putArray("privateReferenceShape")
        .add("usage-copy");
    ObjectNode original = catalog.deepCopy();

    ObjectNode view = derive(catalog, List.of(verified(first), verified(duplicate)));

    assertThat(view.path("aliases")).isEmpty();
    assertThat(ids(view.path("effectiveCatalog").path("records")))
        .containsExactly("usage-main", "usage-copy");
    assertThat(view.path("effectiveCatalog").path("scenarios").get(0).path("privateReferenceShape"))
        .containsExactly(JSON.getNodeFactory().textNode("usage-copy"));
    assertThat(catalog).isEqualTo(original);
  }

  @Test
  void rebindsNestedDuplicateWhenCanonicalIsAbsentAtThatLocation() throws Exception {
    ObjectNode canonical = subscriptionUsage("usage-main", false);
    ObjectNode duplicate = subscriptionUsage("usage-copy", false);
    ObjectNode catalog = emptyCatalog();
    catalog.withArray("records").add(canonical.deepCopy()).add(duplicate.deepCopy());
    ObjectNode objectRecord =
        JSON.createObjectNode().put("id", "service-entry").put("kind", "objects");
    objectRecord.putArray("properties").add(duplicate.deepCopy());
    objectRecord
        .putArray("contentRecordRefs")
        .add("usage-copy")
        .add("usage-main")
        .add("usage-copy");
    catalog.withArray("records").add(objectRecord);
    findById(catalog.path("objects"), "service-entry")
        .putArray("properties")
        .add(duplicate.deepCopy());

    ObjectNode view = derive(catalog, List.of(verified(canonical), verified(duplicate)));
    ArrayNode nested =
        (ArrayNode)
            findById(view.path("effectiveCatalog").path("objects"), "service-entry")
                .path("properties");

    assertThat(ids(nested)).containsExactly("usage-main");
    assertThat(nested.get(0).path("meaning").asText())
        .isEqualTo("Hours consumed during one service period.");

    JsonNode effectiveObjectRecord =
        findById(view.path("effectiveCatalog").path("records"), "service-entry");
    assertThat(ids(effectiveObjectRecord.path("properties"))).containsExactly("usage-main");
    assertThat(effectiveObjectRecord.path("contentRecordRefs"))
        .containsExactly(JSON.getNodeFactory().textNode("usage-main"));
    assertThat(recordIdentities(view.path("effectiveCatalog").path("records")))
        .containsExactlyInAnyOrder("properties:usage-main", "objects:service-entry");
  }

  @Test
  void aliasReplacementDoesNotDeleteDifferentKindWithSameId() throws Exception {
    ObjectNode canonical = subscriptionUsage("usage-main", false);
    ObjectNode duplicate = subscriptionUsage("usage-copy", false);
    ObjectNode sameIdDifferentKind = JSON.createObjectNode();
    sameIdDifferentKind.put("id", "usage-copy");
    sameIdDifferentKind.put("kind", "dimensions");
    sameIdDifferentKind.put("name", "Hours by service period");
    sameIdDifferentKind.put("meaning", "A grouping of consumed hours by service period.");
    sameIdDifferentKind.putArray("owners").add("service-entry");

    ObjectNode catalog = emptyCatalog();
    catalog
        .withArray("records")
        .add(canonical.deepCopy())
        .add(duplicate.deepCopy())
        .add(sameIdDifferentKind.deepCopy());

    ObjectNode view = derive(catalog, List.of(verified(canonical), verified(duplicate)));

    assertThat(recordIdentities(view.path("effectiveCatalog").path("records")))
        .containsExactlyInAnyOrder("properties:usage-main", "dimensions:usage-copy");
  }

  @Test
  void holdsAliasWhenUntypedReferencesCollideAcrossRecordKinds() throws Exception {
    ObjectNode canonical = subscriptionUsage("usage-main", false);
    ObjectNode duplicate = subscriptionUsage("usage-copy", false);
    ObjectNode dimension = JSON.createObjectNode();
    dimension.put("id", "usage-copy");
    dimension.put("kind", "dimensions");
    dimension.put("name", "Hours by service period");
    dimension.put("meaning", "A grouping of consumed hours by service period.");
    dimension.putArray("owners").add("service-entry");

    ObjectNode catalog = emptyCatalog();
    catalog
        .withArray("records")
        .add(canonical.deepCopy())
        .add(duplicate.deepCopy())
        .add(dimension.deepCopy());
    catalog
        .withArray("scopes")
        .addObject()
        .put("id", "current-period")
        .putArray("records")
        .add("usage-copy");
    catalog
        .withArray("metrics")
        .addObject()
        .put("id", "hours-total")
        .putObject("formula")
        .putArray("operands")
        .add("usage-copy");

    ObjectNode view = derive(catalog, List.of(verified(canonical), verified(duplicate)));

    assertThat(view.path("aliases")).isEmpty();
    assertThat(recordIdentities(view.path("effectiveCatalog").path("records")))
        .containsExactlyInAnyOrder(
            "properties:usage-main", "properties:usage-copy", "dimensions:usage-copy");
    assertThat(view.path("effectiveCatalog").path("scopes").get(0).path("records"))
        .containsExactly(JSON.getNodeFactory().textNode("usage-copy"));
    assertThat(
            view.path("effectiveCatalog").path("metrics").get(0).path("formula").path("operands"))
        .containsExactly(JSON.getNodeFactory().textNode("usage-copy"));
  }

  @Test
  void requiresVerifiedCompleteStateProofAndPreservesAbsentRawFields() throws Exception {
    ObjectNode first = subscriptionUsage("state-proof-a", false);
    ObjectNode second = subscriptionUsage("state-proof-b", false);
    ObjectNode firstEvidence = verified(first);
    ObjectNode secondEvidence = verified(second);
    for (String field : List.of("review", "acceptedReview", "experiment")) {
      ((ObjectNode) firstEvidence.path("rawRecord")).remove(field);
      ((ObjectNode) secondEvidence.path("rawRecord")).remove(field);
    }
    synchronizeCompleteOriginalState(firstEvidence);
    synchronizeCompleteOriginalState(secondEvidence);
    ObjectNode catalog = emptyCatalog();
    catalog.withArray("records").add(first).add(second);

    ObjectNode viewWithAuthenticAbsence = derive(catalog, List.of(firstEvidence, secondEvidence));

    assertThat(aliasMembers(viewWithAuthenticAbsence, "properties", "state-proof-a"))
        .containsExactly("state-proof-a", "state-proof-b");
    assertThat(
            memberEvidence(viewWithAuthenticAbsence, "state-proof-a")
                .path("rawRecord")
                .has("review"))
        .isFalse();

    ObjectNode missingProofA = firstEvidence.deepCopy();
    ObjectNode missingProofB = secondEvidence.deepCopy();
    missingProofA.remove("completeOriginalState");
    missingProofB.remove("completeOriginalState");
    ObjectNode viewWithoutProof = derive(catalog, List.of(missingProofA, missingProofB));

    assertThat(viewWithoutProof.path("aliases"))
        .as("matching incomplete caller data is not a verified state snapshot")
        .isEmpty();

    ObjectNode mismatchedProof = secondEvidence.deepCopy();
    mismatchedProof.set(
        "completeOriginalState", firstEvidence.path("completeOriginalState").deepCopy());
    ObjectNode viewWithMismatchedProof = derive(catalog, List.of(firstEvidence, mismatchedProof));
    assertThat(viewWithMismatchedProof.path("aliases"))
        .as("a proof bound to another raw record cannot authorize the alias")
        .isEmpty();

    first = subscriptionUsage("witness-a", false);
    second = subscriptionUsage("witness-b", false);
    ObjectNode malformedWitnessEvidence = verified(second);
    ((ObjectNode) malformedWitnessEvidence.path("witnesses").get(0)).remove("fileSHA");
    ObjectNode witnessCatalog = emptyCatalog();
    witnessCatalog.withArray("records").add(first).add(second);

    ObjectNode malformedWitnessView =
        derive(witnessCatalog, List.of(verified(first), malformedWitnessEvidence));

    assertThat(malformedWitnessView.path("aliases"))
        .as("a witness without a file digest cannot authorize alias folding")
        .isEmpty();

    ObjectNode incompleteProvenanceEvidence = verified(second);
    ((ObjectNode) incompleteProvenanceEvidence.path("provenance")).remove("recordPointer");
    ObjectNode incompleteProvenanceView =
        derive(witnessCatalog, List.of(verified(first), incompleteProvenanceEvidence));

    assertThat(incompleteProvenanceView.path("aliases"))
        .as("a missing original pointer cannot authorize alias folding")
        .isEmpty();
  }

  @Test
  void quarantinesOnlyTheVerifiedFacetMeaningAndRejectsStaleSiblingPreimage() throws Exception {
    ObjectNode property =
        mappedRecord(
            "usage-meaning", "Current usage meaning", "Unsupported claim about all periods.");
    ObjectNode metric = mappedRecord("usage-metric", "Usage total", "Unsupported ratio wording.");
    metric.put("kind", "metrics");
    metric.put("status", "NOT_ADOPTED");
    metric.putObject("formula").putArray("operands").add("usage-meaning").add("usage-baseline");
    ObjectNode catalog = operationCatalog(property, metric);
    ObjectNode propertyCandidate =
        mappedRecord(
            "usage-meaning", "Current usage meaning", "Unsupported claim about all periods.");
    propertyCandidate.put("kind", "properties");
    propertyCandidate.putArray("owners").add("service-entry");
    ObjectNode metricCandidate =
        mappedRecord("usage-metric", "Usage total", "Unsupported ratio wording.");
    metricCandidate.put("kind", "metrics");
    metricCandidate
        .putObject("formula")
        .putArray("operands")
        .add("usage-meaning")
        .add("usage-baseline");
    ObjectNode propertyEvidence =
        verifiedForProjection(
            propertyCandidate,
            "/answers/0/properties/0",
            "/data/typeViews/0/facets/0/properties/0");
    ObjectNode metricEvidence =
        verifiedForProjection(
            metricCandidate, "/answers/0/metrics/0", "/data/normalizedRecords/metrics/0");
    String propertyMeaning = property.path("meaning").asText();
    ObjectNode original = catalog.deepCopy();

    Object propertyOperation =
        quarantineOperation(
            propertyEvidence, propertyMeaning, null, "decision-quarantine-property");
    Object metricOperation =
        quarantineOperation(
            metricEvidence,
            "A stale wording that is no longer present.",
            null,
            "decision-stale-metric");
    ObjectNode view =
        deriveWithOperations(
            catalog,
            List.of(propertyEvidence, metricEvidence),
            List.of(propertyOperation, metricOperation));

    JsonNode effective = view.path("effectiveCatalog");
    JsonNode effectiveProperty = atPointer(effective, "/data/typeViews/0/facets/0/properties/0");
    JsonNode effectiveMetric = atPointer(effective, "/data/normalizedRecords/metrics/0");
    assertThat(effectiveProperty.path("meaning").isNull()).isTrue();
    assertThat(effectiveProperty.path("status").asText()).isEqualTo("CURRENT");
    assertThat(effectiveMetric.path("meaning").asText()).isEqualTo("Unsupported ratio wording.");
    assertThat(effectiveMetric.path("status").asText()).isEqualTo("NOT_ADOPTED");
    assertThat(ids(effectiveMetric.path("formula").path("operands")))
        .containsExactly("usage-meaning", "usage-baseline");
    assertThat(view.path("dispositions")).hasSize(2);
    assertThat(view.path("dispositions").get(0).path("status").asText()).isEqualTo("APPLIED");
    assertThat(view.path("dispositions").get(0).path("originalClaim").asText())
        .isEqualTo(propertyMeaning);
    assertThat(view.path("dispositions").get(1).path("status").asText()).isEqualTo("REJECTED");
    assertThat(memberEvidence(view, "usage-meaning").path("rawRecord").path("meaning").asText())
        .isEqualTo(propertyCandidate.path("meaning").asText());
    assertThat(catalog).isEqualTo(original);
  }

  @Test
  void bindsOnlyAnExistingContentDefinitionAtItsVerifiedFacetPointer() throws Exception {
    ObjectNode property =
        mappedRecord("usage-property", "Usage hours", "Hours recorded for this service item.");
    property.put("kind", "properties");
    ObjectNode catalog = operationCatalog(property, null);
    ObjectNode content = catalog.withArray("objects").addObject();
    content.put("id", "service-content");
    content.put("displayRole", "CONTENT");
    content.put("contentParent", "service-entry");
    ObjectNode definition =
        mappedRecord("usage-definition", "Usage hours", "Hours recorded for one service item.");
    definition.put("kind", "properties");
    definition.putArray("owners").add("service-content");
    catalog.withArray("records").add(definition);

    ObjectNode candidate =
        mappedRecord("usage-property", "Usage hours", "Hours recorded for this service item.");
    candidate.put("kind", "properties");
    candidate.putArray("owners").add("service-entry");
    ObjectNode evidence =
        verifiedForProjection(
            candidate, "/answers/0/properties/0", "/data/typeViews/0/facets/0/properties/0");
    String name = property.path("name").asText();
    String meaning = property.path("meaning").asText();
    ObjectNode original = catalog.deepCopy();
    Object operation =
        bindOperation(
            evidence, property, "service-content", "usage-definition", "decision-bind-definition");

    ObjectNode view = deriveWithOperations(catalog, List.of(evidence), List.of(operation));

    JsonNode effectiveProperty =
        atPointer(view.path("effectiveCatalog"), "/data/typeViews/0/facets/0/properties/0");
    assertThat(effectiveProperty.path("contentRef").asText()).isEqualTo("service-content");
    assertThat(effectiveProperty.path("definitionRef").asText()).isEqualTo("usage-definition");
    assertThat(effectiveProperty.path("name").asText()).isEqualTo(name);
    assertThat(effectiveProperty.path("meaning").asText()).isEqualTo(meaning);
    assertThat(view.path("dispositions").get(0).path("status").asText()).isEqualTo("APPLIED");
    assertThat(catalog).isEqualTo(original);
  }

  private static ObjectNode emptyCatalog() {
    ObjectNode catalog = JSON.createObjectNode().put("schemaVersion", "synthetic-business-view-v1");
    catalog.putArray("records");
    catalog
        .putArray("objects")
        .addObject()
        .put("id", "service-entry")
        .put("name", "Subscription entry");
    catalog.putArray("relations");
    catalog.putArray("metrics");
    catalog.putArray("scopes");
    catalog.putArray("scenarios");
    return catalog;
  }

  private static ObjectNode subscriptionUsage(String id, boolean reverseObjectKeys) {
    ObjectNode record = JSON.createObjectNode();
    if (reverseObjectKeys) {
      record
          .putArray("conditions")
          .add("only for an active service period")
          .add("measured per entry");
      record
          .putArray("fields")
          .addObject()
          .put("meaning", "hours used")
          .put("target", "service entry")
          .put("source", "UsageEntry.hours");
      record.putArray("owners").add("service-entry");
      record.put("valueType", "decimal");
      record.put("meaning", "Hours consumed during one service period.");
      record.put("name", "Consumed hours");
      record.put("kind", "properties");
      record.put("id", id);
    } else {
      record.put("id", id);
      record.put("kind", "properties");
      record.put("name", "Consumed hours");
      record.put("meaning", "Hours consumed during one service period.");
      record.put("valueType", "decimal");
      record.putArray("owners").add("service-entry");
      record
          .putArray("fields")
          .addObject()
          .put("source", "UsageEntry.hours")
          .put("target", "service entry")
          .put("meaning", "hours used");
      record
          .putArray("conditions")
          .add("only for an active service period")
          .add("measured per entry");
    }
    return record;
  }

  private static ObjectNode verified(ObjectNode catalogRecord) {
    String id = catalogRecord.path("id").asText();
    ObjectNode raw = catalogRecord.deepCopy();
    raw.remove("id");
    raw.put("key", id);
    raw.put("authorKind", "REAL_MODEL_ANSWER");
    raw.putObject("review").put("status", "REVIEWED_CANDIDATE").put("acceptedByModel", true);
    raw.put("acceptedReview", false);
    raw.putObject("experiment")
        .put("publicationStatus", "CANDIDATE")
        .put("formalAdmission", 0)
        .put("evidenceStatus", "NOT_SEMANTICALLY_ACCEPTED");
    raw.putNull("quarantined");
    raw.putNull("evidenceStatus");
    raw.putNull("sourceReviewState");

    ObjectNode facet = JSON.createObjectNode();
    facet.put("kind", catalogRecord.path("kind").asText());
    facet.put("recordRef", id);
    facet.put("status", "VERIFIED");
    facet.put("originalAssessment", "VERIFIED");
    facet.put("confirmedError", false);
    facet.put("ownerRef", catalogRecord.path("owners").path(0).asText());
    facet.put("effectiveOwnerRef", catalogRecord.path("owners").path(0).asText());
    facet.putObject("missingEvidence").put("required", false).put("classification", "NONE");
    facet
        .putObject("historicalCitation")
        .put("present", false)
        .putNull("status")
        .put("verificationStatus", "ALL_ORIGINAL_QUOTES_EXACTLY_PRESENT");

    ObjectNode sourceBasis = JSON.createObjectNode();
    sourceBasis.put("sourceVersionId", "snapshot:synthetic-service-source");
    sourceBasis.put("manifestSHA", "a".repeat(64));

    ObjectNode provenance = JSON.createObjectNode();
    provenance.put("buildTask", "read-" + id);
    provenance.put("recordPointer", "/records/" + id);
    provenance.put("originalKey", id);
    provenance.put("requestPath", "fixture/" + id + "/request.json");
    provenance.put("responsePath", "fixture/" + id + "/response.json");
    provenance.put("sourceMapPath", "fixture/" + id + "/source-map.json");
    provenance.put("responseFingerprint", sha256("response-" + id));

    ObjectNode witness = JSON.createObjectNode();
    witness.put("key", "w-" + id);
    witness.put("sourceRelativePath", "fixtures/service/" + id + ".java");
    witness.put("fileSHA", "b".repeat(64));
    witness.put("textSHA", "c".repeat(64));
    witness.put("startLine", 1);
    witness.put("endLine", 1);

    ObjectNode evidence = JSON.createObjectNode();
    evidence.put("kind", catalogRecord.path("kind").asText());
    evidence.put("id", id);
    evidence.set("rawRecord", raw);
    evidence.set("facet", facet);
    evidence.set("sourceBasis", sourceBasis);
    evidence.set("provenance", provenance);
    evidence.putArray("witnesses").add(witness);
    evidence.set("completeOriginalState", raw.deepCopy());
    return evidence;
  }

  private static void setLifecycleFlags(ObjectNode evidence, List<String> flags, String falseFlag) {
    ObjectNode raw = (ObjectNode) evidence.path("rawRecord");
    for (String flag : flags) {
      raw.put(flag, !flag.equals(falseFlag));
    }
    synchronizeCompleteOriginalState(evidence);
  }

  private static void synchronizeCompleteOriginalState(ObjectNode evidence) {
    evidence.set("completeOriginalState", evidence.path("rawRecord").deepCopy());
  }

  private static ObjectNode derive(ObjectNode catalog, List<ObjectNode> evidence) throws Exception {
    Class<?> deriver = type(DERIVER);
    Class<?> verifiedRecord = type(DERIVER + "$VerifiedRecord");
    Class<?> verifiedState = type(DERIVER + "$VerifiedState");
    Class<?> snapshotType = type(DERIVER + "$VerifiedReviewSnapshot");
    Class<?> contextType = type(DERIVER + "$VerifiedViewContext");
    Class<?> planType = type(DERIVER + "$ReviewedViewPlan");
    Class<?> derivedType = type(DERIVER + "$DerivedView");

    Constructor<?> recordConstructor =
        verifiedRecord.getDeclaredConstructor(
            String.class,
            String.class,
            ObjectNode.class,
            ObjectNode.class,
            ObjectNode.class,
            ObjectNode.class,
            List.class,
            verifiedState);
    recordConstructor.setAccessible(true);
    Constructor<?> stateConstructor = verifiedState.getDeclaredConstructor(ObjectNode.class);
    stateConstructor.setAccessible(true);
    List<Object> verifiedRecords = new ArrayList<>();
    for (ObjectNode item : evidence) {
      List<ObjectNode> witnesses = new ArrayList<>();
      item.path("witnesses").forEach(witness -> witnesses.add((ObjectNode) witness.deepCopy()));
      verifiedRecords.add(
          recordConstructor.newInstance(
              item.path("kind").asText(),
              item.path("id").asText(),
              (ObjectNode) item.path("rawRecord").deepCopy(),
              (ObjectNode) item.path("facet").deepCopy(),
              (ObjectNode) item.path("sourceBasis").deepCopy(),
              (ObjectNode) item.path("provenance").deepCopy(),
              witnesses,
              item.has("completeOriginalState")
                  ? stateConstructor.newInstance(
                      (ObjectNode) item.path("completeOriginalState").deepCopy())
                  : null));
    }

    Constructor<?> snapshotConstructor = snapshotType.getDeclaredConstructor(List.class);
    snapshotConstructor.setAccessible(true);
    Object snapshot = snapshotConstructor.newInstance(verifiedRecords);
    Method fromVerifiedEvidence =
        contextType.getDeclaredMethod("fromVerifiedEvidence", ObjectNode.class, snapshotType);
    fromVerifiedEvidence.setAccessible(true);
    Object context = invoke(fromVerifiedEvidence, null, catalog.deepCopy(), snapshot);
    Method emptyPlan = planType.getDeclaredMethod("empty");
    emptyPlan.setAccessible(true);
    Object plan = invoke(emptyPlan, null);
    Method derive = deriver.getDeclaredMethod("derive", contextType, planType);
    derive.setAccessible(true);
    Object derived = invoke(derive, null, context, plan);
    Method toJson = derivedType.getDeclaredMethod("toJson");
    toJson.setAccessible(true);
    return (ObjectNode) invoke(toJson, derived);
  }

  private static ObjectNode deriveWithOperations(
      ObjectNode catalog, List<ObjectNode> evidence, List<Object> decisions) throws Exception {
    Class<?> deriver = type(DERIVER);
    Class<?> verifiedRecord = type(DERIVER + "$VerifiedRecord");
    Class<?> verifiedState = type(DERIVER + "$VerifiedState");
    Class<?> snapshotType = type(DERIVER + "$VerifiedReviewSnapshot");
    Class<?> contextType = type(DERIVER + "$VerifiedViewContext");
    Class<?> planType = type(DERIVER + "$ReviewedViewPlan");
    Class<?> derivedType = type(DERIVER + "$DerivedView");
    Class<?> operationType = type(DERIVER + "$ReviewedOperation");
    Class<?> decisionType = type(DERIVER + "$VerifiedDecision");

    Constructor<?> recordConstructor =
        verifiedRecord.getDeclaredConstructor(
            String.class,
            String.class,
            ObjectNode.class,
            ObjectNode.class,
            ObjectNode.class,
            ObjectNode.class,
            List.class,
            verifiedState);
    recordConstructor.setAccessible(true);
    Constructor<?> stateConstructor = verifiedState.getDeclaredConstructor(ObjectNode.class);
    stateConstructor.setAccessible(true);
    List<Object> verifiedRecords = new ArrayList<>();
    for (ObjectNode item : evidence) {
      List<ObjectNode> witnesses = new ArrayList<>();
      item.path("witnesses").forEach(witness -> witnesses.add((ObjectNode) witness.deepCopy()));
      verifiedRecords.add(
          recordConstructor.newInstance(
              item.path("kind").asText(),
              item.path("id").asText(),
              (ObjectNode) item.path("rawRecord").deepCopy(),
              (ObjectNode) item.path("facet").deepCopy(),
              (ObjectNode) item.path("sourceBasis").deepCopy(),
              (ObjectNode) item.path("provenance").deepCopy(),
              witnesses,
              item.has("completeOriginalState")
                  ? stateConstructor.newInstance(
                      (ObjectNode) item.path("completeOriginalState").deepCopy())
                  : null));
    }
    Constructor<?> snapshotConstructor = snapshotType.getDeclaredConstructor(List.class);
    snapshotConstructor.setAccessible(true);
    Object snapshot = snapshotConstructor.newInstance(verifiedRecords);
    Method fromVerifiedEvidence =
        contextType.getDeclaredMethod("fromVerifiedEvidence", ObjectNode.class, snapshotType);
    fromVerifiedEvidence.setAccessible(true);
    Object context = invoke(fromVerifiedEvidence, null, catalog.deepCopy(), snapshot);

    Constructor<?> decisionConstructor =
        decisionType.getDeclaredConstructor(operationType, ObjectNode.class);
    decisionConstructor.setAccessible(true);
    List<Object> verifiedDecisions = new ArrayList<>();
    for (Object decision : decisions) {
      if (!decisionType.isInstance(decision)) {
        throw new AssertionError("expected an internally verified decision fixture");
      }
      verifiedDecisions.add(decision);
    }
    Method fromVerifiedDecisions = planType.getDeclaredMethod("fromVerifiedDecisions", List.class);
    fromVerifiedDecisions.setAccessible(true);
    Object plan = invoke(fromVerifiedDecisions, null, verifiedDecisions);
    Method derive = deriver.getDeclaredMethod("derive", contextType, planType);
    derive.setAccessible(true);
    Object derived = invoke(derive, null, context, plan);
    Method toJson = derivedType.getDeclaredMethod("toJson");
    toJson.setAccessible(true);
    return (ObjectNode) invoke(toJson, derived);
  }

  private static ObjectNode operationCatalog(ObjectNode property, ObjectNode metric) {
    ObjectNode catalog = emptyCatalog();
    ObjectNode propertyRecord = property.deepCopy();
    propertyRecord.put("kind", "properties");
    catalog.withArray("records").add(propertyRecord);

    ObjectNode data = catalog.putObject("data");
    ObjectNode typeView = data.putArray("typeViews").addObject();
    typeView.put("viewKey", "service-view");
    ObjectNode facet = typeView.putArray("facets").addObject();
    facet.put("facetKey", "usage-facet");
    ObjectNode projectedProperty = property.deepCopy();
    projectedProperty.put("kind", "properties");
    facet.putArray("properties").add(projectedProperty);
    if (metric != null) {
      ObjectNode metricRecord = metric.deepCopy();
      metricRecord.put("kind", "metrics");
      catalog.withArray("records").add(metricRecord);
      data.putObject("normalizedRecords").putArray("metrics").add(metric.deepCopy());
    }
    return catalog;
  }

  private static ObjectNode mappedRecord(String id, String name, String meaning) {
    ObjectNode record = JSON.createObjectNode();
    record.put("id", id);
    record.put("name", name);
    record.put("meaning", meaning);
    record.put("status", "CURRENT");
    record.putArray("owners").add("service-entry");
    return record;
  }

  private static ObjectNode verifiedForProjection(
      ObjectNode record, String recordPointer, String projectionPointer) {
    ObjectNode evidence = verified(record);
    ObjectNode provenance = (ObjectNode) evidence.path("provenance");
    provenance.put("buildTask", "review-task-" + evidence.path("id").asText());
    provenance.put("recordPointer", recordPointer);
    provenance.put("responseFingerprint", sha256("response-" + evidence.path("id").asText()));
    provenance.put("projectionPointer", projectionPointer);
    return evidence;
  }

  private static Object quarantineOperation(
      ObjectNode evidence, String beforeValue, String definitionRef, String decisionId)
      throws Exception {
    Object target = targetRef(evidence);
    String beforeSha256 = sha256Canonical(JSON.getNodeFactory().textNode(beforeValue));
    Class<?> authorityType = type(DERIVER + "$ReviewAuthority");
    @SuppressWarnings({"rawtypes", "unchecked"})
    Object authority = Enum.valueOf((Class<? extends Enum>) authorityType, "FINITE_SOURCE_REVIEW");
    Class<?> targetType = type(DERIVER + "$TargetRef");
    Class<?> operationType = type(DERIVER + "$QuarantineMeaning");
    Constructor<?> constructor =
        operationType.getDeclaredConstructor(
            targetType, String.class, authorityType, List.class, String.class);
    constructor.setAccessible(true);
    List<String> evidenceRefs = List.of(evidence.path("witnesses").get(0).path("key").asText());
    Object operation =
        constructor.newInstance(target, beforeSha256, authority, evidenceRefs, definitionRef);
    ObjectNode receipt =
        decisionReceipt(
            evidence,
            decisionId,
            "QUARANTINE_MEANING",
            beforeSha256,
            evidenceRefs,
            definitionRef,
            null);
    return verifiedDecision(operation, receipt);
  }

  private static Object bindOperation(
      ObjectNode evidence,
      ObjectNode targetRecord,
      String contentRef,
      String definitionRef,
      String decisionId)
      throws Exception {
    Object target = targetRef(evidence);
    String beforeSha256 = sha256Canonical(targetRecord);
    Class<?> authorityType = type(DERIVER + "$ReviewAuthority");
    @SuppressWarnings({"rawtypes", "unchecked"})
    Object authority = Enum.valueOf((Class<? extends Enum>) authorityType, "FINITE_SOURCE_REVIEW");
    Class<?> targetType = type(DERIVER + "$TargetRef");
    Class<?> operationType = type(DERIVER + "$BindExistingDefinition");
    Constructor<?> constructor =
        operationType.getDeclaredConstructor(
            targetType, String.class, authorityType, List.class, String.class, String.class);
    constructor.setAccessible(true);
    List<String> evidenceRefs = List.of(evidence.path("witnesses").get(0).path("key").asText());
    Object operation =
        constructor.newInstance(
            target, beforeSha256, authority, evidenceRefs, contentRef, definitionRef);
    ObjectNode receipt =
        decisionReceipt(
            evidence,
            decisionId,
            "BIND_EXISTING_DEFINITION",
            beforeSha256,
            evidenceRefs,
            definitionRef,
            contentRef);
    return verifiedDecision(operation, receipt);
  }

  private static Object targetRef(ObjectNode evidence) throws Exception {
    JsonNode provenance = evidence.path("provenance");
    Class<?> targetType = type(DERIVER + "$TargetRef");
    Constructor<?> constructor =
        targetType.getDeclaredConstructor(
            String.class, String.class, String.class, String.class, String.class);
    constructor.setAccessible(true);
    return constructor.newInstance(
        provenance.path("buildTask").asText(),
        evidence.path("kind").asText(),
        provenance.path("recordPointer").asText(),
        provenance.path("responseFingerprint").asText(),
        provenance.path("projectionPointer").asText());
  }

  private static ObjectNode decisionReceipt(
      ObjectNode evidence,
      String decisionId,
      String kind,
      String beforeSha256,
      List<String> evidenceRefs,
      String definitionRef,
      String contentRef) {
    JsonNode provenance = evidence.path("provenance");
    ObjectNode receipt =
        JSON.createObjectNode()
            .put("decisionId", decisionId)
            .put("disposition", "ACCEPTED")
            .put("authority", "FINITE_SOURCE_REVIEW")
            .put("kind", kind)
            .put("beforeSha256", beforeSha256);
    ObjectNode target = receipt.putObject("target");
    target.put("taskRef", provenance.path("buildTask").asText());
    target.put("category", evidence.path("kind").asText());
    target.put("recordPointer", provenance.path("recordPointer").asText());
    target.put("responseFingerprint", provenance.path("responseFingerprint").asText());
    target.put("projectionPointer", provenance.path("projectionPointer").asText());
    ArrayNode refs = receipt.putArray("evidenceRefs");
    evidenceRefs.forEach(refs::add);
    if (definitionRef == null) receipt.putNull("definitionRef");
    else receipt.put("definitionRef", definitionRef);
    if (contentRef != null) receipt.put("contentRef", contentRef);
    return receipt;
  }

  private static Object verifiedDecision(Object operation, ObjectNode receipt) throws Exception {
    Class<?> operationType = type(DERIVER + "$ReviewedOperation");
    Class<?> decisionType = type(DERIVER + "$VerifiedDecision");
    Constructor<?> constructor =
        decisionType.getDeclaredConstructor(operationType, ObjectNode.class);
    constructor.setAccessible(true);
    return constructor.newInstance(operation, receipt);
  }

  private static JsonNode atPointer(JsonNode value, String pointer) {
    return value.at(pointer);
  }

  private static String sha256Canonical(JsonNode value) {
    byte[] bytes = new CanonicalJsonCodec().encodeCanonical(value).copyToByteArray();
    return sha256(bytes);
  }

  private static Object invoke(Method method, Object receiver, Object... arguments)
      throws Exception {
    try {
      return method.invoke(receiver, arguments);
    } catch (InvocationTargetException exception) {
      Throwable cause = exception.getCause();
      if (cause instanceof Exception checked) {
        throw checked;
      }
      if (cause instanceof Error error) {
        throw error;
      }
      throw exception;
    }
  }

  private static Class<?> type(String name) {
    try {
      return Class.forName(name);
    } catch (ClassNotFoundException exception) {
      throw new AssertionError("Expected production seam to exist: " + name, exception);
    }
  }

  private static List<String> aliasMembers(ObjectNode view, String kind, String canonical) {
    for (JsonNode alias : view.path("aliases")) {
      if (kind.equals(alias.path("kind").asText())
          && canonical.equals(alias.path("canonical").asText())) {
        return ids(alias.path("members"));
      }
    }
    return List.of();
  }

  private static List<JsonNode> aliasContaining(ObjectNode view, String id) {
    List<JsonNode> result = new ArrayList<>();
    for (JsonNode alias : view.path("aliases")) {
      if (ids(alias.path("members")).contains(id)) {
        result.add(alias);
      }
    }
    return result;
  }

  private static JsonNode memberEvidence(ObjectNode view, String id) {
    for (JsonNode evidence : view.path("memberEvidence")) {
      if (id.equals(evidence.path("id").asText())) {
        return evidence;
      }
    }
    throw new AssertionError("No retained member evidence for " + id);
  }

  private static ObjectNode findById(JsonNode values, String id) {
    for (JsonNode value : values) {
      if (id.equals(value.path("id").asText())) {
        return (ObjectNode) value;
      }
    }
    throw new AssertionError("No record with id " + id);
  }

  private static List<String> ids(JsonNode values) {
    List<String> result = new ArrayList<>();
    for (JsonNode value : values) {
      result.add(value.isTextual() ? value.asText() : value.path("id").asText());
    }
    return result;
  }

  private static List<String> recordIdentities(JsonNode values) {
    List<String> identities = new ArrayList<>();
    values.forEach(
        value -> identities.add(value.path("kind").asText() + ":" + value.path("id").asText()));
    return identities;
  }

  private static ObjectNode readFixture(String resource) throws IOException {
    try (InputStream input =
        OntologyBusinessViewDerivationTest.class.getResourceAsStream(resource)) {
      if (input == null) {
        throw new IOException("missing fixture: " + resource);
      }
      return (ObjectNode) JSON.readTree(input);
    }
  }

  private static ObjectNode catalogFromFixture(ObjectNode fixture) {
    ObjectNode catalog = emptyCatalog();
    catalog.set("records", fixture.path("catalogRecords").deepCopy());
    for (JsonNode record : fixture.path("catalogRecords")) {
      for (JsonNode owner : record.path("owners")) {
        String ownerId = owner.asText();
        if (ids(catalog.path("objects")).contains(ownerId)) {
          continue;
        }
        catalog
            .withArray("objects")
            .addObject()
            .put("id", ownerId)
            .put("name", "bounded owner " + ownerId);
      }
    }
    return catalog;
  }

  private static List<ObjectNode> evidenceFromFixture(ObjectNode fixture) {
    List<ObjectNode> evidence = new ArrayList<>();
    fixture
        .path("evidence")
        .forEach(
            item -> {
              ObjectNode copied = (ObjectNode) item.deepCopy();
              copied.set("completeOriginalState", copied.path("rawRecord").deepCopy());
              evidence.add(copied);
            });
    return evidence;
  }

  private static String sha256(String value) {
    return sha256(value.getBytes(java.nio.charset.StandardCharsets.UTF_8));
  }

  private static String sha256(byte[] bytes) {
    try {
      byte[] digest = java.security.MessageDigest.getInstance("SHA-256").digest(bytes);
      return java.util.HexFormat.of().formatHex(digest);
    } catch (java.security.NoSuchAlgorithmException exception) {
      throw new AssertionError(exception);
    }
  }

  private record GuardDifference(
      String name,
      java.util.function.Predicate<ObjectNode> precondition,
      Consumer<ObjectNode> mutation) {}
}
