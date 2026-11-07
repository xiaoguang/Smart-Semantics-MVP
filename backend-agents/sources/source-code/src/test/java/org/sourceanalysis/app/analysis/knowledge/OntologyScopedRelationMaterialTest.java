package org.sourceanalysis.app.analysis.knowledge;

import static org.assertj.core.api.Assertions.*;

import com.fasterxml.jackson.databind.node.ObjectNode;
import java.lang.reflect.InvocationTargetException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.sourceanalysis.app.adapter.provider.*;
import org.sourceanalysis.app.analysis.interpretation.ModelRuntimeIdentityV1;
import org.sourceanalysis.app.artifact.*;
import org.sourceanalysis.app.runtime.modeljob.PrivateModelJobResultStore;

class OntologyScopedRelationMaterialTest {
  @TempDir Path journal;

  @Test void actualScriptedRequestCapturesRawBeforeParsingAndReopensIt() throws Exception {
    var prepared = prepare(input());
    AtomicReference<StructuredModelRequest> sent = new AtomicReference<>();
    var bytes = new CanonicalJsonCodec().encodeCanonical(answer());
    StructuredModelProvider provider = new StructuredModelProvider() {
      public StructuredModelResponse generate(StructuredModelRequest request) { throw new AssertionError("raw observer required"); }
      public StructuredModelResponse generate(StructuredModelRequest request,
          java.util.function.Consumer<StructuredModelRawCapture> raw) {
        sent.set(request); raw.accept(StructuredModelRawCapture.fromActual(bytes));
        return new StructuredModelResponse(bytes,
            new ModelRuntimeIdentityV1("scripted", "scripted", "scripted", "scripted"));
      }
    };
    var run = AnalysisRunId.parse("analysis-run:" + "a".repeat(64));
    var store = new PrivateModelJobResultStore(journal, run, "scoped-relations-test");
    var result = provider.generate(prepared.request(), raw -> store.writeOntologyRaw("scoped-test", raw));
    ObjectNode parsed = parse(prepared, result.responseJson());
    store.write("scoped-test", parsed);
    assertThat(sent.get().untrustedInputJson()).isEqualTo(prepared.request().untrustedInputJson());
    assertThat(sent.get().systemInstructions()).contains("关系分别约束", "只处理本任务", "仅返回");
    assertThat(sent.get().presentedPrompt()).contains("保存登记", "设备主记录");
    assertThat(prepared.presentedUtf8Bytes()).isEqualTo(sent.get().presentedUtf8Bytes());
    assertThat(new PrivateModelJobResultStore(journal, run, "scoped-relations-test")
        .readOntologyRaw("scoped-test").orElseThrow().capturedUtf8()).isEqualTo(bytes);
    assertThat(parsed).isEqualTo(answer());
    assertThat(prepared.schema().toString().getBytes(StandardCharsets.UTF_8).length).isLessThan(16_000);
  }

  @Test void fixedObjectsClosedFieldsAndStrictJsonCannotBeBypassed() {
    var p = prepare(input());
    ObjectNode a = answer(); ((ObjectNode) a.path("objectAssessments")).remove("device");
    final var missing = a;
    assertThatThrownBy(() -> parse(p, new CanonicalJsonCodec().encodeCanonical(missing))).isInstanceOf(IllegalArgumentException.class);
    a = answer(); a.put("accepted", true); final var extra = a;
    assertThatThrownBy(() -> parse(p, new CanonicalJsonCodec().encodeCanonical(extra))).isInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(() -> parse(p, ImmutableBytes.copyOf("{\"taskRef\":\"x\",\"taskRef\":\"y\"}".getBytes(StandardCharsets.UTF_8))))
        .isInstanceOf(IllegalArgumentException.class);
  }

  @Test void emptyOperationMenuDoesNotPermitInventedOperationsOrUnknownObjectRefs() {
    var i = input(); i.withArray("operations").removeAll();
    var p = prepare(i); ObjectNode a = answer();
    var c = a.withArray("relationClaims").addObject().put("localKey", "r1").put("kind", "ASSOCIATION")
        .put("fromRef", "device").put("toRef", "device").put("meaning", "ordinary association");
    c.putArray("scopeRefs").add("scope"); c.putArray("evidence");
    c.putNull("existingRelationRef"); c.putNull("referenceDirection"); c.putNull("businessDirection");
    for (String name : new String[]{"connections", "conditions", "actions", "results"}) c.putArray(name);
    c.withArray("actions").addObject().put("localKey", "a1").put("operationRef", "invented")
        .put("text", "unknown operation").putArray("evidence");
    assertThatThrownBy(() -> parse(p, new CanonicalJsonCodec().encodeCanonical(a))).isInstanceOf(IllegalArgumentException.class);
  }

