package org.sourceanalysis.app.analysis.interpretation.ontology;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;
import org.sourceanalysis.app.artifact.ImmutableBytes;

/** Direct contract for validating a program-derived root without claiming a provider dispatch. */
class OntologyDerivedUseValidationTest {
  private static final CanonicalJsonCodec JSON = new CanonicalJsonCodec();
  private static final OntologyResultValidator VALIDATOR = new OntologyResultValidator();

  @Test
  void derivedValidationMatchesExistingAndPreservesValidSibling() {
    PreparedOntologyUseRequest prepared = OntologyUseP06Fixture.localPrepared();
    ObjectNode raw = OntologyUseP06Fixture.validResponse(prepared);
    String selection = OntologyUseP06Fixture.selectionKeys(prepared.packet().input()).get(0);
    ((ObjectNode) raw.path("sourceObservations").path(selection).path("evidence").path(0))
        .put("quote", "not present in the prepared source body");
    ImmutableBytes bytes = JSON.encodeCanonical(raw);

    OntologyUseValidationReport existing = VALIDATOR.validate(prepared, bytes);
    OntologyUseValidationReport derived = derived(prepared.packet(), prepared.schema(), prepared.validationPolicy(), bytes);

    assertThat(existing.structureValid()).isTrue();
    assertThat(existing.contractComplete()).isFalse();
    assertThat(existing.validReferences()).extracting(OntologyRecordRef::path)
        .contains("/ontology/entities/0")
        .doesNotContain("/sourceObservations/" + OntologyUseP06Fixture.pointerToken(selection));
    assertThat(derived.toJson()).isEqualTo(existing.toJson());
    assertThat(derived.response().orElseThrow().toJson()).isEqualTo(raw);
    assertThat(derived.snapshot().orElseThrow().validReferences())
        .isEqualTo(existing.snapshot().orElseThrow().validReferences());
  }

  @Test
  void derivedValidationMatchesRealGeneralReferenceAndRejectsBadRawOrSchema() {
    PreparedOntologyUseRequest prepared = OntologyUseP06Fixture.generalReferencePrepared();
    ObjectNode raw = OntologyUseP06Fixture.validResponse(prepared);
    ImmutableBytes valid = JSON.encodeCanonical(raw);
    assertThat(derived(prepared.packet(), prepared.schema(), prepared.validationPolicy(), valid).toJson())
        .isEqualTo(VALIDATOR.validate(prepared, valid).toJson());

    ImmutableBytes malformed = ImmutableBytes.copyOf("{not-json".getBytes(StandardCharsets.UTF_8));
    OntologyUseValidationReport oldMalformed = VALIDATOR.validate(prepared, malformed);
    OntologyUseValidationReport newMalformed = derived(prepared.packet(), prepared.schema(), prepared.validationPolicy(), malformed);
    assertThat(newMalformed.toJson()).isEqualTo(oldMalformed.toJson());
    assertThat(newMalformed.structureValid()).isFalse();
    assertThat(newMalformed.issues()).extracting(OntologyValidationReport.Issue::code)
        .contains("ONTOLOGY_JSON_INVALID");

    ObjectNode wrongWire = raw.deepCopy();
    wrongWire.remove("linkResults");
    ImmutableBytes wrongBytes = JSON.encodeCanonical(wrongWire);
    assertThat(derived(prepared.packet(), prepared.schema(), prepared.validationPolicy(), wrongBytes).toJson())
        .isEqualTo(VALIDATOR.validate(prepared, wrongBytes).toJson());
    assertThat(derived(prepared.packet(), prepared.schema(), prepared.validationPolicy(), wrongBytes).structureValid()).isFalse();

    ObjectNode wrongSchema = (ObjectNode) prepared.schema().deepCopy();
    ((ObjectNode) wrongSchema.at("/properties/taskRef")).put("const", "another-task");
    OntologyUseValidationReport rejected = derived(prepared.packet(), wrongSchema, prepared.validationPolicy(), valid);
    assertThat(rejected.structureValid()).isFalse();
    assertThat(rejected.response()).isEmpty();
    assertThat(rejected.issues()).extracting(OntologyValidationReport.Issue::code)
        .contains("ONTOLOGY_SCHEMA_INVALID");
  }

