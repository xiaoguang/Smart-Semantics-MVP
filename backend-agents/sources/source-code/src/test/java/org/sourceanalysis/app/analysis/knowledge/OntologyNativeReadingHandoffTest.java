package org.sourceanalysis.app.analysis.knowledge;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.file.Path;
import java.nio.file.Files;
import java.nio.charset.StandardCharsets;
import org.sourceanalysis.app.artifact.AnalysisStepModuleAddress;
import org.sourceanalysis.app.artifact.ImmutableBytes;
import org.sourceanalysis.app.adapter.provider.StructuredModelRawCapture;
import org.sourceanalysis.app.runtime.modeljob.PrivateModelJobResultStore;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;

/** Exercises the native handoff against the existing real canonical-store streaming fixture. */
class OntologyNativeReadingHandoffTest {
  @TempDir Path directory;

  @Test void capturedUsesPreservePurposeOrderAndStateWithoutCarryingTheRequestTree() {
    ObjectNode input=com.fasterxml.jackson.databind.node.JsonNodeFactory.instance.objectNode();input.putObject("task").put("taskRef","local:one");
    var uses=input.putArray("uses");
    uses.addObject().put("useRef","use:one").put("role","PAGE_OPERATION").put("pagePath","ui/Request.vue")
        .put("httpMethod","POST").put("resolvedPath","/requests/save").put("candidateState","CANDIDATE")
        .putArray("argumentBindings").addObject().put("parameterIndex",0).put("expression","formData");
    uses.addObject().put("useRef","use:selection").put("role","SOURCE_SELECTION").put("selectionRef","selection:one")
        .putArray("parentUseRefs").add("use:one");
    input.putArray("bodyStore").addObject().put("text","Source body must not be copied into a use context");
    ObjectNode capture=com.fasterxml.jackson.databind.node.JsonNodeFactory.instance.objectNode().put("taskRef","local:one");
    capture.putObject("request").put("untrustedInputBase64",java.util.Base64.getEncoder().encodeToString(new CanonicalJsonCodec().encodeCanonical(input).copyToByteArray()));
    var projected=OntologyNativeReadingHandoff.capturedBusinessUses(capture,"local:one");
    assertThat(projected).isEqualTo(uses);
    assertThat(projected.toString()).doesNotContain("bodyStore","Source body must");
    ((ObjectNode)projected.get(0)).put("candidateState","CONFIRMED");
    assertThat(OntologyNativeReadingHandoff.capturedBusinessUses(capture,"local:one")).isEqualTo(uses);
    assertThatThrownBy(()->OntologyNativeReadingHandoff.capturedBusinessUses(capture,"local:other")).isInstanceOf(IllegalArgumentException.class);
    var missing=input.deepCopy();missing.remove("uses");
    ((ObjectNode)capture.path("request")).put("untrustedInputBase64",java.util.Base64.getEncoder().encodeToString(new CanonicalJsonCodec().encodeCanonical(missing).copyToByteArray()));
    assertThatThrownBy(()->OntologyNativeReadingHandoff.capturedBusinessUses(capture,"local:one")).isInstanceOf(IllegalArgumentException.class);
  }

  @Test void issueGuidedPublicationCannotMasqueradeAsLegacyNativeOutput() throws Exception {
    Method schema, policies;
    try {
      schema = OntologyNativeReadingHandoff.class.getMethod("publicationSchema", String.class, boolean.class);
      policies = OntologyNativeReadingHandoff.class.getMethod("publicationPolicies", CanonicalJsonCodec.class, boolean.class);
    } catch (NoSuchMethodException absent) { throw new AssertionError("Issue-guided output requires a distinct exact reader contract before writing", absent); }
    var registry = (org.sourceanalysis.app.artifact.CanonicalArtifactPolicyRegistry) policies.invoke(null, new CanonicalJsonCodec(), true);
    String format = (String) schema.invoke(null, "catalog", true);
    assertThat(format).isEqualTo("ontology-catalog-from-issue-guided-native-review");
    assertThat(registry.resolve(new org.sourceanalysis.app.artifact.ArtifactPolicyKey(OntologyCatalogPublisher.CATALOG_TYPE, format))).isNotNull();
    assertThat(OntologyNativeReadingHandoff.recipeForPublicationOwner("ontology-issue-guided-native-review", "ontology-execution-issue-guided-native-review"))
        .isEqualTo("native-review-with-protected-repair");
    org.assertj.core.api.Assertions.assertThatThrownBy(() -> OntologyNativeReadingHandoff.recipeForPublicationOwner("ontology-reviewed-native-readings", "ontology-execution-issue-guided-native-review"))
        .isInstanceOf(IllegalArgumentException.class);
    org.assertj.core.api.Assertions.assertThatThrownBy(() -> registry.resolve(new org.sourceanalysis.app.artifact.ArtifactPolicyKey(OntologyCatalogPublisher.CATALOG_TYPE, OntologyNativeReadingHandoff.publicationSchema("catalog"))))
        .isInstanceOf(org.sourceanalysis.app.artifact.ArtifactStoreException.class);
  }

  @Test void nativePublicationPoliciesUseExactFormatsAndOnlyTheirNativeOwner() throws Exception {
    Method schema, policies, owner;
    try {
      schema = OntologyNativeReadingHandoff.class.getMethod("publicationSchema", String.class);
      policies = OntologyNativeReadingHandoff.class.getMethod("publicationPolicies", CanonicalJsonCodec.class);
      owner = OntologyNativeReadingHandoff.class.getMethod("recipeForPublicationOwner", String.class, String.class);
    } catch (NoSuchMethodException absent) { throw new AssertionError("Native publication needs its own exact five-format policy and owner", absent); }
    var registry = (org.sourceanalysis.app.artifact.CanonicalArtifactPolicyRegistry) policies.invoke(null, new CanonicalJsonCodec());
    for (var mapping : List.of(new String[]{"catalog", OntologyCatalogPublisher.CATALOG_TYPE},
        new String[]{"coverage", OntologyCatalogPublisher.COVERAGE_TYPE}, new String[]{"admission", OntologyCatalogPublisher.ADMISSION_TYPE},
        new String[]{"log", OntologyCatalogPublisher.REFINEMENT_TYPE}, new String[]{"source-map", OntologyCatalogPublisher.SOURCE_MAP_TYPE})) {
      String format = (String) schema.invoke(null, mapping[0]);
      assertThat(format).isEqualTo("ontology-" + mapping[0] + "-from-reviewed-native-readings");
      var policy = registry.resolve(new org.sourceanalysis.app.artifact.ArtifactPolicyKey(mapping[1], format));
      assertThat(policy.publicContentExposure()).isEqualTo(Set.of("log", "source-map").contains(mapping[0])
          ? org.sourceanalysis.app.artifact.PublicContentExposure.METADATA_ONLY
          : org.sourceanalysis.app.artifact.PublicContentExposure.PATH_FREE_COMPLETE_UTF8);
    }
    assertThat(owner.invoke(null, "ontology-reviewed-native-readings", "ontology-execution-read-review-adopt-native"))
        .isEqualTo("native-first-reading-with-independent-review");
    org.assertj.core.api.Assertions.assertThatThrownBy(() -> owner.invoke(null, "v31", "ontology-execution-read-review-adopt-native"))
        .hasCauseInstanceOf(IllegalArgumentException.class);
    org.assertj.core.api.Assertions.assertThatThrownBy(() -> owner.invoke(null, "ontology-reviewed-native-readings", "model-job-execution-config-v35"))
        .hasCauseInstanceOf(IllegalArgumentException.class);
  }

  @Test void preservesAllTenCategoriesWithoutPromotingContractInvalidSiblings() throws Exception {
    withSelection(selection -> {
      ObjectNode result = select(selection);
      assertThat(result.path("records")).hasSize(22);
      assertThat(result.path("tasks")).hasSize(2);
      assertThat(result.at("/tasks/0/contractComplete").asBoolean()).isFalse();
      assertThat(result.path("sourceAuthentication").asText()).isEqualTo("PUBLICATION_ONLY");
      for (JsonNode row : result.path("records")) {
        assertThat(row.path("semanticReviewState").asText()).isEqualTo("CANDIDATE_UNREVIEWED");
        assertThat(row.path("nativeRef").path("path").asText()).startsWith("/ontology/");
        assertThat(row.path("nativeValue").path("name").asText()).isEqualTo("Shared label");
        assertThat(row.path("recordRef").asText()).startsWith("native-record:");
      }
      assertThat(result.path("records").findValuesAsText("category")).contains(
          "entities", "identities", "properties", "relations", "actions", "rules",
          "processes", "dimensions", "measures", "metrics");
    });
  }

  @Test void keepsSameLabelsSeparateAndReturnsDefensiveDeterministicValues() throws Exception {
    withSelection(selection -> {
      ObjectNode first = select(selection), second = select(selection);
      assertThat(first).isEqualTo(second);
      assertThat(first.path("records").findValuesAsText("recordRef")).doesNotHaveDuplicates();
      ((ObjectNode) first.path("records").get(0).path("nativeValue")).put("name", "mutated");
      assertThat(select(selection)).isEqualTo(second);
      assertThat(second.toString()).doesNotContain("outputSchema", "preparedSnapshot");
    });
  }

