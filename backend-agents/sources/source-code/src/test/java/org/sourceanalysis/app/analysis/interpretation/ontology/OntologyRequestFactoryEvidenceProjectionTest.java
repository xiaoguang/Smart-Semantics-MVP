package org.sourceanalysis.app.analysis.interpretation.ontology;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;

/** Exercises explicit projection selection through the real scoped LOCAL and COMPUTATION factory. */
class OntologyRequestFactoryEvidenceProjectionTest {
  private static final ObjectMapper JSON = new ObjectMapper();
  private static final CanonicalJsonCodec CANONICAL = new CanonicalJsonCodec();
  private static final String PROJECTION_RULE = "ontology-model-evidence-projection-v1";
  private static final String SHARED_PRIOR_READING_RULE =
      "ontology-model-reading-with-shared-prior-references";
  private static final String PROJECTION_CLASS =
      "org.sourceanalysis.app.analysis.interpretation.ontology.OntologyModelEvidenceProjection";

  @Test
  void sourceLabelsFreezeDistinctRuleAndRestoreOnlyAuthenticatedExactLabels() throws Exception {
    String rule = "ontology-model-reading-with-source-labels";
    OntologyUseTaskPlannerTest.Fixture fixture = OntologyUseTestFixture.p03Scoped();
    UseTaskManifest manifest = OntologyUseTaskPlannerTest.planForTests(fixture);
    for (OntologyUseKind kind : List.of(OntologyUseKind.LOCAL, OntologyUseKind.COMPUTATION)) {
      UseTaskManifest.Task task = taskFor(manifest, kind);
      PreparedOntologyUseRequest old = prepare(new OntologyRequestFactory(OntologyRequestFactory.SCOPED_READING_PROJECTION), fixture, manifest, task);
      PreparedOntologyUseRequest labeled = prepare(new OntologyRequestFactory(rule), fixture, manifest, task);
      ObjectNode model = labeled.packet().modelEvidence();
      assertThat(model.path("sourceLabels").isObject()).isTrue();
      ObjectNode stripped = model.deepCopy(); stripped.remove("sourceLabels");
      assertThat(CANONICAL.encodeCanonical(stripped)).isEqualTo(old.request().untrustedInputJson());
      assertThat(labeled.request().untrustedInputJson()).isEqualTo(CANONICAL.encodeCanonical(model));
      assertThat(labeled.request().systemInstructions()).isEqualTo(old.request().systemInstructions());
      assertThat(labeled.request().outputJsonSchema()).isEqualTo(old.request().outputJsonSchema());
      assertThat(labeled.validationPolicy()).isEqualTo(old.validationPolicy());
      assertThat(labeled.fingerprint()).isNotEqualTo(old.fingerprint());
      ObjectNode map = labeled.packet().sourceMap();
      assertThat(map.at("/readingProjectionReceipt/ruleVersion").asText()).isEqualTo(rule);
      OntologyRequestFactory.verifyScopedProjectionReceipt(rule, task, model, map);
      assertThatThrownBy(() -> OntologyRequestFactory.verifyScopedProjectionReceipt(
          OntologyRequestFactory.SCOPED_READING_PROJECTION, task, model, map)).isInstanceOf(IllegalArgumentException.class);
      ObjectNode changed = model.deepCopy(); changed.withObject("/sourceLabels").put("foreign-alias", "other/File.vue");
      ObjectNode changedMap = map.deepCopy();
      ((ObjectNode) changedMap.path("readingProjectionReceipt")).put("modelEvidenceSha256", sha256(changed));
      changedMap.put("readingProjectionReceiptSha256", sha256(changedMap.path("readingProjectionReceipt")));
      assertThatThrownBy(() -> OntologyRequestFactory.verifyScopedProjectionReceipt(rule, task, changed, changedMap))
          .isInstanceOf(IllegalArgumentException.class);
      ObjectNode missing = model.deepCopy(); missing.remove("sourceLabels");
      assertThatThrownBy(() -> OntologyRequestFactory.verifyScopedProjectionReceipt(rule, task, missing, map))
          .isInstanceOf(IllegalArgumentException.class);
    }
  }