  @Test
  void derivedValidationRejectsForeignTaskEvenWhenResponseMatchesSuppliedSchema() {
    PreparedOntologyUseRequest prepared = OntologyUseP06Fixture.localPrepared();
    ObjectNode foreignSchema = (ObjectNode) prepared.schema().deepCopy();
    ((ObjectNode) foreignSchema.at("/properties/taskRef")).put("const", "foreign-task");
    ObjectNode foreignRaw = OntologyUseP06Fixture.validResponse(prepared);
    foreignRaw.put("taskRef", "foreign-task");
    ImmutableBytes foreignBytes = JSON.encodeCanonical(foreignRaw);

    assertThat(OntologyUseResponse.parse(foreignBytes, foreignSchema).taskRef())
        .isEqualTo("foreign-task");
    OntologyUseValidationReport result =
        derived(prepared.packet(), foreignSchema, prepared.validationPolicy(), foreignBytes);
    assertThat(result.structureValid()).isFalse();
    assertThat(result.response()).isEmpty();
    assertThat(result.validReferences()).isEmpty();
  }

  @Test
  void derivedValidationKeepsTheOriginalDistinctIssuePolicy() {
    OntologyUseTaskPlannerTest.Fixture fixture = OntologyUseTestFixture.p03Scoped();
    UseTaskManifest manifest = OntologyUseTaskPlannerTest.planForTests(fixture);
    UseTaskManifest.Task task = manifest.tasks().stream()
        .filter(value -> value.kind() == OntologyUseKind.LOCAL)
        .filter(value -> value.recipe().path("sourceSet").path("sourceUnits").size() > 0)
        .findFirst().orElseThrow();
    String policy = OntologyRequestFactory.DISTINCT_RECORD_ISSUES_VALIDATION;
    PreparedOntologyUseRequest prepared = new OntologyRequestFactory(OntologyRequestFactory.SCOPED_PROJECTION_V1, policy)
        .prepareScopedLocalUse(manifest, task.taskRef(), fixture.corpus(), fixture.materials(),
            OntologyUseTaskPlannerTest.profile(), OntologyUseTestFixture.executionIdentity(),
            "a".repeat(64), "b".repeat(64), OntologyUseKind.LOCAL,
            "urn:sourceanalysis:ontology-local-response-v1");
    ObjectNode raw = OntologyUseP06Fixture.validResponse(prepared);
    ObjectNode entity = (ObjectNode) raw.at("/ontology/entities/0");
    ((ObjectNode) entity.path("evidence").path(0)).put("quote", "not present in the frozen neutral source");
    ObjectNode parent = (ObjectNode) entity.path("parentEntity");
    parent.put("state", "RESOLVED").putNull("reason");
    parent.set("ref", new OntologyRecordRef(task.taskRef(), "entities", "/ontology/entities/999").toJson());
    ImmutableBytes bytes = JSON.encodeCanonical(raw);

    OntologyUseValidationReport existing = VALIDATOR.validate(prepared, bytes);
    OntologyUseValidationReport derived = derived(prepared.packet(), prepared.schema(), policy, bytes);
    assertThat(existing.structureValid()).isTrue();
    assertThat(existing.issues()).extracting(OntologyValidationReport.Issue::code)
        .contains("ONTOLOGY_QUOTE_MISMATCH", "ONTOLOGY_RECORD_REFERENCE_INVALID");
    assertThat(derived.toJson()).isEqualTo(existing.toJson());
    assertThat(derived.validReferences()).isEqualTo(existing.validReferences());
  }

  private static OntologyUseValidationReport derived(
      PreparedUse packet, JsonNode schema, String policy, ImmutableBytes response) {
    final Method method;
    try {
      method = OntologyResultValidator.class.getDeclaredMethod(
          "validateDerivedUse", PreparedUse.class, JsonNode.class, String.class, ImmutableBytes.class);
      method.setAccessible(true);
    } catch (NoSuchMethodException missing) {
      throw new AssertionError("derived-use root validation entry is missing", missing);
    }
    try {
      return (OntologyUseValidationReport) method.invoke(VALIDATOR, packet, schema, policy, response);
    } catch (IllegalAccessException error) {
      throw new AssertionError(error);
    } catch (InvocationTargetException error) {
      if (error.getCause() instanceof RuntimeException runtime) throw runtime;
      if (error.getCause() instanceof Error fatal) throw fatal;
      throw new AssertionError(error.getCause());
    }
  }
}
