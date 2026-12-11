package org.sourceanalysis.app.analysis.knowledge;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUseJobOutcome;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUseKind;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUsePublishedOutcome;

/** Direct wire-identity regression for the admission response-set digest. */
class OntologyCheckpointReaderResponseSetSha256Test {

  @Test
  void responseSetDigestMatchesTheLegacyCanonicalArrayForRealTypedOutcomes() throws Exception {
    OntologyUsePublishedOutcome actual = actualPublishedOutcome();
    OntologyUsePublishedOutcome noResponse = OntologyUsePublishedOutcome.from(
        OntologyUseJobOutcome.blocked("local-null", OntologyUseKind.LOCAL,
            "response-set-digest-test", "DEPENDENCY_BLOCKED"));
    OntologyUsePublishedOutcome escaped = withEscapedUnicode(actual);

    assertLegacyDigest(List.of());
    assertLegacyDigest(List.of(actual));
    assertLegacyDigest(List.of(actual, noResponse, escaped, actual));
    assertThat(noResponse.toJson().path("outputSchema").isNull()).isTrue();
    assertThat(noResponse.toJson().path("response").isNull()).isTrue();

    assertThat(responseSetSha256(List.of(actual, noResponse)))
        .isNotEqualTo(responseSetSha256(List.of(noResponse, actual)));
    assertThat(responseSetSha256(List.of(actual, actual)))
        .isNotEqualTo(responseSetSha256(List.of(actual)));
  }

  private static void assertLegacyDigest(List<OntologyUsePublishedOutcome> outcomes) throws Exception {
    ArrayNode legacyArray = JsonNodeFactory.instance.arrayNode();
    outcomes.forEach(outcome -> legacyArray.add(outcome.toJson()));
    String legacyDigest = OntologyPublicationSupport.sha256Hex(
        OntologyPublicationSupport.json().encodeCanonical(legacyArray).copyToByteArray());
    assertThat(responseSetSha256(outcomes)).isEqualTo(legacyDigest);
  }

  private static String responseSetSha256(List<OntologyUsePublishedOutcome> outcomes) throws Exception {
    Method method;
    try {
      method = OntologyCheckpointReader.class.getDeclaredMethod("responseSetSha256", List.class);
    } catch (NoSuchMethodException missing) {
      throw new AssertionError("Checkpoint reader must expose its streaming response-set digest seam", missing);
    }
    method.setAccessible(true);
    try {
      return (String) method.invoke(null, outcomes);
    } catch (InvocationTargetException failure) {
      if (failure.getCause() instanceof Exception exception) throw exception;
      if (failure.getCause() instanceof Error error) throw error;
      throw failure;
    }
  }

  private static OntologyUsePublishedOutcome actualPublishedOutcome() throws Exception {
    Class<?> fixtureType = Class.forName(
        "org.sourceanalysis.app.analysis.interpretation.ontology.OntologyPublishedReferencePrerequisitesTest");
    Method fixtureFactory = fixtureType.getDeclaredMethod("actualFixtureWithOneInvalidSibling");
    fixtureFactory.setAccessible(true);
    Object fixture = fixtureFactory.invoke(null);
    Method publishedAccessor = fixture.getClass().getDeclaredMethod("publishedR");
    publishedAccessor.setAccessible(true);
    return (OntologyUsePublishedOutcome) publishedAccessor.invoke(fixture);
  }

  private static OntologyUsePublishedOutcome withEscapedUnicode(OntologyUsePublishedOutcome actual) {
    ObjectNode wire = actual.toJson();
    String marker = "中文, café, 😀, quote: \\\" slash: \\\\ newline:\n tab:\t";
    ((ObjectNode) wire.path("validation")).put("digestFixtureMarker", marker);
    ((ObjectNode) wire.path("completeMetadata")).put("digestFixtureMarker", marker);
    return OntologyUsePublishedOutcome.reopen(wire, actual.sourceMap());
  }
}
