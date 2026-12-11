package org.sourceanalysis.app.adapter.cli;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.nio.file.Files;
import java.nio.file.Path;
import java.lang.reflect.InvocationTargetException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** User selects a saved technical owner; source/controls/manifest remain program-derived. */
class OntologyNativeMaterialConfigurationTest {
  private static final ObjectMapper JSON = new ObjectMapper();
  @TempDir Path root;
  @Test void programLocatedContractRequiresCurrentParentAndExactQuestionDeclaration() throws Exception {
    var codec = new org.sourceanalysis.app.artifact.CanonicalJsonCodec(); ObjectNode plan;
    try (var in = getClass().getResourceAsStream("/analysis/ontology/native-guided-frozen-header.json")) {
      ObjectNode frozen = (ObjectNode) codec.parseStrictJson(org.sourceanalysis.app.artifact.ImmutableBytes.copyOf(in.readAllBytes()));
      plan = ((ObjectNode) frozen.at("/refinementExecution/plan")).deepCopy();
    }
    plan.remove(java.util.List.of("historicalPreflightCompletion", "savedReadingsFromRun", "nativeIssueFocus", "readingCampaign"));
    plan.put("currentNativeReviewRun", "analysis-run:" + "9".repeat(64)).put("nativeRepairRepresentation", "referenced-source-context")
        .put("nativeMemberReviewContract", "existing-claims-with-program-located-evidence").put("nativeReadingRepresentation", "use-and-source-context")
        .put("reviewPhase", "READ_CHECK_ONLY");
    plan.putObject("existingClaimQuestions").put("file", root.resolve("questions.json").toString()).put("sha256", "a".repeat(64));
    var type = Class.forName(OntologyConfiguredRuntime.class.getName() + "$SeparatedBusinessPlan");
    var parse = type.getDeclaredMethod("parse", Path.class, byte[].class); parse.setAccessible(true);
    assertThat(parse.invoke(null, null, codec.encodeCanonical(plan).copyToByteArray())).isNotNull();
    ObjectNode bad = plan.deepCopy(); bad.remove("currentNativeReviewRun");
    assertThatThrownBy(() -> parse.invoke(null, null, codec.encodeCanonical(bad).copyToByteArray())).hasCauseInstanceOf(IllegalArgumentException.class);
    ObjectNode mixed = plan.deepCopy().put("reviewCurrentRecords", true);
    assertThatThrownBy(() -> parse.invoke(null, null, codec.encodeCanonical(mixed).copyToByteArray())).hasCauseInstanceOf(IllegalArgumentException.class);
    ObjectNode legacy = plan.deepCopy();legacy.remove("nativeMemberReviewContract");
    assertThatThrownBy(() -> parse.invoke(null, null, codec.encodeCanonical(legacy).copyToByteArray())).hasCauseInstanceOf(IllegalArgumentException.class);
  }

  @Test void programMaterialMenuContractRequiresCurrentParentAndReadOnlyPhase() throws Exception {
    var codec = new org.sourceanalysis.app.artifact.CanonicalJsonCodec(); ObjectNode plan;
    try (var in = getClass().getResourceAsStream("/analysis/ontology/native-guided-frozen-header.json")) {
      ObjectNode frozen = (ObjectNode) codec.parseStrictJson(org.sourceanalysis.app.artifact.ImmutableBytes.copyOf(in.readAllBytes()));
      plan = ((ObjectNode) frozen.at("/refinementExecution/plan")).deepCopy();
    }
    plan.remove(java.util.List.of("historicalPreflightCompletion", "savedReadingsFromRun", "nativeIssueFocus", "readingCampaign"));
    plan.put("currentNativeReviewRun", "analysis-run:" + "9".repeat(64)).put("nativeRepairRepresentation", "referenced-source-context")
        .put("nativeMemberReviewContract", "existing-claims-with-program-material-menu").put("nativeReadingRepresentation", "use-and-source-context")
        .put("reviewPhase", "READ_CHECK_ONLY");
    plan.putObject("existingClaimQuestions").put("file", root.resolve("program-material-questions.json").toString()).put("sha256", "a".repeat(64));
    var type = Class.forName(OntologyConfiguredRuntime.class.getName() + "$SeparatedBusinessPlan");
    var parse = type.getDeclaredMethod("parse", Path.class, byte[].class); parse.setAccessible(true);
    assertThat(parse.invoke(null, null, codec.encodeCanonical(plan).copyToByteArray())).isNotNull();

    ObjectNode withoutCurrentParent = plan.deepCopy(); withoutCurrentParent.remove("currentNativeReviewRun");
    assertThatThrownBy(() -> parse.invoke(null, null, codec.encodeCanonical(withoutCurrentParent).copyToByteArray()))
        .hasCauseInstanceOf(IllegalArgumentException.class);
    ObjectNode writablePhase = plan.deepCopy(); writablePhase.put("reviewPhase", "READ_CORRECT_CHECK");
    assertThatThrownBy(() -> parse.invoke(null, null, codec.encodeCanonical(writablePhase).copyToByteArray()))
        .hasCauseInstanceOf(IllegalArgumentException.class);
  }
  @Test void currentSelectionCanOnlyNarrowItsAuthenticatedParentUnderTheNewContract() throws Exception {
    var guard=OntologyConfiguredRuntime.class.getDeclaredMethod("nativeCurrentSelectionCompatible",java.util.List.class,java.util.List.class,String.class);guard.setAccessible(true);
    var parent=java.util.List.of("record:a","record:b");
    assertThat((boolean)guard.invoke(null,parent,java.util.List.of("record:a"),"use-and-numbered-source-context")).isTrue();
    assertThat((boolean)guard.invoke(null,parent,java.util.List.of("record:outside"),"use-and-numbered-source-context")).isFalse();
    assertThat((boolean)guard.invoke(null,parent,java.util.List.of(),"use-and-numbered-source-context")).isFalse();
    assertThat((boolean)guard.invoke(null,parent,java.util.List.of("record:a"),"referenced-source-context")).isFalse();
    assertThat((boolean)guard.invoke(null,parent,parent,"referenced-source-context")).isTrue();
  }

  @Test void nativeContinuationObservationRequiresItsAuthenticatedTransition() throws Exception {
    java.lang.reflect.Method guard;
    try {guard=OntologyConfiguredRuntime.class.getDeclaredMethod("requireNativeContinuationObservation",
        String.class,boolean.class,boolean.class,boolean.class);}
    catch(NoSuchMethodException missing){throw new AssertionError("The observed entry must admit only the authenticated native continuation transition",missing);}
    guard.setAccessible(true);guard.invoke(null,"FAILED",false,true,true);
    assertThatThrownBy(()->guard.invoke(null,"QUEUED",false,true,true)).hasCauseInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(()->guard.invoke(null,"FAILED",true,true,true)).hasCauseInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(()->guard.invoke(null,"FAILED",false,false,true)).hasCauseInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(()->guard.invoke(null,"FAILED",false,true,false)).hasCauseInstanceOf(IllegalArgumentException.class);
  }
  @Test void completedNativeReportCanOnlyResumePublicationWithExactInitialAndNoUnknownStart() throws Exception {
    var guard=OntologyConfiguredRuntime.class.getDeclaredMethod("requireNativePublicationContinuation",org.sourceanalysis.app.runtime.AnalysisRunLifecycleState.class,boolean.class,ObjectNode.class,ObjectNode.class,int.class);guard.setAccessible(true);
    var initial=JsonNodeFactory.instance.objectNode().put("startAttempts",1).put("unknownStarts",0);
    var complete=JsonNodeFactory.instance.objectNode().put("startAttempts",1).put("unknownStarts",0);complete.set("initialExecution",initial.deepCopy());
    var failed=org.sourceanalysis.app.runtime.AnalysisRunLifecycleState.FAILED;
    guard.invoke(null,failed,false,initial,complete,1);
    assertThatThrownBy(()->guard.invoke(null,failed,true,initial,complete,1)).hasCauseInstanceOf(IllegalArgumentException.class);
    complete.put("unknownStarts",1);
    assertThatThrownBy(()->guard.invoke(null,failed,false,initial,complete,1)).hasCauseInstanceOf(IllegalArgumentException.class);
    complete.put("unknownStarts",0);((ObjectNode)complete.path("initialExecution")).put("startAttempts",0);
    assertThatThrownBy(()->guard.invoke(null,failed,false,initial,complete,1)).hasCauseInstanceOf(IllegalArgumentException.class);
  }