  @Test void unknownOperationCanBeExplicitNullWithoutInventingAnOperation() {
    var p = prepare(input()); var a = answer();
    var c = a.withArray("relationClaims").addObject().put("localKey", "r1").put("kind", "ASSOCIATION")
        .put("fromRef", "device").put("toRef", "device").put("meaning", "candidate self reference");
    c.putArray("scopeRefs").add("scope"); c.putArray("evidence");
    c.putNull("existingRelationRef"); c.putNull("referenceDirection"); c.putNull("businessDirection");
    for (String f : new String[]{"connections", "conditions", "actions", "results"}) c.putArray(f);
    c.withArray("conditions").addObject().put("localKey", "c1").putNull("operationRef").put("text", "operation not proved").putArray("evidence");
    assertThat(parse(p, new CanonicalJsonCodec().encodeCanonical(a))).isEqualTo(a);
  }

  @Test void nestedItemsNeedNoLocalKeyTableAndReuseCarriesOnlyExactRecordRef() throws Exception {
    var input = atomicInput();
    var prepared = atomicPrepare("prepareScopedAtomicCorrection", input);
    var answer = OntologyReviewedCompositionTest.N.objectNode().put("schemaVersion", "scoped-atomic-correction-response-v1");
    var issue = answer.putObject("issueAnswers").putObject("issue:one").put("outcome", "ADD_OR_REUSE");
    issue.putArray("items").addObject().put("mode", "REUSE_EXISTING").put("existingItemRef", "saved:one");
    issue.putArray("missingEvidence");
    AtomicReference<StructuredModelRequest> sent=new AtomicReference<>();
    var bytes=new CanonicalJsonCodec().encodeCanonical(answer);
    var store=new PrivateModelJobResultStore(journal,AnalysisRunId.parse("analysis-run:"+"d".repeat(64)),"atomic-test");
    StructuredModelProvider provider=new StructuredModelProvider(){
      public StructuredModelResponse generate(StructuredModelRequest request){throw new AssertionError("raw observer required");}
      public StructuredModelResponse generate(StructuredModelRequest request,java.util.function.Consumer<StructuredModelRawCapture> observer){
        sent.set(request);observer.accept(StructuredModelRawCapture.fromActual(bytes));return new StructuredModelResponse(bytes,new ModelRuntimeIdentityV1("scripted","scripted","scripted","scripted"));
      }
    };
    var result=provider.generate(prepared.request(),raw->store.writeOntologyRaw("atomic-task",raw));
    ObjectNode parsed=atomicParse(prepared,(ObjectNode)new CanonicalJsonCodec().parseStrictJson(result.responseJson()));store.write("atomic-task",parsed);
    assertThat(sent.get().untrustedInputJson()).isEqualTo(prepared.request().untrustedInputJson());
    assertThat(store.readOntologyRaw("atomic-task").orElseThrow().capturedUtf8()).isEqualTo(bytes);
    assertThat(parsed).isEqualTo(answer);
    assertThat(prepared.request().systemInstructions()).contains("原子", "覆盖", "仅返回");
    ((ObjectNode) issue.path("items").get(0)).put("text", "must not duplicate existing content");
    assertThatThrownBy(() -> atomicParse(prepared, answer)).isInstanceOf(IllegalArgumentException.class);
  }

  @Test void boundaryIsAnIndependentStatementAndReviewKeysAreFixed() throws Exception {
    var input = atomicInput(); var prepared = atomicPrepare("prepareScopedAtomicCorrection", input);
    var a=OntologyReviewedCompositionTest.N.objectNode().put("schemaVersion","scoped-atomic-correction-response-v1");
    var issue=a.putObject("issueAnswers").putObject("issue:one").put("outcome","ADD_OR_REUSE");
    var item=issue.putArray("items").addObject().put("mode","NEW_STATEMENT").put("kind","BOUNDARY")
        .put("subjectRef","device").put("boundaryDecision","INDEPENDENT_WITH_ASSOCIATIONS")
        .put("scope","provided methods only").put("text","bounded independent identity");
    item.putNull("ownerRelationRef");item.putNull("operationUnitRef"); item.putArray("relatedObjectRefs");
    item.putArray("evidence").addObject().put("unitRef","u1").put("startLine",1).put("endLine",1);
    issue.putArray("missingEvidence");assertThat(atomicParse(prepared,a)).isEqualTo(a);
    input.putArray("atoms").addObject().put("atomRef","atom:one");input.set("actualProposal",a.deepCopy());input.put("proposalSha256",OntologyReviewedCompositionTest.canonicalHash(a));
    var rp=atomicPrepare("prepareScopedAtomicReview",input);
    var r=OntologyReviewedCompositionTest.N.objectNode().put("schemaVersion","scoped-atomic-review-response-v1");
    var v=r.putObject("atomicReviews").putObject("atom:one").put("decision","ACCEPT").put("reason","bounded claim supported");
    v.putArray("evidence").addObject().put("unitRef","u1").put("startLine",1).put("endLine",1);
    r.putObject("unansweredRequirements").putArray("issue:one");assertThat(atomicParse(rp,r)).isEqualTo(r);
    r.withObject("/atomicReviews").remove("atom:one");assertThatThrownBy(()->atomicParse(rp,r)).isInstanceOf(IllegalArgumentException.class);
  }

