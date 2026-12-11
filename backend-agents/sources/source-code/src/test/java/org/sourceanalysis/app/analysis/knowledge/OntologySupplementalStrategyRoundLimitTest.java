package org.sourceanalysis.app.analysis.knowledge;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.node.ObjectNode;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.sourceanalysis.app.adapter.provider.StructuredModelProvider;
import org.sourceanalysis.app.adapter.provider.StructuredModelRequest;
import org.sourceanalysis.app.adapter.provider.StructuredModelResponse;
import org.sourceanalysis.app.artifact.AnalysisRunId;
import org.sourceanalysis.app.runtime.modeljob.BoundedModelJobExecutor;

/** A supported successor strategy reuses the existing fourth slot; JSON alone issues no token. */
class OntologySupplementalStrategyRoundLimitTest {
  @TempDir Path directory;

  @ParameterizedTest
  @ValueSource(strings={"mechanically-grounded-actual-use","citation-location-and-business-support"})
  void refinerChecksTheSameRegisteredStrategyFamilyBeforeAnyReservation(String strategy) throws Exception {
    var f=OntologySupplementalCorrectionDispatchTest.fixture(directory);
    ObjectNode map=f.prepared().sourceMap().deepCopy().put("nativeCurrentValidation",strategy);
    var attempt=new OntologyBusinessRefiner.RecordCorrectionAttempt(f.token().stableIdentity(),4,f.token());
    var method=OntologyBusinessRefiner.class.getDeclaredMethod("verifyRecordCorrectionAttempt",ObjectNode.class,
        OntologyBusinessRefiner.RecordCorrectionAttempt.class);method.setAccessible(true);
    var before=f.store().ontologyReadingBudget(f.budget());
    assertThatCode(()->method.invoke(null,map,attempt)).doesNotThrowAnyException();
    for(String fault:List.of("strategy","descriptor","scope")) {
      ObjectNode bad=map.deepCopy();
      if(fault.equals("strategy"))bad.put("nativeCurrentValidation","unknown-check-strategy");
      if(fault.equals("descriptor"))((ObjectNode)bad.path("nativeSupplementalCorrectionAllowance")).put("stableIdentity","0".repeat(64));
      if(fault.equals("scope"))((ObjectNode)bad.path("scopedReadingTask")).put("scopeRef","different");
      assertThatThrownBy(()->method.invoke(null,bad,attempt)).hasCauseInstanceOf(IllegalArgumentException.class);
    }
    assertThat(f.store().ontologyReadingBudget(f.budget())).isEqualTo(before);
  }

  @ParameterizedTest
  @ValueSource(strings={"mechanically-grounded-actual-use","citation-location-and-business-support"})
  void supportedStrategyUsesTheOriginalTokenAndCannotCreateAFifthRound(String strategy) throws Exception {
    var f=OntologySupplementalCorrectionDispatchTest.fixture(directory);
    ObjectNode goal=goal(f,strategy);
    assertThat(OntologyRecordCorrectionLoop.nativeScopedRoundLimit(goal)).isEqualTo(4);
    var binding=OntologyRecordCorrectionLoop.nativeScopedSupplementalBinding(f.store(),goal);
    assertThat(binding.descriptor()).isEqualTo(f.token().descriptor());
    assertThat(f.store().ontologyRefinementRecordAttemptSnapshot(binding.stableIdentity(),3).path("usedAttempts").asInt()).isEqualTo(3);
    String task="fourth-supported-strategy",fingerprint="8".repeat(64);
    String key=f.store().ontologyReadingAttemptKey("ontology-refinement",task,fingerprint);
    f.store().reserveOntologySupplementalCorrectionStart(f.budget(),binding,key,task,fingerprint);
    f.store().observeOntologyReadingStart(f.budget(),key);f.store().finishOntologyReadingStart(f.budget(),key,true);
    assertThat(f.store().ontologySupplementalCorrectionSnapshot(binding).path("usedAttempts").asInt()).isEqualTo(4);
    assertThatThrownBy(()->f.store().reserveOntologySupplementalCorrectionStart(f.budget(),binding,
        f.store().ontologyReadingAttemptKey("ontology-refinement","fifth","9".repeat(64)),"fifth","9".repeat(64)))
        .hasMessageContaining("ATTEMPTS_EXHAUSTED");
    assertThat(f.store().ontologyRefinementRecordAttemptSnapshot(binding.stableIdentity(),3).path("usedAttempts").asInt()).isEqualTo(3);
  }

