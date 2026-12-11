package org.sourceanalysis.app.adapter.cli;
import static org.assertj.core.api.Assertions.*;
import com.fasterxml.jackson.databind.node.*;import java.nio.file.*;import java.util.*;import java.lang.reflect.*;import org.junit.jupiter.api.Test;import org.junit.jupiter.api.io.TempDir;import org.sourceanalysis.app.artifact.*;import org.sourceanalysis.app.analysis.knowledge.OntologyPublicationSupport;import org.sourceanalysis.app.runtime.modeljob.PrivateModelJobResultStore;
class OntologyNativeCurrentCampaignTest {
 @TempDir Path root;static final JsonNodeFactory N=JsonNodeFactory.instance;static final CanonicalJsonCodec C=new CanonicalJsonCodec();
 static String hash(ObjectNode n){return OntologyPublicationSupport.sha256Hex(C.encodeCanonical(n).copyToByteArray());}
 ObjectNode plan(){var p=N.objectNode().put("schemaVersion","ontology-plan-issue-guided-native-review").put("profile","DERIVE_REVIEWED_BUSINESS_VIEW").put("serviceTier","fast").put("currentNativeReviewRun","analysis-run:"+"9".repeat(64)).put("nativeRepairRepresentation","referenced-source-context").put("nativeReadingRepresentation","use-and-source-lines-with-closed-schema").put("currentRecordValidation","schema-scoped-actual-use");p.putArray("tasks");p.putArray("selectedRecordRefs").add("record:one");p.putObject("readingBudget").put("maxNewStarts",2).put("maxConcurrency",1);
 for(boolean first:List.of(true,false)){var address=new AnalysisStepModuleAddress(AnalysisRunId.parse("analysis-run:"+(first?"a":"b").repeat(64)),first?AnalysisStepKey.FLOW_INTERPRETATION:AnalysisStepKey.REPOSITORY_KNOWLEDGE,first?12:6,first?"ontology-single-recognizer":"ontology-catalog-publisher");var reference=new ModulePublicationReference(address,ModuleArtifactRoot.parse("module-root:"+"c".repeat(64)),ModuleReceiptId.parse("module-receipt:"+"d".repeat(64)),new Sha256Digest("e".repeat(64)));p.set(first?"firstReadingCheckpoint":"jointReadingCheckpoint",OntologyPublicationSupport.metadataNode(reference));}return p;}
 static Object parse(ObjectNode p)throws Exception {var cls=Class.forName(OntologyConfiguredRuntime.class.getName()+"$SeparatedBusinessPlan");var m=cls.getDeclaredMethod("parse",Path.class,byte[].class);m.setAccessible(true);return m.invoke(null,null,C.encodeCanonical(p).copyToByteArray());}
 @Test void explicitCurrentCampaignSeparatesTwentySharedSlotsFromThisRunsTwoAndReopenCannotCreate()throws Exception {
  var journal=new PrivateModelJobResultStore(root,AnalysisRunId.parse("analysis-run:"+"8".repeat(64)),"ontology-refinement");var old=journal.bindOntologyReadingBudget("7".repeat(64),List.of("entry:one"),800,6);var limits=journal.ontologyReadingBudget(old);var parent=N.objectNode().put("cohortId",old.cohortId()).put("sourceBasisSha256",old.sourceBasisSha256()).put("maxStarts",800).put("maxConcurrency",6).put("cohortMaxConcurrency",6);parent.putArray("completeGeneratedEntryIds").add("entry:one");var p=plan();var campaign=p.putObject("readingCampaign");campaign.putObject("priorBudget").put("cohortId",old.cohortId()).put("sourceBasisSha256",old.sourceBasisSha256()).put("maxStarts",800).put("maxConcurrency",6).putArray("entryIds").add("entry:one");campaign.putObject("authorization").put("schemaVersion","ontology-authorized-reading-campaign").put("authorizationId","6".repeat(64)).put("journalRootSha256",OntologyPublicationSupport.sha256Hex(root.toRealPath().toString().getBytes(java.nio.charset.StandardCharsets.UTF_8))).put("sourceBasisSha256",old.sourceBasisSha256()).put("priorCohortId",old.cohortId()).put("priorSnapshotSha256",hash(limits)).put("maxNewStarts",20).put("maxConcurrency",6).putArray("entryIds").add("entry:one");
  var parsed=parse(p);var m=OntologyConfiguredRuntime.class.getDeclaredMethod("currentNativeBudget",parsed.getClass(),ObjectNode.class,PrivateModelJobResultStore.class,boolean.class);m.setAccessible(true);
  assertThatThrownBy(()->m.invoke(null,parsed,parent,journal,false)).hasCauseInstanceOf(RuntimeException.class);var child=(ObjectNode)m.invoke(null,parsed,parent,journal,true);assertThat(child.path("maxStarts").asInt()).isEqualTo(20);assertThat(child.path("maxConcurrency").asInt()).isEqualTo(1);assertThat(child.path("cohortId").asText()).isNotEqualTo(old.cohortId());assertThat((ObjectNode)m.invoke(null,parsed,parent,journal,false)).isEqualTo(child);assertThat(journal.ontologyReadingBudget(old)).isEqualTo(limits);
  ((ObjectNode)p.path("readingBudget")).put("maxNewStarts",21);var tooMany=parse(p);assertThatThrownBy(()->m.invoke(null,tooMany,parent,journal,false)).hasCauseInstanceOf(RuntimeException.class);
 }
 @Test void savedWholeCheckIsAnExplicitCurrentOnlyFileDeclaration()throws Exception {var p=plan();p.putObject("nativeSavedMemberWholeReviews").put("file",root.resolve("saved-read.json").toString()).put("sha256","f".repeat(64));p.put("reviewPhase","READ_CHECK_ONLY");assertThat(parse(p)).isNotNull();p.put("reviewCurrentRecords",true);assertThatThrownBy(()->parse(p)).hasCauseInstanceOf(RuntimeException.class);p.remove("reviewCurrentRecords");p.remove("currentNativeReviewRun");assertThatThrownBy(()->parse(p)).hasCauseInstanceOf(RuntimeException.class);}
 @Test void exactCompletedMemberWholePlanCanPublishSavedCapturesButCannotTurnIntoCorrection()throws Exception {
  var p=plan();p.putObject("nativeSavedMemberWholeReviews").put("file",root.resolve("saved-read.json").toString()).put("sha256","f".repeat(64));p.put("reviewPhase","READ_CHECK_ONLY").put("savedReviewRun","analysis-run:"+"4".repeat(64));
  assertThat(parse(p)).isNotNull();p.remove("reviewPhase");assertThatThrownBy(()->parse(p)).hasCauseInstanceOf(RuntimeException.class);
 }
 @Test void explicitNewMemberContractSelectsFirstReadingWithoutChangingHistoricalOrCorrectionPlans()throws Exception {
  var p=plan();p.remove(List.of("currentNativeReviewRun","currentRecordValidation"));
  p.put("nativeMemberReviewContract","current-record-with-separate-diagnostics").put("reviewPhase","READ_CHECK_ONLY");
  assertThat(parse(p)).isNotNull();p.put("nativeMemberReviewContract","invented");assertThatThrownBy(()->parse(p)).hasCauseInstanceOf(RuntimeException.class);
  p.put("nativeMemberReviewContract","current-record-with-separate-diagnostics");p.remove("reviewPhase");assertThatThrownBy(()->parse(p)).hasCauseInstanceOf(RuntimeException.class);
  p.remove("nativeMemberReviewContract");assertThat(parse(p)).isNotNull();
 }