  @Test void nativeFailureKeepsPartialCountsAndHidesPrivateTrace() throws Exception {
    java.lang.reflect.Method save, render;
    try {
      save=OntologyConfiguredRuntime.class.getDeclaredMethod("saveNativeReviewControlFailure",
          org.sourceanalysis.app.runtime.modeljob.PrivateModelJobResultStore.class,org.sourceanalysis.app.artifact.AnalysisRunId.class,
          String.class,String.class,RuntimeException.class);
      render=OntologyConfiguredRuntime.class.getDeclaredMethod("nativeReviewProgressJson",String.class,ObjectNode.class,ObjectNode.class,ObjectNode.class);
    } catch(NoSuchMethodException missing) { throw new AssertionError("Native failures must retain exact private diagnosis and public partial counts",missing); }
    save.setAccessible(true);render.setAccessible(true);
    var run=org.sourceanalysis.app.artifact.AnalysisRunId.parse("analysis-run:"+"a".repeat(64));
    var journal=new org.sourceanalysis.app.runtime.modeljob.PrivateModelJobResultStore(root,run,"ontology-native-review-control");
    save.invoke(null,journal,run,"b".repeat(64),"INITIAL_AUTHENTICATION_OR_TARGET_PREPARATION",
        new IllegalArgumentException("REVIEWED_COMPOSITION_INVALID:NATIVE_MEMBERSHIP_REVIEW_DUPLICATE"));
    ObjectNode failure=journal.readTerminalFailure("control").orElseThrow();
    assertThat(failure.path("privateStackTrace").asText()).contains("IllegalArgumentException");
    ObjectNode initial=JsonNodeFactory.instance.objectNode().put("modelStarts",5).put("newModelStarts",5).put("startAttempts",5).put("unknownStarts",0);
    initial.putArray("tasks").add("read:neutral");initial.putArray("dispositions");
    String base=JsonNodeFactory.instance.objectNode().put("runId",run.value()).put("lifecycleState","FAILED").toString();
    String result=(String)render.invoke(null,base,null,initial,failure);
    var parsed=new com.fasterxml.jackson.databind.ObjectMapper().readTree(result);
    assertThat(parsed.at("/counts/physicalStarts").asInt()).isEqualTo(5);
    assertThat(parsed.at("/nativeSecondReading/state").asText()).isEqualTo("INITIAL_RECORDED_CORRECTION_NOT_FINISHED");
    assertThat(parsed.at("/nativeSecondReading/controlFailure/reasonCode").asText()).isEqualTo("NATIVE_MEMBERSHIP_REVIEW_DUPLICATE");
    assertThat(result).doesNotContain("privateStackTrace","IllegalArgumentException",root.toString());
    save.invoke(null,journal,run,"b".repeat(64),"CORRECTION",
        new IllegalArgumentException("NATIVE_INITIAL_CONTINUATION_BINDING_DIFFERS"));
    assertThat(journal.readTerminalFailure("control").orElseThrow()).isEqualTo(failure);
    try(var files=Files.walk(root)) {
      var retained=files.filter(p->p.getFileName().toString().equals("failed-result.json"))
          .map(p->{try{return Files.readString(p);}catch(java.io.IOException e){throw new java.io.UncheckedIOException(e);}}).toList();
      assertThat(retained).anyMatch(s->s.contains("NATIVE_INITIAL_CONTINUATION_BINDING_DIFFERS"));
    }
  }
  @Test void currentCorrectionPrefixMayResumeWithoutResettingCompletedThirdRound() throws Exception {
    var guard=OntologyConfiguredRuntime.class.getDeclaredMethod("requireNativeCorrectionContinuation",
        org.sourceanalysis.app.runtime.AnalysisRunLifecycleState.class,boolean.class,ObjectNode.class,boolean.class,boolean.class,int.class);
    guard.setAccessible(true);var failed=org.sourceanalysis.app.runtime.AnalysisRunLifecycleState.FAILED;
    ObjectNode initial=JsonNodeFactory.instance.objectNode().put("startAttempts",0).put("modelStarts",0).put("unknownStarts",0);
    initial.putArray("tasks");initial.putArray("sessions");
    guard.invoke(null,failed,false,initial,true,false,55);
    assertThatThrownBy(()->guard.invoke(null,failed,true,initial,true,false,55)).hasCauseInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(()->guard.invoke(null,failed,false,initial,false,false,55)).hasCauseInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(()->guard.invoke(null,failed,false,initial,true,true,55)).hasCauseInstanceOf(IllegalArgumentException.class);
    ObjectNode unknown=initial.deepCopy().put("unknownStarts",1);
    assertThatThrownBy(()->guard.invoke(null,failed,false,unknown,true,false,55)).hasCauseInstanceOf(IllegalArgumentException.class);
  }

  @Test void initialNativeContinuationCannotResetBudgetOrResumeUnknownWork() throws Exception {
    java.lang.reflect.Method guard;
    try { guard=OntologyConfiguredRuntime.class.getDeclaredMethod("requireNativeInitialContinuation",
        org.sourceanalysis.app.runtime.AnalysisRunLifecycleState.class,boolean.class,ObjectNode.class,boolean.class,boolean.class,int.class); }
    catch(NoSuchMethodException missing) { throw new AssertionError("A complete saved initial review needs a bounded same-run continuation, not another initial dispatch",missing); }
    guard.setAccessible(true);
    ObjectNode report=JsonNodeFactory.instance.objectNode().put("startAttempts",5).put("modelStarts",5).put("unknownStarts",0);
    report.putArray("tasks").add("read:neutral"); report.putArray("sessions").addObject().put("sessionRef","scope:neutral");
    var failed=org.sourceanalysis.app.runtime.AnalysisRunLifecycleState.FAILED;
    guard.invoke(null,failed,false,report,false,false,32);
    assertThat(report.path("startAttempts").asInt()).isEqualTo(5);
    for(var state:java.util.List.of(org.sourceanalysis.app.runtime.AnalysisRunLifecycleState.QUEUED,
        org.sourceanalysis.app.runtime.AnalysisRunLifecycleState.RUNNING,org.sourceanalysis.app.runtime.AnalysisRunLifecycleState.FINISHED))
      assertThatThrownBy(()->guard.invoke(null,state,false,report,false,false,32)).hasCauseInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(()->guard.invoke(null,failed,true,report,false,false,32)).hasCauseInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(()->guard.invoke(null,failed,false,report,true,false,32)).hasCauseInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(()->guard.invoke(null,failed,false,report,false,true,32)).hasCauseInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(()->guard.invoke(null,failed,false,report,false,false,4)).hasCauseInstanceOf(IllegalArgumentException.class);
    ObjectNode unknown=report.deepCopy().put("unknownStarts",1);
    assertThatThrownBy(()->guard.invoke(null,failed,false,unknown,false,false,32)).hasCauseInstanceOf(IllegalArgumentException.class);
  }