  @Test void isolatedRecordKeepsExactIssuesAndDependenciesWithoutChangingLegacyProjection() throws Exception {
    withSelection(selection -> {
      ObjectNode legacy = select(selection);
      Method method;
      try { method = OntologyNativeReadingHandoff.class.getMethod("selectIssueGuidedRecords", selection.getClass()); }
      catch (NoSuchMethodException absent) { throw new AssertionError("Issue-guided handoff must preserve exact first-layer failures", absent); }
      ObjectNode enriched = (ObjectNode) method.invoke(null, selection);
      JsonNode relation = null, sibling = null;
      for (JsonNode row : enriched.path("records")) {
        if (!row.at("/nativeRef/taskRef").asText().equals("local-a")) continue;
        if (row.at("/nativeRef/path").asText().equals("/ontology/relations/0")) relation = row;
        if (row.at("/nativeRef/path").asText().equals("/ontology/entities/0")) sibling = row;
      }
      assertThat(relation).isNotNull(); assertThat(sibling).isNotNull();
      assertThat(relation.path("recordValidationState").asText()).isEqualTo("ISOLATED");
      assertThat(relation.at("/issues/0/code").asText()).isEqualTo("REFERENCE_ROLE_CONFLICT");
      assertThat(relation.at("/issues/0/fieldPath").asText()).isEqualTo("/ontology/relations/0/toEntityRef");
      assertThat(relation.at("/issues/0/issueRef").asText()).startsWith("native-issue:");
      assertThat(relation.path("dependencyRefs")).hasSize(1);
      assertThat(sibling.path("recordValidationState").asText()).isEqualTo("VALID_FOR_REVIEW");
      assertThat(sibling.path("issues")).isEmpty();
      assertThat(select(selection)).isEqualTo(legacy);
      assertThat(method.invoke(null, selection)).isEqualTo(enriched);
      Method combine;
      try { combine = OntologyNativeReadingHandoff.class.getMethod("combineIssueGuidedRecords", List.class); }
      catch (NoSuchMethodException absent) { throw new AssertionError("Issue-guided chunks need an explicit combined format", absent); }
      ObjectNode combined = (ObjectNode) combine.invoke(null, List.of(selection));
      assertThat(combined.path("schemaVersion").asText()).isEqualTo("ontology-issue-guided-native-handoff");
      assertThat(combined.path("records")).hasSize(enriched.path("records").size());
    }, false, null, null, response -> {}, outcome -> {
      String task = outcome.path("taskRef").asText();
      ObjectNode report = (ObjectNode) outcome.path("validation");
      report.putArray("isolatedRecords"); report.putArray("diagnostics");
      report.putArray("validReferenceCatalog").addObject().put("taskRef", task)
          .put("category", "entities").put("path", "/ontology/entities/0");
      if (task.equals("local-a")) {
        report.withArray("isolatedRecords").addObject().put("taskRef", task)
            .put("category", "relations").put("path", "/ontology/relations/0");
        report.withArray("diagnostics").addObject().put("layer", "references")
            .put("code", "REFERENCE_ROLE_CONFLICT").put("targetRef", "/ontology/relations/0/toEntityRef")
            .put("severity", "ERROR").put("expected", "exact selected role").put("actual", "different role").putArray("sourceRefs");
      }
    });
  }

  @Test void unmappedDiagnosticCannotSilentlyBecomeAnEffectiveCandidate() throws Exception {
    withSelection(selection -> {
      Method method;
      try { method = OntologyNativeReadingHandoff.class.getMethod("selectIssueGuidedRecords", selection.getClass()); }
      catch (NoSuchMethodException absent) { throw new AssertionError("Unmapped diagnostics must remain explicit", absent); }
      ObjectNode result = (ObjectNode) method.invoke(null, selection);
      JsonNode task = result.path("tasks").get(0);
      assertThat(task.path("unmappedDiagnostics")).hasSize(1);
      for (JsonNode row : result.path("records"))
        if (row.at("/nativeRef/taskRef").asText().equals(task.path("taskRef").asText()))
          assertThat(row.path("recordValidationState").asText()).isEqualTo("UNMAPPED_DIAGNOSTIC");
    }, false, null, null, response -> {}, outcome -> {
      ObjectNode report = (ObjectNode) outcome.path("validation");
      report.putArray("diagnostics").addObject().put("code", "UNRESOLVED_OWNER")
          .put("layer", "references").put("targetRef", "/unregistered/path").put("severity", "ERROR");
    });
  }

  @Test void exactProgramOwnerKeepsAnAncestorPositionFromPoisoningIndependentRecords() throws Exception {
    withSelection(selection -> {
      ObjectNode result = OntologyNativeReadingHandoff.selectIssueGuidedRecords(selection);
      JsonNode relation = null, sibling = null;
      for (JsonNode row : result.path("records")) {
        if (!"local-a".equals(row.at("/nativeRef/taskRef").asText())) continue;
        if ("/ontology/relations/0".equals(row.at("/nativeRef/path").asText())) relation = row;
        if ("/ontology/entities/0".equals(row.at("/nativeRef/path").asText())) sibling = row;
      }
      assertThat(relation).isNotNull();assertThat(sibling).isNotNull();
      assertThat(relation.at("/issues/0/fieldPath").asText()).isEqualTo("/ontology");
      assertThat(relation.path("recordValidationState").asText()).isEqualTo("ISOLATED");
      assertThat(sibling.path("issues")).isEmpty();
      assertThat(sibling.path("recordValidationState").asText()).isEqualTo("VALID_FOR_REVIEW");
      for (JsonNode task : result.path("tasks")) if ("local-a".equals(task.path("taskRef").asText()))
        assertThat(task.path("unmappedDiagnostics")).isEmpty();
    }, false, null, null, response -> {}, outcome -> {
      String task = outcome.path("taskRef").asText();
      ObjectNode report = (ObjectNode) outcome.path("validation");
      report.putArray("isolatedRecords");report.putArray("diagnostics");report.putArray("recordDiagnosticOwners");
      report.putArray("validReferenceCatalog").addObject().put("taskRef", task)
          .put("category", "entities").put("path", "/ontology/entities/0");
      if (task.equals("local-a")) {
        ObjectNode owner = report.withArray("isolatedRecords").addObject().put("taskRef", task)
            .put("category", "relations").put("path", "/ontology/relations/0");
        report.withArray("diagnostics").addObject().put("layer", "references")
            .put("code", "NEUTRAL_BINDING_INVALID").put("targetRef", "/ontology")
            .put("severity", "ERROR").put("expected", "one consistent binding").put("actual", "inconsistent").putArray("sourceRefs");
        report.withArray("recordDiagnosticOwners").addObject().put("diagnosticIndex", 0).set("recordRef", owner.deepCopy());
      }
    });
  }

  @Test void unsupportedRecordDirectoryKeepsTheOtherCompleteTask() throws Exception {
    withSelection(selection -> {
      ObjectNode result = select(selection);
      assertThat(result.path("records")).hasSize(11);
      assertThat(result.at("/tasks/0/disposition").asText()).isEqualTo("UNAVAILABLE_RECORD_DIRECTORY");
      assertThat(result.at("/tasks/0/responseFingerprint").asText()).hasSize(64);
      assertThat(result.at("/tasks/1/disposition").asText()).isEqualTo("CANDIDATE_RECORDS");
    }, true);
  }

  @Test void registeredReadonlyUseContextIsRetainedWithoutCopyingMaterialDiagnostics() throws Exception {
    withSelection(selection -> {
      var result = select(selection);
      for (var task : result.path("tasks")) {
        assertThat(task.path("readingContext").has("entityAliases")).isTrue();
        assertThat(task.path("readingContext").toString()).doesNotContain("NON_LITERAL_ASSIGNMENT", "originalBodies", "outputSchema");
      }
    });
  }

  @Test void projectsTypedOwnersAndEndpointsWithoutInventingParenthood() throws Exception {
    withSelection(selection -> {
      Class<?> owner = Class.forName("org.sourceanalysis.app.analysis.knowledge.OntologyNativeReadingHandoff");
      Method projection;
      try { projection = owner.getMethod("prepareCurrentView", selection.getClass()); }
      catch (NoSuchMethodException missing) { throw new AssertionError("Native current-view projection is missing", missing); }
      ObjectNode view = (ObjectNode) projection.invoke(null, selection);
      assertThat(view.path("projectionState").asText()).isEqualTo("CANDIDATE_UNREVIEWED");
      assertThat(view.path("effectiveCatalog").path("objects")).hasSize(2);
      assertThat(view.path("effectiveCatalog").path("properties")).hasSize(2);
      assertThat(view.path("effectiveCatalog").path("identities")).hasSize(2);
      assertThat(view.path("effectiveCatalog").path("records")).hasSize(20);
      for (JsonNode record : view.path("effectiveCatalog").path("records")) {
        assertThat(record.has("contentParent")).isFalse();
        if (record.path("kind").asText().equals("properties")) {
          assertThat(record.path("ownerRef").asText()).isNotBlank();
          assertThat(record.path("conditions").get(0).asText()).isEqualTo("condition stays ordered");
        }
        if (record.path("kind").asText().equals("relations"))
          assertThat(record.path("fromRef")).isEqualTo(record.path("toRef"));
      }
    });
  }