 @Test void programMaterialCampaignReopensHistoryPriorAndChildWithoutWriting()throws Exception {
  var journal=new PrivateModelJobResultStore(root,AnalysisRunId.parse("analysis-run:"+"8".repeat(64)),"ontology-refinement");
  var history=journal.bindOntologyReadingBudget("7".repeat(64),List.of("entry:one"),100,4);
  var historyGrant=authorization(journal,history,"1".repeat(64),20,2);
  var prior=journal.bindAuthorizedReadingCampaign(history,historyGrant);
  var childGrant=authorization(journal,prior,"2".repeat(64),8,2);
  var child=journal.bindAuthorizedReadingCampaign(prior,childGrant);

  ObjectNode p=programMaterialPlan(root.resolve("program-questions.json"));
  p.set("readingCampaign",campaign(prior,childGrant));
  Object parsed=parse(p);
  Method budget=OntologyConfiguredRuntime.class.getDeclaredMethod("currentNativeBudget",parsed.getClass(),ObjectNode.class,
      PrivateModelJobResultStore.class,boolean.class,Path.class);budget.setAccessible(true);
  ObjectNode before=budgetParent(history);
  var beforeFiles=budgetFileHashes(root);
  ObjectNode dispatch=(ObjectNode)budget.invoke(null,parsed,before,journal,false,root);
  assertThat(dispatch.path("cohortId").asText()).isEqualTo(child.cohortId());
  assertThat(dispatch.path("maxStarts").asInt()).isEqualTo(8);
  assertThat(dispatch.path("maxConcurrency").asInt()).isEqualTo(1);
  assertThat(budgetFileHashes(root)).isEqualTo(beforeFiles);

  ObjectNode legacyPlan=programMaterialPlan(root.resolve("legacy-program-questions.json"));
  legacyPlan.put("nativeMemberReviewContract","existing-claims-with-program-located-evidence");
  legacyPlan.set("readingCampaign",campaign(prior,childGrant));
  Object legacyParsed=parse(legacyPlan);
  var legacyBefore=budgetFileHashes(root);
  assertThatThrownBy(()->budget.invoke(null,legacyParsed,before,journal,false,root))
      .hasCauseInstanceOf(RuntimeException.class);
  assertThat(budgetFileHashes(root)).isEqualTo(legacyBefore);

  ObjectNode absentGrant=authorization(journal,prior,"3".repeat(64),8,2);
  ObjectNode absentPlan=programMaterialPlan(root.resolve("absent-child-questions.json"));
  absentPlan.set("readingCampaign",campaign(prior,absentGrant));
  Object absentParsed=parse(absentPlan);
  var absentBefore=budgetFileHashes(root);
  assertThatThrownBy(()->budget.invoke(null,absentParsed,before,journal,false,root)).hasCauseInstanceOf(RuntimeException.class);
  assertThat(budgetFileHashes(root)).isEqualTo(absentBefore);
 }

