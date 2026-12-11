package org.sourceanalysis.app.analysis.interpretation.ontology;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.sourceanalysis.app.runtime.OntologyUseExecutionContext;

class OntologyReadingDrivenRoutingTest {

  @ParameterizedTest
  @ValueSource(strings = {"ontology-reading-driven-basic-validation",
      "ontology-reading-driven-literal-evidence-validation"})
  void newScopedRunsFreezeExactOrdinaryProtocolForEachActualStage(String policy) throws Exception {
    var fixture=OntologyUseTestFixture.p03();
    var manifest=OntologyUseTaskPlannerTest.planForTests(fixture);
    for(var kind:OntologyUseKind.values()) {
      String target=kind==OntologyUseKind.LOCAL ? "SINGLE":"CATALOG";
      assertThat(protocol(target,kind,manifest.tasks(),policy)).isEqualTo(
          "urn:sourceanalysis:ontology-"+kind.name().toLowerCase().replace('_','-')+"-reading-driven-response");
    }
    assertThat(protocol("CATALOG",null,manifest.tasks(),policy)).isEqualTo("ontology-reading-driven-catalog");
  }

  @ParameterizedTest
  @ValueSource(strings = {"ontology-reading-driven-basic-validation",
      "ontology-reading-driven-literal-evidence-validation"})
  void ordinaryFrozenContextAcceptsOnlyItsOwnExactPolicyAndProtocol(String policy) {
    var fixture=OntologyUseTestFixture.p03Scoped();
    var manifest=OntologyUseTaskPlannerTest.planForTests(fixture);
    var selection=OntologyTaskPlanner.selectFrontendUses(fixture.materials(),manifest,Set.copyOf(fixture.corpus().entryIds()));
    var binding=new OntologyUseExecutionContext.ScopedBinding(selection,List.of(),selection.taskRefs(),
        null,"a".repeat(64),null,List.of(),"urn:sourceanalysis:ontology-reference-reading-driven-response",
        OntologyRequestFactory.SCOPED_PROJECTION_V1,policy,false);
    assertThat(binding.firstLayerValidationPolicy()).isEqualTo(policy);
    assertThatThrownBy(()->new OntologyUseExecutionContext.ScopedBinding(selection,List.of(),selection.taskRefs(),
        null,"a".repeat(64),null,List.of(),"urn:sourceanalysis:ontology-reference-reading-driven-response",
        OntologyRequestFactory.SCOPED_PROJECTION_V1,OntologyRequestFactory.FIRST_LAYER_VALIDATION_V2,false))
        .isInstanceOf(IllegalArgumentException.class);
  }

  private static String protocol(String name,OntologyUseKind kind,List<UseTaskManifest.Task> tasks,String policy) throws Exception {
    Class<?> type=Class.forName("org.sourceanalysis.app.adapter.cli.OntologyConfiguredRuntime");
    Class<?> target=Class.forName(type.getName()+"$Target");Object selected=null;
    for(Object value:target.getEnumConstants())if(name.equals(value.toString()))selected=value;
    Method method=type.getDeclaredMethod("scopedProtocol",target,OntologyUseKind.class,List.class,List.class,String.class);
    method.setAccessible(true);
    try {return (String)method.invoke(null,selected,kind,tasks,List.of(),policy);}
    catch(InvocationTargetException e){throw (Exception)e.getCause();}
  }
}