  @Test void frozenNativePreparationRequiresItsExactHistoricalWitnessDeclaration() throws Exception {
    var codec = new org.sourceanalysis.app.artifact.CanonicalJsonCodec();
    ObjectNode frozen;
    try (var source = getClass().getResourceAsStream("/analysis/ontology/native-guided-frozen-header.json")) {
      frozen = (ObjectNode) codec.parseCanonical(org.sourceanalysis.app.artifact.ImmutableBytes.copyOf(source.readAllBytes()));
    }
    var validate = OntologyConfiguredRuntime.class.getDeclaredMethod("validateFrozenNativeReview", ObjectNode.class);
    validate.setAccessible(true);
    validate.invoke(null, frozen);
    ObjectNode execution = (ObjectNode) frozen.path("refinementExecution"), plan = (ObjectNode) execution.path("plan");
    plan.put("nativeRepairRepresentation","referenced-source-context");updatePlanDigest(execution,codec);
    validate.invoke(null,frozen);
    plan.put("nativeRepairRepresentation","unknown");updatePlanDigest(execution,codec);
    assertThatThrownBy(()->validate.invoke(null,frozen)).hasCauseInstanceOf(IllegalArgumentException.class);
    plan.remove("nativeRepairRepresentation");updatePlanDigest(execution,codec);
    plan.putObject("historicalPreflightCompletion").put("file", root.resolve("history.json").toString()).put("sha256", "a".repeat(64));
    ObjectNode binding = (ObjectNode) execution.path("nativePreparation");
    ObjectNode proof = binding.putObject("historicalPreflightWitness")
        .put("schemaVersion", "ontology-authenticated-historical-preflight-completion")
        .put("sourceRun", plan.path("savedReadingsFromRun").asText()).put("declarationSha256", "a".repeat(64))
        .put("implementationSha256", "b".repeat(64)).put("sourceConfigurationSha256", "c".repeat(64))
        .put("invocationSha256", "d".repeat(64)).put("cohortId", binding.at("/budget/cohortId").asText())
        .put("implementationContract", "fast-provided-materials-reject-before-process-start");
    proof.putObject("acceptance").put("author", "Neutral operations reviewer").put("authorizationRef", "fixture-authorization")
        .put("acceptedInvocationSha256", "d".repeat(64));
    proof.putArray("tasks").addObject().put("taskKey", "neutral-preflight");
    updatePlanDigest(execution, codec);
    validate.invoke(null, frozen);
    for (String field : java.util.List.of("declarationSha256", "sourceRun", "cohortId")) {
      ObjectNode bad = frozen.deepCopy();
      ((ObjectNode) bad.at("/refinementExecution/nativePreparation/historicalPreflightWitness")).put(field, "f".repeat(64));
      assertThatThrownBy(() -> validate.invoke(null, bad)).hasCauseInstanceOf(IllegalArgumentException.class);
    }
    ObjectNode missing = frozen.deepCopy();
    ((ObjectNode) missing.at("/refinementExecution/nativePreparation")).remove("historicalPreflightWitness");
    assertThatThrownBy(() -> validate.invoke(null, missing)).hasCauseInstanceOf(IllegalArgumentException.class);
    ObjectNode undeclared = frozen.deepCopy();
    ObjectNode undeclaredExecution = (ObjectNode) undeclared.path("refinementExecution");
    ((ObjectNode) undeclaredExecution.path("plan")).remove("historicalPreflightCompletion");
    updatePlanDigest(undeclaredExecution, codec);
    assertThatThrownBy(() -> validate.invoke(null, undeclared)).hasCauseInstanceOf(IllegalArgumentException.class);
  }

  private static void updatePlanDigest(ObjectNode execution, org.sourceanalysis.app.artifact.CanonicalJsonCodec codec) {
    execution.put("planSha256", org.sourceanalysis.app.analysis.knowledge.OntologyPublicationSupport.sha256Hex(
        codec.encodeCanonical(execution.path("plan")).copyToByteArray()));
  }

