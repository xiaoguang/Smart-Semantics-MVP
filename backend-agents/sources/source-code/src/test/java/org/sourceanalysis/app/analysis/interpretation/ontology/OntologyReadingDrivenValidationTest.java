package org.sourceanalysis.app.analysis.interpretation.ontology;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.util.List;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;

class OntologyReadingDrivenValidationTest {
  private static final JsonNodeFactory J = JsonNodeFactory.instance;
  private static final CanonicalJsonCodec JSON = new CanonicalJsonCodec();
  private static final List<String> CATEGORIES = List.of("entities", "identities", "properties",
      "relations", "actions", "rules", "processes", "dimensions", "measures", "metrics");

  @ParameterizedTest
  @ValueSource(strings = {"ontology-reading-driven-basic-validation",
      "ontology-reading-driven-literal-evidence-validation"})
  void ordinaryStatementsAreNotJudgedByFormulaRolesOrConditionCompleteness(String policy) throws Exception {
    var prepared = prepared(policy);
    ObjectNode raw = raw(prepared);
    ObjectNode entity = record(raw, "entities", "unverified model object");
    ObjectNode measure = record(raw, "measures", "model formula may be wrong");
    measure.withArray("details").addObject().put("name", "formula")
        .put("value", "DIVIDE(one operand); phases unknown").putArray("relatedRefs");
    measure.withArray("conditions").addObject().put("expression", "opaque condition")
        .put("meaning", "model declaration only").putArray("evidence");
    measure.withArray("relatedRefs").add(ref(prepared, "entities", 0));
    ObjectNode relation = record(raw, "relations", "text may disagree with actual endpoints");
    relation.set("fromEntityRef", ref(prepared, "entities", 0));
    relation.set("toEntityRef", ref(prepared, "entities", 0));
    OntologyUseResponse.parse(JSON.encodeCanonical(raw), prepared.schema());
    var report = new OntologyResultValidator().validate(prepared, JSON.encodeCanonical(raw));
    assertThat(report.structureValid()).isTrue();
    assertThat(report.issues()).isEmpty();
    assertThat(report.validReferences()).hasSize(3);
    assertThat(report.response().orElseThrow().toJson()).isEqualTo(raw);
    assertThat(report.toJson().path("derivedOntology").path("metrics")).isEmpty();
    assertThat(report.toJson().path("algorithmCoverage")).isEmpty();
    assertThat(report.toJson().at("/admission/state").asText()).isEqualTo("WITHHELD");
  }

  @ParameterizedTest
  @ValueSource(strings = {"ontology-reading-driven-basic-validation",
      "ontology-reading-driven-literal-evidence-validation"})
  void nonexistentReferencesAreIsolatedWithoutDiscardingAnIndependentSibling(String policy) throws Exception {
    var prepared = prepared(policy);ObjectNode raw = raw(prepared);
    record(raw, "entities", "retained independent sibling");
    record(raw, "rules", "bad actual reference").withArray("relatedRefs")
        .add(ref(prepared, "entities", 999));
    OntologyUseResponse.parse(JSON.encodeCanonical(raw), prepared.schema());
    var report = new OntologyResultValidator().validate(prepared, JSON.encodeCanonical(raw));
    assertThat(report.structureValid()).isTrue();
    assertThat(report.issues()).extracting(OntologyValidationReport.Issue::code)
        .contains("ONTOLOGY_RECORD_REFERENCE_INVALID");
    assertThat(report.validReferences()).contains(new OntologyRecordRef(prepared.packet().task().taskRef(),
        "entities", "/ontology/entities/0"));
    assertThat(report.toJson().path("isolatedRecords")).contains(new OntologyRecordRef(prepared.packet().task().taskRef(),
        "rules", "/ontology/rules/0").toJson());
    assertThat(report.response().orElseThrow().toJson()).isEqualTo(raw);
  }

  @ParameterizedTest
  @ValueSource(strings = {"ontology-reading-driven-basic-validation",
      "ontology-reading-driven-literal-evidence-validation"})
  void ordinaryPolicyCannotRelabelHistoricalSchemaAsBasicValidation(String policy) throws Exception {
    var old = OntologyUseP06Fixture.localPrepared();
    var mixed = new PreparedOntologyUseRequest(old.packet(), old.request(), old.fingerprint(),
        old.schema(), old.measurements(), old.executionIdentity(), policy);
    var report = new OntologyResultValidator().validate(mixed,
        JSON.encodeCanonical(OntologyUseP06Fixture.validResponse(old)));
    assertThat(report.structureValid()).isFalse();
    assertThat(report.validReferences()).isEmpty();
  }

  private static PreparedOntologyUseRequest prepared(String policy) throws Exception {
    var old = OntologyUseP06Fixture.localPrepared();
    var method = OntologyUseWireContract.class.getDeclaredMethod("schemaForReadingDriven",
        OntologyUseKind.class, String.class, ObjectNode.class);
    JsonNode schema = (JsonNode) method.invoke(null, OntologyUseKind.LOCAL,
        old.packet().task().taskRef(), old.packet().input());
    return new PreparedOntologyUseRequest(old.packet(), old.request(), old.fingerprint(), schema,
        old.measurements(), old.executionIdentity(), policy);
  }
  private static ObjectNode raw(PreparedOntologyUseRequest p) {
    ObjectNode raw = OntologyUseP06Fixture.validResponse(OntologyUseP06Fixture.localPrepared());
    raw.put("taskRef", p.packet().task().taskRef());
    raw.retain("taskRef", "kind", "unknowns", "scopeAssessment");
    ObjectNode ontology=raw.putObject("ontology");CATEGORIES.forEach(ontology::putArray);return raw;
  }
  private static ObjectNode record(ObjectNode raw,String category,String name) {
    ObjectNode row=((ArrayNode)raw.path("ontology").path(category)).addObject()
        .put("businessName",name).put("meaning","unreviewed statement");
    for(String key:List.of("relatedRefs","conditions","evidence","limitations","details"))row.putArray(key);
    if("relations".equals(category))row.putNull("fromEntityRef").putNull("toEntityRef");return row;
  }
  private static ObjectNode ref(PreparedOntologyUseRequest p,String category,int index) {
    return new OntologyRecordRef(p.packet().task().taskRef(),category,"/ontology/"+category+"/"+index).toJson();
  }
}