  @Test void atomicInputCannotSmuggleAPrivatePreparedPacketIntoTheRequest()throws Exception{
    var input=atomicInput();input.putObject("privatePreparedPacket").put("unrelatedHistory","must stay outside model input");
    assertThatThrownBy(()->atomicPrepare("prepareScopedAtomicCorrection",input)).isInstanceOf(IllegalArgumentException.class);
  }

  static ObjectNode atomicInput() {
    var i=OntologyReviewedCompositionTest.N.objectNode().put("schemaVersion","scoped-atomic-correction-material-v1");
    i.putArray("objects").addObject().put("objectRef","device");
    i.putArray("issues").addObject().put("issueRef","issue:one");
    i.putArray("acceptedRecords").addObject().put("itemRef","saved:one").put("kind","ASSOCIATION");
    i.putArray("codeUnits").addObject().put("unitRef","u1").put("sourceRef","s1").put("startLine",1).put("endLine",1);
    i.putArray("sourceUnits").addObject().put("sourceRef","s1").put("numberedText","1|save(device);");
    i.put("sourceBasis","snapshot:"+"a".repeat(64));i.putObject("protection").put("acceptedResults","READ_ONLY");return i;
  }
  static OntologyRefinementInput.PreparedRead atomicPrepare(String method,ObjectNode i) throws Exception {
    try{return (OntologyRefinementInput.PreparedRead)OntologyRefinementMaterial.class.getMethod(method,ObjectNode.class,ObjectNode.class)
        .invoke(null,i,OntologyReviewedCompositionTest.N.objectNode());}
    catch(NoSuchMethodException e){throw new AssertionError("atomic material preparation missing",e);}
    catch(InvocationTargetException e){throw (RuntimeException)e.getCause();}
  }
  static ObjectNode atomicParse(OntologyRefinementInput.PreparedRead p,ObjectNode a) {
    try{return (ObjectNode)OntologyRefinementMaterial.class.getMethod("parseScopedAtomic",OntologyRefinementInput.PreparedRead.class,ImmutableBytes.class)
      .invoke(null,p,new CanonicalJsonCodec().encodeCanonical(a));}
    catch(NoSuchMethodException e){throw new AssertionError("atomic parser missing",e);}
    catch(InvocationTargetException e){throw (RuntimeException)e.getCause();}
    catch(ReflectiveOperationException e){throw new AssertionError(e);}
  }

  static ObjectNode input() {
    var n = OntologyReviewedCompositionTest.N;
    var i = n.objectNode().put("schemaVersion", "ontology-scoped-relation-material-v1")
        .put("taskRef", "device-review").put("scopeRef", "scope");
    i.putArray("objects").addObject().put("objectRef", "device").putObject("definition").put("meaning", "设备主记录");
    i.putArray("evidence").addObject().put("ref", "s1").put("text", "save(device);");
    var op = i.putArray("operations").addObject().put("ref", "save").put("meaning", "保存登记");
    op.putArray("objectRefs").add("device"); op.putArray("sourceRefs").add("s1");
    i.putArray("questions"); i.putArray("priorClaims"); return i;
  }
  static ObjectNode answer() {
    var a = OntologyReviewedCompositionTest.N.objectNode().put("schemaVersion", "ontology-scoped-relation-response-v1")
        .put("taskRef", "device-review").put("scopeRef", "scope");
    var o = a.putObject("objectAssessments").putObject("device").put("identityExplanation", "An independently tracked device");
    o.putArray("evidence"); o.putArray("remainingQuestions");
    for (String f : new String[]{"relationClaims", "constraintClaims", "displaySuggestions", "issues"}) a.putArray(f);
    return a;
  }
  static OntologyRefinementInput.PreparedRead prepare(ObjectNode i) {
    try { return (OntologyRefinementInput.PreparedRead) OntologyRefinementMaterial.class
        .getMethod("prepareScopedRelations", ObjectNode.class, ObjectNode.class)
        .invoke(null, i, OntologyReviewedCompositionTest.N.objectNode()); }
    catch (NoSuchMethodException e) { throw new AssertionError("scoped request preparation missing", e); }
    catch (InvocationTargetException e) { throw (RuntimeException) e.getCause(); }
    catch (ReflectiveOperationException e) { throw new AssertionError(e); }
  }
  static ObjectNode parse(OntologyRefinementInput.PreparedRead p, ImmutableBytes raw) {
    try { return (ObjectNode) OntologyRefinementMaterial.class
        .getMethod("parseScopedRelations", OntologyRefinementInput.PreparedRead.class, ImmutableBytes.class).invoke(null, p, raw); }
    catch (NoSuchMethodException e) { throw new AssertionError("scoped response parser missing", e); }
    catch (InvocationTargetException e) { throw (RuntimeException) e.getCause(); }
    catch (ReflectiveOperationException e) { throw new AssertionError(e); }
  }
}