  @Test void terminalPartialParentDoesNotBecomeDispatchAuthorityOrRelaxLegacyState() throws Exception {
    java.lang.reflect.Method gate;
    try { gate = OntologyConfiguredRuntime.class.getDeclaredMethod("nativeParentLifecycleAllowed", boolean.class, org.sourceanalysis.app.runtime.AnalysisRunLifecycleState.class); }
    catch (NoSuchMethodException absent) { throw new AssertionError("The new candidate reader must handle a terminal partial parent consistently at preparation and execution", absent); }
    gate.setAccessible(true);
    var state = org.sourceanalysis.app.runtime.AnalysisRunLifecycleState.FAILED;
    assertThat(gate.invoke(null, true, state)).isEqualTo(true);
    assertThat(gate.invoke(null, false, state)).isEqualTo(false);
    assertThat(gate.invoke(null, true, org.sourceanalysis.app.runtime.AnalysisRunLifecycleState.RUNNING)).isEqualTo(false);
  }
  @Test void issueGuidedPlanUsesExactScopeAndCannotCreateAnotherCampaign() throws Exception {
    ObjectNode plan = JsonNodeFactory.instance.objectNode().put("schemaVersion", "ontology-plan-issue-guided-native-review")
        .put("profile", "DERIVE_REVIEWED_BUSINESS_VIEW").put("serviceTier", "fast");
    plan.putArray("tasks"); plan.putArray("selectedRecordRefs").add("record:one");
    plan.putObject("readingBudget").put("maxNewStarts", 32).put("maxConcurrency", 6);
    for (boolean first : java.util.List.of(true, false)) {
      var address = new org.sourceanalysis.app.artifact.AnalysisStepModuleAddress(
          org.sourceanalysis.app.artifact.AnalysisRunId.parse("analysis-run:" + (first ? "a" : "b").repeat(64)),
          first ? org.sourceanalysis.app.artifact.AnalysisStepKey.FLOW_INTERPRETATION : org.sourceanalysis.app.artifact.AnalysisStepKey.REPOSITORY_KNOWLEDGE,
          first ? 12 : 6, first ? "ontology-single-recognizer" : "ontology-catalog-publisher");
      var ref = new org.sourceanalysis.app.artifact.ModulePublicationReference(address,
          org.sourceanalysis.app.artifact.ModuleArtifactRoot.parse("module-root:" + "c".repeat(64)),
          org.sourceanalysis.app.artifact.ModuleReceiptId.parse("module-receipt:" + "d".repeat(64)), org.sourceanalysis.app.artifact.Sha256Digest.parse("e".repeat(64)));
      plan.set(first ? "firstReadingCheckpoint" : "jointReadingCheckpoint", org.sourceanalysis.app.analysis.knowledge.OntologyPublicationSupport.metadataNode(ref));
    }
    Class<?> type = Class.forName(OntologyConfiguredRuntime.class.getName() + "$SeparatedBusinessPlan");
    var parse = type.getDeclaredMethod("parse", Path.class, byte[].class); parse.setAccessible(true);
    Object parsed;
    try { parsed = parse.invoke(null, null, new org.sourceanalysis.app.artifact.CanonicalJsonCodec().encodeCanonical(plan).copyToByteArray()); }
    catch (InvocationTargetException rejected) { throw new AssertionError("The new issue-guided contract must enter the existing native runtime without another budget", rejected.getCause()); }
    var guided = type.getDeclaredMethod("issueGuidedNative"); guided.setAccessible(true);
    assertThat(guided.invoke(parsed)).isEqualTo(true);
    var legacyPlan=plan.deepCopy();
    plan.put("primaryReviewRole","BUSINESS_DEFINITION");
    assertThat(parse.invoke(null,null,new org.sourceanalysis.app.artifact.CanonicalJsonCodec().encodeCanonical(plan).copyToByteArray())).isNotNull();
    plan.put("primaryReviewRole","ALL_RECORDS_ARE_BUSINESS");
    assertThatThrownBy(()->parse.invoke(null,null,new org.sourceanalysis.app.artifact.CanonicalJsonCodec().encodeCanonical(plan).copyToByteArray()))
        .hasCauseInstanceOf(IllegalArgumentException.class);
    plan.remove("primaryReviewRole");assertThat(plan).isEqualTo(legacyPlan);
    plan.put("nativeReadingRepresentation","referenced-source-context");
    assertThat(parse.invoke(null,null,new org.sourceanalysis.app.artifact.CanonicalJsonCodec().encodeCanonical(plan).copyToByteArray())).isNotNull();
    plan.put("nativeReadingRepresentation","unbound-aliases");
    assertThatThrownBy(()->parse.invoke(null,null,new org.sourceanalysis.app.artifact.CanonicalJsonCodec().encodeCanonical(plan).copyToByteArray()))
        .hasCauseInstanceOf(IllegalArgumentException.class);
    plan.remove("nativeReadingRepresentation");assertThat(plan).isEqualTo(legacyPlan);
    plan.put("savedReviewRun", "analysis-run:" + "f".repeat(64));
    assertThat(parse.invoke(null, null, new org.sourceanalysis.app.artifact.CanonicalJsonCodec().encodeCanonical(plan).copyToByteArray())).isNotNull();
    plan.put("savedReviewRun", "/arbitrary/private/file");
    assertThatThrownBy(() -> parse.invoke(null, null, new org.sourceanalysis.app.artifact.CanonicalJsonCodec().encodeCanonical(plan).copyToByteArray()))
        .hasCauseInstanceOf(IllegalArgumentException.class);
    plan.put("savedReviewRun", "analysis-run:" + "f".repeat(64));
    plan.put("savedReadingsFromRun", "analysis-run:" + "e".repeat(64));
    assertThat(parse.invoke(null, null, new org.sourceanalysis.app.artifact.CanonicalJsonCodec().encodeCanonical(plan).copyToByteArray()))
        .as("a full saved report must retain its original historical READ owner").isNotNull();
    plan.remove("savedReviewRun");
    assertThat(parse.invoke(null, null, new org.sourceanalysis.app.artifact.CanonicalJsonCodec().encodeCanonical(plan).copyToByteArray())).isNotNull();
    plan.putObject("historicalPreflightCompletion").put("file", root.resolve("exact-proof.json").toString()).put("sha256", "a".repeat(64));
    assertThat(parse.invoke(null, null, new org.sourceanalysis.app.artifact.CanonicalJsonCodec().encodeCanonical(plan).copyToByteArray())).isNotNull();
    ((ObjectNode) plan.path("historicalPreflightCompletion")).put("file", "relative/proof.json");
    assertThatThrownBy(() -> parse.invoke(null, null, new org.sourceanalysis.app.artifact.CanonicalJsonCodec().encodeCanonical(plan).copyToByteArray())).hasCauseInstanceOf(IllegalArgumentException.class);
    plan.remove("historicalPreflightCompletion");
    plan.putObject("nativeIssueFocus").put("file",root.resolve("exact-issues.json").toString()).put("sha256","a".repeat(64));
    assertThat(parse.invoke(null,null,new org.sourceanalysis.app.artifact.CanonicalJsonCodec().encodeCanonical(plan).copyToByteArray())).isNotNull();
    plan.remove("nativeIssueFocus");
    plan.put("nativeRepairRepresentation","referenced-source-context");
    assertThat(parse.invoke(null,null,new org.sourceanalysis.app.artifact.CanonicalJsonCodec().encodeCanonical(plan).copyToByteArray())).isNotNull();
    plan.put("currentNativeReviewRun","analysis-run:"+"9".repeat(64));
    plan.put("repairMissingMeasureReferences",true);
    plan.remove(java.util.List.of("savedReadingsFromRun","savedReviewRun"));
    assertThat(parse.invoke(null,null,new org.sourceanalysis.app.artifact.CanonicalJsonCodec().encodeCanonical(plan).copyToByteArray())).isNotNull();
    plan.put("nativeReadingRepresentation","referenced-source-context");
    assertThat(parse.invoke(null,null,new org.sourceanalysis.app.artifact.CanonicalJsonCodec().encodeCanonical(plan).copyToByteArray()))
        .as("current-only corrections need the same authenticated candidate-source mapping").isNotNull();
    plan.remove("nativeReadingRepresentation");
    plan.put("continueUnreviewedScopes",true);
    plan.put("savedReadingsFromRun","analysis-run:"+"7".repeat(64));
    assertThat(parse.invoke(null,null,new org.sourceanalysis.app.artifact.CanonicalJsonCodec().encodeCanonical(plan).copyToByteArray())).isNotNull();
    plan.put("reviewPhase","READ_CHECK_ONLY");
    assertThat(parse.invoke(null,null,new org.sourceanalysis.app.artifact.CanonicalJsonCodec().encodeCanonical(plan).copyToByteArray())).isNotNull();
    plan.remove("reviewPhase");
    plan.put("continueUnreviewedScopes",false);
    assertThatThrownBy(()->parse.invoke(null,null,new org.sourceanalysis.app.artifact.CanonicalJsonCodec().encodeCanonical(plan).copyToByteArray()))
        .hasCauseInstanceOf(IllegalArgumentException.class);
    plan.remove("continueUnreviewedScopes");
    assertThatThrownBy(()->parse.invoke(null,null,new org.sourceanalysis.app.artifact.CanonicalJsonCodec().encodeCanonical(plan).copyToByteArray()))
        .hasCauseInstanceOf(IllegalArgumentException.class);
    plan.remove("savedReadingsFromRun");
    plan.put("savedReviewRun","analysis-run:"+"8".repeat(64));
    assertThatThrownBy(()->parse.invoke(null,null,new org.sourceanalysis.app.artifact.CanonicalJsonCodec().encodeCanonical(plan).copyToByteArray()))
        .hasCauseInstanceOf(IllegalArgumentException.class);
    plan.remove("savedReviewRun");plan.remove("currentNativeReviewRun");plan.remove("repairMissingMeasureReferences");
    plan.put("nativeRepairRepresentation","unknown");
    assertThatThrownBy(()->parse.invoke(null,null,new org.sourceanalysis.app.artifact.CanonicalJsonCodec().encodeCanonical(plan).copyToByteArray()))
        .hasCauseInstanceOf(IllegalArgumentException.class);
    plan.remove("nativeRepairRepresentation");
    plan.putObject("readingCampaign");
    assertThatThrownBy(() -> parse.invoke(null, null, new org.sourceanalysis.app.artifact.CanonicalJsonCodec().encodeCanonical(plan).copyToByteArray()))
        .hasCauseInstanceOf(IllegalArgumentException.class);
    plan.remove(java.util.List.of("savedReviewRun","readingCampaign"));plan.put("nativeRepairRepresentation","referenced-source-context");
    plan.put("reviewCurrentRecords",true);
    assertThatThrownBy(()->parse.invoke(null,null,new org.sourceanalysis.app.artifact.CanonicalJsonCodec().encodeCanonical(plan).copyToByteArray()))
        .hasCauseInstanceOf(IllegalArgumentException.class);
    plan.put("nativeReadingRepresentation",org.sourceanalysis.app.analysis.knowledge.OntologyNativeReadingHandoff.NUMBERED_USE_CONTEXT_REPRESENTATION);
    plan.put("currentNativeReviewRun","analysis-run:"+"9".repeat(64));
    plan.put("reviewPhase","READ_CHECK_ONLY");
    assertThat(parse.invoke(null,null,new org.sourceanalysis.app.artifact.CanonicalJsonCodec().encodeCanonical(plan).copyToByteArray())).isNotNull();
    plan.putArray("currentRecordTargets").add("record:one");
    assertThat(parse.invoke(null,null,new org.sourceanalysis.app.artifact.CanonicalJsonCodec().encodeCanonical(plan).copyToByteArray())).isNotNull();
    plan.putArray("currentRecordTargets").add("record:outside");
    assertThatThrownBy(()->parse.invoke(null,null,new org.sourceanalysis.app.artifact.CanonicalJsonCodec().encodeCanonical(plan).copyToByteArray()))
        .hasCauseInstanceOf(IllegalArgumentException.class);
    plan.putArray("currentRecordTargets").add("record:one");
    plan.put("nativeReadingRepresentation",org.sourceanalysis.app.analysis.knowledge.OntologyNativeReadingHandoff.CLOSED_SCHEMA_USE_CONTEXT_REPRESENTATION);
    plan.put("currentRecordValidation","evidence-and-references");
    assertThat(parse.invoke(null,null,new org.sourceanalysis.app.artifact.CanonicalJsonCodec().encodeCanonical(plan).copyToByteArray())).isNotNull();
    plan.put("currentRecordValidation","source-compared-actual-use");
    org.junit.jupiter.api.Assertions.assertDoesNotThrow(()->parse.invoke(null,null,new org.sourceanalysis.app.artifact.CanonicalJsonCodec().encodeCanonical(plan).copyToByteArray()));
    plan.put("currentRecordValidation","mechanically-grounded-actual-use");
    org.junit.jupiter.api.Assertions.assertDoesNotThrow(()->parse.invoke(null,null,new org.sourceanalysis.app.artifact.CanonicalJsonCodec().encodeCanonical(plan).copyToByteArray()));
    plan.putObject("nativeSupplementalCorrectionAllowance")
        .put("file",root.resolve("allowance.json").toString()).put("sha256","a".repeat(64));
    assertThatThrownBy(()->parse.invoke(null,null,new org.sourceanalysis.app.artifact.CanonicalJsonCodec().encodeCanonical(plan).copyToByteArray()))
        .as("read-only review must not issue supplemental correction authority")
        .hasCauseInstanceOf(IllegalArgumentException.class);
    plan.remove("reviewPhase");
    org.junit.jupiter.api.Assertions.assertDoesNotThrow(()->parse.invoke(null,null,new org.sourceanalysis.app.artifact.CanonicalJsonCodec().encodeCanonical(plan).copyToByteArray()),
        "the grounded current correction plan must accept a protected allowance declaration");
    var recheck=plan.deepCopy().put("currentRecordValidation","record-specific-actual-use");recheck.remove("reviewCurrentRecords");
    recheck.putObject("nativeSavedCorrectionRechecks").put("file",root.resolve("saved-corrections.json").toString()).put("sha256","b".repeat(64));
    org.junit.jupiter.api.Assertions.assertDoesNotThrow(()->parse.invoke(null,null,new org.sourceanalysis.app.artifact.CanonicalJsonCodec().encodeCanonical(recheck).copyToByteArray()));
    recheck.put("currentRecordValidation","schema-scoped-actual-use");org.junit.jupiter.api.Assertions.assertDoesNotThrow(()->parse.invoke(null,null,new org.sourceanalysis.app.artifact.CanonicalJsonCodec().encodeCanonical(recheck).copyToByteArray()));recheck.put("currentRecordValidation","record-specific-actual-use");
    recheck.put("reviewCurrentRecords",true);assertThatThrownBy(()->parse.invoke(null,null,new org.sourceanalysis.app.artifact.CanonicalJsonCodec().encodeCanonical(recheck).copyToByteArray())).hasCauseInstanceOf(IllegalArgumentException.class);recheck.remove("reviewCurrentRecords");
    recheck.put("currentRecordValidation","mechanically-grounded-actual-use");assertThatThrownBy(()->parse.invoke(null,null,new org.sourceanalysis.app.artifact.CanonicalJsonCodec().encodeCanonical(recheck).copyToByteArray())).hasCauseInstanceOf(IllegalArgumentException.class);
    plan.put("currentRecordValidation","source-compared-actual-use");
    assertThatThrownBy(()->parse.invoke(null,null,new org.sourceanalysis.app.artifact.CanonicalJsonCodec().encodeCanonical(plan).copyToByteArray()))
        .hasCauseInstanceOf(IllegalArgumentException.class);
    plan.put("currentRecordValidation","mechanically-grounded-actual-use");
    ((ObjectNode)plan.path("nativeSupplementalCorrectionAllowance")).put("file","relative/allowance.json");
    assertThatThrownBy(()->parse.invoke(null,null,new org.sourceanalysis.app.artifact.CanonicalJsonCodec().encodeCanonical(plan).copyToByteArray()))
        .hasCauseInstanceOf(IllegalArgumentException.class);
    plan.remove("nativeSupplementalCorrectionAllowance");
    plan.put("currentRecordValidation","guess-business-correctness");
    assertThatThrownBy(()->parse.invoke(null,null,new org.sourceanalysis.app.artifact.CanonicalJsonCodec().encodeCanonical(plan).copyToByteArray())).hasCauseInstanceOf(IllegalArgumentException.class);
    plan.remove("currentRecordValidation");
    plan.put("savedReadingsFromRun","analysis-run:"+"6".repeat(64));
    assertThat(parse.invoke(null,null,new org.sourceanalysis.app.artifact.CanonicalJsonCodec().encodeCanonical(plan).copyToByteArray())).isNotNull();
    plan.remove("savedReadingsFromRun");
    plan.put("continueUnreviewedScopes",true);
    assertThatThrownBy(()->parse.invoke(null,null,new org.sourceanalysis.app.artifact.CanonicalJsonCodec().encodeCanonical(plan).copyToByteArray()))
        .hasCauseInstanceOf(IllegalArgumentException.class);
    plan.remove("continueUnreviewedScopes");plan.put("reviewCurrentRecords",false);
    assertThatThrownBy(()->parse.invoke(null,null,new org.sourceanalysis.app.artifact.CanonicalJsonCodec().encodeCanonical(plan).copyToByteArray()))
        .hasCauseInstanceOf(IllegalArgumentException.class);

  }
  @Test void legacyPreflightWitnessRequiresExactOversizedRequestAndNoDispatch() throws Exception {
    var codec = new org.sourceanalysis.app.artifact.CanonicalJsonCodec();
    String task = "scoped-live-read-neutral";
    var request = new org.sourceanalysis.app.adapter.provider.StructuredModelRequest(task, "ONTOLOGY_SCOPED_READ", "Neutral finite request",
        codec.encodeCanonical(JsonNodeFactory.instance.objectNode().put("text", "x".repeat(1_049_000))),
        codec.encodeCanonical(JsonNodeFactory.instance.objectNode()), 1000);
    ObjectNode taskWire = JsonNodeFactory.instance.objectNode().put("taskKey", task).put("stage", "READ").put("protocolVersion", "native-first-reading-review");
    ObjectNode model = taskWire.putObject("modelConfiguration").put("model", "gpt-5.6-luna").put("reasoningEffort", "low").put("serviceTier", "fast").put("fastMode", true);
    var fingerprintMethod = org.sourceanalysis.app.analysis.knowledge.OntologyBusinessRefiner.class.getDeclaredMethod("fingerprint", org.sourceanalysis.app.adapter.provider.StructuredModelRequest.class, ObjectNode.class);
    fingerprintMethod.setAccessible(true); String fingerprint = (String) fingerprintMethod.invoke(null, request, taskWire);
    ObjectNode outcome = JsonNodeFactory.instance.objectNode().put("taskKey", task).put("kind", "ONTOLOGY_SCOPED_READ");
    ObjectNode input = outcome.putObject("request").put("schemaVersion", "ontology-refinement-request-v1").put("taskId", task).put("taskKind", "ONTOLOGY_SCOPED_READ")
        .put("systemInstructions", request.systemInstructions()).put("inputBase64", java.util.Base64.getEncoder().encodeToString(request.untrustedInputJson().copyToByteArray()))
        .put("schemaBase64", java.util.Base64.getEncoder().encodeToString(request.outputJsonSchema().copyToByteArray())).put("maxOutputBytes", 1000).put("presentedUtf8Bytes", request.presentedUtf8Bytes());
    ObjectNode metadata = outcome.putObject("metadata").put("inputFingerprint", fingerprint).put("requestStarted", false).put("requestEnded", false).put("structureValid", false).put("rawCaptureStatus", "NOT_AVAILABLE")
        .put("providerBindingKey", "ontology-codex").put("quotaScope", "neutral-budget");
    metadata.set("modelConfiguration", model.deepCopy()); metadata.set("frozenTask", taskWire.deepCopy()); metadata.putObject("sourceMap").set("scopedReadingTask", taskWire.deepCopy());
    outcome.putArray("diagnostics").addObject().put("code", "UNKNOWN"); outcome.putObject("rawResponse").put("status", "NOT_AVAILABLE");
    ObjectNode started = JsonNodeFactory.instance.objectNode().put("schemaVersion", "ontology-refinement-started-v1").put("taskKey", task).put("kind", "ONTOLOGY_SCOPED_READ")
        .put("maxAttempts", 1).put("inputFingerprint", fingerprint).put("providerBindingKey", "ontology-codex").put("quotaScope", "neutral-budget"); started.set("modelConfiguration", model.deepCopy());
    java.lang.reflect.Method witness;
    try { witness = org.sourceanalysis.app.analysis.knowledge.OntologyBusinessRefiner.class.getDeclaredMethod("legacyNativePreflightWitness", ObjectNode.class, ObjectNode.class); }
    catch (NoSuchMethodException missing) { throw new AssertionError("Legacy preflight needs an exact request-derived witness, not UNKNOWN/false flags alone", missing); }
    witness.setAccessible(true);
    ObjectNode proof = (ObjectNode) witness.invoke(null, outcome, started);
    assertThat(proof.path("promptUtf16CodeUnits").asInt()).isEqualTo(request.presentedPrompt().length());
    assertThat(proof.path("limitUtf16CodeUnits").asInt()).isEqualTo(1_048_576);
    assertThat(proof.path("inputFingerprint").asText()).isEqualTo(fingerprint);
    ObjectNode dispatched = outcome.deepCopy(); ((ObjectNode) dispatched.path("metadata")).put("requestStarted", true);
    assertThatThrownBy(() -> witness.invoke(null, dispatched, started)).hasCauseInstanceOf(IllegalArgumentException.class);
    ObjectNode drift = outcome.deepCopy(); ((ObjectNode) drift.path("metadata")).put("rawCaptureStatus", "COMPLETE"); ObjectNode captured = drift;
    assertThatThrownBy(() -> witness.invoke(null, captured, started)).hasCauseInstanceOf(IllegalArgumentException.class);
    ObjectNode shortRequest = outcome.deepCopy(); ((ObjectNode) shortRequest.path("request")).put("inputBase64", "e30=");
    assertThatThrownBy(() -> witness.invoke(null, shortRequest, started)).hasCauseInstanceOf(IllegalArgumentException.class);
    ObjectNode wrongStart = started.deepCopy().put("inputFingerprint", "0".repeat(64));
    assertThatThrownBy(() -> witness.invoke(null, outcome, wrongStart)).hasCauseInstanceOf(IllegalArgumentException.class);
    assertThat(input.path("presentedUtf8Bytes").asLong()).isEqualTo(request.presentedUtf8Bytes());
  }