  @Test void matchesStoredRawAndKeepsASeparateReceiptForAnIncorrectSibling() throws Exception {
    withSelection(selection -> {
      var run = ((AnalysisStepModuleAddress) selection.checkpoint().address()).runId();
      Path root = Files.createDirectory(directory.resolve("native-raw"));
      var store = new PrivateModelJobResultStore(root, run, "ontology-single-entry");
      var codec = new CanonicalJsonCodec();
      for (var outcome : selection.outcomes().values()) {
        String key = OntologyPublicationSupport.sha256Hex(outcome.taskRef().getBytes(StandardCharsets.UTF_8));
        ObjectNode started = com.fasterxml.jackson.databind.node.JsonNodeFactory.instance.objectNode().put("schemaVersion", "ontology-started-v1")
            .put("taskRef", outcome.taskRef()).put("fingerprint", outcome.inputFingerprint());
        store.writeOntologyStarted(key, started);
        ObjectNode response = outcome.response().orElseThrow().toJson();
        if (outcome.taskRef().equals("local-a")) response.put("wrong", "actual mismatch");
        store.writeOntologyRaw(key, StructuredModelRawCapture.fromActual(codec.encodeCanonical(response)));
      }
      Method matcher;
      try { matcher = Class.forName("org.sourceanalysis.app.analysis.knowledge.OntologyNativeReadingHandoff")
          .getMethod("matchNativeRawCaptures", selection.getClass(), PrivateModelJobResultStore.class); }
      catch (NoSuchMethodException missing) { throw new AssertionError("Native raw matching must be available", missing); }
      ObjectNode report = (ObjectNode) matcher.invoke(null, selection, store);
      assertThat(report.path("matched")).hasSize(1);
      assertThat(report.at("/matched/0/taskRef").asText()).isEqualTo("local-c");
      assertThat(report.path("unavailable")).hasSize(1);
      assertThat(report.at("/unavailable/0/reason").asText()).isEqualTo("RAW_RESPONSE_MISMATCH");
      assertThat(report.path("sourceAuthentication").asText()).isEqualTo("SOURCE_PENDING");
    });
  }

  @Test void malformedRawCannotDiscardAnIndependentMatchingAnswer() throws Exception {
    withSelection(selection -> {
      var run = ((AnalysisStepModuleAddress) selection.checkpoint().address()).runId();
      var store = new PrivateModelJobResultStore(Files.createDirectory(directory.resolve("malformed-raw")), run, "ontology-single-entry");
      var codec = new CanonicalJsonCodec();
      for (var outcome : selection.outcomes().values()) {
        String key = OntologyPublicationSupport.sha256Hex(outcome.taskRef().getBytes(StandardCharsets.UTF_8));
        ObjectNode started = com.fasterxml.jackson.databind.node.JsonNodeFactory.instance.objectNode()
            .put("schemaVersion", "ontology-started-v1").put("taskRef", outcome.taskRef())
            .put("fingerprint", outcome.inputFingerprint());
        store.writeOntologyStarted(key, started);
        ImmutableBytes raw = outcome.taskRef().equals("local-a")
            ? ImmutableBytes.copyOf("{broken".getBytes(StandardCharsets.UTF_8))
            : codec.encodeCanonical(outcome.response().orElseThrow().toJson());
        store.writeOntologyRaw(key, StructuredModelRawCapture.fromActual(raw));
      }
      ObjectNode report = OntologyNativeReadingHandoff.matchNativeRawCaptures(selection, store);
      assertThat(report.path("matched")).hasSize(1);
      assertThat(report.at("/matched/0/taskRef").asText()).isEqualTo("local-c");
      assertThat(report.path("unavailable")).hasSize(1);
      assertThat(report.at("/unavailable/0/reason").asText()).isEqualTo("RAW_JSON_INVALID");
    });
  }

  @Test void scopesArePerRealUseAndNeverPerAttributeOrSharedName() throws Exception {
    withSelection(selection -> {
      Method planner;
      try { planner = Class.forName("org.sourceanalysis.app.analysis.knowledge.OntologySecondReadingScopePlanner")
          .getMethod("plan", selection.getClass(), java.util.Map.class); }
      catch (ReflectiveOperationException absent) { throw new AssertionError("Grouped second-reading scope planner is missing", absent); }
      ObjectNode report = (ObjectNode) planner.invoke(null, selection,
          java.util.Map.of("local-a", Set.of("local-a"), "local-c", Set.of("local-c")));
      assertThat(report.path("scopes")).hasSize(2);
      assertThat(report.path("memberCount").asInt()).isEqualTo(22);
      assertThat(report.path("blockedTasks")).isEmpty();
      assertThat(report.at("/scopes/0/primaryRecordRefs")).hasSize(11);
      assertThat(report.at("/scopes/1/primaryRecordRefs")).hasSize(11);
      assertThat(report.path("planningState").asText()).isEqualTo("REQUIRES_SOURCE_AUTHENTICATION");
    });
  }

  @Test void unknownMembershipRemainsBlockedWithoutDroppingIndependentUse() throws Exception {
    withSelection(selection -> {
      ObjectNode report = OntologySecondReadingScopePlanner.plan(selection,
          java.util.Map.of("local-c", Set.of("local-c")));
      assertThat(report.path("scopes")).hasSize(1);
      assertThat(report.path("assignedMemberCount").asInt()).isEqualTo(11);
      assertThat(report.path("unassignedRecordRefs")).hasSize(11);
      assertThat(report.at("/blockedTasks/0/taskRef").asText()).isEqualTo("local-a");
      assertThat(report.at("/blockedTasks/0/reason").asText()).isEqualTo("PURPOSE_MEMBERSHIP_UNAVAILABLE");
    });
  }

  @Test void sameLabelAndForeignRootCannotReassignALocalUse() throws Exception {
    withSelection(selection -> {
      ObjectNode report = OntologySecondReadingScopePlanner.plan(selection,
          java.util.Map.of("local-a", Set.of("local-c"), "local-c", Set.of("local-c")));
      assertThat(report.path("scopes")).hasSize(1);
      assertThat(report.at("/blockedTasks/0/reason").asText()).isEqualTo("LOCAL_ROOT_IDENTITY_MISMATCH");
      org.assertj.core.api.Assertions.assertThatThrownBy(() -> OntologySecondReadingScopePlanner.plan(
          selection, java.util.Map.of("unselected", Set.of("local-c"))))
          .isInstanceOf(IllegalArgumentException.class).hasMessage("SCOPE_MEMBERSHIP_OUTSIDE_SELECTION");
    });
  }

  @Test void scopeMembershipComesFromActualTaskDependencies() throws Exception {
    withSelection(selection -> {
      var tasks = new java.util.ArrayList<org.sourceanalysis.app.analysis.interpretation.ontology.UseTaskManifest.Task>();
      for (var entry : selection.outcomes().entrySet()) tasks.add(
          new org.sourceanalysis.app.analysis.interpretation.ontology.UseTaskManifest.Task(entry.getKey(),
              entry.getValue().kind(), List.of("shared-entry"), List.of("use-" + entry.getKey()),
              List.of(), com.fasterxml.jackson.databind.node.JsonNodeFactory.instance.objectNode()));
      Method planner;
      try { planner = OntologySecondReadingScopePlanner.class.getMethod("plan", selection.getClass(), List.class); }
      catch (NoSuchMethodException absent) { throw new AssertionError("Task graph must produce scope membership", absent); }
      ObjectNode report = (ObjectNode) planner.invoke(null, selection, tasks);
      assertThat(report.path("scopes")).hasSize(2);
      assertThat(report.path("assignedMemberCount").asInt()).isEqualTo(22);
      java.util.Collections.reverse(tasks);
      assertThat(planner.invoke(null, selection, tasks)).isEqualTo(report);
    });
  }

  @Test void publicOutcomeCannotMasqueradeAsAnActualPreparedCapture() throws Exception {
    withSelection(selection -> {
      var run = ((AnalysisStepModuleAddress) selection.checkpoint().address()).runId();
      var journal = new PrivateModelJobResultStore(Files.createDirectory(directory.resolve("prepared-captures")), run, "ontology-single-entry");
      var outcome = selection.outcomes().get("local-a");
      String key = OntologyPublicationSupport.sha256Hex(outcome.taskRef().getBytes(StandardCharsets.UTF_8));
      journal.writeOntologyOutcome(key, outcome.toJson());
      Method match;
      try { match = OntologyNativeReadingHandoff.class.getMethod("matchSavedPreparedOutcomes", selection.getClass(), PrivateModelJobResultStore.class); }
      catch (NoSuchMethodException absent) { throw new AssertionError("Native handoff must check actual prepared captures", absent); }
      ObjectNode report = (ObjectNode) match.invoke(null, selection, journal);
      assertThat(report.path("matched")).isEmpty();
      assertThat(report.at("/unavailable/0/reason").asText()).isEqualTo("PRIVATE_OUTCOME_INVALID");
      assertThat(report.at("/unavailable/1/reason").asText()).isEqualTo("PRIVATE_OUTCOME_UNAVAILABLE");
      assertThat(report.path("sourceAuthentication").asText()).isEqualTo("SOURCE_PENDING");
    });
  }