  @Test
  void distinguishesReferenceCapabilitiesByExactFrozenProtocol() throws Exception {
    Class<?> capability = Class.forName(
        "org.sourceanalysis.app.analysis.interpretation.ontology.ReferenceReadingCapability");
    Method fromReference = capability.getMethod("forReferenceProtocol", String.class);
    Method fromOrchestration = capability.getMethod("forScopedOrchestration", String.class);
    String grouped = "ontology-use-reference-v3-corroboration-v2";
    String mixed = "ontology-use-scoped-catalog-v3-corroboration-v2";
    Object selected = fromReference.invoke(null, grouped);
    assertThat(selected).isEqualTo(fromOrchestration.invoke(null, mixed));
    assertThat(fromReference.invoke(null, mixed)).isNull();
    assertThat(fromReference.invoke(null, "prefix-" + grouped)).isNull();
    assertThat(fromOrchestration.invoke(null, "prefix-" + mixed))
        .isNotEqualTo(selected);
  }

  @Test
  void acceptsOnlyIdentityOrTheRegisteredProjectionRule() throws Exception {
    assertThat(new OntologyRequestFactory()).isNotNull();
    assertThat(factoryForRule(null)).isNotNull();
    assertThat(factoryForRule(PROJECTION_RULE)).isNotNull();
    assertThatThrownBy(() -> factoryForRule("ontology-model-evidence-projection-v-next"))
        .isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void firstLayerPolicyChangesFingerprintWithoutChangingModelWire() throws Exception {
    OntologyUseTaskPlannerTest.Fixture fixture = OntologyUseTestFixture.p03Scoped();
    UseTaskManifest manifest = OntologyUseTaskPlannerTest.planForTests(fixture);
    OntologyRequestFactory oldFactory = new OntologyRequestFactory(PROJECTION_RULE);
    OntologyRequestFactory newFactory = new OntologyRequestFactory(
        PROJECTION_RULE, OntologyRequestFactory.FIRST_LAYER_VALIDATION_V2);
    assertThatThrownBy(() -> new OntologyRequestFactory(null, OntologyRequestFactory.FIRST_LAYER_VALIDATION_V2))
        .isInstanceOf(IllegalArgumentException.class);
    for (OntologyUseKind kind : List.of(OntologyUseKind.LOCAL, OntologyUseKind.COMPUTATION)) {
      UseTaskManifest.Task task = taskFor(manifest, kind);
      PreparedOntologyUseRequest oldRequest = prepare(oldFactory, fixture, manifest, task);
      PreparedOntologyUseRequest newRequest = prepare(newFactory, fixture, manifest, task);
      PreparedOntologyUseRequest distinctIssues = prepare(new OntologyRequestFactory(
          PROJECTION_RULE, OntologyRequestFactory.DISTINCT_RECORD_ISSUES_VALIDATION), fixture, manifest, task);
      assertThat(distinctIssues.request()).isEqualTo(newRequest.request());
      assertThat(distinctIssues.fingerprint()).isNotEqualTo(newRequest.fingerprint());
      assertThat(distinctIssues.validationPolicy()).isEqualTo(OntologyRequestFactory.DISTINCT_RECORD_ISSUES_VALIDATION);
      assertThat(newRequest.request().untrustedInputJson()).isEqualTo(oldRequest.request().untrustedInputJson());
      assertThat(newRequest.request().outputJsonSchema()).isEqualTo(oldRequest.request().outputJsonSchema());
      assertThat(newRequest.fingerprint()).isNotEqualTo(oldRequest.fingerprint());
      assertThat(oldRequest.validationPolicy()).isNull();
      assertThat(newRequest.validationPolicy()).isEqualTo(OntologyRequestFactory.FIRST_LAYER_VALIDATION_V2);
    }
  }

  @Test
  void keepsNullRuleExactlyLegacyAndProjectsActualScopedLocalAndComputationRequests() throws Exception {
    OntologyUseTaskPlannerTest.Fixture fixture = OntologyUseTestFixture.p03Scoped();
    UseTaskManifest manifest = OntologyUseTaskPlannerTest.planForTests(fixture);
    Object legacyFactory = new OntologyRequestFactory();
    Object identityFactory = factoryForRule(null);
    Object projectedFactory = factoryForRule(PROJECTION_RULE);

    for (OntologyUseKind kind : List.of(OntologyUseKind.LOCAL, OntologyUseKind.COMPUTATION)) {
      UseTaskManifest.Task task = taskFor(manifest, kind);
      PreparedOntologyUseRequest legacy = prepare(legacyFactory, fixture, manifest, task);
      PreparedOntologyUseRequest explicitIdentity = prepare(identityFactory, fixture, manifest, task);
      PreparedOntologyUseRequest projected = prepare(projectedFactory, fixture, manifest, task);
      Projection expected = project(legacy.packet().input());

      assertThat(explicitIdentity.packet().input()).isEqualTo(legacy.packet().input());
      assertThat(explicitIdentity.packet().sourceMap()).isEqualTo(legacy.packet().sourceMap());
      assertThat(explicitIdentity.request().untrustedInputJson())
          .isEqualTo(legacy.request().untrustedInputJson());
      assertThat(explicitIdentity.fingerprint()).isEqualTo(legacy.fingerprint());

      ObjectNode projectedWire =
          (ObjectNode) CANONICAL.parseCanonical(projected.request().untrustedInputJson());
      assertThat(projected.packet().input()).isEqualTo(expected.input());
      assertThat(projectedWire).isEqualTo(expected.input());
      assertThat(projectedWire.has("projectionReceipt")).isFalse();
      assertThat(projectedWire.path("task").path("taskRef").asText()).isEqualTo(task.taskRef());
      assertThat(projectedWire.path("technicalGaps")).isEqualTo(expected.input().path("technicalGaps"));
      assertThat(projected.fingerprint()).isNotEqualTo(legacy.fingerprint());

      ObjectNode projectedSourceMap = projected.packet().sourceMap();
      ObjectNode expectedSourceMap = legacy.packet().sourceMap();
      expectedSourceMap.set("projectionReceipt", expected.receipt());
      expectedSourceMap.put("projectionReceiptSha256", sha256(expected.receipt()));
      assertThat(projectedSourceMap).isEqualTo(expectedSourceMap);
      assertThat(projectedSourceMap.path("projectionReceipt").path("taskRef").asText())
          .isEqualTo(task.taskRef());
      assertThat(projectedSourceMap.path("projectionReceiptSha256").asText())
          .isEqualTo(sha256(projectedSourceMap.path("projectionReceipt")));

      ObjectNode legacyWithoutGaps = legacy.packet().input();
      legacyWithoutGaps.remove("technicalGaps");
      ObjectNode projectedWithoutGaps = projected.packet().input();
      projectedWithoutGaps.remove("technicalGaps");
      assertThat(projectedWithoutGaps).isEqualTo(legacyWithoutGaps);
      assertThat(projected.schema()).isEqualTo(legacy.schema());
      assertThat(projected.request().systemInstructions())
          .isEqualTo(legacy.request().systemInstructions());
      assertThat(projected.request().outputJsonSchema()).isEqualTo(legacy.request().outputJsonSchema());
      assertThat(projected.request().maxOutputBytes()).isEqualTo(legacy.request().maxOutputBytes());
    }
  }

  @Test
  void sharedPriorReadingRuleSendsModelViewAndKeepsFullValidationBasis() {
    assertThat(OntologyRequestFactory.supportsScopedProjectionRule(SHARED_PRIOR_READING_RULE))
        .isTrue();

    OntologyScopedRelationRequestTest.ReferenceCase reference =
        OntologyScopedRelationRequestTest.fixedPageGeneralLinkCase();
    PreparedOntologyUseRequest legacy =
        prepareScopedRelation(
            new OntologyRequestFactory(OntologyRequestFactory.SCOPED_READING_PROJECTION),
            reference);
    PreparedOntologyUseRequest compact =
        prepareScopedRelation(new OntologyRequestFactory(SHARED_PRIOR_READING_RULE), reference);

    ObjectNode basis = compact.packet().validationBasis();
    ObjectNode model = compact.packet().modelEvidence();
    assertThat(basis).isEqualTo(legacy.packet().validationBasis());
    assertThat(legacy.packet().modelEvidence().path("schemaVersion").asText())
        .isEqualTo(OntologyRequestFactory.SCOPED_READING_PROJECTION);
    assertThat(model).isNotEqualTo(legacy.packet().modelEvidence());
    assertThat(model).isNotEqualTo(basis);
    assertThat(model.path("taskPrerequisites")).isNotEqualTo(basis.path("taskPrerequisites"));
    assertThat(compact.request().untrustedInputJson())
        .isEqualTo(CANONICAL.encodeCanonical(model));
    assertThat(compact.schema()).isEqualTo(legacy.schema());
    assertThat(compact.request().outputJsonSchema())
        .isEqualTo(legacy.request().outputJsonSchema());
    assertThat(compact.fingerprint()).isNotEqualTo(legacy.fingerprint());

    OntologyRequestFactory.verifyScopedProjectionReceipt(
        SHARED_PRIOR_READING_RULE,
        compact.packet().task(),
        model,
        compact.packet().sourceMap());
    ObjectNode tampered = model.deepCopy();
    ((ObjectNode) tampered.path("task")).put("kind", OntologyUseKind.LOCAL.name());
    assertThatThrownBy(
            () ->
                OntologyRequestFactory.verifyScopedProjectionReceipt(
                    SHARED_PRIOR_READING_RULE,
                    compact.packet().task(),
                    tampered,
                    compact.packet().sourceMap()))
        .isInstanceOf(IllegalArgumentException.class);

    var response = OntologyScopedReferenceValidationTest.generalNoLinkResponse(legacy);
    var validator = new OntologyResultValidator();
    var legacyValidation = validator.validate(legacy, CANONICAL.encodeCanonical(response));
    var validation = validator.validate(compact, CANONICAL.encodeCanonical(response));
    assertThat(validation.structureValid())
        .as("R2 validator issues: %s", validation.toJson())
        .isTrue();
    assertThat(validation.toJson())
        .as("same captured R2 response under legacy/new full validation basis")
        .isEqualTo(legacyValidation.toJson());
    assertThat(validation.snapshot()).isPresent();
  }

  private static PreparedOntologyUseRequest prepareScopedRelation(
      OntologyRequestFactory factory,
      OntologyScopedRelationRequestTest.ReferenceCase reference) {
    return factory.prepareScopedRelationUse(
        reference.manifest(),
        reference.task().taskRef(),
        reference.fixture().corpus(),
        reference.fixture().materials(),
        reference.prerequisites(),
        OntologyUseTaskPlannerTest.profile(),
        OntologyUseTestFixture.executionIdentity(),
        seedHash('a'),
        seedHash('b'),
        OntologyUseKind.REFERENCE,
        "urn:sourceanalysis:ontology-reference-response-v2");
  }

  private static UseTaskManifest.Task taskFor(UseTaskManifest manifest, OntologyUseKind kind) {
    return manifest.tasks().stream()
        .filter(task -> task.kind() == kind)
        .filter(task -> kind != OntologyUseKind.LOCAL
            || task.recipe().path("sourceSet").path("sourceUnits").size() > 0)
        .filter(task -> kind != OntologyUseKind.COMPUTATION || task.dependencyTaskRefs().isEmpty())
        .findFirst()
        .orElseThrow();
  }

  private static PreparedOntologyUseRequest prepare(
      Object factory,
      OntologyUseTaskPlannerTest.Fixture fixture,
      UseTaskManifest manifest,
      UseTaskManifest.Task task) throws Exception {
    String methodName = task.kind() == OntologyUseKind.LOCAL
        ? "prepareScopedLocalUse"
        : "prepareScopedComputationUse";
    Method method = OntologyRequestFactory.class.getMethod(methodName,
        UseTaskManifest.class, String.class, OntologyEvidenceCorpus.class,
        OntologyUseMaterials.class, OntologyProfile.class, ObjectNode.class,
        String.class, String.class, OntologyUseKind.class, String.class);
    try {
      return (PreparedOntologyUseRequest) method.invoke(factory, manifest, task.taskRef(),
          fixture.corpus(), fixture.materials(), OntologyUseTaskPlannerTest.profile(),
          OntologyUseTestFixture.executionIdentity(), seedHash('a'), seedHash('b'), task.kind(),
          task.kind() == OntologyUseKind.LOCAL
              ? "urn:sourceanalysis:ontology-local-response-v1"
              : "urn:sourceanalysis:ontology-computation-response-v1");
    } catch (InvocationTargetException failure) {
      if (failure.getCause() instanceof RuntimeException runtime) throw runtime;
      if (failure.getCause() instanceof Error error) throw error;
      throw new AssertionError(failure.getCause());
    }
  }

  private static Object factoryForRule(String ruleVersion) throws Exception {
    try {
      Constructor<?> constructor = OntologyRequestFactory.class.getDeclaredConstructor(String.class);
      constructor.setAccessible(true);
      return constructor.newInstance(ruleVersion);
    } catch (NoSuchMethodException missing) {
      throw new AssertionError("explicit ontology model evidence projection rule selection is missing", missing);
    } catch (InvocationTargetException failure) {
      if (failure.getCause() instanceof RuntimeException runtime) throw runtime;
      if (failure.getCause() instanceof Error error) throw error;
      throw new AssertionError(failure.getCause());
    }
  }

  private static Projection project(ObjectNode input) {
    try {
      Class<?> type = Class.forName(PROJECTION_CLASS);
      Method method = type.getDeclaredMethod("project", ObjectNode.class);
      method.setAccessible(true);
      Object result = method.invoke(null, input);
      Method inputMethod = result.getClass().getMethod("input");
      Method receiptMethod = result.getClass().getMethod("receipt");
      inputMethod.setAccessible(true);
      receiptMethod.setAccessible(true);
      return new Projection((ObjectNode) inputMethod.invoke(result),
          (ObjectNode) receiptMethod.invoke(result));
    } catch (ClassNotFoundException | NoSuchMethodException missing) {
      throw new AssertionError("pure ontology model evidence projection is missing", missing);
    } catch (InvocationTargetException failure) {
      if (failure.getCause() instanceof RuntimeException runtime) throw runtime;
      if (failure.getCause() instanceof Error error) throw error;
      throw new AssertionError(failure.getCause());
    } catch (ReflectiveOperationException failure) {
      throw new AssertionError(failure);
    }
  }

  private static String sha256(JsonNode value) throws Exception {
    return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
        .digest(CANONICAL.encodeCanonical(value).copyToByteArray()));
  }

  private static String seedHash(char seed) {
    try {
      return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
          .digest(String.valueOf(seed).getBytes(java.nio.charset.StandardCharsets.UTF_8)));
    } catch (java.security.NoSuchAlgorithmException impossible) {
      throw new AssertionError(impossible);
    }
  }

  private record Projection(ObjectNode input, ObjectNode receipt) {}
}