  @Test void nativeSpeedUsesExplicitPlanAndActualProviderWithoutRelabellingHistory() throws Exception {
    var tier=OntologyConfiguredRuntime.class.getDeclaredMethod("nativeServiceTier",ObjectNode.class);
    tier.setAccessible(true);
    ObjectNode plan=JsonNodeFactory.instance.objectNode();
    assertThat(tier.invoke(null,plan)).isEqualTo("fast");
    plan.put("serviceTier","default");
    assertThat(tier.invoke(null,plan)).isEqualTo("default");
    plan.put("serviceTier","priority");
    assertThatThrownBy(()->tier.invoke(null,plan)).hasCauseInstanceOf(IllegalArgumentException.class);
    var identity=OntologyConfiguredRuntime.class.getDeclaredMethod("nativeModelIdentity",ObjectNode.class);
    identity.setAccessible(true);
    ObjectNode provider=JsonNodeFactory.instance.objectNode().put("serviceTier","default");
    provider.putObject("runtimeIdentity").put("model","gpt-5.6-luna").put("reasoningEffort","low");
    ObjectNode normal=(ObjectNode)identity.invoke(null,provider);
    assertThat(normal.path("serviceTier").asText()).isEqualTo("default");
    assertThat(normal.path("fastMode").asBoolean()).isFalse();
    provider.put("serviceTier","fast");
    ObjectNode old=(ObjectNode)identity.invoke(null,provider);
    assertThat(old.path("serviceTier").asText()).isEqualTo("fast");
    assertThat(old.path("fastMode").asBoolean()).isTrue();
  }