  @Test void registeredSourceMenusUseVerifiedPhysicalSlicesWithoutSemanticPromotion() throws Exception {
    var digest = org.sourceanalysis.app.artifact.Sha256Digest.parse("a".repeat(64));
    var publication = new org.sourceanalysis.app.artifact.AnalysisStepPublicationReference(
        new org.sourceanalysis.app.artifact.AnalysisStepPublicationAddress(
            org.sourceanalysis.app.artifact.AnalysisRunId.parse("analysis-run:" + "1".repeat(64)),
            org.sourceanalysis.app.artifact.AnalysisStepKey.VERIFIED_SOURCE_INVENTORY),
        org.sourceanalysis.app.artifact.AnalysisStepArtifactRoot.parse("analysis-step-root:" + "a".repeat(64)),
        org.sourceanalysis.app.artifact.AnalysisStepReceiptId.parse("analysis-step-receipt:" + "b".repeat(64)), digest);
    var snapshot = org.sourceanalysis.app.artifact.ArtifactId.parse("snapshot:" + "a".repeat(64));
    var prepared = new org.sourceanalysis.app.analysis.inventory.PreparedSourceReference(snapshot, publication,
        new org.sourceanalysis.app.artifact.ArtifactReference(org.sourceanalysis.app.artifact.ArtifactId.parse("source-preparation-schema-bundle:" + "a".repeat(64)), digest),
        new org.sourceanalysis.app.artifact.ArtifactPolicyRegistryReference(org.sourceanalysis.app.artifact.ArtifactId.parse("artifact-policy-registry:" + "b".repeat(64)), digest));
    var basis = new org.sourceanalysis.app.runtime.SelectedSourceBasis(
        org.sourceanalysis.app.runtime.SelectedSourceBasis.Kind.PREPARED_V1, prepared, null, snapshot, digest);
    var previous = OntologyCurrentPatchMaterialTest.fixture().sources();
    var sources = new org.sourceanalysis.app.analysis.inventory.VerifiedSourceTextSet(
        basis.snapshotId().value(), previous.inventoryScopeKind(), previous.repositoryCompletionEligible(),
        previous.capabilityProfileRef(), previous.sourceInventoryRef(), previous.verifiedSnapshotRef(),
        previous.controls(), previous.documents());
    withSelection(selection -> {
      Method compile;
      try { compile = OntologyNativeReadingHandoff.class.getMethod("compileVerifiedSourceMenus", selection.getClass(),
          org.sourceanalysis.app.runtime.SelectedSourceBasis.class, org.sourceanalysis.app.analysis.inventory.VerifiedSourceTextSet.class); }
      catch (NoSuchMethodException absent) { throw new AssertionError("Native selected sources must be physically verified", absent); }
      ObjectNode report = (ObjectNode) compile.invoke(null, selection, basis, sources);
      assertThat(report.path("sourceMenus")).hasSize(2);
      assertThat(report.at("/sourceMenus/local-a/items")).hasSize(1);
      assertThat(report.at("/sourceMenus/local-a/gaps")).isEmpty();
      assertThat(report.path("semanticReviewState").asText()).isEqualTo("CANDIDATE_UNREVIEWED");
      Method readingSources;
      try { readingSources = OntologyNativeReadingHandoff.class.getMethod("compileReadingSources", selection.getClass(),
          org.sourceanalysis.app.runtime.SelectedSourceBasis.class, org.sourceanalysis.app.analysis.inventory.VerifiedSourceTextSet.class); }
      catch (NoSuchMethodException absent) { throw new AssertionError("Native reading must consume verified physical slices", absent); }
      ObjectNode packet = (ObjectNode) readingSources.invoke(null, selection, basis, sources);
      assertThat(packet.path("sourceUnits")).hasSize(1);
      assertThat(packet.path("codeUnits")).hasSize(1);
      assertThat(packet.path("taskCodeUnits")).hasSize(2);
      assertThat(packet.at("/taskCodeUnits/local-a")).hasSize(1);
      assertThat(packet.at("/sourceUnits/0/text").asText()).isEqualTo(
          new String(sources.documents().get(0).rawUtf8().copyToByteArray(), StandardCharsets.UTF_8));
      assertThat(packet.path("sourceAuthentication").asText()).isEqualTo("REGISTERED_SLICES_ONLY");
      var foreign = new org.sourceanalysis.app.analysis.inventory.VerifiedSourceTextSet(
          "snapshot:" + "f".repeat(64), previous.inventoryScopeKind(), previous.repositoryCompletionEligible(),
          previous.capabilityProfileRef(), previous.sourceInventoryRef(), previous.verifiedSnapshotRef(),
          previous.controls(), previous.documents());
      org.assertj.core.api.Assertions.assertThatThrownBy(() -> compile.invoke(null, selection, basis, foreign))
          .hasCauseInstanceOf(IllegalArgumentException.class);
    }, false, basis, sources);
  }

  @Test void crossUseDependenciesAreReadOnlyContextRatherThanMergedMembers() throws Exception {
    withSelection(selection -> {
      ObjectNode records = OntologyNativeReadingHandoff.selectRecords(selection);
      String target = null;
      for (var row : records.path("records"))
        if (row.at("/nativeRef/taskRef").asText().equals("local-c") && row.path("category").asText().equals("entities"))
          target = row.path("recordRef").asText();
      ObjectNode plan = OntologySecondReadingScopePlanner.plan(selection,
          java.util.Map.of("local-a", Set.of("local-a"), "local-c", Set.of("local-c")));
      assertThat(plan.path("memberCount").asInt()).isEqualTo(22);
      assertThat(plan.path("scopes")).hasSize(2);
      assertThat(plan.at("/scopes/0/contextRecordRefs")).hasSize(1);
      assertThat(plan.at("/scopes/0/contextRecordRefs/0").asText()).isEqualTo(target);
      assertThat(plan.at("/scopes/0/primaryRecordRefs")).hasSize(11);
      assertThat(plan.at("/scopes/0/gaps")).isEmpty();
    }, false, null, null, response -> {
      if (response.path("taskRef").asText().equals("local-a"))
        ((ObjectNode) response.at("/ontology/properties/0/ownerEntityRef")).put("taskRef", "local-c");
    });
  }

  @Test void unavailableTypedDependencyIsolatesOnlyItsRecordAndPreservesIndependentMembers() throws Exception {
    withSelection(selection -> {
      ObjectNode plan = OntologySecondReadingScopePlanner.plan(selection,
          java.util.Map.of("local-a", Set.of("local-a"), "local-c", Set.of("local-c")));
      assertThat(plan.at("/scopes/0/state").asText()).isEqualTo("DRAFT_WITH_GAPS");
      assertThat(plan.at("/scopes/0/blockedRecordRefs")).hasSize(1);
      assertThat(plan.at("/scopes/0/readableRecordRefs")).hasSize(10);
      assertThat(plan.at("/scopes/0/gaps/0/reason").asText()).isEqualTo("DEPENDENCY_NOT_SELECTED");
      assertThat(plan.at("/scopes/1/state").asText()).isEqualTo("DRAFT");
      assertThat(plan.path("memberCount").asInt()).isEqualTo(22);
    }, false, null, null, response -> {
      if (response.path("taskRef").asText().equals("local-a"))
        ((ObjectNode) response.at("/ontology/properties/0/ownerEntityRef")).put("taskRef", "not-selected");
    });
  }

  @Test void repeatedAuthenticatedChunksDoNotDuplicateRecordsOrMergeSharedNames() throws Exception {
    withSelection(selection -> {
      ObjectNode combined = combine(List.of(selection, selection));
      assertThat(combined.path("records")).hasSize(22);
      assertThat(combined.path("tasks")).hasSize(2);
      assertThat(combined.path("sourceCheckpoints")).hasSize(1);
      assertThat(combined.path("sourceAuthentication").asText()).isEqualTo("PUBLICATION_ONLY");
      for (var row : combined.path("records")) assertThat(row.path("originCheckpointRef").asText()).startsWith("native-checkpoint:");
    });
  }

  @Test void sameTaskFromDifferentAuthenticatedOriginsCannotBeSilentlySelected() throws Exception {
    withSelection(first -> withSelection(second -> {
      org.assertj.core.api.Assertions.assertThatThrownBy(() -> combine(List.of(first, second)))
          .isInstanceOf(IllegalArgumentException.class).hasMessage("NATIVE_TASK_ORIGIN_CONFLICT");
    }, false, null, null, response -> ((ObjectNode) response.at("/ontology/entities/0"))
        .put("meaning", "different saved answer")));
  }

  @Test void chunkedViewAndScopeUseOneSharedDirectoryWithoutRepeatedMembers() throws Exception {
    withSelection(selection -> {
      Method projection;
      Method planning;
      try {
        projection = OntologyNativeReadingHandoff.class.getMethod("prepareCurrentView", List.class);
        planning = OntologySecondReadingScopePlanner.class.getMethod("plan", List.class, java.util.Map.class);
      } catch (NoSuchMethodException absent) { throw new AssertionError("Chunked native handoff is not consumed by view/scope", absent); }
      ObjectNode single = OntologyNativeReadingHandoff.prepareCurrentView(selection);
      ObjectNode chunked = (ObjectNode) projection.invoke(null, List.of(selection, selection));
      assertThat(chunked.path("effectiveCatalog")).isEqualTo(single.path("effectiveCatalog"));
      assertThat(chunked.path("sourceCheckpoints")).hasSize(1);
      ObjectNode scope = (ObjectNode) planning.invoke(null, List.of(selection, selection),
          java.util.Map.of("local-a", Set.of("local-a"), "local-c", Set.of("local-c")));
      assertThat(scope.path("memberCount").asInt()).isEqualTo(22);
      assertThat(scope.path("scopes")).hasSize(2);
      assertThat(scope.path("sourceCheckpoints")).hasSize(1);
    });
  }

