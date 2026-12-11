package org.sourceanalysis.app.adapter.cli;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.node.ObjectNode;
import java.lang.reflect.Method;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.sourceanalysis.app.runtime.BusinessOutputArtifactKey;

/** The finite saved-method mode cannot accidentally reopen a legacy whole-view or dispatch route. */
class OntologyNativeContinuationRuntimeTest {
  @TempDir Path root;

  @Test void savedOnlyModelTierMayChangeButModelAndReasoningMayNot() throws Exception {
    Method check=OntologyConfiguredRuntime.class.getDeclaredMethod("requireNativeSavedOnlyModelIdentity",ObjectNode.class,ObjectNode.class);check.setAccessible(true);
    ObjectNode historical=provider("fast"),current=provider("default");
    check.invoke(null,current,historical);check.invoke(null,historical,historical);
    for(String field:List.of("model","reasoningEffort")) {
      ObjectNode wrong=current.deepCopy();((ObjectNode)wrong.path("runtimeIdentity")).put(field,"different");
      assertThatThrownBy(()->check.invoke(null,wrong,historical)).hasCauseInstanceOf(RuntimeException.class);
    }
  }

  @Test void endpointDeclarationSelectsItsExactConsumerAndUnknownShapesStayRejected() throws Exception {
    Method select=OntologyConfiguredRuntime.class.getDeclaredMethod("frozenEndpointScopeDeclaration",ObjectNode.class);select.setAccessible(true);
    ObjectNode declaration=com.fasterxml.jackson.databind.node.JsonNodeFactory.instance.objectNode();
    assertThat(select.invoke(null,declaration.deepCopy().put("schemaVersion","ontology-native-frozen-endpoint-context-bindings"))).isEqualTo(true);
    assertThat(select.invoke(null,declaration.deepCopy().put("schemaVersion","ontology-native-source-selection-context-bindings"))).isEqualTo(false);
    assertThatThrownBy(()->select.invoke(null,declaration.put("schemaVersion","unknown"))).hasCauseInstanceOf(IllegalArgumentException.class);
  }

  private static ObjectNode provider(String tier) {
    ObjectNode p=com.fasterxml.jackson.databind.node.JsonNodeFactory.instance.objectNode().put("serviceTier",tier);
    p.putObject("runtimeIdentity").put("model","neutral-model").put("reasoningEffort","low");return p;
  }

  ObjectNode plan() {
    ObjectNode p=new OntologyNativeCurrentCampaignTest().plan();
    p.put("nativeViewContinuation","native-review-with-retained-reference-cores")
        .put("nativeExpressionRepairContract","ontology-native-record-repair-with-expression-and-known-issues");
    p.putObject("nativeSavedMethodPairs").put("file",root.resolve("pairs.json").toAbsolutePath().toString())
        .put("sha256","f".repeat(64));
    ((ObjectNode)p.path("readingBudget")).put("maxNewStarts",0).put("maxConcurrency",1);
    return p;
  }

  @Test void exactSavedMethodModeParsesWithoutOpeningDeclarationsAndUsesItsOwnFrozenSchema() throws Exception {
    Object parsed=OntologyNativeCurrentCampaignTest.parse(plan());
    Method selected=parsed.getClass().getDeclaredMethod("nativeContinuation");selected.setAccessible(true);
    assertThat(selected.invoke(parsed)).isEqualTo(true);
    Method schema=OntologyConfiguredRuntime.class.getDeclaredMethod("separatedBusinessSchema",parsed.getClass());schema.setAccessible(true);
    assertThat(schema.invoke(null,parsed)).isEqualTo("ontology-execution-native-review-with-retained-reference-cores");
  }

  @Test void savedOnlyModeCanFreezeTheEndpointContextNeededByItsRealMethodPair() throws Exception {
    ObjectNode p=plan();p.putObject("nativeEndpointContext").put("file",root.resolve("endpoints.json").toAbsolutePath().toString()).put("sha256","a".repeat(64));
    p.put("nativeContextSourceProjection","included-task-aliases").put("serviceTier","default");
    assertThat(OntologyNativeCurrentCampaignTest.parse(p)).isNotNull();
  }