  @Test void nativeSummaryNamesActualSecondReadingAndDoesNotLeakRaw() throws Exception {
    ObjectNode base=JsonNodeFactory.instance.objectNode().put("stage","ONTOLOGY_SCOPED_CATALOG")
        .put("semanticReview","PARTIAL_SUPPORTED");base.putObject("scope");base.putObject("counts");
    ObjectNode report=JsonNodeFactory.instance.objectNode().put("modelStarts",4).put("newModelStarts",4)
        .put("startAttempts",4).put("unknownStarts",0).put("privateRaw","must-not-be-exported");
    report.putArray("tasks").add("read:a").add("check:a");report.putArray("dispositions")
        .addObject().put("scopeRef","scope:a").put("state","CHECKED");
    java.lang.reflect.Method method;
    try {method=SourceAnalysisCliCommandResult.class.getDeclaredMethod("nativeReviewJson",String.class,ObjectNode.class);}
    catch(NoSuchMethodException missing){throw new AssertionError("Native second reading needs its own truthful CLI projection",missing);}
    method.setAccessible(true);String result=(String)method.invoke(null,base.toString(),report);
    var parsed=new com.fasterxml.jackson.databind.ObjectMapper().readTree(result);
    assertThat(parsed.path("stage").asText()).isEqualTo("ONTOLOGY_SECOND_READING");
    assertThat(parsed.at("/counts/physicalStarts").asInt()).isEqualTo(4);
    assertThat(parsed.path("semanticReview").asText()).isEqualTo("PARTIAL_SUPPORTED");
    assertThat(result).doesNotContain("privateRaw","must-not-be-exported");
  }

  @Test void routesExplicitMaterialOwnerWithoutRequiringUserInventedEvidenceHashes() throws Exception {
    var config = JsonNodeFactory.instance.objectNode().put("schemaVersion", "ontology-reading-from-technical-materials");
    Path file = root.resolve("configuration.json"); Files.writeString(file, config.toString());
    assertThat(OntologyConfiguredRuntime.handles(file)).isTrue();
    var ontology = config.putObject("ontology").put("materialRunId", "analysis-run:" + "a".repeat(64));
    ontology.putObject("profile");
    validate(ontology);
    ontology.put("manifestFingerprint", "b".repeat(64));
    assertThatThrownBy(() -> validate(ontology)).isInstanceOf(IllegalArgumentException.class);
    ontology.remove("manifestFingerprint"); ontology.put("materialRunId", "/arbitrary/path");
    assertThatThrownBy(() -> validate(ontology)).isInstanceOf(IllegalArgumentException.class);
  }
  @Test void explicitCampaignIsClosedAndCannotSmuggleCallerChosenManifestProofs() throws Exception {
    var ontology = JsonNodeFactory.instance.objectNode().put("materialRunId", "analysis-run:" + "a".repeat(64));
    ontology.putObject("profile");
    var campaign = ontology.putObject("readingCampaign");
    var prior = campaign.putObject("priorBudget").put("cohortId", "b".repeat(64)).put("sourceBasisSha256", "c".repeat(64))
        .put("maxStarts", 495).put("maxConcurrency", 8); prior.putArray("entryIds").add("entry:one");
    var grant = campaign.putObject("authorization").put("schemaVersion", "ontology-authorized-reading-campaign")
        .put("authorizationId", "d".repeat(64)).put("journalRootSha256", "e".repeat(64))
        .put("sourceBasisSha256", "c".repeat(64)).put("priorCohortId", "b".repeat(64))
        .put("priorSnapshotSha256", "f".repeat(64)).put("maxNewStarts", 400).put("maxConcurrency", 8);
    grant.putArray("entryIds").add("entry:one");
    validate(ontology);
    grant.put("inventedPermission", true);
    assertThatThrownBy(() -> validate(ontology)).isInstanceOf(IllegalArgumentException.class);
    grant.remove("inventedPermission"); grant.put("priorCohortId", "0".repeat(64));
    assertThatThrownBy(() -> validate(ontology)).isInstanceOf(IllegalArgumentException.class);
  }