  @Test void actualFrozenReaderAuthenticatesSelectedSourceWithoutInventingMissingJobAuthority() throws Exception {
    Class<?> fixtureType = Class.forName("org.sourceanalysis.app.artifact.OntologyConfiguredEntryTest$ConfigFixture");
    Method create = fixtureType.getDeclaredMethod("createComplete", Path.class); create.setAccessible(true);
    Object fixture = create.invoke(null, directory.resolve("prepared-source-fixture"));
    Method configAccessor = fixtureType.getDeclaredMethod("config"); configAccessor.setAccessible(true);
    ObjectNode config = (ObjectNode) configAccessor.invoke(fixture);
    var basis = org.sourceanalysis.app.runtime.OntologyRuntimeCodec.decodeSelectedSourceBasis(
        (ObjectNode) config.at("/ontology/evidenceInput/independentlySelectedBasis"));
    var codec = new CanonicalJsonCodec();
    var policies = org.sourceanalysis.app.artifact.CanonicalArtifactPolicyRegistry.load(
        org.sourceanalysis.app.artifact.ImmutableBytes.copyOf(Files.readAllBytes(Path.of(config.at("/policies/sourcePreparation").asText()))), codec);
    try (var handle = org.sourceanalysis.app.artifact.RunStoreBootstrap.open(Path.of(config.at("/paths/runStore").asText()))) {
      var limits = new org.sourceanalysis.app.artifact.ArtifactStoreLimits(64, 32_000_000, 96_000_000, 512);
      var modules = new org.sourceanalysis.app.artifact.FileSystemCanonicalModuleArtifactStore(handle, codec, policies, limits);
      var steps = new org.sourceanalysis.app.artifact.FileSystemCanonicalAnalysisStepArtifactStore(handle, codec, policies, limits);
      var archive = new org.sourceanalysis.app.capture.preparation.PreparedSourceArchive(Path.of(config.at("/paths/preparedSourceArchive").asText()));
      var reader = new org.sourceanalysis.app.analysis.inventory.PreparedVerifiedSourceTextReader(
          new org.sourceanalysis.app.analysis.inventory.SourcePreparationReader(modules, steps, archive), archive);
      var source = reader.reopen(new org.sourceanalysis.app.analysis.inventory.VerifiedSourceInventoryReference(basis.preparedSource().publication()),
          List.of("src/main/java/fixture/Entry.java"));
      withSelection(selection -> {
        var authority = OntologyNativeReadingHandoff.authenticate(List.of(selection, selection), basis, reader,
            Files.createDirectories(directory.resolve("empty-native-journal")).toRealPath());
        assertThat(authority.directory().path("records")).hasSize(22);
        assertThat(authority.sourcePacket().path("sourceUnits")).hasSize(1);
        assertThat(authority.provenance().path("sourceDocumentCount").asInt()).isEqualTo(1);
        assertThat(authority.provenance().path("taskAuthentication")).hasSize(2);
        for (var disposition : authority.provenance().path("taskAuthentication")) {
          assertThat(disposition.path("readable").asBoolean()).isFalse();
          assertThat(disposition.path("reason").asText()).isEqualTo("RAW_NOT_AUTHENTICATED");
        }
        var graph = com.fasterxml.jackson.databind.node.JsonNodeFactory.instance.objectNode()
            .put("sourceKey", OntologyPublicationSupport.sourceKeyFor(basis)).put("manifestSha256", "b".repeat(64));
        graph.set("checkpoint", OntologyPublicationSupport.metadataNode(selection.checkpoint()));
        var graphTasks = graph.putArray("tasks");
        for (String task : selection.selectedTaskRefs()) {
          var row = graphTasks.addObject().put("taskRef", task).put("kind", "LOCAL");
          row.putArray("dependencyTaskRefs");
        }
        Method planning;
        try { planning = OntologySecondReadingScopePlanner.class.getMethod("plan", authority.getClass(), ObjectNode.class); }
        catch (NoSuchMethodException absent) { throw new AssertionError("Scope planning must consume authenticated native dispositions", absent); }
        var planned = (ObjectNode) planning.invoke(null, authority, graph);
        assertThat(planned.path("memberCount").asInt()).isEqualTo(22);
        for (var scope : planned.path("scopes")) {
          assertThat(scope.path("state").asText()).isEqualTo("BLOCKED");
          assertThat(scope.path("readableRecordRefs")).isEmpty();
          assertThat(scope.path("blockedRecordRefs")).hasSize(11);
        }
        Method goals;
        try { goals = OntologyRefinementMaterial.class.getMethod("prepareNativeReviewGoals", authority.getClass(), ObjectNode.class, ObjectNode.class); }
        catch (NoSuchMethodException absent) { throw new AssertionError("Native material must consume actual source authority and scopes", absent); }
        var model = graph.objectNode().put("model", "luna").put("reasoningEffort", "low").put("serviceTier", "fast").put("fastMode", true);
        var frozenGoals = (com.fasterxml.jackson.databind.node.ArrayNode) goals.invoke(null, authority, planned, model);
        assertThat(frozenGoals).hasSize(2);
        for (var goal : frozenGoals) assertThat(goal.path("initialStage").asText()).isEqualTo("BLOCKED");
        var externalCopy = authority.directory(); externalCopy.removeAll();
        assertThat(authority.directory().path("records")).hasSize(22);
        var guided = OntologyNativeReadingHandoff.authenticateIssueGuided(List.of(selection), basis, reader,
            directory.resolve("empty-native-journal").toRealPath());
        assertThat(guided.directory().path("schemaVersion").asText()).isEqualTo("ontology-issue-guided-native-handoff");
        assertThat(guided.sourcePacket().path("taskSourceAliases").isObject()).isTrue();
        for (var item : guided.directory().path("records")) assertThat(item.has("originalAnchor")).isFalse();
        for (var item : guided.provenance().path("taskAuthentication")) assertThat(item.path("readable").asBoolean()).isFalse();
        ObjectNode guidedPlan = (ObjectNode) planning.invoke(null, guided, graph);
        String one = guidedPlan.at("/scopes/0/primaryRecordRefs/0").asText();
        ObjectNode narrow = OntologyReviewedComposition.selectNativeReviewScopes(guidedPlan, List.of(one));
        assertThat(OntologyRefinementMaterial.prepareIssueGuidedNativeReviewGoals(guided, narrow, model)).hasSize(1);
        assertThat(narrow.path("unselectedPrimaryRecordRefs")).hasSize(11);
        Method responsibilities=OntologySecondReadingScopePlanner.class.getDeclaredMethod("businessReviewResponsibilities",ObjectNode.class,ObjectNode.class,Set.class);
        responsibilities.setAccessible(true);
        ObjectNode businessPlan=(ObjectNode)responsibilities.invoke(null,guidedPlan,guided.directory(),guided.businessDefinitionRefs());
        assertThat(businessPlan.path("auxiliaryPrimaryMemberCount").asInt()).isGreaterThan(0);
        var businessGoals=OntologyRefinementMaterial.prepareIssueGuidedNativeReviewGoals(guided,businessPlan,model);
        assertThat(businessGoals).hasSameSizeAs(guidedPlan.path("scopes"));
        String businessRef=businessPlan.at("/scopes/0/primaryRecordRefs/0").asText();
        ObjectNode selectedBusiness=OntologyReviewedComposition.selectNativeReviewScopes(businessPlan,List.of(businessRef));
        assertThat(OntologyRefinementMaterial.prepareIssueGuidedNativeReviewGoals(guided,selectedBusiness,model)).hasSize(1);
        ObjectNode technicalPlan=businessPlan.deepCopy();
        String technicalRef=businessPlan.at("/scopes/0/auxiliaryPrimaryRecordRefs/0").asText();
        ObjectNode technicalScope=((ObjectNode)businessPlan.at("/scopes/0")).deepCopy();
        for(String field:List.of("primaryRecordRefs","readableRecordRefs","contextRecordRefs","readableContextRecordRefs","readingRecordOrder","auxiliaryPrimaryRecordRefs"))
          technicalScope.putArray(field);
        technicalScope.withArray("auxiliaryPrimaryRecordRefs").add(technicalRef);
        technicalPlan.putArray("scopes").add(technicalScope);
        var omitted=technicalPlan.putArray("unselectedPrimaryRecordRefs");
        for(JsonNode record:guided.directory().path("records"))if(!technicalRef.equals(record.path("recordRef").asText()))omitted.add(record.path("recordRef"));
        var technicalGoals=OntologyRefinementMaterial.prepareIssueGuidedNativeReviewGoals(guided,technicalPlan,model);
        assertThat(technicalGoals.at("/0/initialStage").asText()).isEqualTo("BLOCKED");
        assertThat(technicalGoals.at("/0/blockReason").asText()).isEqualTo("NO_BUSINESS_PRIMARY");
        assertThat(technicalGoals.at("/0/input/questions")).isEmpty();
        assertThat(technicalGoals.at("/0/input/sourceUnits")).isEmpty();
        var technicalRun=org.sourceanalysis.app.artifact.AnalysisRunId.parse("analysis-run:"+"9".repeat(64));
        Path technicalRoot=Files.createDirectories(directory.resolve("technical-only-journal")).toRealPath();
        var technicalJournal=new PrivateModelJobResultStore(technicalRoot,technicalRun,"ontology-refinement");
        var priorBudget=technicalJournal.bindOntologyReadingBudget("a".repeat(64),List.of("b".repeat(64)),1,1);
        ObjectNode authorization=guidedPlan.objectNode().put("schemaVersion","ontology-authorized-reading-campaign").put("authorizationId","c".repeat(64))
            .put("journalRootSha256",OntologyPublicationSupport.sha256Hex(technicalRoot.toString().getBytes(StandardCharsets.UTF_8)))
            .put("sourceBasisSha256",priorBudget.sourceBasisSha256()).put("priorCohortId",priorBudget.cohortId())
            .put("priorSnapshotSha256",hash(technicalJournal.ontologyReadingBudget(priorBudget))).put("maxNewStarts",1).put("maxConcurrency",1);
        authorization.putArray("entryIds").add("b".repeat(64));
        var technicalBudget=technicalJournal.bindAuthorizedReadingCampaign(priorBudget,authorization);
        var never=new OntologyBusinessRefiner(request->{throw new AssertionError("Program-only duties must not enter a Provider");},
            new org.sourceanalysis.app.runtime.modeljob.BoundedModelJobExecutor(1,java.util.Map.of("ontology-refinement",1)),technicalJournal);
        var technicalReport=new OntologyRecordCorrectionLoop(technicalJournal).executeNativeReviewBatch(technicalRun,
            new OntologyRefinementInput.Scope("technical-only",List.of("local-a")),
            new OntologyRefinementInput.Budget("technical-only",1,1,0),technicalBudget,never,technicalGoals,1);
        assertThat(technicalReport.path("newModelStarts").asInt()).isZero();
        assertThat(technicalReport.at("/dispositions/0/reason").asText()).isEqualTo("NO_BUSINESS_PRIMARY");
        assertThat(technicalJournal.ontologyReadingBudget(technicalBudget).path("observedStarts").asInt()).isZero();
        ObjectNode forged=technicalPlan.deepCopy();
        ((ObjectNode)forged.at("/scopes/0")).withArray("auxiliaryPrimaryRecordRefs").add(businessRef);
        org.assertj.core.api.Assertions.assertThatThrownBy(()->OntologyRefinementMaterial.prepareIssueGuidedNativeReviewGoals(guided,forged,model))
            .isInstanceOf(IllegalArgumentException.class);
      }, false, basis, source);
    }
  }