 @Test void programMaterialCampaignRejectsTheSixtyFifthNodeBeforeWriting()throws Exception {
  var journal=new PrivateModelJobResultStore(root,AnalysisRunId.parse("analysis-run:"+"8".repeat(64)),"ontology-refinement");
  var prior=journal.bindOntologyReadingBudget("7".repeat(64),List.of("entry:one"),100,4);
  var immediateParent=prior;
  for(int generation=0;generation<63;generation++) {
   String id=String.format(Locale.ROOT,"%064x",generation+1);
   immediateParent=prior;
   prior=journal.bindAuthorizedReadingCampaign(prior,authorization(journal,prior,id,8,2));
  }
  assertThat(prior.cohortId()).isNotEqualTo(immediateParent.cohortId());
  ObjectNode lastGrant=authorization(journal,prior,"f".repeat(64),8,2);
  ObjectNode p=programMaterialPlan(root.resolve("depth-65-questions.json"));
  p.set("readingCampaign",campaign(prior,lastGrant));
  Object parsed=parse(p);
  Method budget=OntologyConfiguredRuntime.class.getDeclaredMethod("currentNativeBudget",parsed.getClass(),ObjectNode.class,
      PrivateModelJobResultStore.class,boolean.class,Path.class);budget.setAccessible(true);
  ObjectNode before=budgetParent(immediateParent);
  var filesBefore=budgetFileHashes(root);
  assertThatThrownBy(()->budget.invoke(null,parsed,before,journal,true,root))
      .hasCauseInstanceOf(RuntimeException.class);
  assertThat(budgetFileHashes(root)).isEqualTo(filesBefore);
 }