  @Test void partialSelectorsUnknownContractsAndDispatchAllowanceStayRejected() {
    for(String field:List.of("nativeViewContinuation","nativeExpressionRepairContract","nativeSavedMethodPairs","currentNativeReviewRun")) {
      ObjectNode p=plan();p.remove(field);
      assertThatThrownBy(()->OntologyNativeCurrentCampaignTest.parse(p)).hasCauseInstanceOf(IllegalArgumentException.class);
    }
    ObjectNode wrong=plan();wrong.put("nativeViewContinuation","native-review-with-retained-reference-cores-v2");
    assertThatThrownBy(()->OntologyNativeCurrentCampaignTest.parse(wrong)).hasCauseInstanceOf(IllegalArgumentException.class);
    ObjectNode dispatch=plan();((ObjectNode)dispatch.path("readingBudget")).put("maxNewStarts",2);
    assertThatThrownBy(()->OntologyNativeCurrentCampaignTest.parse(dispatch)).hasCauseInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(()->OntologyNativeCurrentCampaignTest.parse(plan().put("reviewCurrentRecords",true)))
        .hasCauseInstanceOf(IllegalArgumentException.class);
  }

  @Test void nativeContinuationExposesOnlyTheFourJsonViews() throws Exception {
    Method readable=OntologyConfiguredRuntime.class.getDeclaredMethod("nativeContinuationReadableKey",BusinessOutputArtifactKey.class);
    readable.setAccessible(true);
    for(BusinessOutputArtifactKey key:BusinessOutputArtifactKey.values()) {
      boolean expected=List.of(BusinessOutputArtifactKey.ONTOLOGY_CATALOG,BusinessOutputArtifactKey.ONTOLOGY_COVERAGE,
          BusinessOutputArtifactKey.ONTOLOGY_SOURCE_MAP,BusinessOutputArtifactKey.ONTOLOGY_ADMISSION).contains(key);
      assertThat(readable.invoke(null,key)).as(key.name()).isEqualTo(expected);
    }
  }

  @Test void anOverflowingDispatchAllowanceCannotMasqueradeAsZero() {
    ObjectNode p=plan();
    ((ObjectNode)p.path("readingBudget")).put("maxNewStarts",java.math.BigInteger.ONE.shiftLeft(64));
    assertThatThrownBy(()->OntologyNativeCurrentCampaignTest.parse(p))
        .hasCauseInstanceOf(IllegalArgumentException.class);
  }

  @Test void savedMethodSelectionMayNameRegisteredContextOutsideOldSeedsButLegacyMayNot() throws Exception {
    ObjectNode selected=plan();selected.putArray("currentRecordTargets").add("record:registered-method-target");
    assertThat(OntologyNativeCurrentCampaignTest.parse(selected)).isNotNull();
    ObjectNode legacy=new OntologyNativeCurrentCampaignTest().plan();
    legacy.putArray("currentRecordTargets").add("record:registered-method-target");
    assertThatThrownBy(()->OntologyNativeCurrentCampaignTest.parse(legacy)).hasCauseInstanceOf(IllegalArgumentException.class);
  }
  @Test void explicitDirectMethodFreezesItsQuestionFileAndSlotSelectionTogether() throws Exception {
    ObjectNode p=plan().put("currentRecordValidation","program-located-citation-support")
        .put("nativeProgramCitationSelection","slot-owned-locations");
    p.putArray("currentRecordTargets").add("record:declared-target");
    p.putObject("nativeDeclaredRepairQuestions").put("file",root.resolve("declared-questions.json").toAbsolutePath().toString()).put("sha256","a".repeat(64));
    assertThat(OntologyNativeCurrentCampaignTest.parse(p)).isNotNull();
    assertThat(OntologyNativeCurrentCampaignTest.parse(p.deepCopy().put("nativeProgramCitationSelection","slot-owned-grouped-ranges"))).isNotNull();
    for(String missing:List.of("nativeDeclaredRepairQuestions","nativeProgramCitationSelection","currentRecordTargets")) {
      ObjectNode bad=p.deepCopy();bad.remove(missing);
      assertThatThrownBy(()->OntologyNativeCurrentCampaignTest.parse(bad)).hasCauseInstanceOf(IllegalArgumentException.class);
    }
    assertThatThrownBy(()->OntologyNativeCurrentCampaignTest.parse(p.deepCopy().put("nativeProgramCitationSelection","unknown")))
        .hasCauseInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(()->OntologyNativeCurrentCampaignTest.parse(p.deepCopy().put("currentRecordValidation","citation-location-and-business-support")))
        .hasCauseInstanceOf(IllegalArgumentException.class);
  }

}