  @Test void mismatchedIdentityMissingDescriptorAndUnknownStrategyRemainAtThree() throws Exception {
    var f=OntologySupplementalCorrectionDispatchTest.fixture(directory);
    for(String fault:List.of("identity","descriptor","strategy")) {
      ObjectNode goal=goal(f,"citation-location-and-business-support");
      if(fault.equals("identity"))goal.put("stableIdentity","0".repeat(64));
      if(fault.equals("descriptor"))((ObjectNode)goal.path("sourceMap")).remove("nativeSupplementalCorrectionAllowance");
      if(fault.equals("strategy"))((ObjectNode)goal.path("sourceMap")).put("nativeCurrentValidation","unknown-check-strategy");
      assertThat(OntologyRecordCorrectionLoop.nativeScopedRoundLimit(goal)).as(fault).isEqualTo(3);
      assertThatThrownBy(()->OntologyRecordCorrectionLoop.nativeScopedSupplementalBinding(f.store(),goal))
          .hasMessageContaining("supplemental correction not bound");
    }
    assertThat(f.store().ontologyReadingBudget(f.budget()).path("reservedStarts").asInt()).isEqualTo(3);
  }

  @Test void aMatchingButUnregisteredDescriptorCannotReachAProviderOrReserveAStart() throws Exception {
    var f=OntologySupplementalCorrectionDispatchTest.fixture(directory,false);
    ObjectNode goal=goal(f,"citation-location-and-business-support");
    assertThat(OntologyRecordCorrectionLoop.nativeScopedRoundLimit(goal)).isEqualTo(4);
    var before=f.store().ontologyReadingBudget(f.budget());var calls=new AtomicInteger();
    StructuredModelProvider forbidden=new StructuredModelProvider(){
      public StructuredModelResponse generate(StructuredModelRequest request){calls.incrementAndGet();throw new AssertionError("Unregistered allowance reached Provider");}
    };
    var refiner=new OntologyBusinessRefiner(forbidden,new BoundedModelJobExecutor(1,Map.of("ontology-refinement",1)),f.store());
    assertThatThrownBy(()->new OntologyRecordCorrectionLoop(f.store()).executeScopedLive(
        AnalysisRunId.parse("analysis-run:"+"c".repeat(64)),new OntologyRefinementInput.Scope("fixture",List.of("local:neutral")),
        new OntologyRefinementInput.Budget("fixture",2,1,0),f.budget(),refiner,
        com.fasterxml.jackson.databind.node.JsonNodeFactory.instance.arrayNode().add(goal),2))
        .isInstanceOf(RuntimeException.class);
    assertThat(calls).hasValue(0);
    assertThat(f.store().ontologyReadingBudget(f.budget())).isEqualTo(before);
    assertThat(f.store().ontologyRefinementRecordAttemptSnapshot(goal.path("stableIdentity").asText(),3).path("usedAttempts").asInt()).isEqualTo(3);
  }

  static ObjectNode goal(OntologySupplementalCorrectionDispatchTest.Fixture fixture,String strategy) {
    ObjectNode goal=com.fasterxml.jackson.databind.node.JsonNodeFactory.instance.objectNode()
        .put("scopeRef",fixture.prepared().input().path("scopeRef").asText()).put("initialStage","CORRECT")
        .put("stableIdentity",fixture.descriptor().path("stableIdentity").asText()).put("nextRound",4);
    goal.set("input",fixture.prepared().input().deepCopy());
    ObjectNode map=fixture.prepared().sourceMap().deepCopy();map.put("nativeCurrentValidation",strategy);
    map.remove("recordCorrection");goal.set("sourceMap",map);return goal;
  }
}