 private static ObjectNode programMaterialPlan(Path questionsFile) {
  ObjectNode p=new OntologyNativeCurrentCampaignTest().plan();
  p.remove("currentRecordValidation");
  p.put("nativeMemberReviewContract","existing-claims-with-program-material-menu")
      .put("nativeReadingRepresentation","use-and-source-context")
      .put("reviewPhase","READ_CHECK_ONLY");
  p.putObject("existingClaimQuestions").put("file",questionsFile.toAbsolutePath().toString()).put("sha256","f".repeat(64));
  p.putObject("readingBudget").put("maxNewStarts",8).put("maxConcurrency",1);
  return p;
 }

 private static ObjectNode budgetParent(PrivateModelJobResultStore.ReadingBudgetBinding binding) {
  ObjectNode parent=N.objectNode().put("cohortId",binding.cohortId()).put("sourceBasisSha256",binding.sourceBasisSha256())
      .put("maxStarts",binding.maxStarts()).put("maxConcurrency",binding.maxConcurrency())
      .put("cohortMaxConcurrency",binding.maxConcurrency());
  ArrayNode entries=parent.putArray("completeGeneratedEntryIds");binding.entryIds().forEach(entries::add);
  return parent;
 }

 private ObjectNode campaign(PrivateModelJobResultStore.ReadingBudgetBinding prior,ObjectNode grant) {
  ObjectNode campaign=N.objectNode(),descriptor=campaign.putObject("priorBudget");
  descriptor.put("cohortId",prior.cohortId()).put("sourceBasisSha256",prior.sourceBasisSha256())
      .put("maxStarts",prior.maxStarts()).put("maxConcurrency",prior.maxConcurrency());
  ArrayNode entries=descriptor.putArray("entryIds");prior.entryIds().forEach(entries::add);
  campaign.set("authorization",grant.deepCopy());
  return campaign;
 }

 private ObjectNode authorization(PrivateModelJobResultStore store,PrivateModelJobResultStore.ReadingBudgetBinding prior,
     String id,int starts,int concurrency)throws Exception {
  ObjectNode snapshot=store.ontologyReadingBudget(prior);
  ObjectNode grant=N.objectNode().put("schemaVersion","ontology-authorized-reading-campaign").put("authorizationId",id)
      .put("journalRootSha256",OntologyPublicationSupport.sha256Hex(root.toRealPath().toString().getBytes(java.nio.charset.StandardCharsets.UTF_8)))
      .put("sourceBasisSha256",prior.sourceBasisSha256()).put("priorCohortId",prior.cohortId())
      .put("priorSnapshotSha256",hash(snapshot)).put("maxNewStarts",starts).put("maxConcurrency",concurrency);
  ArrayNode entries=grant.putArray("entryIds");prior.entryIds().forEach(entries::add);
  return grant;
 }

 private static Map<String,String> budgetFileHashes(Path journalRoot)throws Exception {
  Path root=journalRoot.resolve("ontology-reading-budgets-v2");
  if(!Files.exists(root))return Map.of();
  try(var files=Files.walk(root)) {
   Map<String,String> hashes=new TreeMap<>();
   for(Path file:files.filter(Files::isRegularFile).toList())
    hashes.put(root.relativize(file).toString(),OntologyPublicationSupport.sha256Hex(Files.readAllBytes(file)));
   return hashes;
  }
 }
}