  @Test void nativeAuthorityCannotBeConstructedFromAnExternalVerifiedFlagOrSourceDto() throws Exception {
    Class<?> authority;
    try { authority = Class.forName(OntologyNativeReadingHandoff.class.getName() + "$VerifiedNativeHandoff"); }
    catch (ClassNotFoundException absent) { throw new AssertionError("Native handoff needs a reader-created authority carrier", absent); }
    for (var constructor : authority.getDeclaredConstructors())
      assertThat(java.lang.reflect.Modifier.isPrivate(constructor.getModifiers())).isTrue();
    var factory = OntologyNativeReadingHandoff.class.getMethod("authenticate", List.class,
        org.sourceanalysis.app.runtime.SelectedSourceBasis.class,
        org.sourceanalysis.app.analysis.inventory.PreparedVerifiedSourceTextReader.class, Path.class);
    assertThat(factory.getReturnType()).isEqualTo(authority);
  }

  @Test void taskGraphStreamsRecipesWithoutRetainingThemAndVerifiesTheNativeDigest() throws Exception {
    var owner = new OntologySelectedCanonicalOutcomeReaderTest(); owner.temporary = directory;
    Method install = owner.getClass().getDeclaredMethod("install", boolean.class, Consumer.class); install.setAccessible(true);
    ObjectNode nativeManifest = new com.fasterxml.jackson.databind.node.JsonNodeFactory(false).objectNode()
        .put("sourceKey", "neutral-source");
    var tasks = nativeManifest.putArray("tasks");
    var local = tasks.addObject().put("taskRef", "local:one").put("kind", "LOCAL");
    local.putArray("entryIds").add("entry:one"); local.putArray("useRefs").add("use:one"); local.putArray("dependencyTaskRefs");
    local.putObject("recipe").put("body", "source body\n".repeat(10000) + "汉字 😀 \u001b / \"quote\"");
    var relation = tasks.addObject().put("taskRef", "reference:one").put("kind", "REFERENCE");
    relation.putArray("entryIds").add("entry:one"); relation.putArray("useRefs").add("use:one");
    relation.putArray("dependencyTaskRefs").add("local:one"); relation.putObject("recipe");
    String expected = hash(nativeManifest);
    for (boolean correct : List.of(true, false)) {
      Consumer<Object> mutation = data -> {
        try {
          Field field = data.getClass().getDeclaredField("manifest"); field.setAccessible(true);
          ObjectNode wrapper = nativeManifest.objectNode().put("schemaVersion", "ontology-use-task-manifest-v2")
              .put("nativeManifestSha256", correct ? expected : "f".repeat(64));
          wrapper.set("nativeManifestV1", nativeManifest); field.set(data, wrapper);
        } catch (ReflectiveOperationException failed) { throw new AssertionError(failed); }
      };
      Object fixture = install.invoke(owner, false, mutation);
      try (AutoCloseable ignored = (AutoCloseable) fixture) {
        Field store = fixture.getClass().getDeclaredField("guard"), reference = fixture.getClass().getDeclaredField("reference");
        store.setAccessible(true); reference.setAccessible(true);
        Method graph;
        try { graph = OntologyNativeReadingHandoff.class.getMethod("openTaskGraph", org.sourceanalysis.app.artifact.CanonicalModuleArtifactStore.class,
            org.sourceanalysis.app.artifact.ModulePublicationReference.class, String.class, String.class); }
        catch (NoSuchMethodException absent) { throw new AssertionError("Native task graph must use a verified bounded stream", absent); }
        Method storeDerived;
        try { storeDerived = OntologyNativeReadingHandoff.class.getMethod("authenticateTaskGraph",
            org.sourceanalysis.app.artifact.CanonicalModuleArtifactStore.class,
            org.sourceanalysis.app.artifact.ModulePublicationReference.class, String.class); }
        catch (NoSuchMethodException absent) { throw new AssertionError("Native CLI must derive the manifest digest from its authenticated Store owner", absent); }
        if (correct) {
          Object derivedAuthority = storeDerived.invoke(null, store.get(fixture), reference.get(fixture), "neutral-source");
          assertThat(((ObjectNode)derivedAuthority.getClass().getMethod("toJson").invoke(derivedAuthority)).path("manifestSha256").asText()).isEqualTo(expected);
          ObjectNode result = (ObjectNode) graph.invoke(null, store.get(fixture), reference.get(fixture), "neutral-source", expected);
          assertThat(result.path("tasks")).hasSize(2);
          assertThat(result.toString()).doesNotContain("source body", "recipe");
          assertThat(result.toString().length()).isLessThan(5000);
          Method authenticate;
          try { authenticate = OntologyNativeReadingHandoff.class.getMethod("authenticateTaskGraph",
              org.sourceanalysis.app.artifact.CanonicalModuleArtifactStore.class,
              org.sourceanalysis.app.artifact.ModulePublicationReference.class, String.class, String.class); }
          catch (NoSuchMethodException absent) { throw new AssertionError("Formal dispatch cannot accept a caller-created verified graph DTO", absent); }
          Object authority = authenticate.invoke(null, store.get(fixture), reference.get(fixture), "neutral-source", expected);
          assertThat(authority.getClass().getConstructors()).isEmpty();
          var projection = authority.getClass().getMethod("toJson");
          ObjectNode detached = (ObjectNode) projection.invoke(authority);
          assertThat(detached).isEqualTo(result);
          detached.put("sourceKey", "forged");
          assertThat(projection.invoke(authority)).isEqualTo(result);
        } else {
          org.assertj.core.api.Assertions.assertThatThrownBy(() -> graph.invoke(null, store.get(fixture), reference.get(fixture), "neutral-source", expected))
              .hasCauseInstanceOf(IllegalArgumentException.class);
          org.assertj.core.api.Assertions.assertThatThrownBy(() -> storeDerived.invoke(null, store.get(fixture), reference.get(fixture), "neutral-source"))
              .hasCauseInstanceOf(IllegalArgumentException.class);
        }
      }
    }
  }

  @Test void catalogPrerequisiteUsesTheExactRuntimeWireAndCompleteOutcomeMembership() throws Exception {
    withSelection(parent -> {
      var address = (org.sourceanalysis.app.artifact.AnalysisStepModuleAddress) parent.checkpoint().address();
      var prerequisite = new org.sourceanalysis.app.runtime.OntologyRunInputs.PrerequisiteRun(address.runId(), parent.checkpoint(),
          parent.header().at("/context/sourceKey").asText(), parent.header().at("/context/manifestSha256").asText(),
          hash(parent.header().at("/context/selectedTaskRefs")));
      var runtime = org.sourceanalysis.app.runtime.OntologyRuntimeCodec.prerequisiteRunsToJson(List.of(prerequisite));
      for (boolean correct : List.of(true, false)) {
        var owner = new OntologySelectedCanonicalOutcomeReaderTest(); owner.temporary = directory;
        Method install = owner.getClass().getDeclaredMethod("install", boolean.class, Consumer.class); install.setAccessible(true);
        Consumer<Object> mutation = data -> {
          try {
            for (String fieldName : List.of("results", "maps")) {
              Field field = data.getClass().getDeclaredField(fieldName); field.setAccessible(true);
              @SuppressWarnings("unchecked") var rows = (List<ObjectNode>) field.get(data);
              var declared = runtime.deepCopy();
              if (!correct) ((ObjectNode) declared.get(0)).put("outcomeTaskRefsSha256", "c".repeat(64));
              ((ObjectNode) rows.get(0).path("context")).set("prerequisiteRuns", declared);
            }
          } catch (ReflectiveOperationException failed) { throw new AssertionError(failed); }
        };
        Object fixture = install.invoke(owner, true, mutation);
        try (AutoCloseable ignored = (AutoCloseable) fixture) {
          Method open = owner.getClass().getDeclaredMethod("open", fixture.getClass(), Set.class); open.setAccessible(true);
          var catalog = (OntologySelectedCanonicalOutcomeReader.VerifiedSelection) open.invoke(null, fixture, Set.of("reference-a", "reference-c"));
          if (correct) {
            ObjectNode directory = combine(List.of(parent, catalog));
            assertThat(directory.path("sourceCheckpoints")).hasSize(2);
            ObjectNode graph = deltaGraph(directory, catalog,
                List.of("local-a", "local-c", "reference-a", "reference-c"),
                Map.of("reference-a", List.of("local-a"), "reference-c", List.of("local-c")));
            verifyDeltaOrigins(directory, graph, List.of("reference-a", "reference-c"));
          }
          else org.assertj.core.api.Assertions.assertThatThrownBy(() -> combine(List.of(parent, catalog)))
              .isInstanceOf(IllegalArgumentException.class).hasMessage("NATIVE_PREREQUISITE_CHECKPOINT_MISSING");
        }
      }
    });
  }

