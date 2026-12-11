package org.sourceanalysis.app.analysis.interpretation.ontology;
import static org.assertj.core.api.Assertions.*;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.*;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
class OntologyUsePlannerEntryIdentityTest {
  @Test void indexReadsEntryIdentifiersWithoutCopyingEverySourceDocument() throws Exception {
    var fixture=OntologyUseTaskPlannerTest.fixture();var copies=new AtomicInteger();Map<String,JsonNode> entries=new LinkedHashMap<>();
    fixture.corpus().entries().forEach((key,node)->entries.put(key,new CountedRoot((ObjectNode)node,copies)));
    var corpus=new OntologyEvidenceCorpus(fixture.corpus().sourceKey(),entries,fixture.corpus().provenance());copies.set(0);
    Class<?> type=Class.forName(OntologyUseTaskPlanner.class.getName()+"$Index");
    var from=type.getDeclaredMethod("from",OntologyEvidenceCorpus.class,OntologyUseMaterials.class);from.setAccessible(true);
    from.invoke(null,corpus,fixture.materials());
    assertThat(copies).as("Obtaining only the entry ID set must not deep-copy source documents").hasValue(0);
    var actual=OntologyUseTaskPlanner.plan(corpus,fixture.materials(),OntologyUseTaskPlannerTest.profile());
    var expected=OntologyUseTaskPlanner.plan(fixture.corpus(),fixture.materials(),OntologyUseTaskPlannerTest.profile());
    assertThat(actual.canonicalJson()).isEqualTo(expected.canonicalJson());assertThat(actual.canonicalSha256()).isEqualTo(expected.canonicalSha256());
    assertThat(copies.get()).as("Technical statistics still read actual evidence").isGreaterThan(0);
  }
  @Test void technicalStatisticsReadAllEntriesOneAtATimeWithoutRetainingASecondWholeCorpus() throws Exception {
    var fixture=OntologyUseTaskPlannerTest.fixture();var source=fixture.corpus();
    var field=OntologyEvidenceCorpus.class.getDeclaredField("entries");field.setAccessible(true);
    @SuppressWarnings("unchecked") Map<String,JsonNode> original=(Map<String,JsonNode>)field.get(source);
    var guarded=new LinkedHashMap<String,JsonNode>(original) {
      @Override public void forEach(java.util.function.BiConsumer<? super String,? super JsonNode> visitor){throw new AssertionError("Full-corpus defensive copy was requested instead of one entry at a time");}
    };
    field.set(source,guarded);
    var actual=OntologyTaskPlanner.plan(source,OntologyUseTaskPlannerTest.profile());
    assertThat(actual.toJson()).isEqualTo(fixture.oldPlan().toJson());
  }
  @Test void frozenTaskKeepsItsDefensiveCopyAndDraftReleasesTheOldRecipe() throws Exception {
    Class<?> scopeType=Class.forName(OntologyUseTaskPlanner.class.getName()+"$SourceScope");
    var of=scopeType.getDeclaredMethod("of",List.class,Collection.class,Collection.class,Collection.class);of.setAccessible(true);
    Object scope=of.invoke(null,List.of("entry:one"),List.of("use:one"),List.of(),List.of());
    Class<?> draftType=Class.forName(OntologyUseTaskPlanner.class.getName()+"$TaskDraft");
    var constructor=draftType.getDeclaredConstructor(UseTaskManifest.Task.class,scopeType);constructor.setAccessible(true);
    var recipe=JsonNodeFactory.instance.objectNode().put("kindVariant","ROOT_USE").put("neutral","original");
    var initial=new UseTaskManifest.Task("ontology-use-local-"+"a".repeat(64),OntologyUseKind.LOCAL,List.of("entry:one"),List.of("use:one"),List.of(),recipe);
    Object draft=constructor.newInstance(initial,scope);
    var freeze=draftType.getDeclaredMethod("freeze");freeze.setAccessible(true);
    var task=(UseTaskManifest.Task)freeze.invoke(draft);var retained=draftType.getDeclaredField("task");retained.setAccessible(true);
    assertThat(retained.get(draft)).as("Frozen drafts must not keep another full recipe tree").isNull();
    recipe.put("neutral","external mutation");assertThat(task.recipe().path("neutral").asText()).isEqualTo("original");
    var exposed=task.recipe();exposed.put("neutral","returned mutation");assertThat(task.recipe().path("neutral").asText()).isEqualTo("original");
    assertThatThrownBy(()->freeze.invoke(draft)).hasCauseInstanceOf(IllegalStateException.class);
  }
  static final class CountedRoot extends ObjectNode {
    private final AtomicInteger copies;
    CountedRoot(ObjectNode original,AtomicInteger copies){super(JsonNodeFactory.instance);this.copies=copies;original.fields().forEachRemaining(e->set(e.getKey(),e.getValue()));}
    @Override public ObjectNode deepCopy(){copies.incrementAndGet();var result=new CountedRoot(JsonNodeFactory.instance.objectNode(),copies);fields().forEachRemaining(e->result.set(e.getKey(),e.getValue().deepCopy()));return result;}
  }
}
