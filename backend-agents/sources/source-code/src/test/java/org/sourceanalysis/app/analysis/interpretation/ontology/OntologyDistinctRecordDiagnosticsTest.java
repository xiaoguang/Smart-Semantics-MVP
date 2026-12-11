package org.sourceanalysis.app.analysis.interpretation.ontology;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.fasterxml.jackson.databind.JsonNode;
import java.lang.reflect.Method;
import org.junit.jupiter.api.Test;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;

/** A record becoming invalid must not hide other already-executed checks on that record. */
class OntologyDistinctRecordDiagnosticsTest {
  private static final String DISTINCT = "ontology-use-validation-with-distinct-record-issues";
  private static final CanonicalJsonCodec JSON = new CanonicalJsonCodec();

  @Test
  void retainsDifferentFailuresOfTheSameRecordAndKeepsIndependentSiblings() {
    PreparedOntologyUseRequest legacy = withPolicy(
        OntologyUseP06Fixture.localPrepared(), OntologyRequestFactory.FIRST_LAYER_VALIDATION_V2);
    ObjectNode raw = brokenEntity(legacy);
    OntologyUseResponse.parse(JSON.encodeCanonical(raw), legacy.schema());
    var before = validate(legacy, raw);
    var after = validate(withPolicy(legacy, DISTINCT), raw);

    assertThat(before.issues().stream().filter(i -> i.targetRef().startsWith("/ontology/entities/0")))
        .extracting(OntologyValidationReport.Issue::code).containsExactly("ONTOLOGY_QUOTE_MISMATCH");
    assertThat(after.issues().stream().filter(i -> i.targetRef().startsWith("/ontology/entities/0")))
        .extracting(OntologyValidationReport.Issue::code)
        .contains("ONTOLOGY_QUOTE_MISMATCH", "ONTOLOGY_RECORD_REFERENCE_INVALID");
    assertThat(after.validReferences()).isEqualTo(before.validReferences()).isNotEmpty();
    assertThat(after.toJson().path("isolatedRecords")).isEqualTo(before.toJson().path("isolatedRecords"));
    assertThat(after.response().orElseThrow().toJson()).isEqualTo(raw);
    assertThat(after.toJson().at("/admission/state").asText()).isEqualTo("WITHHELD");
  }

  @Test
  void doesNotCollapseTheSameErrorCodeAtDifferentLocations() {
    var prepared = withPolicy(OntologyUseP06Fixture.localPrepared(), DISTINCT);
    ObjectNode raw = brokenEntity(prepared);
    ArrayNode evidence = (ArrayNode) raw.at("/ontology/entities/0/evidence");
    evidence.add(evidence.get(0).deepCopy());
    var report = validate(prepared, raw);
    assertThat(report.issues().stream().filter(i -> "ONTOLOGY_QUOTE_MISMATCH".equals(i.code())))
        .extracting(OntologyValidationReport.Issue::targetRef)
        .contains("/ontology/entities/0/evidence/0", "/ontology/entities/0/evidence/1");
    assertThat(report.issues()).doesNotHaveDuplicates();
  }

  @Test
  void retainsTypedFormulaChecksUnderTheNewRule() {
    var legacy = withPolicy(OntologyUseP06Fixture.computationPrepared(), OntologyRequestFactory.FIRST_LAYER_VALIDATION_V2);
    ObjectNode raw = OntologyUseP06Fixture.validResponse(legacy);
    String method = raw.path("methodResults").fieldNames().next();
    ObjectNode expression = (ObjectNode) raw.path("methodResults").path(method).path("transforms").path(0).path("expression");
    expression.put("operator", "DIVIDE");
    ArrayNode operands = (ArrayNode) expression.path("operands");
    while (operands.size() > 1) operands.remove(operands.size() - 1);
    OntologyUseResponse.parse(JSON.encodeCanonical(raw), legacy.schema());
    assertThat(validate(legacy, raw).issues()).extracting(OntologyValidationReport.Issue::code)
        .contains("ONTOLOGY_FORMULA_ARITY_INVALID");
    assertThat(validate(withPolicy(legacy, DISTINCT), raw).issues()).extracting(OntologyValidationReport.Issue::code)
        .contains("ONTOLOGY_FORMULA_ARITY_INVALID");
  }

