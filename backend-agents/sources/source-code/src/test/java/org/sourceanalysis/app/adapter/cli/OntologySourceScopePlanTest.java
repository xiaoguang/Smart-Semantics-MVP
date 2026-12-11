package org.sourceanalysis.app.adapter.cli;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.node.ObjectNode;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;
import org.sourceanalysis.app.artifact.ImmutableBytes;

class OntologySourceScopePlanTest {
  private static final CanonicalJsonCodec JSON = new CanonicalJsonCodec();

  @Test void newModelProtocolPlanHasItsOwnExactIdentityDeclaration() throws Exception {
    assertThat(parse(plan())).isNotNull();
  }

  @Test void duplicateSourceIdentitiesAndUnexpectedFieldsAreRejected() throws Exception {
    ObjectNode duplicate=plan();duplicate.withArray("presentationIdentities").add(duplicate.at("/presentationIdentities/0").deepCopy());
    assertThatThrownBy(()->parse(duplicate)).hasCauseInstanceOf(IllegalArgumentException.class);
    ObjectNode unexpected=plan();((ObjectNode)unexpected.at("/presentationIdentities/0")).put("expectedBusinessAnswer","forbidden");
    assertThatThrownBy(()->parse(unexpected)).hasCauseInstanceOf(IllegalArgumentException.class);
  }

  @Test void oldProtocolDoesNotSilentlyAcceptTheNewPresentationDeclaration() throws Exception {
    ObjectNode old=plan().put("nativeMemberReviewContract","ontology-precise-second-reading");
    assertThatThrownBy(()->parse(old)).hasCauseInstanceOf(IllegalArgumentException.class);
  }

  @Test void acceptsOneExplicitFocusedSourceUseWithFastService() throws Exception {
    assertThat(parse(focusedPlan())).isNotNull();
  }

  @Test void standalonePlanSelectsOneUseWithoutManualSchemaIdentity() throws Exception {
    ObjectNode standalone = focusedPlan().put("requestRecipe", "source-scope-reading-task-slot");
    standalone.remove(List.of("presentationIdentities", "focusQuestion"));
    assertThat(parse(standalone)).isNotNull();
    ObjectNode manual = standalone.deepCopy();
    manual.putArray("presentationIdentities");
    assertThatThrownBy(() -> parse(manual)).hasCauseInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(() -> parse(standalone.deepCopy().put("requestRecipe", "unknown")))
        .hasCauseInstanceOf(IllegalArgumentException.class);
    ObjectNode ambiguous = standalone.deepCopy();
    ambiguous.withArray("selectedSourceTaskRefs").add("zz-other-use");
    assertThatThrownBy(() -> parse(ambiguous)).hasCauseInstanceOf(IllegalArgumentException.class);
  }

  @Test void focusedPlanRejectsOtherScopesInvalidQuestionsAndSavedReadingRetry() throws Exception {
    ObjectNode multiple = plan().put("focusQuestion", "提交时哪个字段会更新？");
    ObjectNode implicit = focusedPlan();
    implicit.remove("selectedSourceTaskRefs");
    ObjectNode wrongContract = focusedPlan().put("nativeMemberReviewContract", "ontology-precise-second-reading");
    ObjectNode excessBudget = focusedPlan();
    ((ObjectNode) excessBudget.path("readingBudget")).put("maxNewStarts", 3);
    for (ObjectNode bad : List.of(multiple, implicit, wrongContract, excessBudget,
        focusedPlan().put("focusQuestion", " "), focusedPlan().putNull("focusQuestion"),
        focusedPlan().put("focusQuestion", "第一行\n第二行"), focusedPlan().put("focusQuestion", "末尾换行\n"),
        focusedPlan().put("focusQuestion", "第一行\u2028第二行"),
        focusedPlan().put("savedReadingsFromRun", "analysis-run:" + "8".repeat(64)))) {
      assertThatThrownBy(() -> parse(bad)).hasCauseInstanceOf(IllegalArgumentException.class);
    }
  }

  private static ObjectNode focusedPlan() throws Exception {
    ObjectNode plan = plan().put("focusQuestion", "提交时哪个字段会更新？").put("serviceTier", "fast");
    plan.withArray("selectedSourceTaskRefs").remove(1);
    plan.withArray("presentationIdentities").remove(1);
    ((ObjectNode) plan.path("readingBudget")).put("maxNewStarts", 2);
    return plan;
  }

  private static ObjectNode plan() throws Exception {
    try(var in=OntologySourceScopePlanTest.class.getResourceAsStream("/fixtures/ontology-source-scope-independent-reading/source-plan.json")) {
      ObjectNode result=(ObjectNode)JSON.parseCanonical(ImmutableBytes.copyOf(in.readAllBytes()));
      result.put("nativeMemberReviewContract","ontology-source-scope-independent-reading");
      var identities=result.putArray("presentationIdentities");int index=0;
      for(var task:result.path("selectedSourceTaskRefs"))identities.addObject().put("sourceTaskRef",task.asText()).put("modelSchemaId","urn:test:source-scope:"+(index++));
      return result;
    }
  }

  private static Object parse(ObjectNode value) throws Exception {
    Class<?> type=Class.forName("org.sourceanalysis.app.adapter.cli.OntologyConfiguredRuntime$SeparatedBusinessPlan");
    var method=type.getDeclaredMethod("parse",Path.class,byte[].class);method.setAccessible(true);
    return method.invoke(null,Path.of("source-scope-test-plan.json"),JSON.encodeCanonical(value).copyToByteArray());
  }
}