  @Test void savedFrontendSelectsAnExactPublicationAndNeverAcceptsCallerProofFlags() throws Exception {
    var ontology=JsonNodeFactory.instance.objectNode().put("materialRunId","analysis-run:"+"a".repeat(64));ontology.putObject("profile");
    var address=new org.sourceanalysis.app.artifact.AnalysisStepModuleAddress(org.sourceanalysis.app.artifact.AnalysisRunId.parse("analysis-run:"+"b".repeat(64)),org.sourceanalysis.app.artifact.AnalysisStepKey.BUSINESS_FLOWS,4,"entry-evidence");
    var ref=new org.sourceanalysis.app.artifact.ModulePublicationReference(address,org.sourceanalysis.app.artifact.ModuleArtifactRoot.parse("module-root:"+"c".repeat(64)),org.sourceanalysis.app.artifact.ModuleReceiptId.parse("module-receipt:"+"d".repeat(64)),org.sourceanalysis.app.artifact.Sha256Digest.parse("e".repeat(64)));
    var frontend=ontology.putObject("savedFrontendEvidence").put("policyRegistryFile",root.resolve("policy.json").toString());
    frontend.set("publication",org.sourceanalysis.app.analysis.knowledge.OntologyPublicationSupport.metadataNode(ref));
    validate(ontology);
    frontend.put("verified",true);assertThatThrownBy(()->validate(ontology)).isInstanceOf(IllegalArgumentException.class);
    frontend.remove("verified");frontend.put("policyRegistryFile","relative/policy.json");assertThatThrownBy(()->validate(ontology)).isInstanceOf(IllegalArgumentException.class);
  }

  @Test void savedFrontendPreparationCannotConsumeOldBudgetWithoutANewCampaign() throws Exception {
    var saved = JsonNodeFactory.instance.objectNode()
        .put("schemaVersion", "ontology-execution-source-bound-saved-frontend");
    java.lang.reflect.Method guard;
    try { guard = OntologyConfiguredRuntime.class.getDeclaredMethod("requireNativeDispatchCampaign", ObjectNode.class); }
    catch (NoSuchMethodException missing) { throw new AssertionError("New frontend preparation must not silently dispatch on the old budget", missing); }
    guard.setAccessible(true);
    assertThatThrownBy(() -> guard.invoke(null, saved)).hasCauseInstanceOf(IllegalArgumentException.class);
    var legacy = JsonNodeFactory.instance.objectNode().put("schemaVersion", "model-job-execution-config-v38");
    guard.invoke(null, legacy);
    // Structural campaign validation is followed by existing Store authentication at dispatch.
    var declared = JsonNodeFactory.instance.objectNode().put("materialRunId", "analysis-run:" + "a".repeat(64));
    declared.putObject("profile");
    var campaign = declared.putObject("readingCampaign");
    var prior = campaign.putObject("priorBudget").put("cohortId", "b".repeat(64)).put("sourceBasisSha256", "c".repeat(64))
        .put("maxStarts", 495).put("maxConcurrency", 8); prior.putArray("entryIds").add("entry:one");
    var grant = campaign.putObject("authorization").put("schemaVersion", "ontology-authorized-reading-campaign")
        .put("authorizationId", "d".repeat(64)).put("journalRootSha256", "e".repeat(64))
        .put("sourceBasisSha256", "c".repeat(64)).put("priorCohortId", "b".repeat(64))
        .put("priorSnapshotSha256", "f".repeat(64)).put("maxNewStarts", 407).put("maxConcurrency", 6);
    grant.putArray("entryIds").add("entry:one");
    saved.set("readingCampaign", campaign);
    guard.invoke(null, saved);
    grant.put("maxNewStarts", 0);
    assertThatThrownBy(() -> guard.invoke(null, saved)).hasCauseInstanceOf(IllegalArgumentException.class);
  }

  @Test void nativeScopeDoesNotRequireUserInventedLegacyTaskIdsDuringExecutePreflight() throws Exception {
    var ontology=JsonNodeFactory.instance.objectNode().put("materialRunId","analysis-run:"+"a".repeat(64));
    ontology.putObject("profile");
    Class<?> target=Class.forName(OntologyConfiguredRuntime.class.getName()+"$Target");
    Object single=java.util.Arrays.stream(target.getEnumConstants()).filter(v->v.toString().equals("SINGLE")).findFirst().orElseThrow();
    var method=OntologyConfiguredRuntime.class.getDeclaredMethod("selectedTaskRefs",ObjectNode.class,target,boolean.class);
    method.setAccessible(true);
    assertThat(method.invoke(null,ontology,single,true)).isEqualTo(java.util.List.of());
    assertThatThrownBy(()->method.invoke(null,ontology,single,false)).hasCauseInstanceOf(IllegalArgumentException.class);
    ontology.put("manifestFingerprint","b".repeat(64));
    assertThatThrownBy(()->method.invoke(null,ontology,single,true)).hasCauseInstanceOf(IllegalArgumentException.class);
  }

  @Test void nativeNormalizationTransportsCampaignWithoutFrontendDeclarationAndCopiesValues() throws Throwable {
    var normalized = normalizeMaterialConfiguration(false, true);
    ObjectNode inputCampaign = (ObjectNode) normalized.inputOntology().path("readingCampaign");
    com.fasterxml.jackson.databind.JsonNode transported = normalized.document().at("/ontology/readingCampaign");
    assertThat(transported).isInstanceOf(ObjectNode.class);
    ObjectNode normalizedCampaign = (ObjectNode) transported;

    assertThat(normalizedCampaign).isEqualTo(inputCampaign);
    ((ObjectNode) inputCampaign.path("priorBudget")).put("maxStarts", 496);
    assertThat(normalizedCampaign.path("priorBudget").path("maxStarts").asInt()).isEqualTo(495);

    ((ObjectNode) normalizedCampaign.path("authorization")).put("maxNewStarts", 401);
    assertThat(inputCampaign.path("authorization").path("maxNewStarts").asInt()).isEqualTo(400);
  }

  @Test void nativeNormalizationTransportsCampaignWithFrontendDeclaration() throws Throwable {
    var normalized = normalizeMaterialConfiguration(true, true);
    assertThat(normalized.document().at("/ontology/readingCampaign"))
        .isEqualTo(normalized.inputOntology().path("readingCampaign"));
    assertThat(normalized.document().at("/ontology/frontendDependencyManifest"))
        .isEqualTo(normalized.inputOntology().path("frontendDependencyManifest"));
  }

  @Test void nativeNormalizationDoesNotInventAnAbsentCampaign() throws Throwable {
    for (boolean frontendDeclared : java.util.List.of(false, true)) {
      var normalized = normalizeMaterialConfiguration(frontendDeclared, false);
      assertThat(normalized.inputOntology().has("readingCampaign")).isFalse();
      assertThat(normalized.document().path("ontology").has("readingCampaign")).isFalse();
    }
  }

