package org.sourceanalysis.app.analysis.interpretation.ontology;

import static org.assertj.core.api.Assertions.assertThat;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** Pure metadata refusal proof: never decides business sameness or creates a relationship. */
class OntologySourceOwnerDispositionTest {
  private static final JsonNodeFactory N=JsonNodeFactory.instance;
  private static final String SOURCE="source:ownership-proof";
  private record Case(UseTaskManifest manifest,UseTaskManifest.Task reference) {}
  @Test void provesRealDistinctRootOwnersWithoutChangingFrozenValues() throws Exception {
    Case c=fixture("");var before=c.manifest().canonicalJson();var recipe=c.reference().recipe();
    assertThat(proves(c)).isTrue();
    assertThat(c.manifest().canonicalJson()).isEqualTo(before);
    assertThat(c.reference().recipe()).isEqualTo(recipe);
    assertThat(recipe.path("currentOwnerUseRefs")).hasSize(2);
    assertThat(recipe.path("candidates")).hasSize(1);
  }
  @Test void doesNotMistakeMalformedOrNonRootMetadataForBusinessAmbiguity() throws Exception {
    for(String fault:List.of("single","duplicate","blank","reverse","missing-root","wrong-entry","wrong-root-use","multiple-root-uses","wrong-variant"))
      assertThat(proves(fixture(fault))).as(fault).isFalse();
  }
  @Test void executorAndBothPublicationConsumersUseTheSameExactRefusalProof() throws Exception {
    Case c=fixture("");
    assertThat(classify(c,"UNRESOLVED_SOURCE_OWNER")).isEqualTo("UNRESOLVED_SOURCE_OWNER");
    assertThat(reasons(c,true)).contains("UNRESOLVED_SOURCE_OWNER");
    assertThat(reasons(c,false)).contains("UNRESOLVED_SOURCE_OWNER");
    for(String drift:List.of("SOURCE_BASIS_MISMATCH: changed", "MATERIAL_FINGERPRINT_MISMATCH: changed", "MANIFEST_FINGERPRINT_MISMATCH: changed", "UNRESOLVED_SOURCE_OWNER: unrelated"))
      assertThat(classify(c,drift)).as(drift).isNull();
    for(String fault:List.of("single","duplicate","blank","reverse","missing-root","wrong-entry","wrong-root-use","multiple-root-uses","wrong-variant")) {
      Case invalid=fixture(fault);
      assertThat(classify(invalid,"UNRESOLVED_SOURCE_OWNER")).as(fault).isNull();
      assertThat(reasons(invalid,true)).as(fault).doesNotContain("UNRESOLVED_SOURCE_OWNER");
      assertThat(reasons(invalid,false)).as(fault).doesNotContain("UNRESOLVED_SOURCE_OWNER");
    }
  }
  private static String classify(Case c,String message)throws Exception {
    Method m=Class.forName("org.sourceanalysis.app.runtime.PersistedOntologyRunExecutor").getDeclaredMethod(
        "localPreparationBlockCode",IllegalArgumentException.class,UseTaskManifest.Task.class,UseTaskManifest.class,OntologyUseMaterials.class);
    m.setAccessible(true);
    return (String)m.invoke(null,new IllegalArgumentException(message),c.reference(),c.manifest(),null);
  }
  @SuppressWarnings("unchecked") private static List<String> reasons(Case c,boolean publisher)throws Exception {
    Class<?> owner=Class.forName("org.sourceanalysis.app.analysis.knowledge."+(publisher?"OntologyCatalogPublisher":"OntologyCheckpointReader"));
    Method m=publisher?owner.getDeclaredMethod("scopedCatalogBlockedReasons",UseTaskManifest.Task.class,boolean.class,UseTaskManifest.class,OntologyUseMaterials.class)
        :owner.getDeclaredMethod("scopedCatalogBlockedReasons",UseTaskManifest.class,UseTaskManifest.Task.class,boolean.class);
    m.setAccessible(true);
    return (List<String>)(publisher?m.invoke(null,c.reference(),false,c.manifest(),null):m.invoke(null,c.manifest(),c.reference(),false));
  }
  @org.junit.jupiter.api.io.TempDir java.nio.file.Path journal;
  @Test void unexpectedPreparationFailureKeepsPrivateCauseWithoutStartingAModel() throws Exception {
    Case c=fixture("");
    var run=org.sourceanalysis.app.artifact.AnalysisRunId.parse("analysis-run:"+"f".repeat(64));
    var store=new org.sourceanalysis.app.runtime.modeljob.PrivateModelJobResultStore(journal,run,"ontology-input-preparation");
    var binding=store.bindOntologyReadingBudget("a".repeat(64),List.of("entry:one"),5,1);
    var before=store.ontologyReadingBudget(binding);
    Method m;
    try {m=Class.forName("org.sourceanalysis.app.runtime.PersistedOntologyRunExecutor").getDeclaredMethod(
        "recordScopedPreparationFailure",java.nio.file.Path.class,org.sourceanalysis.app.artifact.AnalysisRunId.class,UseTaskManifest.Task.class,IllegalArgumentException.class);}
    catch(NoSuchMethodException missing){throw new AssertionError("unknown preparation errors lose the exact private task and cause",missing);}
    m.setAccessible(true);
    var failure=new IllegalArgumentException("PRIVATE_SOURCE_FRAGMENT: deliberate fixture");
    String key=(String)m.invoke(null,journal,run,c.reference(),failure);
    assertThat(key).matches("[0-9a-f]{64}");
    ObjectNode saved=store.readTerminalFailure(key).orElseThrow();
    assertThat(saved.path("taskRef").asText()).isEqualTo(c.reference().taskRef());
    assertThat(saved.path("kind").asText()).isEqualTo("REFERENCE");
    assertThat(saved.path("privateStacktrace").asText()).contains("PRIVATE_SOURCE_FRAGMENT");
    assertThat(store.readOntologyStarted(key)).isEmpty();
    assertThat(store.readOntologyRaw(key)).isEmpty();
    assertThat(store.ontologyReadingBudget(binding)).isEqualTo(before);
  }
  private static boolean proves(Case c)throws Exception {
    Method m;
    try {m=OntologyUseRequestAssembler.class.getMethod("isAuthenticAmbiguousSourceOwnerReference",UseTaskManifest.class,UseTaskManifest.Task.class);}
    catch(NoSuchMethodException missing){throw new AssertionError("scoped ownership refusal lacks a shared manifest proof",missing);}
    return (boolean)m.invoke(null,c.manifest(),c.reference());
  }
  private static Case fixture(String fault) {
    List<UseTaskManifest.Task> tasks=new ArrayList<>();List<String> deps=new ArrayList<>();
    for(String use:List.of("use:a","use:b")) {
      String entry=use.equals("use:b")&&fault.equals("wrong-entry")?"entry:other":"entry:one";
      ObjectNode recipe=N.objectNode().put("currentUseRef",use.equals("use:b")&&fault.equals("wrong-root-use")?"use:wrong":use);
      List<String> uses=use.equals("use:b")&&fault.equals("multiple-root-uses")?List.of(use,"use:extra"):List.of(use);
      var local=task(OntologyUseKind.LOCAL,List.of(entry),uses,List.of(),recipe);
      tasks.add(local);if(!(use.equals("use:b")&&fault.equals("missing-root")))deps.add(local.taskRef());
    }
    ObjectNode recipe=N.objectNode().put("kindVariant",fault.equals("wrong-variant")?"GENERAL_LINK":"SOURCE_SELECTION").put("selectionKey","selection:one");
    var owners=recipe.putArray("currentOwnerUseRefs");
    if(fault.equals("reverse")) owners.add("use:b").add("use:a");
    else {owners.add("use:a");if(!fault.equals("single"))owners.add(fault.equals("duplicate")?"use:a":fault.equals("blank")?" ":"use:b");}
    recipe.putArray("candidates").addObject().put("candidateKey","candidate:one").put("candidateUseRef","use:a");recipe.putArray("gaps");
    var ref=task(OntologyUseKind.REFERENCE,List.of("entry:one"),List.of("use:a","use:b"),deps,recipe);tasks.add(ref);
    var manifest=new UseTaskManifest(SOURCE,"a".repeat(64),"b".repeat(64),tasks,Map.of(),Map.of());
    return new Case(manifest,manifest.task(ref.taskRef()));
  }
  private static UseTaskManifest.Task task(OntologyUseKind kind,List<String> entries,List<String> uses,List<String> deps,ObjectNode recipe) {
    String ref=UseTaskManifest.taskRefFor(SOURCE,kind,entries,uses,recipe);
    return new UseTaskManifest.Task(ref,kind,entries,uses,deps,recipe);
  }
}
