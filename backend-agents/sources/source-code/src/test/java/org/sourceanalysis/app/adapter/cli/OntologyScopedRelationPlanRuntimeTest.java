package org.sourceanalysis.app.adapter.cli;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.sourceanalysis.app.analysis.knowledge.OntologyPublicationSupport;
import org.sourceanalysis.app.artifact.*;

/** Syntax and routing only; declaring paths does not authenticate their bytes or review authority. */
class OntologyScopedRelationPlanRuntimeTest {
  @TempDir Path temporary;
  private static final CanonicalJsonCodec JSON = new CanonicalJsonCodec();
  private static final String TYPE = "org.sourceanalysis.app.adapter.cli.OntologyConfiguredRuntime$SeparatedBusinessPlan";

  @Test void failedScopedExecutionReturnsNonzeroWhileOtherOldPathsKeepTheirBehavior() throws Exception {
    var type=org.sourceanalysis.app.runtime.AnalysisRunLifecycleState.class;
    var method=OntologyConfiguredRuntime.class.getDeclaredMethod("separatedResultExitCode",boolean.class,boolean.class,type);
    method.setAccessible(true);
    assertThat(invoke(method,null,false,true,org.sourceanalysis.app.runtime.AnalysisRunLifecycleState.FAILED)).isEqualTo(2);
    assertThat(invoke(method,null,false,true,org.sourceanalysis.app.runtime.AnalysisRunLifecycleState.FINISHED)).isEqualTo(0);
    assertThat(invoke(method,null,false,false,org.sourceanalysis.app.runtime.AnalysisRunLifecycleState.FAILED)).isEqualTo(0);
  }

  @Test void usesItsOwnVersionAndPersistedParentWithNoReadingTasks() throws Exception {
    Object parsed = load(plan());
    Method schema = OntologyConfiguredRuntime.class.getDeclaredMethod("separatedBusinessSchema", parsed.getClass());
    schema.setAccessible(true);
    assertThat(invoke(schema, null, parsed)).isEqualTo("model-job-execution-config-v33");
    Method persisted = OntologyConfiguredRuntime.class.getDeclaredMethod("usesPersistedSeparatedSource", parsed.getClass());
    persisted.setAccessible(true);
    assertThat(invoke(persisted, null, parsed)).isEqualTo(true);
    assertThat(call(parsed, "scopedRelations")).isEqualTo(true);
    assertThat(call(parsed, "scopedReference")).isEqualTo(false);
  }

  @Test void rejectsTasksExtraParentAnswersAndMissingReviewer() throws Exception {
    ObjectNode tasks = plan(); tasks.withArray("tasks").addObject().put("taskKey", "forbidden");
    assertThatThrownBy(() -> load(tasks)).isInstanceOf(IllegalArgumentException.class);
    ObjectNode parent = plan(); parent.put("desiredParent", "some-object");
    assertThatThrownBy(() -> load(parent)).isInstanceOf(IllegalArgumentException.class);
    ObjectNode author = plan(); author.remove("expectedReviewAuthor");
    assertThatThrownBy(() -> load(author)).isInstanceOf(IllegalArgumentException.class);
  }

  @Test void atomicSavedPairsUsePerPairJobsAndOwnFrozenVersion()throws Exception{
    var p=plan();p.put("schemaVersion","ontology-refinement-plan-v21");p.remove("expectedReviewAuthor");
    var job=p.putObject("expectedReviewJobs").putObject("pair-one").put("correctionRequestSha256","a".repeat(64))
        .put("reviewRequestSha256","b".repeat(64)).put("sourceBasis","snapshot:"+"a".repeat(64));job.putArray("allowedIssueRefs").add("issue:one");
    Object parsed=load(p);Method schema=OntologyConfiguredRuntime.class.getDeclaredMethod("separatedBusinessSchema",parsed.getClass());schema.setAccessible(true);
    assertThat(invoke(schema,null,parsed)).isEqualTo("model-job-execution-config-v34");
    assertThat(call(parsed,"scopedRelations")).isEqualTo(true);
    var wrong=p.deepCopy();wrong.put("expectedReviewAuthor","not a job");assertThatThrownBy(()->load(wrong)).isInstanceOf(IllegalArgumentException.class);
    job.put("reviewRequestSha256",job.path("correctionRequestSha256").asText());assertThatThrownBy(()->load(p)).isInstanceOf(IllegalArgumentException.class);
  }

  private ObjectNode plan() {
    ObjectNode p = JsonNodeFactory.instance.objectNode().put("schemaVersion", "ontology-refinement-plan-v20")
        .put("profile", "DERIVE_REVIEWED_BUSINESS_VIEW").put("expectedReviewAuthor", "SOURCE_REVIEWER")
        .put("expectedBaseCatalogSha256", "c".repeat(64));
    p.set("semanticHandoffCheckpoint", OntologyPublicationSupport.metadataNode(ref("1")));
    p.set("baseViewCheckpoint", OntologyPublicationSupport.metadataNode(ref("5")));
    p.putObject("scopedRelations").put("file", temporary.resolve("input.json").toAbsolutePath().toString())
        .put("sha256", "c".repeat(64)); p.putArray("tasks"); p.put("mode", "ADOPT_SAVED_READINGS"); return p;
  }
  private static ModulePublicationReference ref(String digit) {
    return new ModulePublicationReference(new AnalysisStepModuleAddress(AnalysisRunId.parse("analysis-run:" + digit.repeat(64)),
        AnalysisStepKey.REPOSITORY_KNOWLEDGE, 6, "ontology-catalog-publisher"),
        ModuleArtifactRoot.parse("module-root:" + digit.repeat(64)),
        ModuleReceiptId.parse("module-receipt:" + digit.repeat(64)), Sha256Digest.parse(digit.repeat(64)));
  }
  private Object load(ObjectNode p) throws Exception {
    Path file = Files.write(temporary.resolve("plan.json"), JSON.encodeCanonical(p).copyToByteArray());
    Method m = Class.forName(TYPE).getDeclaredMethod("load", Path.class);m.setAccessible(true); return invoke(m, null, file);
  }
  private static Object call(Object target, String name) throws Exception {
    Method m = target.getClass().getDeclaredMethod(name);m.setAccessible(true);return invoke(m, target);
  }
  private static Object invoke(Method m, Object target, Object... args) throws Exception {
    try { return m.invoke(target,args); }
    catch (InvocationTargetException e) {
      if (e.getCause() instanceof Exception x) throw x;
      if (e.getCause() instanceof Error x) throw x;throw new AssertionError(e.getCause());
    }
  }
}