  @Test void deltaOriginGuardAcceptsSameCheckpointDependencies() throws Exception {
    withSelection(selection -> {
      ObjectNode directory = combine(List.of(selection));
      ObjectNode graph = deltaGraph(selection, List.of("local-a", "local-c"),
          Map.of("local-a", List.of("local-c")));

      verifyDeltaOrigins(directory, graph, List.of("local-a"));

      assertThat(directory.path("sourceCheckpoints")).hasSize(1);
      assertThat(directory.path("tasks")).hasSize(2);
    });
  }

  @Test void deltaOriginGuardRejectsTypedOwnerOutsideDeclaredDependencies() throws Exception {
    withSelection(selection -> {
      ObjectNode directory = combine(List.of(selection));
      ObjectNode graph = deltaGraph(selection, List.of("local-a", "local-c"), Map.of());

      assertThatThrownBy(() -> verifyDeltaOrigins(directory, graph, List.of("local-a", "local-c")))
          .isInstanceOf(IllegalArgumentException.class)
          .hasMessage("NATIVE_DELTA_DEPENDENCY_ORIGIN_MISMATCH");
    }, false, null, null, response -> {
      if ("local-a".equals(response.path("taskRef").asText()))
        ((ObjectNode) response.at("/ontology/properties/0")).putObject("ownerEntityRef")
            .put("taskRef", "local-c").put("category", "entities").put("path", "/ontology/entities/0");
    });
  }

  @Test void deltaOriginGuardRejectsSameAddressDependencyFromAnotherCheckpoint() throws Exception {
    withSelection(localA -> withSelection(localB -> withSelection(localC -> {
      ObjectNode directory = combine(List.of(localA, localB, localC));
      assertThat(directory.path("sourceCheckpoints")).hasSize(3);
      assertThat(directory.path("tasks")).hasSize(3);
      assertThat(directory.path("records")).hasSize(33);
      JsonNode localBProperty = null;
      for (JsonNode record : directory.path("records"))
        if ("local-b".equals(record.at("/nativeRef/taskRef").asText())
            && "properties".equals(record.path("category").asText())) localBProperty = record;
      assertThat(localBProperty).isNotNull();
      assertThat(localBProperty.at("/nativeValue/ownerEntityRef/taskRef").asText()).isEqualTo("local-c");
      assertThat(localBProperty.at("/originCheckpointRef").asText())
          .isNotEqualTo(originCheckpoint(directory, "local-c"));

      // Diagnostic only: the legacy candidate projection currently resolves nativeRef hashes across checkpoints.
      ObjectNode legacyView = OntologyNativeReadingHandoff.prepareCurrentView(List.of(localA, localB, localC));
      String localBPropertyRef = localBProperty.path("recordRef").asText();
      String newLocalCEntityRef = null;
      JsonNode projectedLocalBProperty = null;
      for (JsonNode record : directory.path("records"))
        if ("local-c".equals(record.at("/nativeRef/taskRef").asText())
            && "entities".equals(record.path("category").asText())) newLocalCEntityRef = record.path("recordRef").asText();
      for (JsonNode record : legacyView.at("/effectiveCatalog/records"))
        if (localBPropertyRef.equals(record.path("id").asText())) projectedLocalBProperty = record;
      assertThat(projectedLocalBProperty).isNotNull();
      assertThat(projectedLocalBProperty.path("ownerRef").asText()).isEqualTo(newLocalCEntityRef);

      ObjectNode graph = deltaGraph(localB, List.of("local-a", "local-b", "local-c"),
          Map.of("local-b", List.of("local-a", "local-c")));

      assertThatThrownBy(() -> verifyDeltaOrigins(directory, graph, List.of("local-b")))
          .isInstanceOf(IllegalArgumentException.class)
          .hasMessage("NATIVE_DELTA_DEPENDENCY_ORIGIN_MISMATCH");
    }, Set.of("local-c"), response -> markCheckpointContent(response, "checkpoint-c")),
        Set.of("local-b"), response -> {
          markCheckpointContent(response, "checkpoint-b");
          if ("local-b".equals(response.path("taskRef").asText()))
            ((ObjectNode) response.at("/ontology/properties/0")).putObject("ownerEntityRef")
                .put("taskRef", "local-c").put("category", "entities").put("path", "/ontology/entities/0");
        }), Set.of("local-a"), response -> markCheckpointContent(response, "checkpoint-a"));
  }

  @Test void referencePublicationCannotSkipItsExactLocalPrerequisite() throws Exception {
    var owner = new OntologySelectedCanonicalOutcomeReaderTest(); owner.temporary = directory;
    Method install = owner.getClass().getDeclaredMethod("install", boolean.class, Consumer.class); install.setAccessible(true);
    Object fixture = install.invoke(owner, true, (Consumer<Object>) ignored -> {});
    try (AutoCloseable ignored = (AutoCloseable) fixture) {
      Method open = owner.getClass().getDeclaredMethod("open", fixture.getClass(), Set.class); open.setAccessible(true);
      var selection = (OntologySelectedCanonicalOutcomeReader.VerifiedSelection) open.invoke(null, fixture, Set.of("reference-a", "reference-c"));
      org.assertj.core.api.Assertions.assertThatThrownBy(() -> combine(List.of(selection)))
          .isInstanceOf(IllegalArgumentException.class).hasMessage("NATIVE_PREREQUISITE_CHECKPOINT_MISSING");
    }
  }

  @Test void independentComputationPublicationDoesNotRequireAnUnrelatedLocalParent() throws Exception {
    var owner = new OntologySelectedCanonicalOutcomeReaderTest(); owner.temporary = directory;
    Method install = owner.getClass().getDeclaredMethod("install", boolean.class, Consumer.class); install.setAccessible(true);
    Consumer<Object> mutation = data -> {
      try {
        for (String rowsField : List.of("results", "maps")) {
          Field field = data.getClass().getDeclaredField(rowsField); field.setAccessible(true);
          @SuppressWarnings("unchecked") List<ObjectNode> rows = (List<ObjectNode>) field.get(data);
          ObjectNode context = (ObjectNode) rows.get(0).path("context");
          context.putNull("readingKind");
          context.remove(List.of("stageProfile", "stageKinds", "stageTaskRefsSha256"));
          if (!rowsField.equals("results")) continue;
          for (int i = 1; i < rows.size(); i++) {
            ObjectNode row = rows.get(i), outcome = (ObjectNode) row.path("outcome");
            outcome.put("kind", "COMPUTATION");
            ObjectNode response = (ObjectNode) outcome.path("response"); response.put("kind", "COMPUTATION");
            response.putObject("methodResults");
            var query = response.putObject("queryResults").putObject("registered-query");
            query.putArray("filters"); query.putArray("joins"); query.putArray("groupBy");
            ObjectNode schema = (ObjectNode) outcome.path("outputSchema");
            schema.put("$id", "urn:sourceanalysis:ontology-computation-response-v1");
            ((ObjectNode) schema.at("/properties/kind")).put("const", "COMPUTATION");
            outcome.put("responseFingerprint", hash(response)); row.put("outcomeSha256", hash(outcome));
          }
        }
      } catch (ReflectiveOperationException failure) { throw new AssertionError(failure); }
    };
    Object fixture = install.invoke(owner, true, mutation);
    try (AutoCloseable ignored = (AutoCloseable) fixture) {
      Method open = owner.getClass().getDeclaredMethod("open", fixture.getClass(), Set.class); open.setAccessible(true);
      var selection = (OntologySelectedCanonicalOutcomeReader.VerifiedSelection) open.invoke(null, fixture, Set.of("reference-a", "reference-c"));
      ObjectNode union = combine(List.of(selection));
      assertThat(union.path("tasks")).hasSize(2);
      assertThat(union.path("records")).hasSize(2);
      assertThat(OntologySecondReadingScopePlanner.plan(List.of(selection), java.util.Map.of(
          "reference-a", Set.of(), "reference-c", Set.of())).path("scopes")).hasSize(2);
    }
  }

  private static ObjectNode combine(List<OntologySelectedCanonicalOutcomeReader.VerifiedSelection> selections) throws Exception {
    Method method;
    try { method = OntologyNativeReadingHandoff.class.getMethod("combineRecords", List.class); }
    catch (NoSuchMethodException absent) { throw new AssertionError("Native first/catalog chunks must have a source-bound union", absent); }
    try { return (ObjectNode) method.invoke(null, selections); }
    catch (java.lang.reflect.InvocationTargetException invalid) {
      if (invalid.getCause() instanceof RuntimeException failure) throw failure;
      throw invalid;
    }
  }

  private static ObjectNode deltaGraph(
      OntologySelectedCanonicalOutcomeReader.VerifiedSelection source,
      List<String> taskRefs, Map<String, List<String>> dependencies) {
    ObjectNode graph = com.fasterxml.jackson.databind.node.JsonNodeFactory.instance.objectNode()
        .put("sourceKey", source.header().at("/context/sourceKey").asText())
        .put("manifestSha256", source.header().at("/context/manifestSha256").asText());
    graph.set("checkpoint", OntologyPublicationSupport.metadataNode(source.checkpoint()));
    var tasks = graph.putArray("tasks");
    for (String taskRef : taskRefs) {
      ObjectNode task = tasks.addObject().put("taskRef", taskRef).put("kind", "LOCAL");
      var dependencyRefs = task.putArray("dependencyTaskRefs");
      for (String dependency : dependencies.getOrDefault(taskRef, List.of())) dependencyRefs.add(dependency);
    }
    return graph;
  }