  private NormalizationResult normalizeMaterialConfiguration(boolean frontendDeclared, boolean campaignPresent) throws Throwable {
    ObjectNode frozen;
    try (var fixture = getClass().getResourceAsStream("/analysis/ontology/native-guided-frozen-header.json")) {
      if (fixture == null) throw new IllegalStateException("neutral native frozen-header fixture is missing");
      var codec = new org.sourceanalysis.app.artifact.CanonicalJsonCodec();
      frozen = (ObjectNode) codec.parseCanonical(
          org.sourceanalysis.app.artifact.ImmutableBytes.copyOf(fixture.readAllBytes()));
    }

    var basis = org.sourceanalysis.app.runtime.OntologyRuntimeCodec.decodeSelectedSourceBasis(
        (ObjectNode) frozen.path("sourceBasis"));
    ObjectNode document = ((ObjectNode) frozen.path("normalizedConfig")).deepCopy();
    document.put("schemaVersion", org.sourceanalysis.app.analysis.knowledge.OntologyUsePublicationContract.USER_CONFIGURATION);
    ObjectNode ontology = ((ObjectNode) document.path("ontology")).deepCopy();
    // This closed campaign-shaped value exercises transport only; no authorization consumer runs here.
    if (campaignPresent) ontology.set("readingCampaign", campaignTransportValue(basis));
    if (frontendDeclared) ontology.set("frontendDependencyManifest", frontendTransportValue(basis));
    document.set("ontology", ontology.deepCopy());

    ObjectNode controlsWire = (ObjectNode) frozen.path("outputControls");
    ObjectNode registryWire = (ObjectNode) controlsWire.path("artifactPolicyRegistryRef");
    var controls = new org.sourceanalysis.app.artifact.ArtifactControls(
        org.sourceanalysis.app.artifact.Sha256Digest.parse(controlsWire.path("toolchainSha256").asText()),
        org.sourceanalysis.app.artifact.Sha256Digest.parse(controlsWire.path("profileSha256").asText()),
        org.sourceanalysis.app.artifact.Sha256Digest.parse(controlsWire.path("schemaBundleSha256").asText()),
        controlsWire.path("promptBundleSha256").isNull() ? null
            : org.sourceanalysis.app.artifact.Sha256Digest.parse(controlsWire.path("promptBundleSha256").asText()),
        new org.sourceanalysis.app.artifact.ArtifactPolicyRegistryReference(
            org.sourceanalysis.app.artifact.ArtifactId.parse(registryWire.path("artifactId").asText()),
            org.sourceanalysis.app.artifact.Sha256Digest.parse(registryWire.path("sha256").asText())));
    var profile = JSON.treeToValue(frozen.path("profile"),
        org.sourceanalysis.app.analysis.interpretation.ontology.OntologyProfile.class);
    var preparedPublication = basis.preparedSource().publication();
    var step05 = withStepKey(preparedPublication, org.sourceanalysis.app.artifact.AnalysisStepKey.BUSINESS_FLOWS);
    var input = new org.sourceanalysis.app.analysis.interpretation.ontology.OntologyMaterialInput(
        step05, step05.address().runId(), basis, controls,
        org.sourceanalysis.app.analysis.material.publish.EntryEvidenceContract.ENTRY_SCHEMA);
    var navigation = new org.sourceanalysis.app.analysis.graph.ProgramGraphsReference(
        withStepKey(preparedPublication, org.sourceanalysis.app.artifact.AnalysisStepKey.PROGRAM_GRAPHS));
    var persistence = withStepKey(preparedPublication, org.sourceanalysis.app.artifact.AnalysisStepKey.PROVEN_CODE_FACTS);

    Class<?> scopedType = Class.forName(OntologyConfiguredRuntime.class.getName() + "$ScopedPreparation");
    var scopedConstructor = scopedType.getDeclaredConstructor(
        org.sourceanalysis.app.runtime.SelectedSourceBasis.class,
        org.sourceanalysis.app.analysis.interpretation.ontology.OntologyEvidenceCorpus.class,
        org.sourceanalysis.app.analysis.interpretation.ontology.OntologyMaterialInput.class,
        org.sourceanalysis.app.analysis.graph.ProgramGraphsReference.class,
        org.sourceanalysis.app.artifact.AnalysisStepPublicationReference.class,
        org.sourceanalysis.app.analysis.interpretation.ontology.OntologyProfile.class,
        String.class, java.util.List.class);
    scopedConstructor.setAccessible(true);
    Object scoped = scopedConstructor.newInstance(basis, null, input, navigation, persistence, profile,
        basis.effectiveScopeDigest().value(), java.util.List.of());

    Path sharedPolicy = Path.of(
        "src/main/resources/org/sourceanalysis/app/artifact/policies/ontology-use-shared-body-materials.json").toRealPath();
    Class<?> configurationType = Class.forName(OntologyConfiguredRuntime.class.getName() + "$Configuration");
    var configurationConstructor = configurationType.getDeclaredConstructors()[0];
    configurationConstructor.setAccessible(true);
    Object configuration = configurationConstructor.newInstance(
        document, JsonNodeFactory.instance.objectNode(), ontology,
        (ObjectNode) document.at("/modelJobs/provider"), root.resolve("run-store"), root.resolve("prepared-source"),
        root.resolve("journal"), root.resolve("evidence-policy.json"), root.resolve("technical-policy.json"),
        root.resolve("source-policy.json"), sharedPolicy, document.at("/modelJobs/maxConcurrentJobs").asInt(), null);

    var normalize = OntologyConfiguredRuntime.class.getDeclaredMethod(
        "normalizeNativeMaterialConfiguration", configurationType, scopedType);
    normalize.setAccessible(true);
    Object normalizedConfiguration = normalize.invoke(null, configuration, scoped);
    var documentAccessor = configurationType.getDeclaredMethod("document");
    documentAccessor.setAccessible(true);
    return new NormalizationResult(ontology, (ObjectNode) documentAccessor.invoke(normalizedConfiguration));
  }

  private static ObjectNode campaignTransportValue(org.sourceanalysis.app.runtime.SelectedSourceBasis basis) {
    ObjectNode campaign = JsonNodeFactory.instance.objectNode();
    String sourceBasisSha256 = basis.effectiveScopeDigest().value();
    ObjectNode prior = campaign.putObject("priorBudget").put("cohortId", "b".repeat(64))
        .put("sourceBasisSha256", sourceBasisSha256).put("maxStarts", 495).put("maxConcurrency", 8);
    prior.putArray("entryIds").add("entry:neutral");
    ObjectNode authorization = campaign.putObject("authorization")
        .put("schemaVersion", "ontology-authorized-reading-campaign")
        .put("authorizationId", "d".repeat(64)).put("journalRootSha256", "e".repeat(64))
        .put("sourceBasisSha256", sourceBasisSha256).put("priorCohortId", "b".repeat(64))
        .put("priorSnapshotSha256", "f".repeat(64)).put("maxNewStarts", 400).put("maxConcurrency", 8);
    authorization.putArray("entryIds").add("entry:neutral");
    return campaign;
  }

  private ObjectNode frontendTransportValue(org.sourceanalysis.app.runtime.SelectedSourceBasis basis) throws Exception {
    return JsonNodeFactory.instance.objectNode().put("directory", root.toRealPath().toString())
        .put("sha256", "a".repeat(64))
        .put("sourceKey", org.sourceanalysis.app.analysis.interpretation.ontology.OntologyEvidenceCorpus.sourceKeyFor(basis));
  }

  private static org.sourceanalysis.app.artifact.AnalysisStepPublicationReference withStepKey(
      org.sourceanalysis.app.artifact.AnalysisStepPublicationReference source,
      org.sourceanalysis.app.artifact.AnalysisStepKey stepKey) {
    return new org.sourceanalysis.app.artifact.AnalysisStepPublicationReference(
        new org.sourceanalysis.app.artifact.AnalysisStepPublicationAddress(source.address().runId(), stepKey),
        source.analysisStepArtifactRoot(), source.analysisStepReceiptId(), source.analysisStepReceiptSha256());
  }

  private record NormalizationResult(ObjectNode inputOntology, ObjectNode document) {}

  private static void validate(ObjectNode ontology) throws Exception {
    java.lang.reflect.Method method;
    try { method = OntologyConfiguredRuntime.class.getDeclaredMethod("validateNativeMaterialSelection", ObjectNode.class); }
    catch (NoSuchMethodException missing) { throw new AssertionError("Native material owner input is not implemented", missing); }
    method.setAccessible(true);
    try { method.invoke(null, ontology); }
    catch (InvocationTargetException failed) {
      if (failed.getCause() instanceof RuntimeException cause) throw cause;
      throw failed;
    }
  }
}