  @Test
  void factoryAcceptsTheExactNewRuleWithoutAcceptingUnknownRulesOrMissingProjection() {
    assertThatCode(() -> new OntologyRequestFactory(OntologyRequestFactory.SCOPED_READING_PROJECTION, DISTINCT))
        .doesNotThrowAnyException();
    assertThatThrownBy(() -> new OntologyRequestFactory(null, DISTINCT)).isInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(() -> new OntologyRequestFactory(OntologyRequestFactory.SCOPED_READING_PROJECTION, DISTINCT + "-unknown"))
        .isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void frozenExecutorAcceptsBothExactPoliciesAndRejectsUnknownOrExtraRules() throws Exception {
    Method accepts = Class.forName("org.sourceanalysis.app.runtime.PersistedOntologyRunExecutor")
        .getDeclaredMethod("validFirstLayerRules", JsonNode.class);
    accepts.setAccessible(true);
    ObjectNode rules = com.fasterxml.jackson.databind.node.JsonNodeFactory.instance.objectNode()
        .put("materialProjection", OntologyRequestFactory.FIRST_LAYER_MATERIAL_V2)
        .put("validationPolicy", DISTINCT);
    assertThat(accepts.invoke(null, rules)).isEqualTo(true);
    rules.put("validationPolicy", OntologyRequestFactory.FIRST_LAYER_VALIDATION_V2);
    assertThat(accepts.invoke(null, rules)).isEqualTo(true);
    rules.put("validationPolicy", DISTINCT + "-unknown");
    assertThat(accepts.invoke(null, rules)).isEqualTo(false);
    rules.put("validationPolicy", DISTINCT).put("externalVerified", true);
    assertThat(accepts.invoke(null, rules)).isEqualTo(false);
  }

  @Test
  void savesExactProgramOwnersButDoesNotSendTheirIndexToTheModel() {
    var prepared = withPolicy(OntologyUseP06Fixture.localPrepared(), DISTINCT);
    ObjectNode raw = brokenEntity(prepared);
    var report = validate(prepared, raw);
    assertThat(report.toJson().path("recordDiagnosticOwners").isArray()).isTrue();
    assertThat(report.toJson().path("recordDiagnosticOwners")).isNotEmpty();
    for (var owner : report.toJson().path("recordDiagnosticOwners")) {
      assertThat(owner.at("/recordRef/taskRef").asText()).isEqualTo(prepared.packet().task().taskRef());
      assertThat(owner.at("/recordRef/path").asText()).isEqualTo("/ontology/entities/0");
      assertThat(owner.path("diagnosticIndex").asInt()).isBetween(0, report.issues().size() - 1);
    }
    assertThat(report.snapshot().orElseThrow().diagnostics().has("recordDiagnosticOwners")).isFalse();
    ObjectNode program = report.toJson();
    var snapshot = new OntologyUsePrerequisites.Snapshot(prepared.packet().task().taskRef(), prepared.packet().task().kind(),
        report.response().orElseThrow(), program, report.validReferences());
    assertThat(snapshot.diagnostics().has("recordDiagnosticOwners")).isFalse();
    assertThat(program.has("recordDiagnosticOwners")).isTrue();
    assertThat(validate(withPolicy(prepared, OntologyRequestFactory.FIRST_LAYER_VALIDATION_V2), raw)
        .toJson().has("recordDiagnosticOwners")).isFalse();
  }

  @Test
  void rejectsForgedOwnershipAndKeepsTheSavedOwnerMapAcrossOutcomeReopen() {
    var prepared = withPolicy(OntologyUseP06Fixture.localPrepared(), DISTINCT);
    var report = validate(prepared, brokenEntity(prepared));
    ObjectNode value = report.toJson();
    String task = prepared.packet().task().taskRef();
    ObjectNode response = report.response().orElseThrow().toJson();
    assertThat(OntologyUseValidationReport.recordDiagnosticOwners(value, task, response)).isNotEmpty();
    for (String corruption : java.util.List.of("cross-task", "unknown-record", "duplicate-index", "fractional-index")) {
      ObjectNode changed = value.deepCopy();ArrayNode owners = (ArrayNode) changed.path("recordDiagnosticOwners");
      ObjectNode first = (ObjectNode) owners.get(0);
      switch (corruption) {
        case "cross-task" -> ((ObjectNode) first.path("recordRef")).put("taskRef", "unrelated-task");
        case "unknown-record" -> ((ObjectNode) first.path("recordRef")).put("path", "/ontology/entities/800");
        case "duplicate-index" -> owners.add(first.deepCopy());
        case "fractional-index" -> first.put("diagnosticIndex", 0.5d);
        default -> throw new AssertionError(corruption);
      }
      assertThatThrownBy(() -> OntologyUseValidationReport.recordDiagnosticOwners(changed, task, response))
          .as(corruption).isInstanceOf(IllegalArgumentException.class);
    }
    var factory = com.fasterxml.jackson.databind.node.JsonNodeFactory.instance;
    ObjectNode metadata = factory.objectNode().put("providerBindingKey", "fixture-provider")
        .put("quotaScope", "fixture-scope").put("phase", "ontologySingleEntry")
        .put("requestStarted", true).put("requestEnded", true).put("rawCaptureStatus", "COMPLETE")
        .putNull("requestedServiceTier").putNull("serviceTier").put("reused", false);
    ObjectNode runtime = factory.objectNode().put("upstreamProvider", "fixture")
        .put("model", "fixture").put("reasoningEffort", "low").put("sandbox", "read-only");
    metadata.set("expectedRuntimeIdentity", runtime);metadata.set("returnedRuntimeIdentity", runtime.deepCopy());
    ObjectNode snapshot = OntologyUseJobOutcome.preparedSnapshot(prepared);
    snapshot.set("executionIdentity", factory.objectNode().put("providerBindingKey", "fixture-provider")
        .put("quotaScope", "fixture-scope").put("launcherSha256", "a".repeat(64))
        .putNull("serviceTier").set("runtimeIdentity", runtime));
    var outcome = new OntologyUseJobOutcome(task, prepared.packet().task().kind(), OntologyUseJobOutcome.Status.SUCCEEDED,
        true, report.contractComplete(), report.response().orElseThrow(), report.toJson(),
        snapshot, prepared.fingerprint(), metadata);
    var reopened = OntologyUseJobOutcome.fromJson(outcome.toJson());
    assertThat(reopened.validation()).isEqualTo(outcome.validation());
    assertThat(reopened.snapshot().orElseThrow().diagnostics().has("recordDiagnosticOwners")).isFalse();
  }

  private static ObjectNode brokenEntity(PreparedOntologyUseRequest prepared) {
    ObjectNode raw = OntologyUseP06Fixture.validResponse(prepared);
    ObjectNode entity = (ObjectNode) raw.at("/ontology/entities/0");
    ((ObjectNode) entity.path("evidence").path(0)).put("quote", "not present in the frozen neutral source");
    ObjectNode parent = (ObjectNode) entity.path("parentEntity");
    parent.put("state", "RESOLVED").putNull("reason");
    parent.set("ref", new OntologyRecordRef(prepared.packet().task().taskRef(), "entities", "/ontology/entities/999").toJson());
    return raw;
  }

  private static PreparedOntologyUseRequest withPolicy(PreparedOntologyUseRequest p, String policy) {
    return new PreparedOntologyUseRequest(p.packet(), p.request(), p.fingerprint(), p.schema(), p.measurements(), p.executionIdentity(), policy);
  }

  private static OntologyUseValidationReport validate(PreparedOntologyUseRequest p, ObjectNode raw) {
    return new OntologyResultValidator().validate(p, JSON.encodeCanonical(raw));
  }
}