  private static ObjectNode deltaGraph(ObjectNode directory,
      OntologySelectedCanonicalOutcomeReader.VerifiedSelection source,
      List<String> taskRefs, Map<String, List<String>> dependencies) {
    ObjectNode graph = com.fasterxml.jackson.databind.node.JsonNodeFactory.instance.objectNode()
        .put("sourceKey", source.header().at("/context/sourceKey").asText())
        .put("manifestSha256", source.header().at("/context/manifestSha256").asText());
    graph.set("checkpoint", OntologyPublicationSupport.metadataNode(source.checkpoint()));
    var tasks = graph.putArray("tasks");
    for (String taskRef : taskRefs) {
      JsonNode sourceTask = null;
      for (JsonNode task : directory.path("tasks"))
        if (taskRef.equals(task.path("taskRef").asText())) sourceTask = task;
      if (sourceTask == null) throw new AssertionError("Missing selected task " + taskRef);
      ObjectNode task = tasks.addObject().put("taskRef", taskRef).put("kind", sourceTask.path("kind").asText());
      if (sourceTask.has("entryIds")) task.set("entryIds", sourceTask.path("entryIds").deepCopy());
      if (sourceTask.has("useRefs")) task.set("useRefs", sourceTask.path("useRefs").deepCopy());
      var dependencyRefs = task.putArray("dependencyTaskRefs");
      for (String dependency : dependencies.getOrDefault(taskRef, List.of())) dependencyRefs.add(dependency);
    }
    return graph;
  }

  private static String originCheckpoint(ObjectNode directory, String taskRef) {
    for (JsonNode task : directory.path("tasks"))
      if (taskRef.equals(task.path("taskRef").asText())) return task.path("originCheckpointRef").asText();
    throw new AssertionError("Missing task origin " + taskRef);
  }

  private static void markCheckpointContent(ObjectNode response, String marker) {
    ((ObjectNode) response.at("/ontology/entities/0")).put("meaning", marker);
  }

  private static void verifyDeltaOrigins(ObjectNode directory, ObjectNode graph, List<String> targetTaskRefs)
      throws Exception {
    Method guard;
    try {
      guard = OntologyNativeReadingHandoff.class.getDeclaredMethod(
          "verifyDeltaOrigins", ObjectNode.class, ObjectNode.class, List.class);
    } catch (NoSuchMethodException absent) {
      throw new AssertionError("Native delta handoff must validate selected task origins before projection", absent);
    }
    guard.setAccessible(true);
    try {
      guard.invoke(null, directory, graph, targetTaskRefs);
    } catch (java.lang.reflect.InvocationTargetException wrapped) {
      if (wrapped.getCause() instanceof RuntimeException failure) throw failure;
      if (wrapped.getCause() instanceof Error failure) throw failure;
      throw wrapped;
    }
  }

  private ObjectNode select(OntologySelectedCanonicalOutcomeReader.VerifiedSelection selection) {
    try {
      Class<?> owner = Class.forName("org.sourceanalysis.app.analysis.knowledge.OntologyNativeReadingHandoff");
      return (ObjectNode) owner.getMethod("selectRecords", selection.getClass()).invoke(null, selection);
    } catch (ReflectiveOperationException missing) {
      throw new AssertionError("Native first-reading record selection must preserve all categories", missing);
    }
  }

  private void withSelection(CheckedConsumer action) throws Exception { withSelection(action, false); }

  private void withSelection(CheckedConsumer action, boolean malformed) throws Exception {
    withSelection(action, malformed, null, null);
  }

  private void withSelection(CheckedConsumer action, boolean malformed,
      org.sourceanalysis.app.runtime.SelectedSourceBasis basis,
      org.sourceanalysis.app.analysis.inventory.VerifiedSourceTextSet sources) throws Exception {
    withSelection(action, malformed, basis, sources, response -> {});
  }

  private void withSelection(CheckedConsumer action, boolean malformed,
      org.sourceanalysis.app.runtime.SelectedSourceBasis basis,
      org.sourceanalysis.app.analysis.inventory.VerifiedSourceTextSet sources,
      Consumer<ObjectNode> responseMutation) throws Exception {
    withSelection(action, malformed, basis, sources, responseMutation, outcome -> {});
  }

  private void withSelection(CheckedConsumer action, boolean malformed,
      org.sourceanalysis.app.runtime.SelectedSourceBasis basis,
      org.sourceanalysis.app.analysis.inventory.VerifiedSourceTextSet sources,
      Consumer<ObjectNode> responseMutation, Consumer<ObjectNode> outcomeMutation) throws Exception {
    withSelection(action, malformed, basis, sources, responseMutation, outcomeMutation,
        Set.of("local-a", "local-c"));
  }

  private void withSelection(CheckedConsumer action, Set<String> selectedTaskRefs,
      Consumer<ObjectNode> responseMutation) throws Exception {
    withSelection(action, false, null, null, responseMutation, outcome -> {}, selectedTaskRefs);
  }

  private void withSelection(CheckedConsumer action, boolean malformed,
      org.sourceanalysis.app.runtime.SelectedSourceBasis basis,
      org.sourceanalysis.app.analysis.inventory.VerifiedSourceTextSet sources,
      Consumer<ObjectNode> responseMutation, Consumer<ObjectNode> outcomeMutation,
      Set<String> selectedTaskRefs) throws Exception {
    // Reuse the canonical publisher/guard fixture, not a forged VerifiedSelection constructor.
    var fixtureOwner = new OntologySelectedCanonicalOutcomeReaderTest();
    fixtureOwner.temporary = directory;
    Method install = fixtureOwner.getClass().getDeclaredMethod("install", boolean.class, Consumer.class);
    install.setAccessible(true);
    Consumer<Object> mutation = data -> {
      try {
        Field results = data.getClass().getDeclaredField("results"); results.setAccessible(true);
        @SuppressWarnings("unchecked") List<ObjectNode> rows = (List<ObjectNode>) results.get(data);
        if (basis != null) ((ObjectNode) rows.get(0).path("context"))
            .put("sourceKey", OntologyPublicationSupport.sourceKeyFor(basis));
        for (int i = 1; i < rows.size(); i++) {
          ObjectNode row = rows.get(i), outcome = (ObjectNode) row.path("outcome");
          ObjectNode response = (ObjectNode) outcome.path("response");
          ObjectNode ontology = response.putObject("ontology");
          for (String kind : List.of("entities", "identities", "properties", "relations", "actions", "rules", "processes", "dimensions", "measures", "metrics"))
            ontology.putArray(kind).addObject().put("name", "Shared label").put("meaning", "saved meaning");
          ((ObjectNode) ontology.path("processes").get(0)).putArray("steps");
          ObjectNode measure = (ObjectNode) ontology.path("measures").get(0);
          measure.putArray("valueStages");
          measure.putObject("valueSummary").put("name", "Shared label");
          ObjectNode entityRef = ontology.objectNode().put("taskRef", response.path("taskRef").asText()).put("category", "entities").put("path", "/ontology/entities/0");
          ((ObjectNode) ontology.path("properties").get(0)).set("ownerEntityRef", entityRef.deepCopy());
          ((ObjectNode) ontology.path("properties").get(0)).putArray("conditions").add("condition stays ordered");
          ((ObjectNode) ontology.path("relations").get(0)).set("fromEntityRef", entityRef.deepCopy());
          ((ObjectNode) ontology.path("relations").get(0)).set("toEntityRef", entityRef.deepCopy());
          response.putObject("sourceObservations");
          if (malformed && i == 1) ((ObjectNode) ontology.path("processes").get(0)).remove("steps");
          responseMutation.accept(response);
          outcomeMutation.accept(outcome);
          outcome.put("responseFingerprint", hash(response)); row.put("outcomeSha256", hash(outcome));
          if (basis != null) {
            ObjectNode map = (ObjectNode) row.path("sourceMap");
            map.put("sourceKey", OntologyPublicationSupport.sourceKeyFor(basis));
            var document = sources.documents().get(0);
            String full = new String(document.rawUtf8().copyToByteArray(), StandardCharsets.UTF_8);
            map.putArray("sourceLocators").addObject().put("unitRef", "unit-" + i)
                .put("path", document.path()).put("sha256", document.sha256().value())
                .putObject("range").put("startOffsetUtf16", 0).put("lengthUtf16", full.length());
            row.put("sourceMapSha256", hash(map));
          }
        }
      } catch (ReflectiveOperationException failure) { throw new AssertionError(failure); }
    };
    Object fixture = install.invoke(fixtureOwner, false, mutation);
    try (AutoCloseable ignored = (AutoCloseable) fixture) {
      Method open = fixtureOwner.getClass().getDeclaredMethod("open", fixture.getClass(), Set.class);
      open.setAccessible(true);
      OntologySelectedCanonicalOutcomeReader.VerifiedSelection selected;
      if (basis == null) selected = (OntologySelectedCanonicalOutcomeReader.VerifiedSelection) open.invoke(null, fixture, selectedTaskRefs);
      else {
        Field guard = fixture.getClass().getDeclaredField("guard"), reference = fixture.getClass().getDeclaredField("reference");
        guard.setAccessible(true); reference.setAccessible(true);
        selected = OntologySelectedCanonicalOutcomeReader.open(
            (org.sourceanalysis.app.artifact.CanonicalModuleArtifactStore) guard.get(fixture),
            (org.sourceanalysis.app.artifact.ModulePublicationReference) reference.get(fixture),
            selectedTaskRefs, OntologyPublicationSupport.sourceKeyFor(basis), "e".repeat(64));
      }
      action.accept(selected);
      Field full = fixture.getClass().getDeclaredField("wholeReopens"); full.setAccessible(true);
      assertThat(full.getInt(fixture)).isZero();
    }
  }

  private static String hash(JsonNode value) {
    return OntologyPublicationSupport.sha256Hex(new CanonicalJsonCodec().encodeCanonical(value).copyToByteArray());
  }
  @FunctionalInterface private interface CheckedConsumer {
    void accept(OntologySelectedCanonicalOutcomeReader.VerifiedSelection selection) throws Exception;
  }
}
